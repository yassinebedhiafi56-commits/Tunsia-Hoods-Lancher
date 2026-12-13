package com.tunisiahoods.launcher;

import android.content.Context;
import android.content.res.AssetManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class DataInstaller {

    public interface InstallCallback {
        void onProgress(String currentItem);
        void onComplete(File targetGameDir);
        void onError(String errorMessage);
    }

    public static void ensureDataInstalled(Context context, InstallCallback callback) {
        File targetGameDir = new File(context.getExternalFilesDir(null), "GTA_SA");
        File markerFile = new File(targetGameDir, ".th_data_v1_installed");

        if (markerFile.exists() && new File(targetGameDir, "SAMP/settings.ini").exists()) {
            callback.onComplete(targetGameDir);
            return;
        }

        try {
            if (!targetGameDir.exists() && !targetGameDir.mkdirs()) {
                callback.onError("Failed to create GTA_SA directory.");
                return;
            }

            copyAssetFolder(context.getAssets(), "data", targetGameDir, callback);

            try (FileOutputStream fos = new FileOutputStream(markerFile)) {
                fos.write("installed".getBytes());
            }

            callback.onComplete(targetGameDir);
        } catch (Exception e) {
            callback.onError("Data copy failed: " + e.getMessage());
        }
    }

    private static void copyAssetFolder(AssetManager assets, String assetPath, File outDir, InstallCallback callback) throws IOException {
        String[] entries = assets.list(assetPath);
        if (entries == null || entries.length == 0) {
            copyAssetFile(assets, assetPath, outDir);
            return;
        }

        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IOException("Cannot create folder: " + outDir.getAbsolutePath());
        }

        callback.onProgress("Syncing: " + assetPath);
        for (String entry : entries) {
            String childAssetPath = assetPath + "/" + entry;
            File childOutFile = new File(outDir, entry);
            String[] subEntries = assets.list(childAssetPath);
            if (subEntries != null && subEntries.length > 0) {
                copyAssetFolder(assets, childAssetPath, childOutFile, callback);
            } else {
                copyAssetFile(assets, childAssetPath, childOutFile);
            }
        }
    }

    private static void copyAssetFile(AssetManager assets, String assetPath, File outFile) throws IOException {
        try (InputStream in = assets.open(assetPath);
             OutputStream out = new FileOutputStream(outFile)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
    }
}
