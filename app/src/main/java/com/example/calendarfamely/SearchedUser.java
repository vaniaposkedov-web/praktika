package com.example.calendarfamely;

public class SearchedUser {
    // Данные из телефонной книги
    private String contactName;
    private String contactPhone;

    // Данные из Firebase (если пользователь найден)
    private boolean isRegistered;
    private String userId;
    private String registeredName;
    private String photoUrl; // Base64 строка аватара
    private boolean isAlreadyMember;

    public SearchedUser(String contactName, String contactPhone) {
        this.contactName = contactName;
        this.contactPhone = contactPhone;
        this.isRegistered = false; // По умолчанию считаем, что его нет в приложении
        this.isAlreadyMember = false;
    }

    // Геттеры и сеттеры
    public String getDisplayName() {
        // Показываем имя из профиля, если оно есть, иначе - имя из контактов
        return isRegistered && registeredName != null && !registeredName.isEmpty() ? registeredName : contactName;
    }

    // ================== ДОБАВЛЕННЫЙ МЕТОД ==================
    public String getDisplayPhone() {
        return contactPhone;
    }
    // ======================================================

    public boolean isRegistered() {
        return isRegistered;
    }

    public void setRegistered(boolean registered) {
        isRegistered = registered;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getRegisteredName() {
        return registeredName;
    }

    public void setRegisteredName(String registeredName) {
        this.registeredName = registeredName;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public boolean isAlreadyMember() {
        return isAlreadyMember;
    }

    public void setAlreadyMember(boolean alreadyMember) {
        isAlreadyMember = alreadyMember;
    }
}