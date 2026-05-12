package org.example.project.controller;

import org.example.project.dto.*;
import org.example.project.entity.Location;
import org.example.project.entity.Route;
import org.example.project.entity.Users;
import org.example.project.enums.Role;
import org.example.project.repository.LocationRepository;
import org.example.project.repository.RouteRepository;
import org.example.project.repository.SeatRepository;
import org.example.project.repository.TicketRepository;
import org.example.project.repository.TripRepository;
import org.example.project.repository.UsersRepository;
import org.example.project.service.BusService;
import org.example.project.service.ReportService;
import org.example.project.service.TripService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final BusService busService;
    private final TripService tripService;
    private final ReportService reportService;
    private final RouteRepository routeRepository;
    private final LocationRepository locationRepository;
    private final UsersRepository usersRepository;
    private final TripRepository tripRepository;
    private final TicketRepository ticketRepository;
    private final SeatRepository seatRepository;

    public AdminController(BusService busService,
                           TripService tripService,
                           ReportService reportService,
                           RouteRepository routeRepository,
                           LocationRepository locationRepository,
                           UsersRepository usersRepository,
                           TripRepository tripRepository,
                           TicketRepository ticketRepository,
                           SeatRepository seatRepository) {
        this.busService = busService;
        this.tripService = tripService;
        this.reportService = reportService;
        this.routeRepository = routeRepository;
        this.locationRepository = locationRepository;
        this.usersRepository = usersRepository;
        this.tripRepository = tripRepository;
        this.ticketRepository = ticketRepository;
        this.seatRepository = seatRepository;
    }

    // ─────────────────────────────────────────────────────────────
    // Dashboard
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public String adminDashboard(
            Model model,
            @RequestParam(required = false, defaultValue = "users") String section
    ) {
        List<Users> users = usersRepository.findAll();
        List<Location> locations = locationRepository.findAll();

        List<RouteResponse> routes = routeRepository.findAll()
                .stream()
                .map(route -> RouteResponse.builder()
                        .id(route.getId())
                        .departureLocation(route.getDepartureLocation() != null ? route.getDepartureLocation().getName() : "N/A")
                        .arrivalLocation(route.getArrivalLocation() != null ? route.getArrivalLocation().getName() : "N/A")
                        .departureLocationId(route.getDepartureLocation() != null ? route.getDepartureLocation().getId() : null)
                        .arrivalLocationId(route.getArrivalLocation() != null ? route.getArrivalLocation().getId() : null)
                        .build())
                .toList();

        List<BusResponse> buses = busService.getAllBuses();
        List<TripResponse> trips = tripService.getAllTrips();

        List<Map<String, Object>> revenueByRoute = reportService.getRevenueByRoute();
        List<Map<String, Object>> revenueByMonth = reportService.getRevenueByMonth();
        List<Map<String, Object>> topTrips = reportService.getTop5MostBookedTrips();

        BigDecimal totalRevenue = revenueByRoute.stream()
                .map(item -> {
                    Object revenue = item.get("revenue");
                    if (revenue instanceof BigDecimal bd) return bd;
                    return new BigDecimal(revenue != null ? revenue.toString() : "0");
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalBookings = topTrips.stream()
                .mapToInt(item -> {
                    Object bookingCount = item.get("bookingCount");
                    if (bookingCount instanceof Number number) return number.intValue();
                    return 0;
                })
                .sum();

        model.addAttribute("users", users);
        model.addAttribute("locations", locations);
        model.addAttribute("routes", routes);
        model.addAttribute("buses", buses);
        model.addAttribute("trips", trips);

        model.addAttribute("revenueByRoute", revenueByRoute);
        model.addAttribute("revenueByMonth", revenueByMonth);
        model.addAttribute("topTrips", topTrips);

        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalUsers", users.size());
        model.addAttribute("totalLocations", locations.size());
        model.addAttribute("totalRoutes", routes.size());
        model.addAttribute("totalBuses", buses.size());
        model.addAttribute("totalTrips", trips.size());
        model.addAttribute("totalBookings", totalBookings);

        model.addAttribute("activeSection", section);
        return "admin-dashboard";
    }

    // ─────────────────────────────────────────────────────────────
    // Bus CRUD
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/buses/save")
    public String saveBus(
            @RequestParam(required = false) Long id,
            @RequestParam String licensePlate,
            @RequestParam(required = false) Integer totalSeats,
            @RequestParam String driverName,
            RedirectAttributes ra
    ) {
        try {
            BusRequest request = BusRequest.builder()
                    .licensePlate(licensePlate)
                    .totalSeats(totalSeats != null ? totalSeats : 0)
                    .driverName(driverName)
                    .build();
            if (id == null) {
                busService.createBus(request);
                ra.addFlashAttribute("successMessage", "Bus created successfully.");
            } else {
                busService.updateBus(id, request);
                ra.addFlashAttribute("successMessage", "Bus updated successfully.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=buses";
    }

    @PostMapping("/buses/{id}/delete")
    public String deleteBus(@PathVariable Long id, RedirectAttributes ra) {
        try {
            if (tripRepository.existsByBusId(id)) {
                ra.addFlashAttribute("errorMessage", "Cannot delete bus because trips are using it. Please delete the trips first.");
                return "redirect:/admin/dashboard?section=buses";
            }
            busService.deleteBus(id);
            ra.addFlashAttribute("successMessage", "Bus deleted successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=buses";
    }

    // ─────────────────────────────────────────────────────────────
    // Trip CRUD (đã sửa xóa trip an toàn)
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/trips/create")
    public String createTrip(
            @RequestParam Long routeId,
            @RequestParam Long busId,
            @RequestParam String departureTime,
            @RequestParam BigDecimal price,
            RedirectAttributes ra
    ) {
        try {
            LocalDateTime dt = LocalDateTime.parse(departureTime);
            tripService.createTrip(routeId, busId, dt, price);
            ra.addFlashAttribute("successMessage", "Trip created successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=trips";
    }

    @PostMapping("/trips/{id}/delete")
    @Transactional
    public String deleteTrip(@PathVariable Long id, RedirectAttributes ra) {
        try {
            // Xóa tất cả ticket và seat liên quan trước
            ticketRepository.deleteAllByTripId(id);
            seatRepository.deleteAllByTripId(id);
            // Xóa trip
            tripService.deleteTrip(id);
            ra.addFlashAttribute("successMessage", "Trip deleted successfully.");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("errorMessage", "Cannot delete trip because there are existing bookings. Please cancel tickets first.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=trips";
    }

    // ─────────────────────────────────────────────────────────────
    // Location CRUD
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/locations/save")
    public String saveLocation(
            @RequestParam(required = false) Long id,
            @RequestParam String name,
            RedirectAttributes ra
    ) {
        try {
            if (id == null) {
                Location location = Location.builder().name(name).build();
                locationRepository.save(location);
                ra.addFlashAttribute("successMessage", "Location created successfully.");
            } else {
                Location location = locationRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Location not found"));
                location.setName(name);
                locationRepository.save(location);
                ra.addFlashAttribute("successMessage", "Location updated successfully.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=locations";
    }

    @PostMapping("/locations/{id}/delete")
    public String deleteLocation(@PathVariable Long id, RedirectAttributes ra) {
        try {
            locationRepository.deleteById(id);
            ra.addFlashAttribute("successMessage", "Location deleted successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=locations";
    }

    // ─────────────────────────────────────────────────────────────
    // Route CRUD
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/routes/save")
    public String saveRoute(
            @RequestParam(required = false) Long id,
            @RequestParam Long departureLocationId,
            @RequestParam Long arrivalLocationId,
            RedirectAttributes ra
    ) {
        try {
            Location departure = locationRepository.findById(departureLocationId)
                    .orElseThrow(() -> new RuntimeException("Departure location not found"));
            Location arrival = locationRepository.findById(arrivalLocationId)
                    .orElseThrow(() -> new RuntimeException("Arrival location not found"));
            if (id == null) {
                Route route = Route.builder()
                        .departureLocation(departure)
                        .arrivalLocation(arrival)
                        .build();
                routeRepository.save(route);
                ra.addFlashAttribute("successMessage", "Route created successfully.");
            } else {
                Route route = routeRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Route not found"));
                route.setDepartureLocation(departure);
                route.setArrivalLocation(arrival);
                routeRepository.save(route);
                ra.addFlashAttribute("successMessage", "Route updated successfully.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=routes";
    }

    @PostMapping("/routes/{id}/delete")
    public String deleteRoute(@PathVariable Long id, RedirectAttributes ra) {
        try {
            routeRepository.deleteById(id);
            ra.addFlashAttribute("successMessage", "Route deleted successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=routes";
    }

    // ─────────────────────────────────────────────────────────────
    // User Management
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/users/{id}/update-role")
    public String updateUserRole(
            @PathVariable Long id,
            @RequestParam String role,
            RedirectAttributes ra
    ) {
        try {
            Users user = usersRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            user.setRole(Role.valueOf(role));
            usersRepository.save(user);
            ra.addFlashAttribute("successMessage", "User role updated successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=users";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        try {
            usersRepository.deleteById(id);
            ra.addFlashAttribute("successMessage", "User deleted successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/dashboard?section=users";
    }
}