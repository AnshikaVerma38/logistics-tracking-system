package com.logistics.trackingsystem.service;

import com.logistics.trackingsystem.dto.request.ShipmentRequest;
import com.logistics.trackingsystem.dto.request.ShipmentStatusUpdateRequest;
import com.logistics.trackingsystem.dto.response.ShipmentResponse;
import com.logistics.trackingsystem.entity.DelayAlert;
import com.logistics.trackingsystem.entity.Shipment;
import com.logistics.trackingsystem.entity.ShipmentStatus;
import com.logistics.trackingsystem.exception.InvalidStatusTransitionException;
import com.logistics.trackingsystem.exception.ResourceNotFoundException;
import com.logistics.trackingsystem.repository.DelayAlertRepository;
import com.logistics.trackingsystem.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShipmentService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentService.class);

    private final ShipmentRepository shipmentRepository;
    private final DelayAlertRepository delayAlertRepository;

    private static final Map<ShipmentStatus, List<ShipmentStatus>> ALLOWED_TRANSITIONS = Map.of(
            ShipmentStatus.PENDING, List.of(ShipmentStatus.IN_TRANSIT),
            ShipmentStatus.IN_TRANSIT, List.of(ShipmentStatus.DELIVERED),
            ShipmentStatus.DELIVERED, List.of()
    );

    @Transactional
    public ShipmentResponse createShipment(ShipmentRequest request, String createdBy) {
        Shipment shipment = Shipment.builder()
                .trackingId(generateTrackingId())
                .origin(request.getOrigin())
                .destination(request.getDestination())
                .status(ShipmentStatus.PENDING)
                .expectedDeliveryDate(request.getExpectedDeliveryDate())
                .createdBy(createdBy)
                .build();

        Shipment saved = shipmentRepository.save(shipment);
        log.info("Shipment created: {} by {}", saved.getTrackingId(), createdBy);
        return mapToResponse(saved);
    }

    public List<ShipmentResponse> getAllShipments() {
        return shipmentRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public ShipmentResponse getShipmentById(Long id) {
        return mapToResponse(findShipmentOrThrow(id));
    }

    public ShipmentResponse getShipmentByTrackingId(String trackingId) {
        Shipment shipment = shipmentRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with tracking ID: " + trackingId));
        return mapToResponse(shipment);
    }

    @Transactional
    public ShipmentResponse updateShipment(Long id, ShipmentRequest request) {
        Shipment shipment = findShipmentOrThrow(id);
        shipment.setOrigin(request.getOrigin());
        shipment.setDestination(request.getDestination());
        shipment.setExpectedDeliveryDate(request.getExpectedDeliveryDate());
        Shipment updated = shipmentRepository.save(shipment);
        log.info("Shipment updated: {}", updated.getTrackingId());
        return mapToResponse(updated);
    }

    @Transactional
    public ShipmentResponse updateStatus(Long id, ShipmentStatusUpdateRequest request) {
        Shipment shipment = findShipmentOrThrow(id);
        ShipmentStatus currentStatus = shipment.getStatus();
        ShipmentStatus newStatus = request.getStatus();

        if (!ALLOWED_TRANSITIONS.get(currentStatus).contains(newStatus)) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot transition shipment from %s to %s", currentStatus, newStatus));
        }

        shipment.setStatus(newStatus);
        if (newStatus == ShipmentStatus.DELIVERED) {
            shipment.setActualDeliveryDate(LocalDate.now());
            checkAndLogDelay(shipment);
        }

        Shipment updated = shipmentRepository.save(shipment);
        log.info("Shipment {} status changed from {} to {}", updated.getTrackingId(), currentStatus, newStatus);
        return mapToResponse(updated);
    }

    @Transactional
    public void deleteShipment(Long id) {
        Shipment shipment = findShipmentOrThrow(id);
        shipmentRepository.delete(shipment);
        log.info("Shipment deleted: {}", shipment.getTrackingId());
    }

    private void checkAndLogDelay(Shipment shipment) {
        if (shipment.getActualDeliveryDate().isAfter(shipment.getExpectedDeliveryDate())) {
            long delayDays = ChronoUnit.DAYS.between(shipment.getExpectedDeliveryDate(), shipment.getActualDeliveryDate());
            DelayAlert alert = DelayAlert.builder()
                    .shipment(shipment)
                    .message(String.format("Shipment %s delivered %d day(s) later than expected",
                            shipment.getTrackingId(), delayDays))
                    .delayDays(delayDays)
                    .build();
            delayAlertRepository.save(alert);
            log.warn("Delay alert logged for shipment {}: {} day(s) late", shipment.getTrackingId(), delayDays);
        }
    }

    private Shipment findShipmentOrThrow(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with ID: " + id));
    }

    private String generateTrackingId() {
        return "TRK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private ShipmentResponse mapToResponse(Shipment shipment) {
        boolean delayed = shipment.getStatus() != ShipmentStatus.DELIVERED
                && LocalDate.now().isAfter(shipment.getExpectedDeliveryDate());

        return ShipmentResponse.builder()
                .id(shipment.getId())
                .trackingId(shipment.getTrackingId())
                .origin(shipment.getOrigin())
                .destination(shipment.getDestination())
                .status(shipment.getStatus())
                .expectedDeliveryDate(shipment.getExpectedDeliveryDate())
                .actualDeliveryDate(shipment.getActualDeliveryDate())
                .createdBy(shipment.getCreatedBy())
                .createdAt(shipment.getCreatedAt())
                .updatedAt(shipment.getUpdatedAt())
                .delayed(delayed)
                .build();
    }
}