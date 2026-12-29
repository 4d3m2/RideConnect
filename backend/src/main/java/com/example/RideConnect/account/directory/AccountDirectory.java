package com.example.RideConnect.account.directory;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
public class AccountDirectory {
  private final DirectoryStore store;

  public record Entry(
      UUID id,
      String name,
      String lastname,
      String email,
      boolean verified,
      boolean profileComplete,
      String status,
      String licenseNumber) {}

  public record Page(
      List<Entry> content, int page, int size, long totalElements, long totalPages, boolean last) {}

  @PreAuthorize("@userSecurity.isAdmin(authentication)")
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public Page list(Map<String, List<String>> parameters) {
    var query = DirectoryQuery.parse(parameters);
    long total = store.count();
    long pages = Math.ceilDiv(total, query.size());
    var rows = query.page() >= pages ? List.<Entry>of() : store.read(query);
    return new Page(rows, query.page(), query.size(), total, pages, query.page() + 1L >= pages);
  }
}
