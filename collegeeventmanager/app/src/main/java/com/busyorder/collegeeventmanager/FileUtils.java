package com.busyorder.collegeeventmanager;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.*;

public class FileUtils {

    /**
     * ✅ Returns display name of a picked file or image Uri.
     */
    public static String getFileNameFromUri(Context context, Uri uri) {
        String result = null;

        // Try reading from content resolver first
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Fallback: parse from URI path
        if (result == null) {
            result = uri.getLastPathSegment();
            if (result != null && result.contains("/")) {
                result = result.substring(result.lastIndexOf('/') + 1);
            }
        }

        // Final fallback
        if (result == null) result = "unknown_file";
        return result;
    }

    /**
     * ✅ Copies Uri content to app's internal "filesDir/folderName/" and returns absolute path.
     */
    public static String copyUriToAppStorage(Context context, Uri uri, String folderName) {
        try {
            String fileName = getFileNameFromUri(context, uri);
            if (fileName == null) fileName = "file_" + System.currentTimeMillis();

            File targetDir = new File(context.getFilesDir(), folderName);
            if (!targetDir.exists()) targetDir.mkdirs();

            File destFile = new File(targetDir, fileName);

            try (InputStream in = context.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(destFile)) {
                if (in == null) return null;
                byte[] buffer = new byte[4096];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
            }

            return destFile.getAbsolutePath();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * ✅ Get file extension from Uri or filename (optional helper).
     */
    public static String getFileExtension(Context context, Uri uri) {
        String extension = null;

        // Try from mime type
        if (uri.getScheme().equals(ContentResolver.SCHEME_CONTENT)) {
            final MimeTypeMap mime = MimeTypeMap.getSingleton();
            extension = mime.getExtensionFromMimeType(context.getContentResolver().getType(uri));
        } else {
            extension = MimeTypeMap.getFileExtensionFromUrl(Uri.fromFile(new File(uri.getPath())).toString());
        }

        return extension == null ? "" : extension;
    }
}
