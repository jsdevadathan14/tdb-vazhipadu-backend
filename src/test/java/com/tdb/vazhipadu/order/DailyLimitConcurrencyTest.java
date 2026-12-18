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
 * Real HTTP requests on real server threads against the real database: no test transaction wraps
 * them, so each booking commits on its own and only the database lock keeps the limit.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DailyLimitConcurrencyTest {

    private static final int REQUESTS = 20;
    private static final int DAILY_LIMIT = 5;

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void acceptance_20SimultaneousOrdersFor1AgainstALimitOf5_exactly5Succeed() throws Exception {
        long templeId = create("/api/temples", Map.of("name", "Temple " + UUID.randomUUID()));
        long pooja = create("/api/temples/" + templeId + "/offerings",
                Map.of("name", "Udayasthamana Pooja", "price", "5000", "dailyLimit", DAILY_LIMIT));
        LocalDate date = LocalDate.now(ClockConfig.IST).plusDays(7);
        Map<String, Object> order = order(date, pooja);

        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<ResponseEntity<JsonNode>>> results = new ArrayList<>();
        try {
            for (int i = 0; i < REQUESTS; i++) {
                Callable<ResponseEntity<JsonNode>> booking = () -> {
                    ready.countDown();
                    go.await();
                    return http.postForEntity("/api/temples/" + templeId + "/orders", order, JsonNode.class);
                };
                results.add(pool.submit(booking));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown(); // release all 20 at once

            int created = 0;
            int limited = 0;
            for (Future<ResponseEntity<JsonNode>> result : results) {
                ResponseEntity<JsonNode> response = result.get(30, TimeUnit.SECONDS);
                if (response.getStatusCode().value() == 201) {
                    created++;
                } else {
                    assertThat(response.getStatusCode().value()).isEqualTo(409);
                    assertThat(response.getBody().get("code").asText()).isEqualTo("DAILY_LIMIT_EXCEEDED");
                    limited++;
                }
            }

            assertThat(created).isEqualTo(DAILY_LIMIT);
            assertThat(limited).isEqualTo(REQUESTS - DAILY_LIMIT);
            Integer bookedInDb = jdbc.queryForObject("""
                    SELECT SUM(i.quantity) FROM order_item i JOIN orders o ON o.id = i.order_id
                    WHERE i.offering_id = ? AND o.vazhipadu_date = ?""", Integer.class, pooja, date);
            assertThat(bookedInDb).isEqualTo(DAILY_LIMIT);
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
