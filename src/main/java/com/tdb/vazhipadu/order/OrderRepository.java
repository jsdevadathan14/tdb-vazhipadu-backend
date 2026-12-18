package com.tdb.vazhipadu.order;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<VazhipaduOrder, Long>, JpaSpecificationExecutor<VazhipaduOrder> {

    @EntityGraph(attributePaths = {"items", "temple"})
    Optional<VazhipaduOrder> findWithItemsById(Long id);

    /** Row-locks the order so two simultaneous cancels of it are serialised and only one succeeds. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from VazhipaduOrder o where o.id = :id")
    Optional<VazhipaduOrder> findByIdForUpdate(@Param("id") Long id);

    /**
     * Quantity of one offering already booked for a date. Driven from orders so it reads the
     * (temple_id, vazhipadu_date, status, id) index, then joins lines by order_id.
     */
    @Query("""
            select coalesce(sum(i.quantity), 0L) from OrderItem i join i.order o
            where o.temple.id = :templeId and o.vazhipaduDate = :date and o.status = :status
              and i.offering.id = :offeringId""")
    long bookedQuantity(@Param("templeId") Long templeId, @Param("offeringId") Long offeringId,
                        @Param("date") LocalDate date, @Param("status") OrderStatus status);
}
