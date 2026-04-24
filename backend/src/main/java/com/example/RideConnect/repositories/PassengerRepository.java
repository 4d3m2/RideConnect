package com.example.RideConnect.repositories;

import com.example.RideConnect.entities.Passenger;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerRepository extends JpaRepository<Passenger, UUID> {}
