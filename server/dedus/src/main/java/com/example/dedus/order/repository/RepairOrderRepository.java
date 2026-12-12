package com.example.dedus.order.repository;

import com.example.dedus.order.model.RepairOrder;
import com.example.dedus.order.model.RepairStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Integer> {

    @EntityGraph(attributePaths = "device")
    Optional<RepairOrder> findOneById(int id);

    @EntityGraph(attributePaths = "device")
    Optional<RepairOrder> findByIdAndClient_Id(int id, long clientId);

    @EntityGraph(attributePaths = "device")
    List<RepairOrder> findByClient_Id(long clientId, Pageable pageable);

    @EntityGraph(attributePaths = "device")
    List<RepairOrder> findByRepairStatus(RepairStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from RepairOrder o where o.id = :id")
    Optional<RepairOrder> findByIdForUpdate(@Param("id") int id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RepairOrder> findForUpdateByIdAndClient_Id(int id, long clientId);
}
