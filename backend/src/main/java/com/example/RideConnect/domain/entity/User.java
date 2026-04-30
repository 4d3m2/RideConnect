package com.example.RideConnect.domain.entity;

import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.domain.enums.Role;
import com.example.RideConnect.domain.enums.Sex;
import com.example.RideConnect.domain.enums.UserStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(
    name = "users",
    // indexes for better query performance
    indexes = {
      @Index(name = "idx_user_email", columnList = "email", unique = true),
    })
@EntityListeners(AuditingEntityListener.class) // Enables createdAt - updatedAt auditing
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(updatable = false, nullable = false)
  private UUID id;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(nullable = false, length = 100)
  private String lastname;

  @Column(nullable = false)
  private LocalDate birthDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private Sex sex;

  @Column(nullable = false, unique = true)
  private String
      cin; // cin as string because in case of leading zeros int would silently drop them eg:

  // (00123456 -> 123456)

  @Column(length = 255)
  private String address;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(nullable = false, length = 20)
  private String phone; // string same reason as cin see comment aove

  @Column(nullable = false)
  private String password; // Always hash password before storing, enforced in service layer

  @Column(length = 500)
  private String photo;

  @Column(nullable = false)
  @Builder.Default
  private boolean verified = false;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  @Builder.Default
  private UserStatus status = UserStatus.ACTIVE;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
  @Enumerated(EnumType.STRING)
  @Column(name = "role", nullable = false)
  private Set<Role> roles = new HashSet<>();

  @Column(precision = 3, scale = 2) // Stores values like 4.85 — max 3 digits, 2 decimal
  private BigDecimal rating;

  // Driver only
  @Column(length = 50)
  private String licenseNumber;

  // Admin only
  @Column(precision = 10, scale = 2)
  private BigDecimal salary;

  @Transient
  public int getAge() { // Age changes every year so we calculate it dynamically
    if (this.birthDate == null) return 0;
    return Period.between(this.birthDate, LocalDate.now()).getYears();
  }

  @CreatedDate
  @Column(updatable = false, nullable = false)
  private LocalDateTime createdAt;

  @LastModifiedDate
  @Column(nullable = false)
  private LocalDateTime updatedAt;

  // Domain Validation Methods
  // these are business rules, they are inforced in domain instead of controllers or services.

  public void validateDriver() {
    if (!this.roles.contains(Role.ROLE_DRIVER)) {
      throw new IllegalStateException(
          ErrorMessages.PERMESSION.NON_DRIVER_VALIDATION(this.roles.toString()));
    }
    if (this.licenseNumber == null || this.licenseNumber.isBlank()) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.INVALID_LICENSE(this.id));
    }
  }

  public void validateAdmin() {
    if (!this.roles.contains(Role.ROLE_ADMIN)) {
      throw new IllegalStateException(
          ErrorMessages.PERMESSION.NON_ADMIN_VALIDATION(this.roles.toString()));
    }
    if (this.salary == null || this.salary.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.INVALID_SALARY(this.id));
    }
  }

  public void validate() {
    if (this.roles == null || this.roles.isEmpty()) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.INVALID_ROLE(this.id));
    }
    if (this.roles.contains(Role.ROLE_DRIVER)) validateDriver();

    if (this.roles.contains(Role.ROLE_ADMIN)) validateAdmin();
  }

  public boolean isActive() {
    return this.status == UserStatus.ACTIVE && this.verified;
  }

  public boolean canAcceptRides() {
    return this.roles.contains(Role.ROLE_DRIVER)
        && isActive()
        && licenseNumber != null
        && !licenseNumber.isBlank();
  }

  public void guardNotDeleted() {
    if (this.status == UserStatus.DELETED) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.ILLEGAL_DELETE(this.id));
    }
  }

  /**
   * Guards against modifying suspended users in ways that would re-activate them without going
   * through proper flow.
   */
  public void guardNotSuspended() {
    if (this.status == UserStatus.SUSPENDED) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.ILLEGAL_SUSPEND(this.id));
    }
  }

  /**
   * Full pre-mutation guard — call before any update operation. Combines all state guards in the
   * correct order.
   */
  public void guardMutable() {
    guardNotDeleted();
    // Add guardNotSuspended() here if your business rules require it
  }
}
