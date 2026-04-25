package com.example.calendarfamely; // Ваш пакет

import com.google.firebase.Timestamp;

public class Ticket {
    private String id;
    private String uid;
    private String email;
    private String username;
    private String message;
    private String status; // "new", "in_progress", "done"
    private Timestamp timestamp;
    private int words_count;

    public Ticket() {} // Пустой конструктор для Firebase

    // Геттеры и сеттеры
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUid() { return uid; }
    public String getEmail() { return email; }
    public String getUsername() { return username; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public Timestamp getTimestamp() { return timestamp; }
}