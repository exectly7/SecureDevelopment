package com.example.dedus.order.repository;

import com.example.dedus.order.model.RepairWork;
import com.example.dedus.order.response.CatalogItemResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepairWorkRepository extends JpaRepository<RepairWork, Integer> {
    List<CatalogItemResponse> findAllByOrderByIdAsc();
}
