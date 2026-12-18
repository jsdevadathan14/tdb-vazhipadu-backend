package com.tdb.vazhipadu.report;

import com.tdb.vazhipadu.common.ClockConfig;
import com.tdb.vazhipadu.order.OrderStatus;
import com.tdb.vazhipadu.temple.TempleService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final CollectionRepository collections;
    private final TempleService templeService;

    public ReportService(CollectionRepository collections, TempleService templeService) {
        this.collections = collections;
        this.templeService = templeService;
    }

    /**
     * Counts orders by the IST day they were placed: an order at 00:15 IST belongs to that date even
     * though it is still the previous day in UTC. Cancelled orders are excluded.
     */
    @Transactional(readOnly = true)
    public DailyCollectionReport dailyCollection(Long templeId, LocalDate date) {
        templeService.getEntity(templeId);
        ZonedDateTime from = date.atStartOfDay(ClockConfig.IST);
        ZonedDateTime to = date.plusDays(1).atStartOfDay(ClockConfig.IST);

        List<OfferingCollection> offerings = collections.collectionByOffering(
                templeId, OrderStatus.BOOKED, from.toInstant(), to.toInstant());

        // The total is the sum of the reported lines, so it always equals what the report itemises.
        BigDecimal total = offerings.stream()
                .map(OfferingCollection::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.UNNECESSARY);

        return new DailyCollectionReport(templeId, date, ClockConfig.IST.getId(), from.toOffsetDateTime(),
                to.toOffsetDateTime(), total, offerings);
    }
}
