package com.tunisiahoods.launcher;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.io.File;
import okhttp3.*;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private static final String DISCORD_CLIENT_ID = "YOUR_DISCORD_CLIENT_ID";
    private static final String DISCORD_CLIENT_SECRET = "YOUR_DISCORD_CLIENT_SECRET";
    private static final String REDIRECT_URI = "tunisiahoods://oauth";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.addJavascriptInterface(new WebAppInterface(), "AndroidLauncher");
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/ui/index.html");

        handleDiscordRedirect(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleDiscordRedirect(intent);
    }

    private void handleDiscordRedirect(Intent intent) {
        Uri uri = intent.getData();
        if (uri != null && uri.toString().startsWith(REDIRECT_URI)) {
            String code = uri.getQueryParameter("code");
            if (code != null) {
                exchangeCodeForUser(code);
            }
        }
    }

    private void exchangeCodeForUser(String code) {
        OkHttpClient client = new OkHttpClient();
        RequestBody body = new FormBody.Builder()
                .add("client_id", DISCORD_CLIENT_ID)
                .add("client_secret", DISCORD_CLIENT_SECRET)
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .build();

        Request tokenRequest = new Request.Builder()
                .url("https://discord.com/api/oauth2/token")
                .post(body)
                .build();

        new Thread(() -> {
            try (Response response = client.newCall(tokenRequest).execute()) {
                JSONObject json = new JSONObject(response.body().string());
                String accessToken = json.getString("access_token");

                Request userRequest = new Request.Builder()
                        .url("https://discord.com/api/users/@me")
                        .header("Authorization", "Bearer " + accessToken)
                        .build();

                try (Response userRes = client.newCall(userRequest).execute()) {
                    JSONObject user = new JSONObject(userRes.body().string());
                    String id = user.getString("id");
                    String username = user.getString("username");
                    String avatarHash = user.optString("avatar", "");
                    String avatarUrl = avatarHash.isEmpty()
                            ? "https://cdn.discordapp.com/embed/avatars/0.png"
                            : "https://cdn.discordapp.com/avatars/" + id + "/" + avatarHash + ".png";

                    runOnUiThread(() -> webView.evaluateJavascript(
                            "onDiscordAuthSuccess('" + id + "', '" + username + "', '" + avatarUrl + "');",
                            null
                    ));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public class WebAppInterface {
        @JavascriptInterface
        public void startDiscordAuth() {
            String authUrl = "https://discord.com/api/oauth2/authorize?client_id=" + DISCORD_CLIENT_ID +
                    "&redirect_uri=" + Uri.encode(REDIRECT_URI) +
                    "&response_type=code&scope=identify";
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)));
        }

        @JavascriptInterface
        public void verifyAndConnect(String rpName, String discordId) {
            new Thread(() -> {
                DataInstaller.ensureDataInstalled(MainActivity.this, new DataInstaller.InstallCallback() {
                    @Override
                    public void onProgress(String currentItem) {
                        // Optional status update
                    }

                    @Override
                    public void onComplete(File gameDir) {
                        AntiCheatEngine.ScanResult scan = AntiCheatEngine.runSecurityScan(MainActivity.this, gameDir);

                        if (!scan.isClean) {
                            runOnUiThread(() -> webView.evaluateJavascript(
                                    "onAntiCheatFailed('" + scan.violationReason.replace("'", "") + "');",
                                    null
                            ));
                            return;
                        }

                        File sampDir = new File(gameDir, "SAMP");
                        SampConfigWriter.writeConfig(sampDir, rpName, discordId);

                        Intent launchIntent = new Intent();
                        launchIntent.setComponent(new ComponentName(
                                getPackageName(),
                                "com.rockstargames.gtasa.GTASA"
                        ));
                        launchIntent.putExtra("server_ip", "play.tunisiahoods.tn");
                        launchIntent.putExtra("server_port", 7777);
                        launchIntent.putExtra("player_name", rpName);
                        startActivity(launchIntent);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        runOnUiThread(() -> webView.evaluateJavascript(
                                "onAntiCheatFailed('" + errorMessage.replace("'", "") + "');",
                                null
                        ));
                    }
                });
            }).start();
        }
    }
}
