package com.example.calendarfamely;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFirebaseMsgService";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        // 1. Получаем ВСЕ данные
        Map<String, String> data = remoteMessage.getData();

        // 2. Логируем для отладки (чтобы видеть в Logcat, что именно приходит)
        Log.d(TAG, "From: " + remoteMessage.getFrom());
        if (data.size() > 0) {
            Log.d(TAG, "Message data payload: " + data);
        }

        // 3. Отображаем уведомление
        if (remoteMessage.getNotification() != null) {
            // Если уведомление пришло с готовым визуальным блоком (notification payload)
            sendNotification(
                    remoteMessage.getNotification().getTitle(),
                    remoteMessage.getNotification().getBody(),
                    data
            );
        } else if (data.size() > 0) {
            // === ИСПРАВЛЕНИЕ ЗДЕСЬ ===
            // Fallback, если пришла только data (Data Message)

            String groupId = data.get("groupId");
            String groupName = data.get("groupName");

            // Пытаемся найти заголовок и текст внутри data (сервер может их слать там)
            String title = data.get("title");
            String body = data.get("body");
            if (body == null) body = data.get("message"); // иногда шлют как message

            if (title != null && body != null) {
                // Если в data есть заголовок и текст -> показываем их
                sendNotification(title, body, data);
            } else if (groupId != null) {
                // Старая логика: если есть ID группы, но нет заголовка -> формируем сами
                sendNotification("Обновление расписания", "Расписание группы " + (groupName != null ? groupName : "") + " обновлено", data);
            } else {
                // Если пришли данные, но мы не поняли, что это -> выводим дефолтное
                // Это спасет напоминания, если они приходят в нестандартном формате
                sendNotification("Календарь", "Новое событие", data);
            }
        }
    }

    @Override
    public void onNewToken(@NonNull String token) {
        sendRegistrationToServer(token);
    }

    private void sendRegistrationToServer(String token) {
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            FirebaseFirestore.getInstance().collection("users_family")
                    .document(FirebaseAuth.getInstance().getCurrentUser().getUid())
                    .update("fcmToken", token)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Токен обновлен"))
                    .addOnFailureListener(e -> Log.e(TAG, "Ошибка обновления токена", e));
        }
    }

    private void sendNotification(String title, String messageBody, Map<String, String> data) {
        String channelId = "schedule_updates";
        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        String groupId = data.get("groupId");
        String targetTabStr = data.get("target_tab"); // Читаем номер таба (0, 1 или 2)

        // Попробуем определить, является ли это напоминанием
        String type = data.get("type");

        // ===============================================
        // ЛОГИКА НАВИГАЦИИ (МАРШРУТИЗАЦИЯ)
        // ===============================================
        Intent intent;

        if (groupId != null && !groupId.isEmpty()) {
            // 1. Если есть groupId -> идем в активность группы
            intent = new Intent(this, GroupCalendarActivity.class);
            intent.putExtra("GROUP_ID", groupId);
            Log.d(TAG, "Уведомление ведет на GroupCalendarActivity с ID: " + groupId);
        } else {
            // 2. Если groupId нет (например, личное напоминание) -> идем в MainActivity
            intent = new Intent(this, MainActivity.class);

            // Если это напоминание о событии, логично открыть календарь (таб 0)
            if ("event_reminder".equals(type) && targetTabStr == null) {
                targetTabStr = "0";
            }

            // Если указан target_tab (например, "0" для календаря), передаем его
            if (targetTabStr != null) {
                try {
                    int tabIndex = Integer.parseInt(targetTabStr);
                    intent.putExtra("TARGET_TAB_INDEX", tabIndex);
                    Log.d(TAG, "Уведомление ведет на MainActivity, таб: " + tabIndex);
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Ошибка парсинга target_tab", e);
                }
            }
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        // ===============================================

        int smallIconResId = R.drawable.heart_icon;
        int notificationColor = ContextCompat.getColor(this, R.color.tab_color_profile);

        NotificationCompat.Builder notificationBuilder =
                new NotificationCompat.Builder(this, channelId)
                        .setSmallIcon(smallIconResId)
                        .setContentTitle(title)
                        .setContentText(messageBody)
                        .setAutoCancel(true)
                        .setSound(defaultSoundUri)
                        .setContentIntent(pendingIntent)
                        .setColor(notificationColor)
                        .setPriority(NotificationCompat.PRIORITY_HIGH); // Важно для напоминаний!

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId,
                    "Уведомления Calendar Family", // Общее название канала
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Расписание, задачи и утренние сводки");
            channel.enableLights(true);
            channel.setLightColor(notificationColor);
            channel.enableVibration(true); // Включаем вибрацию для канала
            notificationManager.createNotificationChannel(channel);
        }

        int notificationId = (int) System.currentTimeMillis();
        notificationManager.notify(notificationId, notificationBuilder.build());
    }

    private Bitmap drawableToBitmap(Drawable drawable) {
        if (drawable == null) return null;
        if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
            return ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
        }
        int width = drawable.getIntrinsicWidth() > 0 ? drawable.getIntrinsicWidth() : 1;
        int height = drawable.getIntrinsicHeight() > 0 ? drawable.getIntrinsicHeight() : 1;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
        return bitmap;
    }
}