# Users Module Documentation

## Overview

The Users module is a core component of the RideConnect backend application that manages user accounts, and authorization. It follows a layered architecture pattern with clear separation between API, application, domain, and infrastructure layers.

---

## Architecture

### Layer Structure

```
┌─────────────────────────────────────────────────────────────┐
│                    API Layer (Controller)                   │
│                  UserController.java                        │
├─────────────────────────────────────────────────────────────┤
│                Application Layer (Service)                  │
│                    UserService.java                         │
├─────────────────────────────────────────────────────────────┤
│                  Domain Layer (Entity)                      │
│                      User.java                              │
├─────────────────────────────────────────────────────────────┤
│               Infrastructure Layer                          │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │   Mapper    │  │  Repository │  │      Security       │  │
│  │ UserMapper  │  │ JpaUserRepo │  │   SecurityConfig    │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

---

## Entity: User

### Database Table: `users`

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| `id` | UUID | PK, auto-generated | Unique identifier |
| `name` | String | NOT NULL, 2-100 chars | First name |
| `lastname` | String | NOT NULL, 2-100 chars | Last name |
| `birthDate` | LocalDate | NOT NULL, must be past | Date of birth |
| `sex` | Enum (MALE, FEMALE, OTHER) | NOT NULL | Gender |
| `cin` | String | NOT NULL, unique, 8 digits | National ID card number |
| `address` | String | max 255 chars | Home address |
| `email` | String | NOT NULL, unique | Email address |
| `phone` | String | NOT NULL, 8-20 chars | Phone number |
| `password` | String | NOT NULL, hashed | BCrypt hashed password |
| `photo` | String | max 500 chars | Profile photo URL |
| `verified` | boolean | NOT NULL, default false | Email verification status |
| `status` | Enum | NOT NULL, default ACTIVE | User account status |
| `roles` | Set<Role> | EAGER fetch | Assigned roles |
| `rating` | BigDecimal | precision 3, scale 2 | Driver rating (0.00-5.00) |
| `licenseNumber` | String | max 50 chars | Driver's license (drivers only) |
| `salary` | BigDecimal | precision 10, scale 2 | Admin salary (admins only) |
| `createdAt` | LocalDateTime | auto-generated | Record creation timestamp |
| `updatedAt` | LocalDateTime | auto-updated | Last modification timestamp |

### Indexes

- **Unique index** on `email` column (`idx_user_email`)
- **Unique index** on `cin` column

---

## Enums

### Role

```java
public enum Role {
  ROLE_ADMIN,    // System administrator with full access
  ROLE_DRIVER,   // Vehicle driver providing rides
  ROLE_PASSENGER // Customer requesting rides
}
```

### UserStatus

```java
public enum UserStatus {
  ACTIVE,    // Normal operational state
  PENDING,  // Awaiting email verification
  DELETED,  // Soft-deleted (marked for deletion)
  SUSPENDED,// Temporarily disabled
  BANNED    // Permanently blocked
}
```

### Sex

```java
public enum Sex {
  MALE,
  FEMALE,
  OTHER
}
```

---

## API Endpoints

### Base URL
```
/api/v1/users
```

| Method | Endpoint | Authorization | Description |
|--------|----------|---------------|-------------|
| `POST` | `/` | Public | Create new user account |
| `GET` | `/{id}` | ROLE_ADMIN, ROLE_DRIVER, ROLE_PASSENGER | Get user by ID |
| `GET` | `/` | ROLE_ADMIN | Get all users (paginated) |
| `GET` | `/me` | Authenticated | Get current authenticated user |
| `PUT` | `/{id}/complete-profile` | ADMIN or Owner | Complete OAuth2 user profile after first login |
| `PUT` | `/{id}` | ADMIN or Owner | Update user profile |
| `DELETE` | `/{id}` | ROLE_ADMIN | Delete user (soft delete) |
| `GET` | `/role/{role}` | ROLE_ADMIN | Get users by role |

### Request/Response Examples

#### Create User (POST /)

**Request:**
```json
{
  "name": "John",
  "lastname": "Doe",
  "birthDate": "1990-05-15",
  "sex": "MALE",
  "cin": "12345678",
  "address": "123 Main Street, City",
  "email": "john.doe@example.com",
  "phone": "+212612345678",
  "password": "SecurePass123!",
  "roles": ["ROLE_PASSENGER"],
  "photo": "https://example.com/photos/john.jpg"
}
```

**Response (201 Created):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "John",
  "lastname": "Doe",
  "birthDate": "1990-05-15",
  "age": 35,
  "sex": "MALE",
  "address": "123 Main Street, City",
  "email": "john.doe@example.com",
  "phone": "+212612345678",
  "photo": "https://example.com/photos/john.jpg",
  "verified": false,
  "status": "PENDING",
  "roles": ["ROLE_PASSENGER"],
  "rating": null,
  "licenseNumber": null,
  "salary": null,
  "createdAt": "2026-04-30T10:00:00",
  "updatedAt": "2026-04-30T10:00:00"
}
```

