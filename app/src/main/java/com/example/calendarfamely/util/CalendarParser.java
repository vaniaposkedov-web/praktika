package com.example.calendarfamely.util;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class CalendarParser {

    /**
     * Читает файл JSON из папки assets и возвращает карту дат в формате "yyyy-MM-dd" с их типами.
     * Поддерживает два формата JSON:
     * 1. Массив объектов с ключом "date" и "type" (для производственного календаря).
     * 2. Массив объектов с ключами "start_date", "end_date" и "type" (для учебного календаря).
     */
    public static Map<String, String> getDateTypesFromAsset(Context context, String fileName) {
        Map<String, String> dateTypes = new HashMap<>();
        try {
            // Чтение файла из assets
            InputStream is = context.getAssets().open(fileName);
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            String json = new String(buffer, StandardCharsets.UTF_8);
            JSONArray jsonArray = new JSONArray(json);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                String type = obj.getString("type");

                // Обработка формата с одной датой
                if (obj.has("date")) {
                    dateTypes.put(obj.getString("date"), type);
                }
                // Обработка формата с диапазоном дат
                else if (obj.has("start_date") && obj.has("end_date")) {
                    LocalDate startDate = LocalDate.parse(obj.getString("start_date"), formatter);
                    LocalDate endDate = LocalDate.parse(obj.getString("end_date"), formatter);
                    LocalDate currentDate = startDate;
                    while (!currentDate.isAfter(endDate)) {
                        dateTypes.put(currentDate.format(formatter), type);
                        currentDate = currentDate.plusDays(1);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace(); // В реальном проекте лучше использовать логгирование
        }
        return dateTypes;
    }
}