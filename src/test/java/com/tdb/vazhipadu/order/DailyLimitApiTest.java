package com.tdb.vazhipadu.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tdb.vazhipadu.support.ApiTestSupport;
import java.util.HashMap;
import java.util.Map;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class DailyLimitApiTest extends ApiTestSupport {

    private static final String DATE = "2026-12-25";

    private long templeId;
    private long udayasthamana;
    private long archana;

    @BeforeEach
    void setUpCatalogue() throws Exception {
        templeId = createTemple();
        udayasthamana = createLimitedOffering(templeId, "Udayasthamana Pooja", "5000", 5);
        archana = createOffering(templeId, "Archana", "50", true);
    }

    @Test
    void acceptance_withLimit5And4Booked_anOrderFor2IsRejectedAndAnOrderFor1Succeeds() throws Exception {
        book(DATE, Map.of(udayasthamana, 4)).andExpect(status().isCreated());

        book(DATE, Map.of(udayasthamana, 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"))
                .andExpect(jsonPath("$.message").value(Matchers.containsString("has 1 of 5 left")));

        book(DATE, Map.of(udayasthamana, 1)).andExpect(status().isCreated());
        book(DATE, Map.of(udayasthamana, 1)).andExpect(status().isConflict());
    }

    @Test
    void theLimitAppliesPerVazhipaduDate() throws Exception {
        book(DATE, Map.of(udayasthamana, 5)).andExpect(status().isCreated());

        book("2026-12-26", Map.of(udayasthamana, 5)).andExpect(status().isCreated());
    }

    @Test
    void aSingleOrderAboveTheLimitIsRejected() throws Exception {
        book(DATE, Map.of(udayasthamana, 6)).andExpect(status().isConflict());
    }

    @Test
    void aRejectedOrderBooksNothingAtAll() throws Exception {
        book(DATE, Map.of(udayasthamana, 5)).andExpect(status().isCreated());

        book(DATE, Map.of(archana, 2, udayasthamana, 1)).andExpect(status().isConflict());

        mockMvc.perform(get("/api/temples/{id}/orders", templeId))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void offeringsWithoutALimitAreNotCapped() throws Exception {
        for (int i = 0; i < 3; i++) {
            book(DATE, Map.of(archana, 100)).andExpect(status().isCreated());
        }
    }

    @Test
    void limitsOfOtherTemplesAreSeparate() throws Exception {
        book(DATE, Map.of(udayasthamana, 5)).andExpect(status().isCreated());

        long otherTemple = createTemple();
        long otherPooja = createLimitedOffering(otherTemple, "Udayasthamana Pooja", "5000", 5);
        postJson("/api/temples/" + otherTemple + "/orders", order(DATE, Map.of(otherPooja, 5)))
                .andExpect(status().isCreated());
    }

    @Test
    void dailyLimitIsShownAndCanBeRaisedOrRemoved() throws Exception {
        mockMvc.perform(get("/api/temples/{t}/offerings/{o}", templeId, udayasthamana))
                .andExpect(jsonPath("$.dailyLimit").value(5));
        book(DATE, Map.of(udayasthamana, 5)).andExpect(status().isCreated());

        updateOffering("{\"name\":\"Udayasthamana Pooja\",\"price\":5000,\"dailyLimit\":6}")
                .andExpect(jsonPath("$.dailyLimit").value(6));
        book(DATE, Map.of(udayasthamana, 1)).andExpect(status().isCreated());
        book(DATE, Map.of(udayasthamana, 1)).andExpect(status().isConflict());

        updateOffering("{\"name\":\"Udayasthamana Pooja\",\"price\":5000}")
                .andExpect(jsonPath("$.dailyLimit").doesNotExist());
        book(DATE, Map.of(udayasthamana, 10)).andExpect(status().isCreated());
    }

    @Test
    void loweringTheLimitBelowWhatIsBookedKeepsBookingsButRefusesNewOnes() throws Exception {
        book(DATE, Map.of(udayasthamana, 4)).andExpect(status().isCreated());

        updateOffering("{\"name\":\"Udayasthamana Pooja\",\"price\":5000,\"dailyLimit\":2}")
                .andExpect(status().isOk());

        book(DATE, Map.of(udayasthamana, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(Matchers.containsString("has 0 of 2 left")));
    }

    @Test
    void invalidDailyLimitIsRejected() throws Exception {
        postJson("/api/temples/" + templeId + "/offerings", Map.of("name", "Niramala", "price", "100", "dailyLimit", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("dailyLimit"));
    }

    private ResultActions updateOffering(String json) throws Exception {
        return mockMvc.perform(put("/api/temples/{t}/offerings/{o}", templeId, udayasthamana)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions book(String date, Map<Long, Integer> quantities) throws Exception {
        return postJson("/api/temples/" + templeId + "/orders", order(date, quantities));
    }

    private static Map<String, Object> order(String date, Map<Long, Integer> quantities) {
        Map<String, Object> body = new HashMap<>();
        body.put("devoteeName", "Lakshmi Nair");
        body.put("phone", "9847012345");
        body.put("nakshatra", "ROHINI");
        body.put("vazhipaduDate", date);
        body.put("items", quantities.entrySet().stream()
                .map(e -> Map.of("offeringId", e.getKey(), "quantity", e.getValue()))
                .toList());
        return body;
    }
}
