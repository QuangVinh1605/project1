package org.example.project.service;

import org.example.project.dto.TripResponse;
import org.example.project.dto.TripSearchRequest;
import org.example.project.entity.Bus;
import org.example.project.entity.Route;
import org.example.project.entity.Seat;
import org.example.project.entity.Trip;
import org.example.project.enums.SeatStatus;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.repository.BusRepository;
import org.example.project.repository.RouteRepository;
import org.example.project.repository.SeatRepository;
import org.example.project.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TripService {

    private static final Logger log = LoggerFactory.getLogger(TripService.class);

    private final TripRepository tripRepository;
    private final RouteRepository routeRepository;
    private final BusRepository busRepository;
    private final SeatRepository seatRepository;

    public TripService(TripRepository tripRepository,
                       RouteRepository routeRepository,
                       BusRepository busRepository,
                       SeatRepository seatRepository) {
        this.tripRepository = tripRepository;
        this.routeRepository = routeRepository;
        this.busRepository = busRepository;
        this.seatRepository = seatRepository;
    }

    /**
     * Tìm kiếm chuyến xe theo điểm đi, điểm đến và ngày khởi hành
     */
    @Transactional(readOnly = true)
    public List<TripResponse> searchTrips(TripSearchRequest request) {
        LocalDateTime start = request.getDate().atStartOfDay();
        LocalDateTime end = request.getDate().atTime(LocalTime.MAX);
        List<Trip> trips = tripRepository.findTripsByRouteAndDate(
                request.getDepartureLocationId(),
                request.getArrivalLocationId(),
                start, end);
        return trips.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Lấy tất cả chuyến xe (cho admin)
     */
    @Transactional(readOnly = true)
    public List<TripResponse> getAllTrips() {
        log.info("Fetching all trips...");
        List<Trip> trips = tripRepository.findAll();
        return trips.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Lấy một trip theo ID (có thể dùng trong PassengerController)
     */
    @Transactional(readOnly = true)
    public Trip getTripById(Long tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));
    }

    /**
     * Tạo chuyến xe mới, tự động sinh ghế dựa trên số ghế của bus
     */
    @Transactional
    public TripResponse createTrip(Long routeId, Long busId, LocalDateTime departureTime, BigDecimal price) {
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found"));
        Bus bus = busRepository.findById(busId)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found"));

        Trip trip = Trip.builder()
                .route(route)
                .bus(bus)
                .departureTime(departureTime)
                .price(price)
                .build();
        trip = tripRepository.save(trip);

        // Tạo ghế cho trip
        int totalSeats = bus.getTotalSeats();
        int columns = 4;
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

        log.info("Created trip {} with {} seats", trip.getId(), totalSeats);
        return mapToResponse(trip);
    }

    /**
     * Xoá chuyến xe, cần xoá ghế trước (đã được xử lý trong repository cascade logic)
     */
    @Transactional
    public void deleteTrip(Long tripId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found"));
        seatRepository.deleteAllByTripId(tripId);
        tripRepository.delete(trip);
        log.info("Deleted trip {}", tripId);
    }

    /**
     * Chuyển đổi Trip → TripResponse (xử lý null an toàn)
     */
    private TripResponse mapToResponse(Trip trip) {
        String departure = "N/A";
        String arrival = "N/A";
        if (trip.getRoute() != null) {
            if (trip.getRoute().getDepartureLocation() != null)
                departure = trip.getRoute().getDepartureLocation().getName();
            if (trip.getRoute().getArrivalLocation() != null)
                arrival = trip.getRoute().getArrivalLocation().getName();
        }

        String busPlate = trip.getBus() != null ? trip.getBus().getLicensePlate() : "N/A";
        String driver = trip.getBus() != null ? trip.getBus().getDriverName() : "N/A";
        int seats = trip.getBus() != null ? trip.getBus().getTotalSeats() : 0;

        return TripResponse.builder()
                .id(trip.getId())
                .departureLocation(departure)
                .arrivalLocation(arrival)
                .busLicensePlate(busPlate)
                .driverName(driver)
                .totalSeats(seats)
                .departureTime(trip.getDepartureTime())
                .price(trip.getPrice())
                .build();
    }
}