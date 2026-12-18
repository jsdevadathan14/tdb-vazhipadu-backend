package com.tdb.vazhipadu.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tdb.vazhipadu.support.ApiTestSupport;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class CancellationApiTest extends ApiTestSupport {

    private long templeId;
    private long archana;

    @BeforeEach
    void setUpCatalogue() throws Exception {
        templeId = createTemple();
        archana = createOffering(templeId, "Archana", "50", true);
    }

    @Test
    void cancellingMarksTheOrderCancelledAndRecordsWhen() throws Exception {
        long orderId = book(archana, 1, "2026-12-25");

        cancel(orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").value(NOW.toString()));

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void acceptance_cancellingFreesTheDailyLimit() throws Exception {
        long pooja = createLimitedOffering(templeId, "Udayasthamana Pooja", "5000", 1);
        long first = book(pooja, 1, "2026-12-25");
        postJson(ordersUrl(), order(pooja, 1, "2026-12-25"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"));

        cancel(first).andExpect(status().isOk());

        postJson(ordersUrl(), order(pooja, 1, "2026-12-25")).andExpect(status().isCreated());
    }

    @Test
    void cancellingTwiceIsRejected() throws Exception {
        long orderId = book(archana, 1, "2026-12-25");
        cancel(orderId).andExpect(status().isOk());

        cancel(orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_CANCELLED"));
    }

    @Test
    void anOrderForTodayCanStillBeCancelledToday() throws Exception {
        long orderId = book(archana, 1, TODAY_IST.toString());

        cancel(orderId).andExpect(status().isOk());
    }

    @Test
    void anOrderWhoseVazhipaduDateHasPassedCannotBeCancelled() throws Exception {
        long orderId = book(archana, 1, TODAY_IST.toString());
        setClock(NOW.plus(Duration.ofDays(1)));

        cancel(orderId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_PERFORMED"));
    }

    @Test
    void cancellingAnUnknownOrderReturns404() throws Exception {
        cancel(999_999)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void cancelledOrdersCanBeSearchedByStatus() throws Exception {
        long kept = book(archana, 1, "2026-12-25");
        long cancelled = book(archana, 1, "2026-12-25");
        cancel(cancelled).andExpect(status().isOk());

        mockMvc.perform(get(ordersUrl()).param("status", "CANCELLED"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(cancelled));
        mockMvc.perform(get(ordersUrl()).param("status", "BOOKED"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(kept));
    }

    private String ordersUrl() {
        return "/api/temples/" + templeId + "/orders";
    }

    private ResultActions cancel(long orderId) throws Exception {
        return mockMvc.perform(post("/api/orders/{id}/cancel", orderId));
    }

    private long book(long offeringId, int quantity, String date) throws Exception {
        return id(postJson(ordersUrl(), order(offeringId, quantity, date)).andExpect(status().isCreated()));
    }

    private static Map<String, Object> order(long offeringId, int quantity, String date) {
        Map<String, Object> body = new HashMap<>();
        body.put("devoteeName", "Lakshmi Nair");
        body.put("phone", "9847012345");
        body.put("nakshatra", "ROHINI");
        body.put("vazhipaduDate", date);
        body.put("items", List.of(Map.of("offeringId", offeringId, "quantity", quantity)));
        return body;
    }
}
