package com.manhduc205.azaubarber.models.dtos.response;

import java.time.Instant;

public record BanResponse(String phone, Instant createdAt, String reason) {}
