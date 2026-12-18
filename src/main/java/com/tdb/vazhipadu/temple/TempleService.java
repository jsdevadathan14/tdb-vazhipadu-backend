package com.tdb.vazhipadu.temple;

import com.tdb.vazhipadu.common.ApiException;
import com.tdb.vazhipadu.common.ErrorCodes;
import com.tdb.vazhipadu.temple.TempleDtos.CreateTempleRequest;
import com.tdb.vazhipadu.temple.TempleDtos.TempleResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TempleService {

    private final TempleRepository temples;
    private final Clock clock;

    public TempleService(TempleRepository temples, Clock clock) {
        this.temples = temples;
        this.clock = clock;
    }

    @Transactional
    public TempleResponse create(CreateTempleRequest request) {
        String name = request.name().trim();
        if (temples.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict(ErrorCodes.DUPLICATE_TEMPLE, "A temple named '" + name + "' already exists");
        }
        return TempleResponse.from(temples.save(new Temple(name, Instant.now(clock))));
    }

    @Transactional(readOnly = true)
    public List<TempleResponse> list() {
        return temples.findAll(Sort.by("name", "id")).stream().map(TempleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TempleResponse get(Long id) {
        return TempleResponse.from(getEntity(id));
    }

    /** For other services in the same transaction; throws 404 when the temple does not exist. */
    @Transactional(readOnly = true)
    public Temple getEntity(Long id) {
        return temples.findById(id)
                .orElseThrow(() -> ApiException.notFound(ErrorCodes.TEMPLE_NOT_FOUND, "Temple " + id + " not found"));
    }
}
