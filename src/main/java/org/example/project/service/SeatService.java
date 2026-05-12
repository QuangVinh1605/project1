package org.example.project.service;

import org.example.project.dto.SeatResponse;
import org.example.project.entity.Seat;
import org.example.project.enums.SeatStatus;
import org.example.project.entity.Trip;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.repository.SeatRepository;
import org.example.project.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SeatService {

    private static final Logger log = LoggerFactory.getLogger(SeatService.class);

    private final SeatRepository seatRepository;
    private final TripRepository tripRepository;

    public SeatService(SeatRepository seatRepository, TripRepository tripRepository) {
        this.seatRepository = seatRepository;
        this.tripRepository = tripRepository;
    }

    /**
     * Lấy danh sách ghế của một trip (có thể rỗng)
     */
    @Transactional(readOnly = true)
    public List<SeatResponse> getSeatsByTrip(Long tripId) {
        List<Seat> seats = seatRepository.findByTripId(tripId);
        if (seats == null || seats.isEmpty()) {
            return List.of();
        }
        return seats.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Tự động sinh ghế cho một trip dựa trên tổng số ghế của xe bus.
     * Sẽ xoá ghế cũ trước khi sinh mới (tránh duplicate).
     */
    @Transactional
    public void generateSeatsForTrip(Long tripId, int totalSeats) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

        // Xoá ghế cũ (nếu có)
        seatRepository.deleteAllByTripId(tripId);

        int columns = 4; // Số cột mặc định (có thể điều chỉnh)
        for (int i = 0; i < totalSeats; i++) {
            int row = i / columns;
            int col = i % columns;
            char rowChar = (char) ('A' + row);
            String seatNumber = "" + rowChar + (col + 1);

            Seat seat = Seat.builder()
                    .trip(trip)
                    .seatNumber(seatNumber)
                    .status(SeatStatus.AVAILABLE)
                    .seatRow(row)
                    .seatColumn(col)
                    .build();
            seatRepository.save(seat);
        }
        log.info("Generated {} seats for trip {}", totalSeats, tripId);
    }

    /**
     * Chuyển đổi Seat entity → SeatResponse (xử lý null an toàn)
     */
    private SeatResponse mapToResponse(Seat seat) {
        SeatStatus status = seat.getStatus();
        if (status == null) {
            status = SeatStatus.BOOKED; // fallback an toàn
        }
        return SeatResponse.builder()
                .id(seat.getId())
                .seatNumber(seat.getSeatNumber())
                .status(status)
                .seatRow(seat.getSeatRow() != null ? seat.getSeatRow() : 0)
                .seatColumn(seat.getSeatColumn() != null ? seat.getSeatColumn() : 0)
                .build();
    }
}