package com.tdb.vazhipadu.order;

import com.tdb.vazhipadu.common.CursorPage;
import com.tdb.vazhipadu.common.Paging;
import com.tdb.vazhipadu.order.OrderDtos.OrderResponse;
import com.tdb.vazhipadu.order.OrderDtos.OrderSummary;
import com.tdb.vazhipadu.order.OrderDtos.PlaceOrderRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/api/temples/{templeId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@PathVariable Long templeId, @Valid @RequestBody PlaceOrderRequest request) {
        return orderService.place(templeId, request);
    }

    /** Counter search. All filters are optional and combine with AND; results are newest first. */
    @GetMapping("/api/temples/{templeId}/orders")
    public CursorPage<OrderSummary> search(
            @PathVariable Long templeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "" + Paging.DEFAULT_SIZE) int size) {
        return orderService.search(templeId, date, status, phone, cursor, size);
    }

    @GetMapping("/api/orders/{orderId}")
    public OrderResponse get(@PathVariable Long orderId) {
        return orderService.get(orderId);
    }

    @PostMapping("/api/orders/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable Long orderId) {
        return orderService.cancel(orderId);
    }
}
