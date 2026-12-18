package com.tdb.vazhipadu.temple;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TempleRepository extends JpaRepository<Temple, Long> {

    boolean existsByNameIgnoreCase(String name);
}
