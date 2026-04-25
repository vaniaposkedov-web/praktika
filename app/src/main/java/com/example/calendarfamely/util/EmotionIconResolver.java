package com.example.calendarfamely.util;

import androidx.annotation.DrawableRes;

import com.example.calendarfamely.R;

public final class EmotionIconResolver {

    private EmotionIconResolver() {
    }

    @DrawableRes
    public static int getIconRes(String emotionId) {
        if (emotionId == null) {
            return R.drawable.emotion_neitral;
        }
        switch (emotionId) {
            case "radost":
                return R.drawable.emotion_radost;
            case "grust":
                return R.drawable.emotion_grust;
            case "gnev":
                return R.drawable.emotion_gnev;
            case "strax":
                return R.drawable.emotion_strax;
            case "neitral":
            default:
                return R.drawable.emotion_neitral;
        }
    }
}
