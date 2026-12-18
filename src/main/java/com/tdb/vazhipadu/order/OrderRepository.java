package com.tdb.vazhipadu.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<VazhipaduOrder, Long> {

    @EntityGraph(attributePaths = {"items", "temple"})
    Optional<VazhipaduOrder> findWithItemsById(Long id);
}
