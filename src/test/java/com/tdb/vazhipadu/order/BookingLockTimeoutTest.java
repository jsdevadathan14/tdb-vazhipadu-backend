package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.tdb.vazhipadu.common.ClockConfig;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A booking that waits too long for a limited offering's row lock must get 503 BOOKING_BUSY in the
 * standard error shape, not a 500. Runs on its own database with a short lock timeout so the wait is quick.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties =
        "spring.datasource.url=jdbc:h2:mem:lock-timeout;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=300")
class BookingLockTimeoutTest {

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate tx;

    @Test
    void bookingThatTimesOutWaitingForTheOfferingLock_returns503BookingBusy() {
        long templeId = create("/api/temples", Map.of("name", "Temple " + UUID.randomUUID()));
        long pooja = create("/api/temples/" + templeId + "/offerings",
                Map.of("name", "Udayasthamana Pooja", "price", "5000", "dailyLimit", 5));
        LocalDate date = LocalDate.now(ClockConfig.IST).plusDays(7);

        // Hold the row lock in this thread's transaction while the request runs on a server thread.
        ResponseEntity<JsonNode> response = tx.execute(status -> {
            jdbc.queryForList("SELECT id FROM offering WHERE id = ? FOR UPDATE", pooja);
            return http.postForEntity("/api/temples/" + templeId + "/orders", order(date, pooja), JsonNode.class);
        });

        assertThat(response.getStatusCode().value()).isEqualTo(503);
        JsonNode body = response.getBody();
        assertThat(body.get("status").asInt()).isEqualTo(503);
        assertThat(body.get("code").asText()).isEqualTo("BOOKING_BUSY");
        assertThat(body.get("path").asText()).isEqualTo("/api/temples/" + templeId + "/orders");
        assertThat(body.has("timestamp")).isTrue();
        assertThat(body.has("trace")).isFalse();

        Integer orders = jdbc.queryForObject("""
                SELECT COUNT(*) FROM order_item WHERE offering_id = ?""", Integer.class, pooja);
        assertThat(orders).isZero();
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
