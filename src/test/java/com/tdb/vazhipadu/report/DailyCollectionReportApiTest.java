package com.tdb.vazhipadu.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.tdb.vazhipadu.support.ApiTestSupport;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class DailyCollectionReportApiTest extends ApiTestSupport {

    /** 19 Dec 2026 00:15 IST = 18 Dec 2026 18:45 UTC: still the 18th in UTC. */
    private static final Instant DEC_19_0015_IST = Instant.parse("2026-12-18T18:45:00Z");
    /** 18 Dec 2026 23:50 IST = 18 Dec 2026 18:20 UTC. */
    private static final Instant DEC_18_2350_IST = Instant.parse("2026-12-18T18:20:00Z");

    private long templeId;
    private long pushpanjali;
    private long archana;
    private long neyvilakku;

    @BeforeEach
    void setUpCatalogue() throws Exception {
        templeId = createTemple();
        pushpanjali = createOffering(templeId, "Pushpanjali", "30", true);
        archana = createOffering(templeId, "Archana", "50", true);
        neyvilakku = createOffering(templeId, "Neyvilakku", "33.33", true);
    }

    @Test
    void reportsTotalAndCountPerOfferingForTheDay() throws Exception {
        book(Map.of(pushpanjali, 2, archana, 1));
        book(Map.of(pushpanjali, 1));

        report("2026-12-18")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.from").value("2026-12-18T00:00:00+05:30"))
                .andExpect(jsonPath("$.to").value("2026-12-19T00:00:00+05:30"))
                .andExpect(jsonPath("$.totalAmount").value(140.00))
                .andExpect(jsonPath("$.offerings.length()").value(2))
                .andExpect(jsonPath("$.offerings[0].offeringName").value("Archana"))
                .andExpect(jsonPath("$.offerings[0].quantity").value(1))
                .andExpect(jsonPath("$.offerings[0].orderCount").value(1))
                .andExpect(jsonPath("$.offerings[0].amount").value(50.00))
                .andExpect(jsonPath("$.offerings[1].offeringName").value("Pushpanjali"))
                .andExpect(jsonPath("$.offerings[1].quantity").value(3))
                .andExpect(jsonPath("$.offerings[1].orderCount").value(2))
                .andExpect(jsonPath("$.offerings[1].amount").value(90.00));
    }

    @Test
    void acceptance_aCancelledOrderIsNotCounted() throws Exception {
        book(Map.of(archana, 1));
        long cancelled = book(Map.of(archana, 2, pushpanjali, 1));
        mockMvc.perform(post("/api/orders/{id}/cancel", cancelled)).andExpect(status().isOk());

        report("2026-12-18")
                .andExpect(jsonPath("$.totalAmount").value(50.00))
                .andExpect(jsonPath("$.offerings.length()").value(1))
                .andExpect(jsonPath("$.offerings[0].offeringName").value("Archana"))
                .andExpect(jsonPath("$.offerings[0].quantity").value(1));
    }

    @Test
    void acceptance_anOrderPlacedAt0015IstIsCountedOnThatDate() throws Exception {
        setClock(DEC_18_2350_IST);
        book(Map.of(pushpanjali, 1));
        setClock(DEC_19_0015_IST);
        book(Map.of(archana, 1));

        report("2026-12-19")
                .andExpect(jsonPath("$.totalAmount").value(50.00))
                .andExpect(jsonPath("$.offerings.length()").value(1))
                .andExpect(jsonPath("$.offerings[0].offeringName").value("Archana"));
        report("2026-12-18")
                .andExpect(jsonPath("$.totalAmount").value(30.00))
                .andExpect(jsonPath("$.offerings[0].offeringName").value("Pushpanjali"));
    }

    @Test
    void acceptance_reportTotalEqualsTheSumOfItsOfferingsToThePaisa() throws Exception {
        List<Long> orderIds = new ArrayList<>();
        orderIds.add(book(Map.of(neyvilakku, 3, pushpanjali, 1)));
        orderIds.add(book(Map.of(neyvilakku, 7)));
        orderIds.add(book(Map.of(archana, 1, neyvilakku, 1)));

        JsonNode report = json(report("2026-12-18").andExpect(status().isOk()));

        BigDecimal offeringsSum = BigDecimal.ZERO;
        for (JsonNode offering : report.get("offerings")) {
            offeringsSum = offeringsSum.add(offering.get("amount").decimalValue());
        }
        BigDecimal ordersSum = BigDecimal.ZERO;
        for (long orderId : orderIds) {
            ordersSum = ordersSum.add(json(mockMvc.perform(get("/api/orders/{id}", orderId)))
                    .get("totalAmount").decimalValue());
        }
        BigDecimal total = report.get("totalAmount").decimalValue();

        // 11 x 33.33 = 366.63, + 30 + 50 = 446.63
        assertThat(total).isEqualByComparingTo("446.63");
        assertThat(total).isEqualByComparingTo(offeringsSum);
        assertThat(total).isEqualByComparingTo(ordersSum);
        assertThat(report.toString()).contains("\"totalAmount\":446.63");
    }

    @Test
    void aLaterPriceChangeDoesNotAlterWhatWasCollected() throws Exception {
        book(Map.of(archana, 2));

        mockMvc.perform(put("/api/temples/{t}/offerings/{o}", templeId, archana)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Archana\",\"price\":75}"))
                .andExpect(status().isOk());

        report("2026-12-18").andExpect(jsonPath("$.totalAmount").value(100.00));
    }

    @Test
    void ordersOfOtherTemplesAreNotCounted() throws Exception {
        book(Map.of(archana, 1));
        long otherTemple = createTemple();
        long otherArchana = createOffering(otherTemple, "Archana", "50", true);
        postJson("/api/temples/" + otherTemple + "/orders", order(Map.of(otherArchana, 4)))
                .andExpect(status().isCreated());

        report("2026-12-18").andExpect(jsonPath("$.totalAmount").value(50.00));
    }

    @Test
    void aDayWithNoOrdersReportsZero() throws Exception {
        String body = report("2026-12-17")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offerings.length()").value(0))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains("\"totalAmount\":0.00");
    }

    @Test
    void dateIsRequiredAndValidated() throws Exception {
        mockMvc.perform(get("/api/temples/{id}/reports/daily-collection", templeId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("date"));
        report("19-12-2026")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("date"));
    }

    @Test
    void unknownTempleReturns404() throws Exception {
        mockMvc.perform(get("/api/temples/999999/reports/daily-collection").param("date", "2026-12-18"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLE_NOT_FOUND"));
    }

    private org.springframework.test.web.servlet.ResultActions report(String date) throws Exception {
        return mockMvc.perform(get("/api/temples/{id}/reports/daily-collection", templeId).param("date", date));
    }

    private long book(Map<Long, Integer> quantities) throws Exception {
        return id(postJson("/api/temples/" + templeId + "/orders", order(quantities)).andExpect(status().isCreated()));
    }

    private JsonNode json(org.springframework.test.web.servlet.ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private static Map<String, Object> order(Map<Long, Integer> quantities) {
        Map<String, Object> body = new HashMap<>();
        body.put("devoteeName", "Lakshmi Nair");
        body.put("phone", "9847012345");
        body.put("nakshatra", "ROHINI");
        body.put("vazhipaduDate", "2026-12-25");
        body.put("items", quantities.entrySet().stream()
                .map(e -> Map.of("offeringId", e.getKey(), "quantity", e.getValue()))
                .toList());
        return body;
    }
}
