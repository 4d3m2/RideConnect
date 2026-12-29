package com.example.RideConnect.application.dto.request;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/** Fail closed when a client submits fields outside this operation's contract. */
interface AccountWrite {
  @JsonAnySetter
  default void rejectUnknownField(String field, Object value) {
    throw new IllegalArgumentException("Unsupported account field");
  }
}
