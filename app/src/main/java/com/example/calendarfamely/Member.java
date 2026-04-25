package com.example.calendarfamely;

public class Member {
    String id;
    String name;
    String avatarUrl;
    String role; // Добавлено поле роли
    boolean isSelected;

    public Member() {}

    public Member(String id, String name, String avatarUrl, String role) {
        this.id = id;
        this.name = name;
        this.avatarUrl = avatarUrl;
        this.role = role;
        this.isSelected = false;
    }

    // Геттеры и сеттеры
    public String getId() { return id; }
    public String getName() { return name; }
    public String getAvatarUrl() { return avatarUrl; }
    public String getRole() { return role; }
    public boolean isSelected() { return isSelected; }
    public void setSelected(boolean selected) { isSelected = selected; }
}