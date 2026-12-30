package com.trimbook.repository;

import com.trimbook.entity.SalonServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalonServiceItemRepository extends JpaRepository<SalonServiceItem, Long> {
    List<SalonServiceItem> findByActiveTrueOrderByCategoryAscPriceAsc();
    Optional<SalonServiceItem> findByNameIgnoreCase(String name);
}
