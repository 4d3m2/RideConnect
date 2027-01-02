package com.example.RideConnect.trip;

/** Complete offer. Only the committed sum of confirmed seats reduces availability. */
record TripOffer(Vehicle vehicle, int offeredSeats, TripSchedule schedule, SeatPrice price) {
  TripOffer {
    if (vehicle == null || schedule == null || price == null) {
      throw new InvalidTripTerms("A vehicle, schedule and seat price are required");
    }
    if (offeredSeats < 1 || offeredSeats >= vehicle.totalSeats()) {
      throw new InvalidTripTerms("Offer at least one seat and leave room for the driver");
    }
  }

  int availableSeats(int confirmedSeats) {
    if (confirmedSeats < 0 || confirmedSeats > offeredSeats) {
      throw new IllegalStateException("Confirmed seats inconsistent with the offer");
    }
    return offeredSeats - confirmedSeats;
  }

  boolean fits(int quantity, int confirmedSeats) {
    return quantity > 0 && quantity <= availableSeats(confirmedSeats);
  }
}
