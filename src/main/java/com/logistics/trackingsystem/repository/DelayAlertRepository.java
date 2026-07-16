package com.logistics.trackingsystem.repository;

import com.logistics.trackingsystem.entity.DelayAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DelayAlertRepository extends JpaRepository<DelayAlert, Long> {
    List<DelayAlert> findByShipmentId(Long shipmentId);
    boolean existsByShipmentIdAndCreatedAtAfter(Long shipmentId, LocalDateTime dateTime);
}