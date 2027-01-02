package com.example.RideConnect.domain.entity;

import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.domain.enums.AuthProvider;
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

@org.hibernate.annotations.DynamicUpdate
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
  @Column(nullable = false)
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

  @Column(
      nullable =
          true) // nullable true because OAuth2 users have no password, their providers handle their
  // credentials
  private String password; // Always hash password before storing, enforced in service layer

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  @Builder.Default
  private AuthProvider authProvider = AuthProvider.LOCAL;

  @Column(length = 100)
  private String providerId; // The unique identifier from the OAuth2 provider.

  @Column(length = 500)
  private String photo;

  @Column(nullable = false)
  @Builder.Default
  private boolean verified = false;

  @Column(nullable = false)
  @Builder.Default
  private boolean profileComplete = false;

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

  @Column(length = 64)
  private String verificationTokenHash;

  @Column private LocalDateTime verificationTokenExpiry;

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

  public void validate() {
    // validate user role(s)
    if (this.roles == null || this.roles.isEmpty()) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.INVALID_ROLE(this.id));
    }

    // LOCAL users must have a password
    if (this.authProvider == AuthProvider.LOCAL
        && (this.password == null || this.password.isBlank())) {
      throw new IllegalStateException(ErrorMessages.VALIDATION.MISSING_PASSWORD(this.id));
    }

    // OAuth2 users must have a providerId
    if (this.authProvider.isOAuth2() && (this.providerId == null || this.providerId.isBlank())) {
      throw new IllegalStateException(
          ErrorMessages.VALIDATION.MISSING_PROVIDER_ID(this.authProvider.name(), this.id));
    }

    if (this.roles.contains(Role.ROLE_DRIVER)) validateDriver();
  }

  public boolean isActive() {
    return this.status == UserStatus.ACTIVE && this.verified;
  }

  public boolean canParticipateInRides() {
    return isActive()
        && profileComplete
        && roles != null
        && (roles.contains(Role.ROLE_PASSENGER) || roles.contains(Role.ROLE_DRIVER));
  }

  public boolean hasDrivingLicense() {
    return licenseNumber != null && !licenseNumber.isBlank();
  }

  /** Called only inside the ride publication transaction. */
  public void prepareForRidePublication(String license) {
    if (!canParticipateInRides()) {
      throw new IllegalStateException("Complete and verify your account before publishing");
    }
    if (!hasDrivingLicense()) {
      if (license == null || license.isBlank() || license.length() > 50) {
        throw new IllegalStateException(
            "A driving license number of up to 50 characters is required");
      }
      licenseNumber = license.strip();
    }
    if (!roles.contains(Role.ROLE_DRIVER) || !roles.contains(Role.ROLE_PASSENGER)) {
      roles = new HashSet<>(roles);
      roles.add(Role.ROLE_PASSENGER);
      roles.add(Role.ROLE_DRIVER);
    }
  }

  public boolean canAcceptRides() {
    return canParticipateInRides() && roles.contains(Role.ROLE_DRIVER) && hasDrivingLicense();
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

  // Guards operations that only make sense for LOCAL accounts
  public void guardIsLocalAccount() {
    if (this.authProvider != AuthProvider.LOCAL) {
      throw new IllegalStateException(
          ErrorMessages.AUTH.NON_LOCAL_ACCOUNT_OPERATION(this.authProvider.name(), this.id));
    }
  }

  public void guardCanLoginWithCredentials() {
    if (this.authProvider.isOAuth2()) {
      throw new IllegalStateException(
          ErrorMessages.AUTH.OAUTH_ACCOUNT_CREDENTIAL_LOGIN_ATTEMPT(
              this.authProvider.name(), this.id));
    }
  }

  // Applies a verification token to this user's account
  public void applyVerificationToken(String tokenHash, LocalDateTime expiry) {
    this.verificationTokenHash = tokenHash;
    this.verificationTokenExpiry = expiry;
  }

  // Clears verification token fields after successful verification
  public void clearVerificationToken() {
    this.verificationTokenHash = null;
    this.verificationTokenExpiry = null;
  }

  public boolean isVerificationTokenValid(String incomingHash) {
    return this.verificationTokenHash != null
        && this.verificationTokenHash.equals(incomingHash)
        && this.verificationTokenExpiry != null
        && LocalDateTime.now().isBefore(this.verificationTokenExpiry);
  }

  public void activate() {
    this.verified = true;
    this.status = UserStatus.ACTIVE;
    clearVerificationToken();
  }

  public void markProfileComplete() {
    if (this.profileComplete) {
      throw new IllegalStateException(ErrorMessages.USER.PROFILE_COMPLETE(this.id));
    }
    this.profileComplete = true;
  }

  public void guardProfileComplete() {
    if (!this.profileComplete) {
      throw new IllegalStateException(ErrorMessages.USER.PROFILE_NON_COMPLETE(this.id));
    }
  }
}
