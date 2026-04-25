package com.example.calendarfamely.Daily.ui.fragments.deletion;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

// Заглушка для фрагмента удаления содержимого.
public class DeleteContentFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Здесь должен быть ваш layout для удаления содержимого (например, recyclerview задач)
        // Для временной заглушки просто вернем пустой TextView
        TextView textView = new TextView(getContext());
        textView.setText("Delete Content View is not implemented yet.");
        return textView;
    }
}