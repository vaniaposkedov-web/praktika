package com.example.calendarfamely.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
// Обратите внимание: используем AndroidX версию ExifInterface для совместимости
import androidx.exifinterface.media.ExifInterface;
import android.net.Uri;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ImageUtils {

    private static final String TAG = "ImageUtils";
    // Максимальный размер стороны (например, 1280px).
    // Этого достаточно для качественного просмотра на телефоне.
    private static final int MAX_DIMENSION = 1280;
    // Качество сжатия JPEG (0-100). 75 — отличный баланс веса и качества.
    private static final int COMPRESSION_QUALITY = 75;

    /**
     * Сжимает изображение по Uri и возвращает массив байтов для отправки в Firebase.
     */
    public static byte[] getCompressedImageBytes(Context context, Uri imageUri) throws IOException {

        // 1. Получаем размеры изображения (без загрузки в память)
        InputStream inputForSize = context.getContentResolver().openInputStream(imageUri);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeStream(inputForSize, null, options);
        if (inputForSize != null) inputForSize.close();

        // 2. Вычисляем коэффициент уменьшения (inSampleSize)
        options.inSampleSize = calculateInSampleSize(options, MAX_DIMENSION, MAX_DIMENSION);
        options.inJustDecodeBounds = false;

        // 3. Загружаем уменьшенное изображение в память
        InputStream inputForDecode = context.getContentResolver().openInputStream(imageUri);
        Bitmap scaledBitmap = BitmapFactory.decodeStream(inputForDecode, null, options);
        if (inputForDecode != null) inputForDecode.close();

        if (scaledBitmap == null) {
            throw new IOException("Не удалось декодировать изображение");
        }

        // 4. Проверяем поворот (EXIF) и поворачиваем если нужно
        Bitmap rotatedBitmap = rotateImageIfRequired(context, scaledBitmap, imageUri);

        // 5. Сжимаем в JPEG массив байтов
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, COMPRESSION_QUALITY, outputStream);

        // Освобождаем память (Bitmap может быть большим)
        if (rotatedBitmap != scaledBitmap) {
            scaledBitmap.recycle();
        }
        rotatedBitmap.recycle();

        return outputStream.toByteArray();
    }

    // Вычисляет, во сколько раз нужно уменьшить картинку при загрузке
    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            // Увеличиваем inSampleSize по степеням двойки, пока размеры больше требуемых
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    // Поворачивает изображение на основе данных EXIF (актуально для фото с камеры Samsung/Xiaomi и др.)
    private static Bitmap rotateImageIfRequired(Context context, Bitmap img, Uri selectedImage) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(selectedImage);
        ExifInterface ei;
        if (input != null) {
            ei = new ExifInterface(input);
            int orientation = ei.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            input.close();

            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return rotateImage(img, 90);
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return rotateImage(img, 180);
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return rotateImage(img, 270);
                default:
                    return img;
            }
        }
        return img;
    }

    private static Bitmap rotateImage(Bitmap img, int degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree);
        Bitmap rotatedImg = Bitmap.createBitmap(img, 0, 0, img.getWidth(), img.getHeight(), matrix, true);
        // Если createBitmap вернул тот же объект (поворот не требовался), не удаляем его
        if (rotatedImg != img) {
            img.recycle();
        }
        return rotatedImg;
    }
}