package com.example.RideConnect.account.directory;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JdbcDirectoryStore implements DirectoryStore {
  private final JdbcTemplate db;

  public long count() {
    return db.queryForObject("select count(*) from users", Long.class);
  }

  public List<AccountDirectory.Entry> read(DirectoryQuery query) {
    String order =
        switch (query.order()) {
          case NEWEST -> "created_at desc,id desc";
          case OLDEST -> "created_at asc,id asc";
        };
    return db.query(
        """
     select id,name,lastname,email,verified,profile_complete,status,
       case when exists(select from user_roles where user_id=u.id and role='ROLE_DRIVER')
         then license_number end as license
     from users u order by %s limit ? offset ?
     """
            .formatted(order),
        (rs, n) ->
            new AccountDirectory.Entry(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("lastname"),
                rs.getString("email"),
                rs.getBoolean("verified"),
                rs.getBoolean("profile_complete"),
                rs.getString("status"),
                rs.getString("license")),
        query.size(),
        (long) query.page() * query.size());
  }
}
