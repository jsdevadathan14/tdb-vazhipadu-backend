package com.tdb.vazhipadu.order;

import com.tdb.vazhipadu.common.ApiException;
import com.tdb.vazhipadu.common.ErrorCodes;
import com.tdb.vazhipadu.common.PhoneNumbers;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.order.OrderDtos.OrderItemRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderResponse;
import com.tdb.vazhipadu.order.OrderDtos.PlaceOrderRequest;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final OfferingRepository offerings;
    private final TempleService templeService;
    private final Clock clock;

    public OrderService(OrderRepository orders, OfferingRepository offerings, TempleService templeService,
                        Clock clock) {
        this.orders = orders;
        this.offerings = offerings;
        this.templeService = templeService;
        this.clock = clock;
    }

    @Transactional
    public OrderResponse place(Long templeId, PlaceOrderRequest request) {
        Temple temple = templeService.getEntity(templeId);

        if (request.vazhipaduDate().isBefore(LocalDate.now(clock))) {
            throw ApiException.invalidField("vazhipaduDate", "must be today or a later date (IST)");
        }
        String phone = PhoneNumbers.normalize(request.phone())
                .orElseThrow(() -> ApiException.invalidField("phone", "must be a valid 10-digit Indian mobile number"));

        Set<Long> seen = new HashSet<>();
        for (OrderItemRequest item : request.items()) {
            if (!seen.add(item.offeringId())) {
                throw ApiException.invalidField("items",
                        "offering " + item.offeringId() + " appears more than once; combine it into one line");
            }
        }

        Map<Long, Offering> byId = offerings.findAllById(seen).stream()
                .collect(Collectors.toMap(Offering::getId, Function.identity()));

        VazhipaduOrder order = new VazhipaduOrder(temple, request.devoteeName().trim(), phone,
                request.nakshatra(), request.vazhipaduDate(), Instant.now(clock));
        for (OrderItemRequest item : request.items()) {
            order.addItem(bookable(byId.get(item.offeringId()), item.offeringId(), templeId), item.quantity());
        }
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long orderId) {
        return orders.findWithItemsById(orderId)
                .map(OrderResponse::from)
                .orElseThrow(() -> ApiException.notFound(ErrorCodes.ORDER_NOT_FOUND, "Order " + orderId + " not found"));
    }

    private static Offering bookable(Offering offering, Long offeringId, Long templeId) {
        if (offering == null || !offering.belongsTo(templeId)) {
            throw ApiException.unprocessable(ErrorCodes.OFFERING_NOT_FOUND,
                    "Offering " + offeringId + " does not exist in temple " + templeId);
        }
        if (!offering.isActive()) {
            throw ApiException.unprocessable(ErrorCodes.OFFERING_INACTIVE,
                    "Offering '" + offering.getName() + "' (" + offeringId + ") is not currently available");
        }
        return offering;
    }
}
