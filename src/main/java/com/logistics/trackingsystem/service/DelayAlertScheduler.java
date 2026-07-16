package com.logistics.trackingsystem.service;

import com.logistics.trackingsystem.entity.DelayAlert;
import com.logistics.trackingsystem.entity.Shipment;
import com.logistics.trackingsystem.entity.ShipmentStatus;
import com.logistics.trackingsystem.repository.DelayAlertRepository;
import com.logistics.trackingsystem.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DelayAlertScheduler {

    private static final Logger log = LoggerFactory.getLogger(DelayAlertScheduler.class);

    private final ShipmentRepository shipmentRepository;
    private final DelayAlertRepository delayAlertRepository;

    // Runs every hour (configurable) to catch shipments still active but past their expected delivery date
    @Scheduled(fixedRateString = "${scheduler.delay-check.rate-ms:3600000}")
    public void detectDelayedShipments() {
        log.info("Running scheduled delay detection job...");

        List<Shipment> overdueShipments = shipmentRepository.findByStatusInAndExpectedDeliveryDateBefore(
                List.of(ShipmentStatus.PENDING, ShipmentStatus.IN_TRANSIT), LocalDate.now());

        for (Shipment shipment : overdueShipments) {
            boolean alreadyAlertedToday = delayAlertRepository.existsByShipmentIdAndCreatedAtAfter(
                    shipment.getId(), LocalDateTime.now().truncatedTo(ChronoUnit.DAYS));

            if (!alreadyAlertedToday) {
                long delayDays = ChronoUnit.DAYS.between(shipment.getExpectedDeliveryDate(), LocalDate.now());
                DelayAlert alert = DelayAlert.builder()
                        .shipment(shipment)
                        .message(String.format("Shipment %s is overdue by %d day(s) and still %s",
                                shipment.getTrackingId(), delayDays, shipment.getStatus()))
                        .delayDays(delayDays)
                        .build();
                delayAlertRepository.save(alert);
                log.warn("Automated delay alert logged for shipment {} ({} day(s) overdue)",
                        shipment.getTrackingId(), delayDays);
            }
        }

        log.info("Delay detection job completed. {} overdue shipment(s) checked.", overdueShipments.size());
    }
}