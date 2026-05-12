package org.example.project.repository;

import org.example.project.entity.Ticket;
import org.example.project.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByTicketCode(String ticketCode);

    boolean existsBySeatIdAndTripIdAndStatusNot(Long seatId, Long tripId, TicketStatus status);

    @Query("SELECT t FROM Ticket t " +
            "LEFT JOIN FETCH t.trip tr " +
            "LEFT JOIN FETCH tr.route r " +
            "LEFT JOIN FETCH r.departureLocation " +
            "LEFT JOIN FETCH r.arrivalLocation " +
            "LEFT JOIN FETCH tr.bus " +
            "LEFT JOIN FETCH t.seat " +
            "LEFT JOIN FETCH t.user " +
            "WHERE t.ticketCode = :ticketCode " +
            "AND t.passengerPhone = :phone")
    Optional<Ticket> findByTicketCodeAndPhone(@Param("ticketCode") String ticketCode,
                                              @Param("phone") String phone);

    @Query("SELECT new org.example.project.dto.TicketDetailResponse( " +
            "t.ticketCode, t.passengerName, t.passengerPhone, t.status, " +
            "dl.name, al.name, tr.departureTime, tr.price, " +
            "b.licensePlate, b.driverName, s.seatNumber) " +
            "FROM Ticket t " +
            "JOIN t.trip tr " +
            "JOIN tr.route r " +
            "JOIN r.departureLocation dl " +
            "JOIN r.arrivalLocation al " +
            "JOIN tr.bus b " +
            "JOIN t.seat s " +
            "WHERE t.ticketCode = :ticketCode AND t.passengerPhone = :phone")
    Optional<org.example.project.dto.TicketDetailResponse> findTicketDetailByCodeAndPhone(
            @Param("ticketCode") String ticketCode,
            @Param("phone") String phone);

    @Query("SELECT t FROM Ticket t " +
            "LEFT JOIN FETCH t.trip tr " +
            "LEFT JOIN FETCH tr.route r " +
            "LEFT JOIN FETCH r.departureLocation " +
            "LEFT JOIN FETCH r.arrivalLocation " +
            "LEFT JOIN FETCH tr.bus " +
            "LEFT JOIN FETCH t.seat " +
            "LEFT JOIN FETCH t.user " +
            "WHERE t.user.id = :userId")
    List<Ticket> findByUserId(@Param("userId") Long userId);

    List<Ticket> findByStatus(TicketStatus status);

    List<Ticket> findByStatusAndCreatedAtBefore(TicketStatus status, LocalDateTime before);

    @Query(value = "SELECT t.trip_id, COUNT(t.id) as booking_count " +
            "FROM tickets t WHERE t.status IN ('PAID', 'PENDING') " +
            "GROUP BY t.trip_id ORDER BY booking_count DESC LIMIT 5", nativeQuery = true)
    List<Object[]> findTop5MostBookedTripsNative();

    @Modifying
    @Transactional
    @Query("DELETE FROM Ticket t WHERE t.trip.id = :tripId")
    void deleteAllByTripId(@Param("tripId") Long tripId);
}