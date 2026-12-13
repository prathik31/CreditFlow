package com.creditflow.remainder_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ReminderSchedulerService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ReminderSchedulerService.class);
    private final ReminderService reminderService;

    public ReminderSchedulerService(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(fixedDelay = 30000, initialDelay = 10000)
    public void scheduledProcessing() {
        LOGGER.debug("Starting reminder processing cycle");
        reminderService.processCycle();
    }
}
