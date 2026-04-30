package com.example.RideConnect.domain.enums;

public enum UserStatus {
  ACTIVE,
  PENDING,
  DELETED,
  SUSPENDED,
  BANNED;

  public boolean isOperational() {
    return this == ACTIVE;
  }
}
