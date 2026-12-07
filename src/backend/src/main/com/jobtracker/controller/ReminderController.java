package com.jobtracker.controller;

import com.jobtracker.dto.RemindersResponse;
import com.jobtracker.service.JobApplicationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final JobApplicationService service;

    public ReminderController(JobApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public RemindersResponse getReminders() {
        return service.getReminders();
    }
}
