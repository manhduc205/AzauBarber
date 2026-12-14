package com.manhduc205.azaubarber.events;

import java.time.LocalDate;
import java.time.LocalTime;

public record BookingCreatedEvent(String bookingId, LocalDate date, LocalTime time, int partySize) {}
