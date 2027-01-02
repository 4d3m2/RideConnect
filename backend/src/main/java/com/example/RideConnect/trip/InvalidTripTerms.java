package com.example.RideConnect.trip;

/** Safe validation failures. Never include submitted listing or vehicle details. */
final class InvalidTripTerms extends IllegalArgumentException {
  InvalidTripTerms(String message) {
    super(message);
  }
}
