package com.example.banhang;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class BackupManager {
    private static final String DB_NAME = "banhang_database";
    private static final String TAG = "BackupManager";

    public static boolean backupDatabase(Context context, Uri targetUri) {
        try {
            File dbFile = context.getDatabasePath(DB_NAME);
            if (!dbFile.exists()) {
                Log.e(TAG, "Không tìm thấy file Database gốc.");
                return false;
            }

            // Copy file DB sang vị trí người dùng chọn (targetUri)
            try (FileInputStream fis = new FileInputStream(dbFile);
                 OutputStream os = context.getContentResolver().openOutputStream(targetUri)) {
                
                if (os == null) return false;

                byte[] buffer = new byte[4096]; // Chunk 4KB
                int length;
                while ((length = fis.read(buffer)) > 0) {
                    os.write(buffer, 0, length);
                }
                os.flush();
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Lỗi đọc/ghi khi sao lưu", e);
            return false;
        }
    }

    public static boolean restoreDatabase(Context context, Uri sourceUri) {
        try {
            // Đóng Database đang sử dụng để nhường chỗ
            try {
                AppDatabase.getInstance(context).close();
            } catch (Exception e) {
                Log.e(TAG, "Gặp lỗi khi đóng CSDL hiện tại (không đáng kể)", e);
            }

            File dbFile = context.getDatabasePath(DB_NAME);
            
            // Xóa rác SQLite Write-Ahead Logging (nếu có) để tránh xung đột
            File walFile = context.getDatabasePath(DB_NAME + "-wal");
            File shmFile = context.getDatabasePath(DB_NAME + "-shm");
            if (walFile.exists()) walFile.delete();
            if (shmFile.exists()) shmFile.delete();

            // Ghi đè file DB cũ sang File gốc
            try (InputStream is = context.getContentResolver().openInputStream(sourceUri);
                 FileOutputStream fos = new FileOutputStream(dbFile)) {

                if (is == null) return false;

                byte[] buffer = new byte[4096];
                int length;
                while ((length = is.read(buffer)) > 0) {
                    fos.write(buffer, 0, length);
                }
                fos.flush();
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Lỗi đọc/ghi khi phục hồi", e);
            return false;
        }
    }

    public static boolean autoBackupBeforeRestore(Context context) {
        try {
            File dbFile = context.getDatabasePath(DB_NAME);
            if (!dbFile.exists()) return false;

            File downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
            if (!downloadsDir.exists()) downloadsDir.mkdirs();

            File backupFile = new File(downloadsDir, "truoc_khi_phuc_hoi.db");

            try (FileInputStream fis = new FileInputStream(dbFile);
                 FileOutputStream fos = new FileOutputStream(backupFile)) {

                byte[] buffer = new byte[4096];
                int length;
                while ((length = fis.read(buffer)) > 0) {
                    fos.write(buffer, 0, length);
                }
                fos.flush();
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Lỗi Auto Backup Tạm Thời", e);
            return false;
        }
    }
}
