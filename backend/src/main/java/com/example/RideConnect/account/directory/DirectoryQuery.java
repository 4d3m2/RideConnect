package com.example.RideConnect.account.directory;

import java.util.*;

record DirectoryQuery(int page, int size, Order order) {
  enum Order {
    NEWEST,
    OLDEST
  }

  DirectoryQuery {
    if (page < 0 || size < 1 || size > 100 || order == null) throw new InvalidDirectoryQuery();
  }

  static DirectoryQuery parse(Map<String, List<String>> params) {
    if (!Set.of("page", "size", "order").containsAll(params.keySet())
        || params.values().stream().anyMatch(v -> v.size() != 1)) throw new InvalidDirectoryQuery();
    try {
      return new DirectoryQuery(
          Integer.parseInt(params.getOrDefault("page", List.of("0")).getFirst()),
          Integer.parseInt(params.getOrDefault("size", List.of("20")).getFirst()),
          switch (params.getOrDefault("order", List.of("newest")).getFirst()) {
            case "newest" -> Order.NEWEST;
            case "oldest" -> Order.OLDEST;
            default -> throw new InvalidDirectoryQuery();
          });
    } catch (NumberFormatException invalid) {
      throw new InvalidDirectoryQuery();
    }
  }
}
