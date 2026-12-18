package com.tdb.vazhipadu.offering;

import com.tdb.vazhipadu.common.ApiException;
import com.tdb.vazhipadu.common.ErrorCodes;
import com.tdb.vazhipadu.common.PageResponse;
import com.tdb.vazhipadu.common.Paging;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingRequest;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingResponse;
import com.tdb.vazhipadu.temple.Temple;
import com.tdb.vazhipadu.temple.TempleService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OfferingService {

    private final OfferingRepository offerings;
    private final TempleService templeService;
    private final Clock clock;

    public OfferingService(OfferingRepository offerings, TempleService templeService, Clock clock) {
        this.offerings = offerings;
        this.templeService = templeService;
        this.clock = clock;
    }

    @Transactional
    public OfferingResponse create(Long templeId, OfferingRequest request) {
        Temple temple = templeService.getEntity(templeId);
        String name = request.name().trim();
        if (offerings.existsByTempleIdAndNameIgnoreCase(templeId, name)) {
            throw duplicate(name);
        }
        boolean active = request.active() == null || request.active();
        Offering offering = new Offering(temple, name, money(request.price()), active, request.dailyLimit(),
                Instant.now(clock));
        return OfferingResponse.from(offerings.save(offering));
    }

    @Transactional
    public OfferingResponse update(Long templeId, Long offeringId, OfferingRequest request) {
        Offering offering = getEntity(templeId, offeringId);
        String name = request.name().trim();
        if (offerings.existsByTempleIdAndNameIgnoreCaseAndIdNot(templeId, name, offeringId)) {
            throw duplicate(name);
        }
        boolean active = request.active() == null ? offering.isActive() : request.active();
        offering.update(name, money(request.price()), active, request.dailyLimit());
        return OfferingResponse.from(offering);
    }

    @Transactional(readOnly = true)
    public PageResponse<OfferingResponse> list(Long templeId, Boolean active, int page, int size) {
        Pageable pageable = Paging.of(page, size, Sort.by("name", "id"));
        templeService.getEntity(templeId);
        Page<Offering> found = active == null
                ? offerings.findByTempleId(templeId, pageable)
                : offerings.findByTempleIdAndActive(templeId, active, pageable);
        return PageResponse.from(found, OfferingResponse::from);
    }

    @Transactional(readOnly = true)
    public OfferingResponse get(Long templeId, Long offeringId) {
        return OfferingResponse.from(getEntity(templeId, offeringId));
    }

    private Offering getEntity(Long templeId, Long offeringId) {
        templeService.getEntity(templeId);
        return offerings.findByIdAndTempleId(offeringId, templeId)
                .orElseThrow(() -> ApiException.notFound(ErrorCodes.OFFERING_NOT_FOUND,
                        "Offering " + offeringId + " not found in temple " + templeId));
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static ApiException duplicate(String name) {
        return ApiException.conflict(ErrorCodes.DUPLICATE_OFFERING,
                "An offering named '" + name + "' already exists in this temple");
    }
}
