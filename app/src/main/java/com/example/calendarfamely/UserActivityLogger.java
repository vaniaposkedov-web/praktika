package com.example.calendarfamely;

import android.util.Log;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class UserActivityLogger {

    private static final String TAG = "UserActivityLogger";
    private static final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public static final String LOG_TYPE_CALENDAR = "calendar";
    public static final String LOG_TYPE_DAILY = "daily";
    public static final String LOG_TYPE_MOOD = "mood";
    // ▼▼▼ НОВАЯ КОНСТАНТА ▼▼▼
    public static final String LOG_TYPE_WISH = "wish";
    // ▲▲▲

    // Старый метод (совместимость)
    public static void logActivity(String userId, String logType, String description) {
        logEventActivity(userId, logType, description, null, 0, null);
    }

    // Метод для создания события
    public static void logEventActivity(String userId, String logType, String description, String eventDate, int eventColor, String eventId) {
        logFullActivity(userId, logType, description, eventDate, eventColor, null, eventId);
    }

    /**
     * Обновляет СУЩЕСТВУЮЩИЙ лог, добавляя только фото.
     */
    public static void attachPhotoToEventLog(String userId, String eventId, String imageUrl) {
        if (userId == null || eventId == null) return;

        db.collection("users_family").document(userId)
                .collection("activity_log")
                .whereEqualTo("eventId", eventId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        for (QueryDocumentSnapshot doc : querySnapshot) {
                            doc.getReference().update(
                                    "imageUrl", imageUrl
                            ).addOnSuccessListener(aVoid -> Log.d(TAG, "Лог обновлен фото!"));
                        }
                    } else {
                        logFullActivity(userId, LOG_TYPE_CALENDAR, "Фото к событию", null, 0, imageUrl, eventId);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Ошибка поиска лога для обновления", e));
    }

    public static void logPhotoActivity(String userId, String description, String imageUrl) {
        logFullActivity(userId, LOG_TYPE_CALENDAR, description, null, 0, imageUrl, null);
    }

    private static void logFullActivity(String userId, String logType, String description, String eventDate, int eventColor, String imageUrl, String eventId) {
        if (userId == null || userId.isEmpty()) return;

        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("logType", logType);
        logEntry.put("description", description);
        logEntry.put("timestamp", FieldValue.serverTimestamp());

        if (eventDate != null) logEntry.put("eventDate", eventDate);
        if (eventColor != 0) logEntry.put("eventColor", eventColor);
        if (imageUrl != null) logEntry.put("imageUrl", imageUrl);
        if (eventId != null) logEntry.put("eventId", eventId);

        db.collection("users_family").document(userId)
                .collection("activity_log")
                .add(logEntry)
                .addOnFailureListener(e -> Log.e(TAG, "Error writing log", e));
    }
}