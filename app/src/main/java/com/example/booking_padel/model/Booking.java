package com.example.booking_padel.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Firestore POJO model representing a court booking.
 */
public class Booking {
    private String id;
    private String uid;
    private String userEmail;
    private String userName;
    private String type;
    private int court;
    private String date;
    private int start;
    private int hours;
    private List<String> extras = new ArrayList<>();
    private String pay;
    private long total;
    private String code;
    private long createdAt;

    public Booking() {
    }

    public Booking(String id, String uid, String userEmail, String userName, String type,
                   int court, String date, int start, int hours, List<String> extras,
                   String pay, long total, String code, long createdAt) {
        this.id = id;
        this.uid = uid;
        this.userEmail = userEmail;
        this.userName = userName;
        this.type = type;
        this.court = court;
        this.date = date;
        this.start = start;
        this.hours = hours;
        this.extras = extras != null ? new ArrayList<>(extras) : new ArrayList<>();
        this.pay = pay;
        this.total = total;
        this.code = code;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getCourt() {
        return court;
    }

    public void setCourt(int court) {
        this.court = court;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public int getStart() {
        return start;
    }

    public void setStart(int start) {
        this.start = start;
    }

    public int getHours() {
        return hours;
    }

    public void setHours(int hours) {
        this.hours = hours;
    }

    public List<String> getExtras() {
        if (extras == null) {
            extras = new ArrayList<>();
        }
        return extras;
    }

    public void setExtras(List<String> extras) {
        this.extras = extras != null ? new ArrayList<>(extras) : new ArrayList<>();
    }

    public String getPay() {
        return pay;
    }

    public void setPay(String pay) {
        this.pay = pay;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Booking booking = (Booking) o;
        return court == booking.court &&
                start == booking.start &&
                hours == booking.hours &&
                total == booking.total &&
                createdAt == booking.createdAt &&
                Objects.equals(id, booking.id) &&
                Objects.equals(uid, booking.uid) &&
                Objects.equals(userEmail, booking.userEmail) &&
                Objects.equals(userName, booking.userName) &&
                Objects.equals(type, booking.type) &&
                Objects.equals(date, booking.date) &&
                Objects.equals(extras, booking.extras) &&
                Objects.equals(pay, booking.pay) &&
                Objects.equals(code, booking.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, uid, userEmail, userName, type, court, date, start, hours, extras, pay, total, code, createdAt);
    }

    @Override
    public String toString() {
        return "Booking{" +
                "id='" + id + '\'' +
                ", uid='" + uid + '\'' +
                ", userEmail='" + userEmail + '\'' +
                ", userName='" + userName + '\'' +
                ", type='" + type + '\'' +
                ", court=" + court +
                ", date='" + date + '\'' +
                ", start=" + start +
                ", hours=" + hours +
                ", extras=" + extras +
                ", pay='" + pay + '\'' +
                ", total=" + total +
                ", code='" + code + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
