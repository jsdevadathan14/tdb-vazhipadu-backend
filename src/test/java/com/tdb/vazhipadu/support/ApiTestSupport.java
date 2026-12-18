package com.tdb.vazhipadu.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tdb.vazhipadu.common.ClockConfig;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Full-stack API tests against the real H2 schema. The clock is pinned to 18 Dec 2026, 12:00 IST before
 * every test; a test may move it with {@link #setClock(Instant)} (e.g. to place an order at 00:15 IST).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTestSupport.FixedClock.class)
public abstract class ApiTestSupport {

    public static final Instant NOW = Instant.parse("2026-12-18T06:30:00Z");
    public static final LocalDate TODAY_IST = LocalDate.of(2026, 12, 18);

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    private MutableClock clock;

    @TestConfiguration
    static class FixedClock {

        @Bean
        @Primary
        MutableClock fixedClock() {
            return new MutableClock(NOW);
        }
    }

    /** A settable clock in IST, so tests can place orders at chosen instants. */
    public static final class MutableClock extends Clock {

        private volatile Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void set(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return ClockConfig.IST;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @BeforeEach
    void resetClock() {
        clock.set(NOW);
    }

    protected void setClock(Instant instant) {
        clock.set(instant);
    }

    protected ResultActions postJson(String url, Object body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    /** Each test gets its own temple so tests sharing the in-memory database never see each other's data. */
    protected long createTemple() throws Exception {
        return id(postJson("/api/temples", Map.of("name", "Temple " + UUID.randomUUID()))
                .andExpect(status().isCreated()));
    }

    protected long createOffering(long templeId, String name, String price, boolean active) throws Exception {
        return id(postJson("/api/temples/" + templeId + "/offerings",
                Map.of("name", name, "price", price, "active", active))
                .andExpect(status().isCreated()));
    }

    protected long createLimitedOffering(long templeId, String name, String price, int dailyLimit) throws Exception {
        return id(postJson("/api/temples/" + templeId + "/offerings",
                Map.of("name", name, "price", price, "dailyLimit", dailyLimit))
                .andExpect(status().isCreated()));
    }

    protected long id(ResultActions result) throws Exception {
        JsonNode json = objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
