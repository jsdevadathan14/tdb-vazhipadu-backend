package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.tdb.vazhipadu.common.ClockConfig;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Simultaneous cancels of one order on real server threads with no test transaction: only the
 * order row lock stops more than one of them from seeing BOOKED and "succeeding".
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CancellationConcurrencyTest {

    private static final int REQUESTS = 10;

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void simultaneousCancelsOfOneOrder_exactlyOneSucceedsAndTheRestGet409() throws Exception {
        long templeId = create("/api/temples", Map.of("name", "Temple " + UUID.randomUUID()));
        long archana = create("/api/temples/" + templeId + "/offerings",
                Map.of("name", "Archana", "price", "50"));
        long orderId = create("/api/temples/" + templeId + "/orders",
                order(LocalDate.now(ClockConfig.IST).plusDays(7), archana));

        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<ResponseEntity<JsonNode>>> results = new ArrayList<>();
        try {
            for (int i = 0; i < REQUESTS; i++) {
                Callable<ResponseEntity<JsonNode>> cancel = () -> {
                    ready.countDown();
                    go.await();
                    return http.postForEntity("/api/orders/" + orderId + "/cancel", null, JsonNode.class);
                };
                results.add(pool.submit(cancel));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown();

            int cancelled = 0;
            int rejected = 0;
            for (Future<ResponseEntity<JsonNode>> result : results) {
                ResponseEntity<JsonNode> response = result.get(30, TimeUnit.SECONDS);
                if (response.getStatusCode().value() == 200) {
                    cancelled++;
                } else {
                    assertThat(response.getStatusCode().value()).isEqualTo(409);
                    assertThat(response.getBody().get("code").asText()).isEqualTo("ORDER_ALREADY_CANCELLED");
                    rejected++;
                }
            }

            assertThat(cancelled).isEqualTo(1);
            assertThat(rejected).isEqualTo(REQUESTS - 1);
            String statusInDb = jdbc.queryForObject(
                    "SELECT status FROM orders WHERE id = ?", String.class, orderId);
            assertThat(statusInDb).isEqualTo("CANCELLED");
        } finally {
            pool.shutdownNow();
        }
    }

    private long create(String url, Map<String, Object> body) {
        ResponseEntity<JsonNode> response = http.postForEntity(url, body, JsonNode.class);
        assertThat(response.getStatusCode().value()).isEqualTo(201);
        return response.getBody().get("id").asLong();
    }

    private static Map<String, Object> order(LocalDate date, long offeringId) {
        Map<String, Object> body = new HashMap<>();
        body.put("devoteeName", "Lakshmi Nair");
        body.put("phone", "9847012345");
        body.put("nakshatra", "ROHINI");
        body.put("vazhipaduDate", date.toString());
        body.put("items", List.of(Map.of("offeringId", offeringId, "quantity", 1)));
        return body;
    }
}
