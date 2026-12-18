package com.tdb.vazhipadu.offering;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class OfferingDtos {

    private OfferingDtos() {
    }

    /**
     * Used for create and update. {@code active} defaults to true on create and is left unchanged on
     * update when omitted.
     */
    public record OfferingRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0")
            @Digits(integer = 10, fraction = 2, message = "must have at most 2 decimal places") BigDecimal price,
            Boolean active) {
    }

    public record OfferingResponse(Long id, Long templeId, String name, BigDecimal price, boolean active) {

        static OfferingResponse from(Offering offering) {
            return new OfferingResponse(offering.getId(), offering.getTemple().getId(), offering.getName(),
                    offering.getPrice(), offering.isActive());
        }
    }
}
