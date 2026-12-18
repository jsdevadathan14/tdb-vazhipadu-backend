package com.tdb.vazhipadu.temple;

import com.tdb.vazhipadu.common.PageResponse;
import com.tdb.vazhipadu.common.Paging;
import com.tdb.vazhipadu.temple.TempleDtos.CreateTempleRequest;
import com.tdb.vazhipadu.temple.TempleDtos.TempleResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/temples")
public class TempleController {

    private final TempleService templeService;

    public TempleController(TempleService templeService) {
        this.templeService = templeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TempleResponse create(@Valid @RequestBody CreateTempleRequest request) {
        return templeService.create(request);
    }

    @GetMapping
    public PageResponse<TempleResponse> list(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "" + Paging.DEFAULT_SIZE) int size) {
        return templeService.list(page, size);
    }

    @GetMapping("/{templeId}")
    public TempleResponse get(@PathVariable Long templeId) {
        return templeService.get(templeId);
    }
}
