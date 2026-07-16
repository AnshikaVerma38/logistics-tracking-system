package com.logistics.trackingsystem.repository;

import com.logistics.trackingsystem.entity.Shipment;
import com.logistics.trackingsystem.entity.ShipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    Optional<Shipment> findByTrackingId(String trackingId);
    boolean existsByTrackingId(String trackingId);
    long countByStatus(ShipmentStatus status);
    List<Shipment> findByStatusInAndExpectedDeliveryDateBefore(List<ShipmentStatus> statuses, LocalDate date);
}