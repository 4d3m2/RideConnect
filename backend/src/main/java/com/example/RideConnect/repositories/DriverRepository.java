package com.example.RideConnect.repositories;

import com.example.RideConnect.entities.Driver;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, UUID> {}
