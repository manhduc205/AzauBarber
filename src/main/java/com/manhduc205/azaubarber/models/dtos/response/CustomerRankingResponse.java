package com.manhduc205.azaubarber.models.dtos.response;

import java.time.LocalDate;
import java.util.List;

public record CustomerRankingResponse(List<Entry> entries, long offset, int pages, long total) {
    public record Entry(String phone, String customerName, long completed, LocalDate lastVisit, boolean regular) {}
}
