package com.leave.portal.app.leaveportalapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Checks employee leave balance.
 * In production: queries Oracle DB or calls HR microservice.
 * For local testing: returns hardcoded values.
 */
@Service
public class LeaveBalanceService {

    private static final Logger log = LoggerFactory.getLogger(LeaveBalanceService.class);

    public int getBalance(String employeeId, String leaveType) {
        // Stub: return 10 days for all employees
        // In production: query your DB or call HR API
        log.info("Fetching leave balance for employee={}, type={}", employeeId, leaveType);
        return 10;
    }
}
