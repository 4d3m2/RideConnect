package com.example.RideConnect.infrastructure.mapper;

import com.example.RideConnect.application.dto.request.UpdateUserRequestDto;
import com.example.RideConnect.application.dto.response.AdminUserDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.domain.enums.Role;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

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
            user.getStatus(),
            user.getRating(),
            user.getCreatedAt(),
            user.getUpdatedAt());

    return response;
  }

  public AdminUserDto toAdmin(User user) {
    Set<Role> roles = Set.copyOf(user.getRoles());
    return new AdminUserDto(
        user.getId(),
        user.getName(),
        user.getLastname(),
        user.getEmail(),
        user.isVerified(),
        user.isProfileComplete(),
        user.getStatus(),
        roles.contains(Role.ROLE_DRIVER) ? user.getLicenseNumber() : null);
  }

  public List<AdminUserDto> toAdminList(List<User> users) {
    return users.stream().map(this::toAdmin).toList();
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
    // Revalidate data after updating to prevent invalid states silently persisting
    existing.validate();

    return existing;
  }
}
