package com.example.dedus.order.repository;

import com.example.dedus.order.model.Component;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComponentRepository extends JpaRepository<Component, Integer> {

}
