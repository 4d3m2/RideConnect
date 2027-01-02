package com.example.RideConnect.trip;

import static org.assertj.core.api.Assertions.*;

import java.time.*;
import org.junit.jupiter.api.Test;

class TripScheduleTest {
  private final LocalDateTime start = LocalDateTime.of(2027, 1, 3, 23, 10);
  private final LocalDateTime end = start.plusHours(1);
  private final TripSchedule overnight = TripSchedule.local(start, end);

  @Test
  void tunisDatesAndStrictDepartureCutoff() {
    assertThat(overnight.departure()).isEqualTo(Instant.parse("2027-01-03T22:10:00Z"));
    assertThat(overnight.arrival()).isEqualTo(Instant.parse("2027-01-03T23:10:00Z"));
    assertThat(TripSchedule.resolve(start, ZoneOffset.ofHours(1))).isEqualTo(overnight.departure());
    assertThat(overnight.isFutureAt(overnight.departure().minusNanos(1))).isTrue();
    assertThat(overnight.isFutureAt(overnight.departure())).isFalse();
    assertThat(overnight.isFutureAt(overnight.arrival())).isFalse();
  }

  @Test
  void conflictIsSymmetricIncludingOverlapsAndTheGapAfterArrival() {
    for (int minutes : new int[] {-10, 0, 29, 30, 31}) {
      var next = TripSchedule.local(end.plusMinutes(minutes), end.plusHours(1));
      assertThat(overnight.conflictsWith(next)).isEqualTo(minutes < 30);
      assertThat(next.conflictsWith(overnight)).isEqualTo(minutes < 30);
    }
    assertThat(overnight.conflictsWith(overnight)).isTrue();
  }

  @Test
  void requiresOrderedDatedMinutesAndMatchingOffset() {
    assertThatThrownBy(() -> TripSchedule.local(start, null)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> TripSchedule.local(start, start)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> TripSchedule.local(end, start)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> TripSchedule.local(start.plusSeconds(1), end))
        .isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> TripSchedule.local(start, end.plusNanos(1)))
        .isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> TripSchedule.resolve(start, ZoneOffset.UTC))
        .isInstanceOf(InvalidTripTerms.class);
  }

  @Test
  void refusesSkippedAndRepeatedTunisMinutesEvenWithAnOffset() {
    var skipped = LocalDateTime.of(2008, 3, 30, 2, 30);
    var repeated = LocalDateTime.of(2008, 10, 26, 2, 30);
    assertThatThrownBy(() -> TripSchedule.resolve(skipped, null))
        .isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> TripSchedule.resolve(repeated, ZoneOffset.ofHours(1)))
        .isInstanceOf(InvalidTripTerms.class);
  }
}
