package com.example.RideConnect.trip;

import java.time.*;

record TripSchedule(Instant departure, Instant arrival) {
  static final ZoneId ZONE = ZoneId.of("Africa/Tunis");
  private static final Duration GAP = Duration.ofMinutes(30);

  TripSchedule {
    if (departure == null || arrival == null || !arrival.isAfter(departure)) {
      throw new InvalidTripTerms("Planned arrival must follow departure");
    }
    validate(departure.atZone(ZONE).toLocalDateTime());
    validate(arrival.atZone(ZONE).toLocalDateTime());
  }

  static TripSchedule local(LocalDateTime departure, LocalDateTime arrival) {
    return new TripSchedule(resolve(departure, null), resolve(arrival, null));
  }

  static Instant resolve(LocalDateTime local, ZoneOffset suppliedOffset) {
    ZoneOffset offset = validate(local);
    if (suppliedOffset != null && !offset.equals(suppliedOffset)) {
      throw new InvalidTripTerms("Offset conflicts with Africa/Tunis");
    }
    return local.toInstant(offset);
  }

  private static ZoneOffset validate(LocalDateTime local) {
    if (local == null || local.getSecond() != 0 || local.getNano() != 0) {
      throw new InvalidTripTerms("Expected a dated local time to the minute");
    }
    var offsets = ZONE.getRules().getValidOffsets(local);
    if (offsets.size() != 1) {
      throw new InvalidTripTerms("Expected an unambiguous Africa/Tunis time");
    }
    return offsets.getFirst();
  }

  boolean isFutureAt(Instant serverTime) {
    return serverTime.isBefore(departure);
  }

  boolean conflictsWith(TripSchedule other) {
    return other.departure.isBefore(arrival.plus(GAP))
        && departure.isBefore(other.arrival.plus(GAP));
  }
}
