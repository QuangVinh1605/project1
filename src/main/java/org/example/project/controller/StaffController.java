package org.example.project.controller;

import org.example.project.dto.TicketResponse;
import org.example.project.exception.BusinessException;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.service.StaffService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/staff")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping("/dashboard")
    public String staffDashboard(Model model) {
        try {
            List<TicketResponse> pendingTickets = staffService.getPendingTickets();
            model.addAttribute("pendingTickets", pendingTickets);
            model.addAttribute("pendingCount", pendingTickets.size());
            return "staff-dashboard";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed to load pending tickets: " + e.getMessage());
            model.addAttribute("pendingTickets", List.of());
            model.addAttribute("pendingCount", 0);
            return "staff-dashboard";
        }
    }

    @PostMapping("/confirm/{ticketId}")
    public String confirmPayment(@PathVariable Long ticketId,
                                 RedirectAttributes redirectAttributes) {
        try {
            TicketResponse ticket = staffService.confirmPayment(ticketId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Ticket " + ticket.getTicketCode() + " confirmed successfully.");
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                    "Ticket not found. Please check the ticket ID.");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                    "Failed to confirm ticket: " + e.getMessage());
        }
        return "redirect:/staff/dashboard";
    }

    @PostMapping("/cancel/{ticketId}")
    public String cancelPending(@PathVariable Long ticketId,
                                RedirectAttributes redirectAttributes) {
        try {
            TicketResponse ticket = staffService.cancelPendingTicket(ticketId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Ticket " + ticket.getTicketCode() + " cancelled.");
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                    "Ticket not found. Please check the ticket ID.");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                    "Failed to cancel ticket: " + e.getMessage());
        }
        return "redirect:/staff/dashboard";
    }

    @PostMapping("/confirm-by-id")
    public String confirmById(@RequestParam Long ticketId,
                              RedirectAttributes redirectAttributes) {
        return confirmPayment(ticketId, redirectAttributes);
    }

    @PostMapping("/cancel-by-id")
    public String cancelById(@RequestParam Long ticketId,
                             RedirectAttributes redirectAttributes) {
        return cancelPending(ticketId, redirectAttributes);
    }
}
