package com.tdb.vazhipadu.temple;

import com.tdb.vazhipadu.temple.TempleDtos.CreateTempleRequest;
import com.tdb.vazhipadu.temple.TempleDtos.TempleResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public List<TempleResponse> list() {
        return templeService.list();
    }

    @GetMapping("/{templeId}")
    public TempleResponse get(@PathVariable Long templeId) {
        return templeService.get(templeId);
    }
}
