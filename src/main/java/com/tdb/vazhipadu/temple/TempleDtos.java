package com.tdb.vazhipadu.temple;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class TempleDtos {

    private TempleDtos() {
    }

    public record CreateTempleRequest(@NotBlank @Size(max = 150) String name) {
    }

    public record TempleResponse(Long id, String name) {

        static TempleResponse from(Temple temple) {
            return new TempleResponse(temple.getId(), temple.getName());
        }
    }
}
