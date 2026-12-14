package com.manhduc205.azaubarber.models.dtos.response;

import java.time.Instant;
import java.util.List;

public record InboxResponse(List<Item> items, long unreadCount, boolean hasMore) {
    public record Item(long id, String bookingId, String title, String content, String type,
                       boolean read, Instant readAt, Instant createdAt) {}
}
