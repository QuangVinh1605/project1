package org.example.project.service;

import org.example.project.dto.BusRequest;
import org.example.project.dto.BusResponse;
import org.example.project.entity.Bus;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.repository.BusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BusService {

    private final BusRepository busRepository;

    public BusService(BusRepository busRepository) {
        this.busRepository = busRepository;
    }

    public List<BusResponse> getAllBuses() {
        return busRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public BusResponse getBusById(Long id) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found"));
        return mapToResponse(bus);
    }

    @Transactional
    public BusResponse createBus(BusRequest request) {
        Bus bus = Bus.builder()
                .licensePlate(request.getLicensePlate())
                .totalSeats(request.getTotalSeats())
                .driverName(request.getDriverName())
                .build();
        busRepository.save(bus);
        return mapToResponse(bus);
    }

    @Transactional
    public BusResponse updateBus(Long id, BusRequest request) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found"));
        bus.setLicensePlate(request.getLicensePlate());
        bus.setTotalSeats(request.getTotalSeats());
        bus.setDriverName(request.getDriverName());
        return mapToResponse(bus);
    }

    @Transactional
    public void deleteBus(Long id) {
        Bus bus = busRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bus not found"));
        busRepository.delete(bus);
    }

    private BusResponse mapToResponse(Bus bus) {
        return BusResponse.builder()
                .id(bus.getId())
                .licensePlate(bus.getLicensePlate())
                .totalSeats(bus.getTotalSeats())
                .driverName(bus.getDriverName())
                .build();
    }
}
