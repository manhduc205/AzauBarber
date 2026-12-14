package com.manhduc205.azaubarber.models.dtos.response;

import java.util.List;

public record StatisticsResponse(long bookings, long customers, long guests, long confirmed,
                                 long completed, long cancelled, long revenue, long projectedRevenue,
                                 List<Point> series) {
    public record Point(String label, int bookings, int customers, int guests, int completed, int cancelled,
                        int completedGuests, int cancelledGuests) {}
}
