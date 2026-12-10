package com.hireflow.service.impl;

import com.hireflow.config.AppProperties;
import com.hireflow.domain.Job;
import com.hireflow.domain.JobStatus;
import com.hireflow.domain.NotificationType;
import com.hireflow.repository.JobRepository;
import com.hireflow.service.NotificationService;
import com.hireflow.service.ReminderService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReminderServiceImpl implements ReminderService {

    private final JobRepository jobRepository;
    private final NotificationService notifications;
    private final AppProperties props;
    private final Clock clock;

    @Override
    @Transactional
    public int sendJobClosingReminders() {
        LocalDate today = LocalDate.now(clock);
        LocalDate horizon = today.plusDays(props.getReminders().getJobClosingDays());
        int created = 0;
        for (Job job : jobRepository.findByStatusAndClosingDateBetween(JobStatus.PUBLISHED, today, horizon)) {
            long days = ChronoUnit.DAYS.between(today, job.getClosingDate());
            String when = days == 0 ? "today" : days == 1 ? "tomorrow" : "in " + days + " days";
            // one reminder per job and closing date
            String key = "JOB_CLOSING:" + job.getId() + ":" + job.getClosingDate();
            notifications.notifyUser(job.getRecruiter().getId(), NotificationType.JOB_CLOSING, "Job closing soon",
                    "\"" + job.getTitle() + "\" closes " + when + " (" + job.getClosingDate() + ")",
                    "/app/jobs/" + job.getId(), "JOB", job.getId(), key);
            created++;
        }
        return created;
    }
}
