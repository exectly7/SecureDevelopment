package com.example.dedus.order.repository;

import com.example.dedus.order.model.Component;
import com.example.dedus.order.response.CatalogItemResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComponentRepository extends JpaRepository<Component, Integer> {
    List<CatalogItemResponse> findAllByOrderByIdAsc();
}
