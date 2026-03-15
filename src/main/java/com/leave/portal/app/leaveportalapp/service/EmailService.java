package com.leave.portal.app.leaveportalapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Email notification service.
 * In production: uses JavaMailSender or calls a notification microservice.
 * For local testing: logs the email content.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    public void sendEmail(String to, String subject, String body) {
        // In production: use JavaMailSender or call notification API
        log.info("========== EMAIL ==========");
        log.info("To:      {}", to);
        log.info("Subject: {}", subject);
        log.info("Body:    {}", body);
        log.info("===========================");
    }
}
