package com.logistics.trackingsystem.dto.response;

import com.logistics.trackingsystem.entity.ShipmentStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentResponse {
    private Long id;
    private String trackingId;
    private String origin;
    private String destination;
    private ShipmentStatus status;
    private LocalDate expectedDeliveryDate;
    private LocalDate actualDeliveryDate;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean delayed;
}