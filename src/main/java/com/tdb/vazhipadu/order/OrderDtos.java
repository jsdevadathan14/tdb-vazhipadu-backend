package com.tdb.vazhipadu.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    /** No total field: the server always computes it, so a client-sent total is ignored. */
    public record PlaceOrderRequest(
            @NotBlank @Size(max = 100) String devoteeName,
            @NotBlank String phone,
            @NotNull Nakshatra nakshatra,
            @NotNull LocalDate vazhipaduDate,
            @NotEmpty @Size(max = 20) List<@Valid @NotNull OrderItemRequest> items) {
    }

    public record OrderItemRequest(
            @NotNull Long offeringId,
            @NotNull @Min(1) @Max(100) Integer quantity) {
    }

    public record OrderResponse(
            Long id,
            Long templeId,
            String devoteeName,
            String phone,
            Nakshatra nakshatra,
            LocalDate vazhipaduDate,
            OrderStatus status,
            BigDecimal totalAmount,
            Instant createdAt,
            Instant cancelledAt,
            List<OrderItemResponse> items) {

        static OrderResponse from(VazhipaduOrder order) {
            return new OrderResponse(order.getId(), order.getTemple().getId(), order.getDevoteeName(),
                    order.getPhone(), order.getNakshatra(), order.getVazhipaduDate(), order.getStatus(),
                    order.getTotalAmount(), order.getCreatedAt(), order.getCancelledAt(),
                    order.getItems().stream().map(OrderItemResponse::from).toList());
        }
    }

    /** A search result row: the order without its lines, so a page is one query with no N+1 fetches. */
    public record OrderSummary(
            Long id,
            String devoteeName,
            String phone,
            Nakshatra nakshatra,
            LocalDate vazhipaduDate,
            OrderStatus status,
            BigDecimal totalAmount,
            Instant createdAt) {

        static OrderSummary from(VazhipaduOrder order) {
            return new OrderSummary(order.getId(), order.getDevoteeName(), order.getPhone(), order.getNakshatra(),
                    order.getVazhipaduDate(), order.getStatus(), order.getTotalAmount(), order.getCreatedAt());
        }
    }

    public record OrderItemResponse(Long offeringId, String offeringName, BigDecimal unitPrice, int quantity,
                                    BigDecimal lineTotal) {

        static OrderItemResponse from(OrderItem item) {
            return new OrderItemResponse(item.getOfferingId(), item.getOfferingName(), item.getUnitPrice(),
                    item.getQuantity(), item.getLineTotal());
        }
    }
}
