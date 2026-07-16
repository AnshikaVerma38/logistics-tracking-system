package com.logistics.trackingsystem.service;

import com.logistics.trackingsystem.dto.response.DashboardResponse;
import com.logistics.trackingsystem.entity.ShipmentStatus;
import com.logistics.trackingsystem.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ShipmentRepository shipmentRepository;

    public DashboardResponse getDashboardStats() {
        long pending = shipmentRepository.countByStatus(ShipmentStatus.PENDING);
        long inTransit = shipmentRepository.countByStatus(ShipmentStatus.IN_TRANSIT);
        long delivered = shipmentRepository.countByStatus(ShipmentStatus.DELIVERED);
        long total = pending + inTransit + delivered;

        long delayed = shipmentRepository
                .findByStatusInAndExpectedDeliveryDateBefore(
                        List.of(ShipmentStatus.PENDING, ShipmentStatus.IN_TRANSIT), LocalDate.now())
                .size();

        return DashboardResponse.builder()
                .totalShipments(total)
                .pendingShipments(pending)
                .inTransitShipments(inTransit)
                .activeShipments(pending + inTransit)
                .deliveredShipments(delivered)
                .delayedShipments(delayed)
                .build();
    }
}