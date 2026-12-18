package com.tdb.vazhipadu.offering;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OfferingRepository extends JpaRepository<Offering, Long> {

    Page<Offering> findByTempleId(Long templeId, Pageable pageable);

    Page<Offering> findByTempleIdAndActive(Long templeId, boolean active, Pageable pageable);

    Optional<Offering> findByIdAndTempleId(Long id, Long templeId);

    /**
     * Row-locks ({@code SELECT ... FOR UPDATE}) the offerings among {@code ids} that have a daily limit,
     * in id order so that two orders touching the same offerings always lock them in the same sequence and
     * cannot deadlock. Unlimited offerings are not locked, so they never queue behind each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Offering o where o.id in :ids and o.dailyLimit is not null order by o.id")
    List<Offering> lockLimitedForBooking(@Param("ids") Collection<Long> ids);

    boolean existsByTempleIdAndNameIgnoreCase(Long templeId, String name);

    boolean existsByTempleIdAndNameIgnoreCaseAndIdNot(Long templeId, String name, Long id);
}
