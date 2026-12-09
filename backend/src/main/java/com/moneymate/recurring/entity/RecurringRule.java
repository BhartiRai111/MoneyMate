package com.moneymate.recurring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "recurring_rules")
public class RecurringRule {

    public static final String AUTO_ADD = "AUTO_ADD";
    public static final String REMIND_ONLY = "REMIND_ONLY";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(nullable = false, length = 20)
    private String type;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 20)
    private String mode;

    @Column(nullable = false, length = 10)
    private String frequency;

    @Column(name = "interval_count", nullable = false)
    private short intervalCount = 1;

    @Column(name = "day_of_month")
    private Short dayOfMonth;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "next_run_date", nullable = false)
    private LocalDate nextRunDate;

    @Column(name = "remind_days_before", nullable = false)
    private short remindDaysBefore = 3;

    @Column(name = "last_reminded_for")
    private LocalDate lastRemindedFor;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    /** The day of the month that monthly and yearly rules aim for. */
    public int anchorDay() {
        return dayOfMonth != null ? dayOfMonth : startDate.getDayOfMonth();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public short getIntervalCount() { return intervalCount; }
    public void setIntervalCount(short intervalCount) { this.intervalCount = intervalCount; }
    public Short getDayOfMonth() { return dayOfMonth; }
    public void setDayOfMonth(Short dayOfMonth) { this.dayOfMonth = dayOfMonth; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public LocalDate getNextRunDate() { return nextRunDate; }
    public void setNextRunDate(LocalDate nextRunDate) { this.nextRunDate = nextRunDate; }
    public short getRemindDaysBefore() { return remindDaysBefore; }
    public void setRemindDaysBefore(short remindDaysBefore) { this.remindDaysBefore = remindDaysBefore; }
    public LocalDate getLastRemindedFor() { return lastRemindedFor; }
    public void setLastRemindedFor(LocalDate lastRemindedFor) { this.lastRemindedFor = lastRemindedFor; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
