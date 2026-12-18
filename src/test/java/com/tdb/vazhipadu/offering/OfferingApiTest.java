package com.tdb.vazhipadu.offering;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tdb.vazhipadu.support.ApiTestSupport;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

class OfferingApiTest extends ApiTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void createsAndListsOfferingsForATemple() throws Exception {
        long templeId = createTemple();
        createOffering(templeId, "Pushpanjali", "30.00", true);
        createOffering(templeId, "Archana", "50", false);

        mockMvc.perform(get("/api/temples/{id}/offerings", templeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Archana"))
                .andExpect(jsonPath("$.content[0].active").value(false))
                .andExpect(jsonPath("$.content[1].name").value("Pushpanjali"));

        mockMvc.perform(get("/api/temples/{id}/offerings", templeId).param("active", "true"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Pushpanjali"));
    }

    @Test
    void offeringListIsPagedByNameThenId() throws Exception {
        long templeId = createTemple();
        createOffering(templeId, "Pushpanjali", "30", true);
        createOffering(templeId, "Archana", "50", true);
        createOffering(templeId, "Ganapathi Homam", "150", true);

        mockMvc.perform(get("/api/temples/{id}/offerings", templeId).param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Pushpanjali"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void rejectsPageSizeAboveTheCapAndNegativePage() throws Exception {
        mockMvc.perform(get("/api/temples").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));

        mockMvc.perform(get("/api/temples").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("page"));
    }

    @Test
    void templeListIsPaged() throws Exception {
        createTemple();
        mockMvc.perform(get("/api/temples").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void activeDefaultsToTrueOnCreate() throws Exception {
        long templeId = createTemple();
        postJson("/api/temples/" + templeId + "/offerings", Map.of("name", "Ganapathi Homam", "price", "150"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void updatesPriceAndDeactivatesAnOffering() throws Exception {
        long templeId = createTemple();
        long offeringId = createOffering(templeId, "Pushpanjali", "30", true);

        mockMvc.perform(put("/api/temples/{t}/offerings/{o}", templeId, offeringId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pushpanjali\",\"price\":35.50,\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(35.50))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void rejectsDuplicateOfferingNameInSameTempleIgnoringCase() throws Exception {
        long templeId = createTemple();
        createOffering(templeId, "Archana", "50", true);

        postJson("/api/temples/" + templeId + "/offerings", Map.of("name", "archana", "price", "60"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_OFFERING"));
    }

    @Test
    void databaseRejectsCaseInsensitiveDuplicateNamesThatBypassTheServiceCheck() throws Exception {
        long templeId = createTemple();
        String insert = "INSERT INTO offering (temple_id, name, price, active, created_at) "
                + "VALUES (?, ?, 50.00, TRUE, CURRENT_TIMESTAMP)";
        jdbc.update(insert, templeId, "Archana");

        assertThatThrownBy(() -> jdbc.update(insert, templeId, "ARCHANA"))
                .isInstanceOf(DataIntegrityViolationException.class);

        String templeName = "Temple " + UUID.randomUUID();
        String insertTemple = "INSERT INTO temple (name, created_at) VALUES (?, CURRENT_TIMESTAMP)";
        jdbc.update(insertTemple, templeName);
        assertThatThrownBy(() -> jdbc.update(insertTemple, templeName.toUpperCase()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsInvalidPriceWithFieldErrors() throws Exception {
        long templeId = createTemple();

        postJson("/api/temples/" + templeId + "/offerings", Map.of("name", "Archana", "price", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("price"));

        postJson("/api/temples/" + templeId + "/offerings", Map.of("name", "Archana", "price", "10.005"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("price"));

        postJson("/api/temples/" + templeId + "/offerings", Map.of("name", "Archana", "price", "100000.01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("price"));
    }

    @Test
    void unknownTempleReturns404InTheStandardErrorFormat() throws Exception {
        mockMvc.perform(get("/api/temples/{id}/offerings", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("TEMPLE_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/temples/999999/offerings"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
