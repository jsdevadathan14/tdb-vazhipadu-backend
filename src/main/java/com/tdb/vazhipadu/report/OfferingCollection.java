package com.tdb.vazhipadu.report;

import java.math.BigDecimal;

/**
 * One offering's line in the daily collection report.
 *
 * @param quantity   how many times the offering was booked (sum of line quantities)
 * @param orderCount how many orders included it
 * @param amount     sum of the booked line totals, exact to the paisa
 */
public record OfferingCollection(Long offeringId, String offeringName, Long quantity, Long orderCount,
                                 BigDecimal amount) {
}
