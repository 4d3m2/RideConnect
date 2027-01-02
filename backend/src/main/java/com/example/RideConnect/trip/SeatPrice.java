package com.example.RideConnect.trip;

import java.math.BigDecimal;
import java.util.regex.Pattern;

record SeatPrice(int millimes) {
  static final String CURRENCY = "TND";
  private static final Pattern AMOUNT = Pattern.compile("[0-9]{1,3}(?:[.][0-9]{1,3})?");

  SeatPrice {
    if (millimes < 0 || millimes > 999_999) {
      throw new InvalidTripTerms("Seat price outside the TND range");
    }
  }

  static SeatPrice parse(String amount, String currency) {
    if (!CURRENCY.equals(currency) || amount == null || !AMOUNT.matcher(amount).matches()) {
      throw new InvalidTripTerms("Expected 0.000 to 999.999 TND with at most three decimal places");
    }
    return new SeatPrice(new BigDecimal(amount).movePointRight(3).intValueExact());
  }

  BigDecimal amount() {
    return BigDecimal.valueOf(millimes, 3);
  }

  BigDecimal total(int quantity) {
    if (quantity < 1 || quantity >= Vehicle.MAX_SEATS) {
      throw new InvalidTripTerms("Expected 1 to 8 passenger seats");
    }
    return BigDecimal.valueOf(Math.multiplyExact(millimes, quantity), 3);
  }
}
