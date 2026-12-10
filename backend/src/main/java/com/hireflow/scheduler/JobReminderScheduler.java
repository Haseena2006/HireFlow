package com.hireflow.scheduler;

import com.hireflow.service.ReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobReminderScheduler {

    private final ReminderService reminderService;

    /** Runs shortly after start-up and then every six hours. Reminders are de-duplicated per job. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 6 * 60 * 60 * 1000L)
    public void run() {
        try {
            int n = reminderService.sendJobClosingReminders();
            log.debug("Job closing reminders processed: {}", n);
        } catch (RuntimeException e) {
            log.warn("Job closing reminder run failed: {}", e.getMessage());
        }
    }
}
