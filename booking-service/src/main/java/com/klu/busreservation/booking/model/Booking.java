package com.klu.busreservation.booking.model;

import jakarta.persistence.Version;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A passenger's ticket booking for one schedule. Seat numbers are stored as a
 * comma-separated string (e.g. "3,4,5") to keep the schema simple; the
 * service layer converts to/from {@code List<Integer>}.
 */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String pnr;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private Long scheduleId;

    // Snapshot the itinerary at purchase so history survives schedule changes.
    private String source;
    private String destination;
    private String busNumber;
    private String travelDate;
    private String departureTime;
    private String arrivalTime;
    private String refundStatus;

    @Version
    private long version;

    public String getSource() { return source; }
    public void setSource(String value) { this.source = value; }
    public String getDestination() { return destination; }
    public void setDestination(String value) { this.destination = value; }
    public String getBusNumber() { return busNumber; }
    public void setBusNumber(String value) { this.busNumber = value; }
    public String getTravelDate() { return travelDate; }
    public void setTravelDate(String value) { this.travelDate = value; }
    public String getDepartureTime() { return departureTime; }
    public void setDepartureTime(String value) { this.departureTime = value; }
    public String getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(String value) { this.arrivalTime = value; }
    public String getRefundStatus() { return refundStatus; }
    public void setRefundStatus(String value) { this.refundStatus = value; }


    @Column(name = "seat_numbers", nullable = false)
    private String seatNumbersCsv;

    @Column(nullable = false)
    private String passengerName;

    @Column(nullable = false)
    private Integer passengerAge;

    @Column(nullable = false)
    private String passengerGender;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalFare;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public List<Integer> getSeatNumbers() {
        if (seatNumbersCsv == null || seatNumbersCsv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(seatNumbersCsv.split(","))
                .map(String::trim)
                .map(Integer::valueOf)
                .toList();
    }

    public void setSeatNumbers(List<Integer> seats) {
        this.seatNumbersCsv = seats.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public String getSeatNumbersCsv() {
        return seatNumbersCsv;
    }

    public void setSeatNumbersCsv(String seatNumbersCsv) {
        this.seatNumbersCsv = seatNumbersCsv;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public void setPassengerName(String passengerName) {
        this.passengerName = passengerName;
    }

    public Integer getPassengerAge() {
        return passengerAge;
    }

    public void setPassengerAge(Integer passengerAge) {
        this.passengerAge = passengerAge;
    }

    public String getPassengerGender() {
        return passengerGender;
    }

    public void setPassengerGender(String passengerGender) {
        this.passengerGender = passengerGender;
    }

    public BigDecimal getTotalFare() {
        return totalFare;
    }

    public void setTotalFare(BigDecimal totalFare) {
        this.totalFare = totalFare;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
