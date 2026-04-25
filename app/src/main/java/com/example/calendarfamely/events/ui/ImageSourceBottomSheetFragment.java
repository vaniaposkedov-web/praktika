package com.example.calendarfamely.events.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.example.calendarfamely.R;

public class ImageSourceBottomSheetFragment extends BottomSheetDialogFragment {

    public interface ImageSourceListener {
        void onCameraSelected();
        void onGallerySelected();
    }

    private ImageSourceListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (getParentFragment() instanceof ImageSourceListener) {
            mListener = (ImageSourceListener) getParentFragment();
        } else {
            throw new RuntimeException(context.toString()
                    + " must implement ImageSourceListener");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_image_source, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.option_camera).setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onCameraSelected();
            }
            dismiss();
        });

        view.findViewById(R.id.option_gallery).setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onGallerySelected();
            }
            dismiss();
        });

        // ✨✨✨ ЛОГИКА ДЛЯ НОВОЙ КНОПКИ ЗАКРЫТИЯ ✨✨✨
        // Старая кнопка "Отмена" удалена
        view.findViewById(R.id.close_button).setOnClickListener(v -> {
            dismiss();
        });
    }
}