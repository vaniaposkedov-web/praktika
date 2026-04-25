package com.example.calendarfamely;

import android.content.Context;
import androidx.core.content.ContextCompat;
import java.util.LinkedHashMap;
import java.util.Map;

public class RoleUtils {

    // Используем LinkedHashMap, чтобы сохранить порядок ролей в UI
    private static final Map<String, Integer> adultRoleColorMap = new LinkedHashMap<>();
    private static final Map<String, Integer> childRoleColorMap = new LinkedHashMap<>();

    static {
        // --- РОЛИ ДЛЯ ВЗРОСЛЫХ ---
        adultRoleColorMap.put("Папа", R.color.role_dad_blue);
        adultRoleColorMap.put("Мама", R.color.role_mom_pink);
        adultRoleColorMap.put("Бабушка", R.color.role_grandma_orange);
        adultRoleColorMap.put("Дедушка", R.color.role_grandpa_brown);
        adultRoleColorMap.put("Тетя", R.color.role_senior_purple); // Используем существующие цвета
        adultRoleColorMap.put("Дядя", R.color.role_junior_red);   // Используем существующие цвета
        adultRoleColorMap.put("Друг семьи", R.color.role_other_gray);


        // --- РОЛИ ДЛЯ ДЕТЕЙ ---
        childRoleColorMap.put("Сын", R.color.role_son_green);
        childRoleColorMap.put("Дочь", R.color.role_daughter_yellow);
        childRoleColorMap.put("Старший", R.color.role_senior_purple);
        childRoleColorMap.put("Средний", R.color.role_grandpa_brown); // Используем существующие цвета
        childRoleColorMap.put("Младший", R.color.role_junior_red);
        childRoleColorMap.put("Дите", R.color.role_other_gray);
    }

    /**
     * Возвращает Map (String -> R.color) ролей для ВЗРОСЛЫХ.
     */
    public static Map<String, Integer> getAdultRoles() {
        return adultRoleColorMap;
    }

    /**
     * Возвращает Map (String -> R.color) ролей для ДЕТЕЙ.
     */
    public static Map<String, Integer> getChildRoles() {
        return childRoleColorMap;
    }

    /**
     * Возвращает ID цвета (R.color...) для конкретной роли.
     * Ищет в обоих списках. Возвращает 0, если роль не найдена.
     */
    public static int getColorResIdForRole(String role) {
        if (role == null) {
            return 0; // Нет цвета
        }

        // Сначала ищем в ролях взрослых
        if (adultRoleColorMap.containsKey(role)) {
            return adultRoleColorMap.get(role);
        }

        // Если не нашли, ищем в ролях детей
        if (childRoleColorMap.containsKey(role)) {
            return childRoleColorMap.get(role);
        }

        return 0; // Роль не найдена ни в одном списке
    }

    /**
     * Возвращает готовый (int) цвет (ContextCompat.getColor) для роли.
     * Возвращает 0, если роль не найдена.
     */
    public static int getParsedColorForRole(Context context, String role) {
        int resId = getColorResIdForRole(role);
        if (resId == 0) {
            // Если роли нет, вернем стандартный "серый" цвет
            return ContextCompat.getColor(context, R.color.role_other_gray);
        }
        return ContextCompat.getColor(context, resId);
    }
}