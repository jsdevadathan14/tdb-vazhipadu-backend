package com.tdb.vazhipadu.offering;

import com.tdb.vazhipadu.common.PageResponse;
import com.tdb.vazhipadu.common.Paging;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingRequest;
import com.tdb.vazhipadu.offering.OfferingDtos.OfferingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/temples/{templeId}/offerings")
public class OfferingController {

    private final OfferingService offeringService;

    public OfferingController(OfferingService offeringService) {
        this.offeringService = offeringService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferingResponse create(@PathVariable Long templeId, @Valid @RequestBody OfferingRequest request) {
        return offeringService.create(templeId, request);
    }

    @GetMapping
    public PageResponse<OfferingResponse> list(@PathVariable Long templeId,
                                               @RequestParam(required = false) Boolean active,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "" + Paging.DEFAULT_SIZE) int size) {
        return offeringService.list(templeId, active, page, size);
    }

    @GetMapping("/{offeringId}")
    public OfferingResponse get(@PathVariable Long templeId, @PathVariable Long offeringId) {
        return offeringService.get(templeId, offeringId);
    }

    @PutMapping("/{offeringId}")
    public OfferingResponse update(@PathVariable Long templeId, @PathVariable Long offeringId,
                                   @Valid @RequestBody OfferingRequest request) {
        return offeringService.update(templeId, offeringId, request);
    }
}
