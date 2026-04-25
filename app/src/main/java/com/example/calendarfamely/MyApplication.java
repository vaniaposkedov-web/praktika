package com.example.calendarfamely;

import android.app.Application;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MyApplication extends Application {
    private static final String TAG = "MyApplication";
    public static boolean USE_MOCK_DATA = false;

    public SharedViewModel sharedViewModel;

    private FirebaseAuth.AuthStateListener authStateListener;

    @Override
    public void onCreate() {
        super.onCreate();

        if (checkGooglePlayServices()) {
            FirebaseApp.initializeApp(this);
            Log.d(TAG, "Firebase initialized successfully");

            sharedViewModel = new SharedViewModel();

            setupAuthStateListener();
            FirebaseAuth.getInstance().addAuthStateListener(authStateListener);

        } else {
            USE_MOCK_DATA = true;
            Log.e(TAG, "Firebase initialization skipped due to missing GMS, using mock data");
            Toast.makeText(this, "GMS недоступны, использую локальные данные для теста", Toast.LENGTH_LONG).show();
        }
    }

    private void setupAuthStateListener() {
        authStateListener = new FirebaseAuth.AuthStateListener() {
            @Override
            public void onAuthStateChanged(@NonNull FirebaseAuth firebaseAuth) {
                FirebaseUser user = firebaseAuth.getCurrentUser();
                if (user != null) {
                    // Пользователь вошел в систему. Запускаем принудительную перезагрузку данных.
                    Log.d(TAG, "AuthStateListener: User is signed in (" + user.getUid() + "). Forcing data refresh.");
                    // ▼▼▼ ИЗМЕНЕНИЕ: Вызываем существующий метод forceRefreshDailyData() ▼▼▼
                    sharedViewModel.forceRefreshDailyData();
                    // ▲▲▲ КОНЕЦ ИЗМЕНЕНИЯ ▲▲▲
                } else {
                    // Пользователь вышел из системы.
                    Log.d(TAG, "AuthStateListener: User is signed out. Resetting ViewModel state.");
                    sharedViewModel.resetDailyPlannerState();
                }
            }
        };
    }

    private boolean checkGooglePlayServices() {
        GoogleApiAvailability googleAPI = GoogleApiAvailability.getInstance();
        int result = googleAPI.isGooglePlayServicesAvailable(this);
        if (result != ConnectionResult.SUCCESS) {
            Toast.makeText(this, "Google Play Services недоступны. Firebase не будет работать.", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }
}