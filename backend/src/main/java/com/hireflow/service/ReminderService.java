package com.hireflow.service;

public interface ReminderService {
    /** Notifies recruiters about published jobs closing soon. Returns the number of notifications created. */
    int sendJobClosingReminders();
}
