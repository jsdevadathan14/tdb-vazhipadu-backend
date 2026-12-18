package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.tdb.vazhipadu.support.ApiTestSupport;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class OrderSearchApiTest extends ApiTestSupport {

    private static final String LAKSHMI = "9847012345";
    private static final String RAVI = "9447055555";

    private long templeId;
    private long archana;

    @BeforeEach
    void setUpCatalogue() throws Exception {
        templeId = createTemple();
        archana = createOffering(templeId, "Archana", "50", true);
    }

    @Test
    void acceptance_searchingByPhoneReturnsOnlyThatDevoteesOrders() throws Exception {
        long first = placeOrder(LAKSHMI, "2026-12-25");
        placeOrder(RAVI, "2026-12-25");
        long second = placeOrder("+91 98470-12345", "2026-12-26");
        placeOrder(RAVI, "2026-12-26");

        JsonNode page = search(get(ordersUrl()).param("phone", LAKSHMI));

        assertThat(ids(page)).containsExactly(second, first);
        page.get("content").forEach(order -> assertThat(order.get("phone").asText()).isEqualTo(LAKSHMI));
    }

    @Test
    void phoneSearchAcceptsTheSameFormatsAsBooking() throws Exception {
        long order = placeOrder(LAKSHMI, "2026-12-25");

        assertThat(ids(search(get(ordersUrl()).param("phone", "+91 98470 12345")))).containsExactly(order);
    }

    @Test
    void acceptance_page2ContinuesPage1WithNoRepeatsOrGaps() throws Exception {
        List<Long> placed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            placed.add(placeOrder(LAKSHMI, "2026-12-25"));
        }
        List<Long> newestFirst = placed.reversed();

        JsonNode page1 = search(get(ordersUrl()).param("size", "2"));
        JsonNode page2 = search(get(ordersUrl()).param("size", "2").param("cursor", page1.get("nextCursor").asText()));
        JsonNode page3 = search(get(ordersUrl()).param("size", "2").param("cursor", page2.get("nextCursor").asText()));

        assertThat(ids(page1)).containsExactlyElementsOf(newestFirst.subList(0, 2));
        assertThat(ids(page2)).containsExactlyElementsOf(newestFirst.subList(2, 4));
        assertThat(ids(page3)).containsExactlyElementsOf(newestFirst.subList(4, 5));
        assertThat(page3.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void page2IsUnaffectedByOrdersPlacedAfterPage1WasRead() throws Exception {
        List<Long> placed = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            placed.add(placeOrder(LAKSHMI, "2026-12-25"));
        }
        JsonNode page1 = search(get(ordersUrl()).param("size", "2"));

        placeOrder(LAKSHMI, "2026-12-25"); // a new counter booking arrives between page requests

        JsonNode page2 = search(get(ordersUrl()).param("size", "2").param("cursor", page1.get("nextCursor").asText()));
        assertThat(ids(page2)).containsExactly(placed.get(1), placed.get(0));
    }

    @Test
    void filtersByDateAndStatusTogether() throws Exception {
        long christmas = placeOrder(LAKSHMI, "2026-12-25");
        placeOrder(LAKSHMI, "2026-12-26");

        assertThat(ids(search(get(ordersUrl()).param("date", "2026-12-25").param("status", "BOOKED"))))
                .containsExactly(christmas);
    }

    @Test
    void ordersOfOtherTemplesAreNeverReturned() throws Exception {
        long mine = placeOrder(LAKSHMI, "2026-12-25");
        long otherTemple = createTemple();
        long otherArchana = createOffering(otherTemple, "Archana", "50", true);
        postJson("/api/temples/" + otherTemple + "/orders", orderBody(LAKSHMI, "2026-12-25", otherArchana))
                .andExpect(status().isCreated());

        assertThat(ids(search(get(ordersUrl()).param("phone", LAKSHMI)))).containsExactly(mine);
    }

    @Test
    void searchRowsAreSummariesWithTotals() throws Exception {
        placeOrder(LAKSHMI, "2026-12-25");

        mockMvc.perform(get(ordersUrl()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.content[0].totalAmount").value(50.00))
                .andExpect(jsonPath("$.content[0].items").doesNotExist());
    }

    @Test
    void invalidSearchParametersUseTheStandardErrorFormat() throws Exception {
        mockMvc.perform(get(ordersUrl()).param("status", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("status"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be one of [BOOKED, CANCELLED]"));

        mockMvc.perform(get(ordersUrl()).param("date", "25-12-2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("date"));

        mockMvc.perform(get(ordersUrl()).param("phone", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("phone"));

        mockMvc.perform(get(ordersUrl()).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));

        mockMvc.perform(get(ordersUrl()).param("cursor", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("cursor"));
    }

    @Test
    void unknownTempleReturns404() throws Exception {
        mockMvc.perform(get("/api/temples/999999/orders"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLE_NOT_FOUND"));
    }

    private String ordersUrl() {
        return "/api/temples/" + templeId + "/orders";
    }

    private long placeOrder(String phone, String date) throws Exception {
        return id(postJson(ordersUrl(), orderBody(phone, date, archana)).andExpect(status().isCreated()));
    }

    private static Map<String, Object> orderBody(String phone, String date, long offeringId) {
        Map<String, Object> body = new HashMap<>();
        body.put("devoteeName", "Lakshmi Nair");
        body.put("phone", phone);
        body.put("nakshatra", "ROHINI");
        body.put("vazhipaduDate", date);
        body.put("items", List.of(Map.of("offeringId", offeringId, "quantity", 1)));
        return body;
    }

    private JsonNode search(MockHttpServletRequestBuilder request) throws Exception {
        String json = mockMvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    private static List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("content").forEach(order -> ids.add(order.get("id").asLong()));
        return ids;
    }
}
