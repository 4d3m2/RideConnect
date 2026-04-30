package com.example.RideConnect.application.port;

import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepository {

  // Write Operations
  User save(User user);

  void deleteById(
      UUID id); // This only exists for admin purge operations, we never hard delete instead (status

  // = DELETED)

  // Read Operations
  Optional<User> findById(UUID id);

  Optional<User> findByEmail(String email);

  Optional<User> findByCin(String cin);

  Page<User> findAll(Pageable page);

  List<User> findAllByRole(Role role);

  // Existence check
  boolean existsByEmail(String email);

  boolean existsByCin(String cin);
}
