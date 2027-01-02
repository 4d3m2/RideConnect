package com.example.RideConnect.trip;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TripOfferTest {
  private final TripSchedule schedule =
      TripSchedule.local(LocalDateTime.of(2027, 1, 3, 10, 0), LocalDateTime.of(2027, 1, 3, 11, 0));
  private final SeatPrice price = SeatPrice.parse("12.345", "TND");

  private TripOffer offer(int total, int offered) {
    return new TripOffer(new Vehicle("Make", "Model", "Blue", total), offered, schedule, price);
  }

  @Test
  void driverAlwaysHasASeat() {
    assertThat(offer(2, 1).availableSeats(0)).isOne();
    assertThat(offer(9, 8).availableSeats(0)).isEqualTo(8);
    assertThatThrownBy(() -> offer(1, 1)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> offer(10, 1)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> offer(5, 0)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> offer(5, 5)).isInstanceOf(InvalidTripTerms.class);
  }

  @Test
  void vehicleDetailsAreRequiredAndPrivate() {
    assertThatThrownBy(() -> new Vehicle(" ", "Model", "Blue", 2))
        .isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> new Vehicle("Make", null, "Blue", 2))
        .isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> new Vehicle("Make", "Model", "a".repeat(101), 2))
        .isInstanceOf(InvalidTripTerms.class);
    assertThat(offer(5, 3).toString()).doesNotContain("Make", "Model", "Blue");
  }

  @Test
  void onlyConfirmedSeatsReduceTheOfferAndWholeGroupsMustFit() {
    var offer = offer(5, 3);
    assertThat(offer.fits(0, 0)).isFalse();
    assertThat(offer.fits(2, 0)).isTrue();
    assertThat(offer.price().total(2)).isEqualTo(new BigDecimal("24.690"));
    assertThat(offer.availableSeats(0)).isEqualTo(3);
    assertThat(offer.availableSeats(2)).isOne();
    assertThat(offer.fits(2, 2)).isFalse();
    assertThat(offer.fits(1, 2)).isTrue();
    assertThat(offer.availableSeats(3)).isZero();
    assertThat(offer.fits(1, 3)).isFalse();
    assertThatIllegalStateException().isThrownBy(() -> offer.availableSeats(-1));
    assertThatIllegalStateException().isThrownBy(() -> offer.availableSeats(4));
  }

  @Test
  void exactTndAtBothLimits() {
    assertThat(SeatPrice.parse("0", "TND").amount()).isEqualTo(new BigDecimal("0.000"));
    assertThat(SeatPrice.parse("1.2", "TND").amount()).isEqualTo(new BigDecimal("1.200"));
    var maximum = SeatPrice.parse("999.999", "TND");
    assertThat(maximum.millimes()).isEqualTo(999_999);
    assertThat(maximum.total(8)).isEqualTo(new BigDecimal("7999.992"));
    assertThatThrownBy(() -> price.total(0)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> price.total(9)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> new SeatPrice(-1)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> new SeatPrice(1_000_000)).isInstanceOf(InvalidTripTerms.class);
    assertThatThrownBy(() -> SeatPrice.parse("1", "EUR")).isInstanceOf(InvalidTripTerms.class);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {"-0", "-1", "1e2", "1E-3", "1,2", "1.", " 1", "1000", "12.3456", "0.0000"})
  void neverRoundOrConvert(String amount) {
    assertThatThrownBy(() -> SeatPrice.parse(amount, "TND")).isInstanceOf(InvalidTripTerms.class);
  }
}
