package com.tunisiahoods.launcher;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class SampConfigWriter {

    private static final String SERVER_IP = "play.tunisiahoods.tn";
    private static final int SERVER_PORT = 7777;

    public static boolean writeConfig(File sampDir, String rpName, String discordId) {
        if (!sampDir.exists()) sampDir.mkdirs();
        File settingsFile = new File(sampDir, "settings.ini");

        String securityToken = generateSessionToken(rpName, discordId);

        String iniContent =
                "[client]\n" +
                "name = " + rpName + "\n" +
                "host = " + SERVER_IP + "\n" +
                "port = " + SERVER_PORT + "\n" +
                "password = \n" +
                "[launcher_auth]\n" +
                "discord_id = " + discordId + "\n" +
                "token = " + securityToken + "\n" +
                "[gui]\n" +
                "ChatMaxMessages = 8\n" +
                "FontSize = 28.0\n";

        try (FileWriter writer = new FileWriter(settingsFile, false)) {
            writer.write(iniContent);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static String generateSessionToken(String rpName, String discordId) {
        String raw = rpName + ":" + discordId + ":TUNISIA_HOODS_SECRET_KEY_2026";
        return Integer.toHexString(raw.hashCode());
    }
}
