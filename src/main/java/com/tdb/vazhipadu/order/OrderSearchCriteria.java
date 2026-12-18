package com.tdb.vazhipadu.order;

import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Counter search filters. Only the filters actually given become SQL predicates, so each search is a
 * plain equality range on one of the V2 indexes, never an {@code (:param IS NULL OR ...)} clause that
 * stops the database from using an index.
 *
 * @param phone  already normalised to 10 digits
 * @param cursor the last id of the previous page (exclusive); null for the first page
 */
record OrderSearchCriteria(Long templeId, LocalDate date, OrderStatus status, String phone, Long cursor) {

    Specification<VazhipaduOrder> toSpecification() {
        Specification<VazhipaduOrder> spec = (root, query, cb) -> cb.equal(root.get("temple").get("id"), templeId);
        if (date != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("vazhipaduDate"), date));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (phone != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("phone"), phone));
        }
        if (cursor != null) {
            spec = spec.and((root, query, cb) -> cb.lessThan(root.get("id"), cursor));
        }
        return spec;
    }
}
