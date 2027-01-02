package com.example.RideConnect.trip;

/** A snapshot for one trip. Physical capacity includes the driver. */
record Vehicle(String make, String model, String color, int totalSeats) {
  static final int MAX_SEATS = 9;

  Vehicle {
    make = required(make);
    model = required(model);
    color = required(color);
    if (totalSeats < 2 || totalSeats > MAX_SEATS) {
      throw new InvalidTripTerms("A vehicle must have 2 to 9 seats including the driver");
    }
  }

  private static String required(String value) {
    if (value == null || value.isBlank() || value.codePointCount(0, value.length()) > 100) {
      throw new InvalidTripTerms("Vehicle details must contain 1 to 100 characters");
    }
    return value.strip();
  }

  @Override
  public String toString() {
    return "Vehicle[private]";
  }
}
