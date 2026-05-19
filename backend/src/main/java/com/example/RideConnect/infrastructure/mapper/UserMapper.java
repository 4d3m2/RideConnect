package com.example.RideConnect.infrastructure.mapper;

import com.example.RideConnect.application.dto.request.CreateUserRequestDto;
import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.UserStatus;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {

  private final PasswordEncoder passwordEncoder;

  // Inbound mapping DTO -> DOMAIN
  public User toDomain(CreateUserRequestDto dto) {

    User user =
        User.builder()
            .name(dto.name())
            .lastname(dto.lastname())
            .birthDate(dto.birthDate())
            .sex(dto.sex())
            .cin(dto.cin())
            .address(dto.address())
            .email(dto.email())
            .phone(dto.phone())
            .password(
                passwordEncoder.encode(
                    dto.password())) // Hash password here before reaching service layer raw
            // strings become unreachable after this
            .roles(dto.roles())
            .photo(dto.photo())
            .licenseNumber(dto.licenseNumber())
            .salary(dto.salary())
            .status(
                UserStatus.PENDING) // status is pending by default until user verifies their email
            .verified(false)
            .rating(null)
            .build();

    return user;
  }

  // Outbound mapping DOMAIN -> RESPONSE DTO
  public UserResponseDto toResponse(User user) {

    UserResponseDto response =
        new UserResponseDto(
            user.getId(),
            user.getName(),
            user.getLastname(),
            user.getBirthDate(),
            user.getAge(),
            user.getSex(),
            user.getAddress(),
            user.getEmail(),
            user.getPhone(),
            user.getPhoto(),
            user.isVerified(),
            user.isProfileComplete(),
            user.getCin(),
            user.getStatus(),
            user.getRoles(),
            user.getRating(),
            user.getLicenseNumber(),
            user.getSalary(),
            user.getCreatedAt(),
            user.getUpdatedAt());

    return response;
  }

  // Outbound mapping DOMAIN -> RESPONSE DTO LIST
  public List<UserResponseDto> toResponseList(List<User> users) {

    if (users == null || users.isEmpty()) {
      return List.of();
    }

    List<UserResponseDto> responseList =
        users.stream().map(this::toResponse).collect(Collectors.toList());

    return responseList;
  }

  // Patch mapping
  public User applyUpdate(User existing, UpdateUserRequestDto dto) {

    // Pattern: only update if the incoming value is non-null.
    if (dto.name() != null) existing.setName(dto.name());
    if (dto.lastname() != null) existing.setLastname(dto.lastname());
    if (dto.birthDate() != null) existing.setBirthDate(dto.birthDate());
    if (dto.sex() != null) existing.setSex(dto.sex());
    if (dto.address() != null) existing.setAddress(dto.address());
    if (dto.phone() != null) existing.setPhone(dto.phone());
    if (dto.photo() != null) existing.setPhoto(dto.photo());
    if (dto.licenseNumber() != null) existing.setLicenseNumber(dto.licenseNumber());
    if (dto.salary() != null) existing.setSalary(dto.salary());

    // Revalidate data after updating to prevent invalid states silently persisting
    existing.validate();

    return existing;
  }
}
