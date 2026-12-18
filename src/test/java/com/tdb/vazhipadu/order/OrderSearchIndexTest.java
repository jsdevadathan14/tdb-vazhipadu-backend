package com.tdb.vazhipadu.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Asks H2 for the plan of each counter search, in the shape the search builds (temple + only the given
 * filters + keyset cursor, newest first), and checks it reads the intended V2 index, not the table.
 */
@SpringBootTest
class OrderSearchIndexTest {

    private static final String PAGE = " AND id < 1000 ORDER BY id DESC FETCH FIRST 21 ROWS ONLY";

    @Autowired
    private JdbcTemplate jdbc;

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "by phone        | phone = '9847012345'                                | IDX_ORDERS_TEMPLE_PHONE_ID",
            "by date         | vazhipadu_date = DATE '2026-12-25'                  | IDX_ORDERS_TEMPLE_DATE_STATUS_ID",
            "by date+status  | vazhipadu_date = DATE '2026-12-25' AND status = 'BOOKED' | IDX_ORDERS_TEMPLE_DATE_STATUS_ID",
            "by status       | status = 'BOOKED'                                   | IDX_ORDERS_TEMPLE_STATUS_ID",
    })
    void commonSearchesUseAnIndexInsteadOfScanningTheTable(String search, String filter, String expectedIndex) {
        String plan = explain("SELECT id FROM orders WHERE temple_id = 1 AND " + filter + PAGE);

        assertThat(plan).as(search).contains(expectedIndex).doesNotContainIgnoringCase("tableScan");
    }

    @Test
    void unfilteredListingUsesTheTempleIdIndex() {
        String plan = explain("SELECT id FROM orders WHERE temple_id = 1" + PAGE);

        assertThat(plan).doesNotContainIgnoringCase("tableScan").containsIgnoringCase("IDX_ORDERS_TEMPLE");
    }

    private String explain(String sql) {
        return jdbc.queryForObject("EXPLAIN " + sql, String.class);
    }
}
