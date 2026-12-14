package com.manhduc205.azaubarber.models.dtos.response;

import java.time.*;
import java.util.List;

public record AuditResponse(List<Entry> entries, int pages, long total) {
    public record Entry(long id, Instant createdAt, String phone, String source, String action,
                        String detail, LocalDate appointmentDate, LocalTime startTime,
                        boolean warning, int phoneAttempts, int ipAttempts, boolean banned) {}
}
