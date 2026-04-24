package com.example.RideConnect.entities;

import jakarta.persistence.*;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@MappedSuperclass
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public abstract class User implements UserDetails {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private String name;
  private String lastname;
  private Date birthDate;
  private String sex;
  private int cin;
  private String email;
  private int tel;
  private String password;
  private String photo;
  private int age;
  private boolean isVerified;
  private String status;

  @Enumerated(EnumType.STRING)
  private Role role;

  // -- spring security --
  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return List.of(() -> role.name());
  }

  @Override
  public String getUsername() {
    return email;
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return true;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return true;
  }
}
