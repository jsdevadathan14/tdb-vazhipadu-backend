package com.tdb.vazhipadu.offering;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class OfferingDtos {

    private OfferingDtos() {
    }

    /**
     * Used for create and update. {@code active} defaults to true on create and is left unchanged on
     * update when omitted. The price cap keeps the largest order (20 lines x 100 qty) inside DECIMAL(12,2).
     * {@code dailyLimit} is the max quantity per vazhipadu date; null means unlimited, and PUT replaces it,
     * so omitting it on update removes the limit.
     */
    public record OfferingRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0")
            @DecimalMax(value = "100000.00", message = "must be at most 100000.00")
            @Digits(integer = 6, fraction = 2, message = "must have at most 2 decimal places") BigDecimal price,
            Boolean active,
            @Min(1) @Max(10_000) Integer dailyLimit) {
    }

    public record OfferingResponse(Long id, Long templeId, String name, BigDecimal price, boolean active,
                                   Integer dailyLimit) {

        static OfferingResponse from(Offering offering) {
            return new OfferingResponse(offering.getId(), offering.getTemple().getId(), offering.getName(),
                    offering.getPrice(), offering.isActive(), offering.getDailyLimit());
        }
    }
}