#### Get All Users (GET /?page=0&size=20)

**Response:**
```json
{
  "content": [...],
  "pageNumber": 0,
  "pageSize": 20,
  "totalElements": 150,
  "totalPages": 8,
  "last": false
}
```

---

## DTOs

### CreateUserRequestDto

Used for creating new user accounts with validation at the DTO level.

| Field | Validation | Description |
|-------|------------|-------------|
| `name` | @NotBlank, @Size(2-100) | First name |
| `lastname` | @NotBlank, @Size(2-100) | Last name |
| `birthDate` | @NotNull, @Past | Date of birth |
| `sex` | @NotNull | Gender |
| `cin` | @NotBlank, @Pattern(8 digits) | National ID |
| `address` | @Size(max 255) | Home address |
| `email` | @NotBlank, @Email | Email address |
| `phone` | @NotBlank, @Pattern(8-20 chars) | Phone number |
| `password` | @NotBlank, @Size(min 8), @ValidPassword | Password |
| `roles` | @NotEmpty | At least one role |
| `licenseNumber` | @Size(max 50) | Driver license (optional) |
| `salary` | @DecimalMin > 0 | Admin salary (optional) |
| `photo` | - | Profile photo URL |

### UpdateUserRequestDto

Used for updating existing user profiles. All fields are optional (patch semantics).

| Field | Validation | Description |
|-------|------------|-------------|
| `name` | @Size(2-100) | First name |
| `lastname` | @Size(2-100) | Last name |
| `birthDate` | @Past | Date of birth |
| `sex` | - | Gender |
| `address` | @Size(max 255) | Home address |
| `phone` | @Pattern(8-20 chars) | Phone number |
| `photo` | - | Profile photo URL |
| `licenseNumber` | @Size(max 50) | Driver license |
| `salary` | @DecimalMin > 0 | Admin salary |

### UserResponseDto

Response object returned to clients.

| Field | Type | Description |
|-------|------|-------------|
| `id` | UUID | Unique identifier |
| `name` | String | First name |
| `lastname` | String | Last name |
| `birthDate` | LocalDate | Date of birth |
| `age` | int | Computed age (not stored) |
| `sex` | Sex | Gender |
| `address` | String | Home address |
| `email` | String | Email address |
| `phone` | String | Phone number |
| `photo` | String | Profile photo URL |
| `verified` | boolean | Email verification status |
| `status` | UserStatus | Account status |
| `roles` | Set<Role> | Assigned roles |
| `rating` | BigDecimal | Driver rating |
| `licenseNumber` | String | Driver license (drivers only) |
| `salary` | BigDecimal | Admin salary (admins only) |
| `createdAt` | LocalDateTime | Creation timestamp |
| `updatedAt` | LocalDateTime | Last update timestamp |

---

## Business Rules

### User Creation

1. **Email uniqueness**: Email must not already exist in the system
2. **CIN uniqueness**: National ID must not already exist in the system
3. **Password hashing**: Password is hashed using BCrypt before storage
4. **Default status**: New users are created with `PENDING` status
5. **Default verification**: Users start as unverified (`verified = false`)

### Role-Specific Validation

| Role | Required Fields | Optional Fields |
|------|-----------------|-----------------|
| `ROLE_PASSENGER` | - | photo, address |
| `ROLE_DRIVER` | licenseNumber | photo, address, salary |
| `ROLE_ADMIN` | salary | photo, address |

### Update Rules

1. **Authorization**: 
   - ADMIN can update any user
   - Regular users can only update their own profile
2. **Mutable fields**: Only non-null fields in UpdateUserRequestDto are applied (patch pattern)

### Deletion

- **Soft delete**: Users are not hard-deleted; status is changed to `DELETED`
- **Admin only**: Only users with ROLE_ADMIN can delete accounts

---

## Security

### Authentication (Temporary will be moved to auth module)

- **Method**: HTTP Basic Authentication
- **Credentials**: Base64 encoded email:password
- **Session**: Stateless (no server-side session)

### Authorization

| Endpoint | Required Role |
|----------|---------------|
| POST /users | Public (no auth) |
| GET /users/{id} | Any authenticated role |
| GET /users | ROLE_ADMIN |
| PUT /users/{id} | ADMIN or owner |
| DELETE /users/{id} | ROLE_ADMIN |
| GET /users/role/{role} | ROLE_ADMIN |

