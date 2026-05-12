package org.example.project.repository;

import org.example.project.entity.Seat;
import org.example.project.enums.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {

    @Query("SELECT s FROM Seat s " +
            "LEFT JOIN FETCH s.trip " +
            "WHERE s.trip.id = :tripId")
    List<Seat> findByTripId(@Param("tripId") Long tripId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.id = :id")
    Optional<Seat> findByIdForUpdate(@Param("id") Long id);

    List<Seat> findByTripIdAndStatus(Long tripId, SeatStatus status);

    @Modifying
    @Transactional
    @Query("DELETE FROM Seat s WHERE s.trip.id = :tripId")
    void deleteAllByTripId(@Param("tripId") Long tripId);
}