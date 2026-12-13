package com.tunisiahoods.launcher;

import android.content.Context;
import android.content.pm.PackageManager;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;

public class AntiCheatEngine {

    private static final String[] BLACKLISTED_PACKAGES = {
        "catch_.me_.if_.you_.can_",
        "com.chelpus.lackypatch",
        "com.xmodgame",
        "com.cih.game_cih",
        "org.sbtools.gamehack"
    };

    private static final String[] FORBIDDEN_EXTENSIONS = {
        ".cs", ".csa", ".csi", ".fxt", ".lua", ".luac", ".asi", ".cleo"
    };

    private static final String EXPECTED_HANDLING_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    public static class ScanResult {
        public boolean isClean;
        public String violationReason;

        public ScanResult(boolean isClean, String violationReason) {
            this.isClean = isClean;
            this.violationReason = violationReason;
        }
    }

    public static ScanResult runSecurityScan(Context context, File gameDir) {
        PackageManager pm = context.getPackageManager();
        for (String pkg : BLACKLISTED_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                return new ScanResult(false, "Forbidden memory tool detected (" + pkg + ")");
            } catch (PackageManager.NameNotFoundException ignored) {}
        }

        if (gameDir == null || !gameDir.exists()) {
            return new ScanResult(false, "GTA:SA game files not found.");
        }

        String modFound = scanDirectoryForMods(gameDir);
        if (modFound != null) {
            return new ScanResult(false, "Unauthorized mod file detected: " + modFound);
        }

        File handlingFile = new File(gameDir, "data/handling.cfg");
        if (handlingFile.exists()) {
            String currentHash = getFileSHA256(handlingFile);
            if (!currentHash.equalsIgnoreCase(EXPECTED_HANDLING_SHA256)) {
                return new ScanResult(false, "Modified handling.cfg detected. Restore clean files.");
            }
        }

        return new ScanResult(true, "Clean");
    }

    private static String scanDirectoryForMods(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return null;

        for (File file : files) {
            if (file.isDirectory()) {
                if (file.getName().equalsIgnoreCase("cleo") || file.getName().equalsIgnoreCase("moonloader")) {
                    return file.getName() + "/";
                }
                String subResult = scanDirectoryForMods(file);
                if (subResult != null) return subResult;
            } else {
                String name = file.getName().toLowerCase();
                for (String ext : FORBIDDEN_EXTENSIONS) {
                    if (name.endsWith(ext)) {
                        return file.getName();
                    }
                }
            }
        }
        return null;
    }

    private static String getFileSHA256(File file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            FileInputStream fis = new FileInputStream(file);
            byte[] byteArray = new byte[4096];
            int bytesCount;
            while ((bytesCount = fis.read(byteArray)) != -1) {
                digest.update(byteArray, 0, bytesCount);
            }
            fis.close();
            byte[] bytes = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
