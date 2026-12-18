package com.tdb.vazhipadu.order;

import com.tdb.vazhipadu.common.ApiException;
import com.tdb.vazhipadu.common.CursorPage;
import com.tdb.vazhipadu.common.ErrorCodes;
import com.tdb.vazhipadu.common.Paging;
import com.tdb.vazhipadu.common.PhoneNumbers;
import com.tdb.vazhipadu.offering.Offering;
import com.tdb.vazhipadu.offering.OfferingRepository;
import com.tdb.vazhipadu.order.OrderDtos.OrderItemRequest;
import com.tdb.vazhipadu.order.OrderDtos.OrderResponse;
import com.tdb.vazhipadu.order.OrderDtos.OrderSummary;
import com.tdb.vazhipadu.order.OrderDtos.PlaceOrderRequest;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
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

        // Lock limited offerings first, so their limits are read under the lock and every concurrent
        // booking of the same offering waits here until this transaction commits or rolls back.
        List<Offering> limited = offerings.lockLimitedForBooking(seen);
        Map<Long, Offering> byId = offerings.findAllById(seen).stream()
                .collect(Collectors.toMap(Offering::getId, Function.identity()));

        VazhipaduOrder order = new VazhipaduOrder(temple, request.devoteeName().trim(), phone,
                request.nakshatra(), request.vazhipaduDate(), Instant.now(clock));
        for (OrderItemRequest item : request.items()) {
            order.addItem(bookable(byId.get(item.offeringId()), item.offeringId(), templeId), item.quantity());
        }
        enforceDailyLimits(templeId, request.vazhipaduDate(), limited, request);
        return OrderResponse.from(orders.save(order));
    }

    /**
     * Check-then-insert is safe only because the offering rows are locked: the count below cannot change
     * until this transaction ends, and the next waiter counts after our insert has committed.
     */
    private void enforceDailyLimits(Long templeId, LocalDate date, List<Offering> limited,
                                    PlaceOrderRequest request) {
        for (Offering offering : limited) {
            int requested = request.items().stream()
                    .filter(item -> item.offeringId().equals(offering.getId()))
                    .mapToInt(OrderItemRequest::quantity)
                    .sum();
            long booked = orders.bookedQuantity(templeId, offering.getId(), date, OrderStatus.BOOKED);
            long remaining = Math.max(0, offering.getDailyLimit() - booked);
            if (requested > remaining) {
                throw ApiException.conflict(ErrorCodes.DAILY_LIMIT_EXCEEDED,
                        "'" + offering.getName() + "' has " + remaining + " of " + offering.getDailyLimit()
                                + " left on " + date + "; requested " + requested);
            }
        }
    }

    /**
     * Newest-first keyset search: fetches one row more than the page size to learn whether another
     * page exists without running a count query.
     */
    @Transactional(readOnly = true)
    public CursorPage<OrderSummary> search(Long templeId, LocalDate date, OrderStatus status, String rawPhone,
                                           Long cursor, int size) {
        Paging.requireValidSize(size);
        if (cursor != null && cursor < 1) {
            throw ApiException.invalidField("cursor", "must be a positive order id from a previous page");
        }
        String phone = rawPhone == null ? null : PhoneNumbers.normalize(rawPhone)
                .orElseThrow(() -> ApiException.invalidField("phone", "must be a valid 10-digit Indian mobile number"));
        templeService.getEntity(templeId);

        var criteria = new OrderSearchCriteria(templeId, date, status, phone, cursor);
        List<VazhipaduOrder> rows = orders.findBy(criteria.toSpecification(),
                query -> query.sortBy(Sort.by(Sort.Direction.DESC, "id")).limit(size + 1).all());

        boolean hasMore = rows.size() > size;
        List<OrderSummary> page = rows.stream().limit(size).map(OrderSummary::from).toList();
        Long nextCursor = hasMore ? page.get(page.size() - 1).id() : null;
        return new CursorPage<>(page, size, nextCursor);
    }

    /**
     * Cancels a booked order. Its quantity stops counting towards the daily limit and it drops out of
     * the collection report, because both only count BOOKED orders.
     */
    @Transactional
    public OrderResponse cancel(Long orderId) {
        VazhipaduOrder order = orders.findByIdForUpdate(orderId)
                .orElseThrow(() -> ApiException.notFound(ErrorCodes.ORDER_NOT_FOUND, "Order " + orderId + " not found"));
        if (order.isCancelled()) {
            throw ApiException.conflict(ErrorCodes.ORDER_ALREADY_CANCELLED,
                    "Order " + orderId + " was already cancelled at " + order.getCancelledAt());
        }
        if (order.getVazhipaduDate().isBefore(LocalDate.now(clock))) {
            throw ApiException.unprocessable(ErrorCodes.ORDER_ALREADY_PERFORMED,
                    "Order " + orderId + " was for " + order.getVazhipaduDate() + " and can no longer be cancelled");
        }
        order.cancel(Instant.now(clock));
        return OrderResponse.from(order);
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
