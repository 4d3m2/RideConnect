package com.example.RideConnect.repositories;

import com.example.RideConnect.entities.Admin;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminRepository extends JpaRepository<Admin, UUID> {}