### Password Validation

Passwords must meet the following criteria:
- Minimum 8 characters
- At least one uppercase letter
- At least one lowercase letter
- At least one digit
- At least one special character

---

## Exception Handling

### Custom Exceptions

| Exception | HTTP Status | Description |
|-----------|-------------|-------------|
| `UserNotFoundException` | 404 | User ID not found |
| `BadRequestException` | 400 | Invalid input or business rule violation |

### Global Exception Handler

The `GlobalExceptionHandler` provides consistent error responses:

```json
{
  "timestamp": "2026-04-30T10:00:00",
  "status": 404,
  "error": "NOT_FOUND",
  "message": "User not found with id: 550e8400-e29b-41d4-a716-446655440000",
  "path": "/api/v1/users/550e8400-e29b-41d4-a716-446655440000"
}
```

### Validation Errors

```json
{
  "timestamp": "2026-04-30T10:00:00",
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Validation failed",
  "path": "/api/v1/users",
  "fieldErrors": [
    {
      "field": "email",
      "message": "Email must be a valid format"
    },
    {
      "field": "password",
      "message": "Password must be at least 8 characters"
    }
  ]
}
```

---

## Repository Pattern

### UserRepository Interface

Located in `application.port`, defines the contract for data access:

```java
public interface UserRepository {
  User save(User user);
  void deleteById(UUID id);
  Optional<User> findById(UUID id);
  Optional<User> findByEmail(String email);
  Optional<User> findByCin(String cin);
  Page<User> findAll(Pageable page);
  List<User> findAllByRole(Role role);
  boolean existsByEmail(String email);
  boolean existsByCin(String cin);
}
```

### JpaUserRepository Implementation

- Uses composition over inheritance
- Delegates to `SpringDataUserRepository`
- Only exposes defined methods (no JPA-specific leakage)

---

## Logging

### Log Messages

The module uses structured logging with predefined message constants:

| Operation | Log Level | Information Logged |
|-----------|-----------|-------------------|
| CREATE_START | INFO | Email being created |
| CREATE_DUPLICATE_EMAIL | WARN | Duplicate email attempt |
| CREATE_DUPLICATE_CIN | WARN | Duplicate CIN attempt |
| CREATE_SUCCESS | INFO | User created successfully |
| FETCH_ONE_START | INFO | Fetching user by ID |
| FETCH_ONE_SUCCESS | INFO | User fetched successfully |
| FETCH_ALL_START | INFO | Fetching paginated users |
| FETCH_ALL_SUCCESS | INFO | Users fetched successfully |
| UPDATE_START | INFO | Updating user |
| UPDATE_SUCCESS | INFO | User updated successfully |
| DELETE_START | INFO | Deleting user |
| DELETE_SUCCESS | INFO | User deleted successfully |

---

## File Structure

```
src/main/java/com/example/RideConnect/
├── api/
│   ├── controller/
│   │   └── UserController.java          # REST endpoints
│   └── exception/
│       ├── BadRequestException.java     # 400 exception
│       ├── ErrorResponse.java           # Error DTO
│       ├── GlobalExceptionHandler.java  # Exception handling
│       └── UserNotFoundException.java   # 404 exception
├── application/
│   ├── dto/
│   │   ├── request/
│   │   │   ├── CreateUserRequestDto.java
│   │   │   └── UpdateUserRequestDto.java
│   │   └── response/
│   │       ├── PageResponse.java
│   │       └── UserResponseDto.java
│   ├── port/
│   │   └── UserRepository.java          # Repository interface
│   └── service/
│       └── UserService.java             # Business logic
├── domain/
│   ├── entity/
│   │   └── User.java                    # Domain entity
│   └── enums/
│       ├── Role.java
│       ├── Sex.java
│       └── UserStatus.java
├── infrastructure/
│   ├── mapper/
│   │   └── UserMapper.java              # DTO <-> Entity mapping
│   ├── persistence/
│   │   ├── JpaUserRepository.java       # Repository implementation
│   │   └── SpringDataUserRepository.java
│   └── security/
│       ├── SecurityConfig.java          # Security configuration
│       ├── UserDetailsServiceImpl.java
│       └── UserSecurity.java
└── common/
    ├── ApiRoutes.java                   # API route constants
    └── logging/
        ├── ErrorMessages.java
        └── LogMessages.java
```

---

## Testing

### Test Files

- `UserServiceTest.java` - Core service functionality tests
- `UserServiceEdgeCaseTest.java` - Edge case and boundary tests
- `UserTestFactory.java` - Test data builder