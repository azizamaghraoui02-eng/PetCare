package com.example.petcare.util;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Copies a gallery image into the app's private internal storage
 * (filesDir/pet_photos). The app keeps only its own copy, so the photo still
 * works if the user deletes the original from the gallery.
 */
public final class PhotoUtils {

    private PhotoUtils() {
    }

    public static String copyToInternalStorage(Context context, Uri uri) {
        File directory = new File(context.getFilesDir(), "pet_photos");
        if (!directory.exists() && !directory.mkdirs()) {
            return null;
        }
        File destination = new File(directory, "pet_" + System.currentTimeMillis() + ".jpg");
        try (InputStream input = context.getContentResolver().openInputStream(uri);
             FileOutputStream output = new FileOutputStream(destination)) {
            if (input == null) {
                destination.delete();
                return null;
            }
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return destination.getAbsolutePath();
        } catch (IOException | SecurityException e) {
            destination.delete();
            return null;
        }
    }

    public static void delete(String path) {
        if (path != null) {
            //noinspection ResultOfMethodCallIgnored
            new File(path).delete();
        }
    }
}
