package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tdb.vazhipadu.support.ApiTestSupport;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class OrderApiTest extends ApiTestSupport {

    private long templeId;
    private long pushpanjali;
    private long archana;

    @BeforeEach
    void setUpCatalogue() throws Exception {
        templeId = createTemple();
        pushpanjali = createOffering(templeId, "Pushpanjali", "30", true);
        archana = createOffering(templeId, "Archana", "50", true);
    }

    @Test
    void acceptance_twoPushpanjaliAt30AndOneArchanaAt50TotalsTo110() throws Exception {
        String body = postJson(ordersUrl(), order(List.of(item(pushpanjali, 2), item(archana, 1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(110.00))
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.items[0].lineTotal").value(60.00))
                .andExpect(jsonPath("$.items[1].lineTotal").value(50.00))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains("\"totalAmount\":110.00");
    }

    @Test
    void acceptance_orderForAnInactiveOfferingIsRejected() throws Exception {
        long inactive = createOffering(templeId, "Udayasthamana Pooja", "5000", false);

        postJson(ordersUrl(), order(List.of(item(pushpanjali, 1), item(inactive, 1))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OFFERING_INACTIVE"));
    }

    @Test
    void getByIdReturnsThePlacedOrderWithItsLines() throws Exception {
        long orderId = id(postJson(ordersUrl(), order(List.of(item(archana, 3)))).andExpect(status().isCreated()));

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.templeId").value(templeId))
                .andExpect(jsonPath("$.devoteeName").value("Lakshmi Nair"))
                .andExpect(jsonPath("$.phone").value("9847012345"))
                .andExpect(jsonPath("$.nakshatra").value("ROHINI"))
                .andExpect(jsonPath("$.vazhipaduDate").value("2026-12-25"))
                .andExpect(jsonPath("$.totalAmount").value(150.00))
                .andExpect(jsonPath("$.items[0].offeringName").value("Archana"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(50.00))
                .andExpect(jsonPath("$.items[0].quantity").value(3));
    }

    @Test
    void clientSuppliedTotalIsIgnoredAndComputedOnServer() throws Exception {
        Map<String, Object> request = order(List.of(item(pushpanjali, 2), item(archana, 1)));
        request.put("totalAmount", 1);

        postJson(ordersUrl(), request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(110.00));
    }

    @Test
    void unknownOrderReturns404() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void offeringFromAnotherTempleIsRejected() throws Exception {
        long otherTemple = createTemple();
        long foreign = createOffering(otherTemple, "Neyvilakku", "20", true);

        postJson(ordersUrl(), order(List.of(item(foreign, 1))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OFFERING_NOT_FOUND"));
    }

    @Test
    void sameOfferingTwiceIsRejected() throws Exception {
        postJson(ordersUrl(), order(List.of(item(archana, 1), item(archana, 2))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("items"));
    }

    @Test
    void phoneIsNormalisedToTenDigits() throws Exception {
        Map<String, Object> request = order(List.of(item(archana, 1)));
        request.put("phone", "+91 98470-12345");

        postJson(ordersUrl(), request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("9847012345"));
    }

    @Test
    void invalidFieldsAreReportedTogetherInTheStandardErrorFormat() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("devoteeName", " ");
        request.put("phone", "9847012345");
        request.put("nakshatra", "ROHINI");
        request.put("vazhipaduDate", "2026-12-25");
        request.put("items", List.of(item(archana, 0)));

        postJson(ordersUrl(), request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.path").value(ordersUrl()))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'devoteeName')]").exists())
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'items[0].quantity')]").exists());
    }

    @Test
    void emptyItemsAreRejected() throws Exception {
        postJson(ordersUrl(), order(List.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("items"));
    }

    @Test
    void invalidPhoneIsRejected() throws Exception {
        Map<String, Object> request = order(List.of(item(archana, 1)));
        request.put("phone", "12345");

        postJson(ordersUrl(), request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("phone"));
    }

    @Test
    void unknownNakshatraIsRejectedWithTheAllowedValues() throws Exception {
        Map<String, Object> request = order(List.of(item(archana, 1)));
        request.put("nakshatra", "Sirius");

        postJson(ordersUrl(), request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("nakshatra"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value(org.hamcrest.Matchers.containsString("ASHWATHI")));
    }

    @Test
    void nakshatraIsCaseInsensitive() throws Exception {
        Map<String, Object> request = order(List.of(item(archana, 1)));
        request.put("nakshatra", "thiruvonam");

        postJson(ordersUrl(), request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nakshatra").value("THIRUVONAM"));
    }

    @Test
    void pastDateInIstIsRejectedButTodayIsAccepted() throws Exception {
        Map<String, Object> yesterday = order(List.of(item(archana, 1)));
        yesterday.put("vazhipaduDate", TODAY_IST.minusDays(1).toString());
        postJson(ordersUrl(), yesterday)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("vazhipaduDate"));

        Map<String, Object> today = order(List.of(item(archana, 1)));
        today.put("vazhipaduDate", TODAY_IST.toString());
        postJson(ordersUrl(), today).andExpect(status().isCreated());
    }

    @Test
    void malformedJsonUsesTheStandardErrorFormat() throws Exception {
        mockMvc.perform(post(ordersUrl()).contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void unknownTempleReturns404() throws Exception {
        postJson("/api/temples/999999/orders", order(List.of(item(archana, 1))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLE_NOT_FOUND"));
    }

    private String ordersUrl() {
        return "/api/temples/" + templeId + "/orders";
    }

    private static Map<String, Object> item(long offeringId, int quantity) {
        return Map.of("offeringId", offeringId, "quantity", quantity);
    }

    private static Map<String, Object> order(List<Map<String, Object>> items) {
        Map<String, Object> request = new HashMap<>();
        request.put("devoteeName", "Lakshmi Nair");
        request.put("phone", "9847012345");
        request.put("nakshatra", "ROHINI");
        request.put("vazhipaduDate", "2026-12-25");
        request.put("items", items);
        return request;
    }
}
