package com.example.calendarfamely;

public class Notification {
    private String id;
    private String title;
    private String message;
    private String time;
    private String type; // "family" или "group" (из базы данных)

    // Новое поле для логики отображения: "invitation" (входящее) или "declined_response" (ответ на мое)
    private String notificationType = "invitation";

    private boolean isRead = false;

    // Поля данных
    private String familyId;
    private String inviterId;
    private String groupId;
    private String groupName;

    // Конструктор для семейных приглашений
    public Notification(String id, String title, String message, String time, String familyId, String inviterId) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.time = time;
        this.familyId = familyId;
        this.inviterId = inviterId;
        this.type = "family";
        this.notificationType = "invitation";
    }

    // Конструктор для групповых приглашений
    public Notification(String id, String title, String message, String time, String groupId, String groupName, String inviterId) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.time = time;
        this.groupId = groupId;
        this.groupName = groupName;
        this.inviterId = inviterId;
        this.type = "group";
        this.notificationType = "invitation";
    }

    // Конструктор для ОТКЛОНЕННЫХ уведомлений (Ответ пользователю)
    public Notification(String id, String title, String message, String time) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.time = time;
        this.notificationType = "declined_response";
    }

    // Геттеры
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getTime() { return time; }
    public String getType() { return type; }
    public String getNotificationType() { return notificationType; }
    public boolean isRead() { return isRead; }
    public String getFamilyId() { return familyId; }
    public String getInviterId() { return inviterId; }
    public String getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }

    // Сеттеры
    public void setRead(boolean read) { isRead = read; }
    public void setNotificationType(String notificationType) { this.notificationType = notificationType; }
}