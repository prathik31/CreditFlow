package com.creditflow.remainder_service.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.creditflow.remainder_service.dto.OverdueInvoiceResponse;
import com.creditflow.remainder_service.dto.ReminderResponse;
import com.creditflow.remainder_service.enums.ReminderStatus;
import com.creditflow.remainder_service.service.ReminderService;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {
    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public List<ReminderResponse> getAll() {
        return reminderService.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReminderResponse> getById(@PathVariable Long id) {
        ReminderResponse response = reminderService.getById(id);
        return response == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(response);
    }

    @GetMapping("/invoice/{invoiceId}")
    public List<ReminderResponse> getByInvoice(@PathVariable Long invoiceId) {
        return reminderService.getByInvoice(invoiceId);
    }

    @GetMapping("/customer/{customerId}")
    public List<ReminderResponse> getByCustomer(@PathVariable Long customerId) {
        return reminderService.getByCustomer(customerId);
    }

    @GetMapping("/pending")
    public List<ReminderResponse> getPending() {
        return reminderService.getByStatus(ReminderStatus.PENDING);
    }

    @GetMapping("/failed")
    public List<ReminderResponse> getFailed() {
        return reminderService.getByStatus(ReminderStatus.FAILED);
    }

    @GetMapping("/overdue-invoices")
    public List<OverdueInvoiceResponse> getOverdueInvoices() {
        return reminderService.getOverdueInvoices();
    }

    @PostMapping("/process")
    public ResponseEntity<Map<String, String>> processNow() {
        reminderService.processCycle();
        return ResponseEntity.ok(Map.of("message", "Reminder processing cycle completed"));
    }
}
