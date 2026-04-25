package com.example.calendarfamely;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.module.AppGlideModule;
import com.firebase.ui.storage.images.FirebaseImageLoader;
import com.google.firebase.storage.StorageReference;

import java.io.InputStream;

@GlideModule
public final class MyAppGlideModule extends AppGlideModule {

    // --- ГЛАВНОЕ ИСПРАВЛЕНИЕ ЗАВИСАНИЯ ---
    @Override
    public void applyOptions(@NonNull Context context, @NonNull GlideBuilder builder) {
        // Устанавливаем уровень логов на ERROR.
        // Это запрещает Glide писать в консоль гигантские тексты ошибок,
        // из-за которых зависает интерфейс твоего телефона.
        builder.setLogLevel(Log.ERROR);
    }

    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide, @NonNull Registry registry) {
        // Поддержка загрузки напрямую из Firebase Storage
        registry.append(StorageReference.class, InputStream.class, new FirebaseImageLoader.Factory());
    }

    @Override
    public boolean isManifestParsingEnabled() {
        return false;
    }
}