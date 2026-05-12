package org.example.project.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final JdbcTemplate jdbcTemplate;

    public ReportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> getRevenueByRoute() {
        String sql = "SELECT r.id, dl.name AS departure, al.name AS arrival, SUM(t.price) AS revenue, COUNT(tk.id) AS bookingCount " +
                     "FROM tickets tk " +
                     "JOIN trips t ON tk.trip_id = t.id " +
                     "JOIN routes r ON t.route_id = r.id " +
                     "JOIN locations dl ON r.departure_location_id = dl.id " +
                     "JOIN locations al ON r.arrival_location_id = al.id " +
                     "WHERE tk.status = 'PAID' " +
                     "GROUP BY r.id, dl.name, al.name";
        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String, Object>> getRevenueByMonth() {
        String sql = "SELECT DATE_FORMAT(t.departure_time, '%Y-%m') AS month, SUM(t.price) AS revenue " +
                     "FROM tickets tk " +
                     "JOIN trips t ON tk.trip_id = t.id " +
                     "WHERE tk.status = 'PAID' " +
                     "GROUP BY DATE_FORMAT(t.departure_time, '%Y-%m') " +
                     "ORDER BY month";
        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String, Object>> getTop5MostBookedTrips() {
        String sql = "SELECT t.id, dl.name AS departure, al.name AS arrival, t.departure_time, COUNT(tk.id) AS booking_count " +
                     "FROM tickets tk " +
                     "JOIN trips t ON tk.trip_id = t.id " +
                     "JOIN routes r ON t.route_id = r.id " +
                     "JOIN locations dl ON r.departure_location_id = dl.id " +
                     "JOIN locations al ON r.arrival_location_id = al.id " +
                     "WHERE tk.status IN ('PAID', 'PENDING') " +
                     "GROUP BY t.id, dl.name, al.name, t.departure_time " +
                     "ORDER BY booking_count DESC LIMIT 5";
        return jdbcTemplate.queryForList(sql);
    }
}
