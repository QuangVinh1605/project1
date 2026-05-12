package org.example.project.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestMailController {

    @Autowired
    private JavaMailSender mailSender;

    @GetMapping("/test-email")
    public String sendTestEmail() {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            // Email người nhận (bạn có thể để email của chính bạn)
            message.setTo("nhv16052006@gmail.com");
            // Tiêu đề email
            message.setSubject("Test email từ Bus Ticket Pro");
            // Nội dung email
            message.setText("Chúc mừng! Cấu hình email của bạn đã hoạt động thành công.");
            // Email người gửi (phải trùng với spring.mail.username)
            message.setFrom("nhv16052006@gmail.com");

            // Gửi email
            mailSender.send(message);

            return "✅ Email đã được gửi thành công! Hãy kiểm tra hộp thư đến (hoặc spam).";
        } catch (Exception e) {
            e.printStackTrace(); // In lỗi ra console để xem chi tiết
            return "❌ Gửi email thất bại: " + e.getClass().getSimpleName() + " - " + e.getMessage();
        }
    }
}