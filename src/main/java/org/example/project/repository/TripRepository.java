package org.example.project.repository;

import org.example.project.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {

    @Query("SELECT t FROM Trip t " +
           "LEFT JOIN FETCH t.route r " +
           "LEFT JOIN FETCH r.departureLocation " +
           "LEFT JOIN FETCH r.arrivalLocation " +
           "LEFT JOIN FETCH t.bus " +
           "WHERE t.route.departureLocation.id = :departureId " +
           "AND t.route.arrivalLocation.id = :arrivalId " +
           "AND t.departureTime BETWEEN :start AND :end")
    List<Trip> findTripsByRouteAndDate(@Param("departureId") Long departureId,
                                       @Param("arrivalId") Long arrivalId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    @Query("SELECT t FROM Trip t " +
           "LEFT JOIN FETCH t.route r " +
           "LEFT JOIN FETCH r.departureLocation " +
           "LEFT JOIN FETCH r.arrivalLocation " +
           "LEFT JOIN FETCH t.bus " +
           "WHERE t.id = :id")
    Optional<Trip> findTripDetailsById(@Param("id") Long id);

    boolean existsByBusId(Long busId);
}
