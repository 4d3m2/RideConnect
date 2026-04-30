package com.example.RideConnect.domain.enums;

public enum Role {
  ROLE_ADMIN,
  ROLE_DRIVER,
  ROLE_PASSENGER;

  // strips "ROLE_" prefix for better display / logging
  public String displayName() {
    return this.name().replace("ROLE_", "");
  }
}
