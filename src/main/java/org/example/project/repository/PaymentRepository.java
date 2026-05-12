package org.example.project.repository;

import org.example.project.entity.Payment;
import org.example.project.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByTicketId(Long ticketId);

    @Query(value = "SELECT p FROM Payment p WHERE p.ticket.user.id = :userId ORDER BY p.createdAt DESC")
    List<Payment> findByUserId(Long userId);

    @Query(value = "SELECT p FROM Payment p WHERE p.ticket.user.id = :userId AND p.status = :status ORDER BY p.createdAt DESC")
    List<Payment> findByUserIdAndStatus(Long userId, PaymentStatus status);

    List<Payment> findAllByOrderByCreatedAtDesc();
}
