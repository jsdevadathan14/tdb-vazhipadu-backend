package com.tdb.vazhipadu.report;

import com.tdb.vazhipadu.order.OrderItem;
import com.tdb.vazhipadu.order.OrderStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface CollectionRepository extends Repository<OrderItem, Long> {

    /**
     * Per-offering totals for one temple's orders placed in [from, to). Amounts are SUMs of the stored
     * DECIMAL(12,2) line totals, so the database adds exact paise; nothing is recomputed from prices.
     */
    @Query("""
            select new com.tdb.vazhipadu.report.OfferingCollection(
                     i.offering.id, i.offering.name, sum(i.quantity), count(distinct o.id), sum(i.lineTotal))
            from OrderItem i join i.order o
            where o.temple.id = :templeId and o.status = :status
              and o.createdAt >= :from and o.createdAt < :to
            group by i.offering.id, i.offering.name
            order by i.offering.name, i.offering.id""")
    List<OfferingCollection> collectionByOffering(@Param("templeId") Long templeId,
                                                  @Param("status") OrderStatus status,
                                                  @Param("from") Instant from, @Param("to") Instant to);
}
