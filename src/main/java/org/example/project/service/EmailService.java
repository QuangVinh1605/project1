package org.example.project.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${mail.from}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    @Async("emailTaskExecutor")
    public void sendBookingConfirmation(String toEmail, String passengerName, String ticketCode,
                                        String departure, String arrival, String departureTime, String seatNumber) {
        try {
            Context context = new Context();
            context.setVariable("passengerName", passengerName);
            context.setVariable("ticketCode", ticketCode);
            context.setVariable("departure", departure);
            context.setVariable("arrival", arrival);
            context.setVariable("departureTime", departureTime);
            context.setVariable("seatNumber", seatNumber);

            String htmlBody = templateEngine.process("email/booking-confirmation", context);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Xác nhận đặt vé thành công - " + ticketCode);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Booking confirmation email sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send booking email: {}", e.getMessage());
        }
    }

    @Async("emailTaskExecutor")
    public void sendTicketCancellation(String toEmail, String passengerName, String ticketCode,
                                       String departure, String arrival, String departureTime, String seatNumber) {
        try {
            Context context = new Context();
            context.setVariable("passengerName", passengerName);
            context.setVariable("ticketCode", ticketCode);
            context.setVariable("departure", departure);
            context.setVariable("arrival", arrival);
            context.setVariable("departureTime", departureTime);
            context.setVariable("seatNumber", seatNumber);

            String htmlBody = templateEngine.process("email/cancellation", context);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Vé đã bị hủy - " + ticketCode);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Cancellation email sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send cancellation email: {}", e.getMessage());
        }
    }
}