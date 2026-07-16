package com.logistics.trackingsystem.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {
    private long totalShipments;
    private long pendingShipments;
    private long inTransitShipments;
    private long activeShipments;
    private long deliveredShipments;
    private long delayedShipments;
}