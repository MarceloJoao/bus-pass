package io.transportproject.Transport.repository;

import io.transportproject.Transport.entity.Trip;
import io.transportproject.Transport.entity.TripType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByType(TripType type);
}
