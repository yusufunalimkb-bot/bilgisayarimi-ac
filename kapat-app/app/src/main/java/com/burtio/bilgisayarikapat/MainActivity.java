package com.burtio.bilgisayarikapat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "burt_shutdown_settings";
    private static final String KEY_IP = "pc_ip";
    private static final String KEY_TOKEN = "pc_token";
    private static final int PC_PORT = 8765;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LinearLayout root;
    private TextView status;
    private EditText ipInput;
    private EditText tokenInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String ip = getPreferences(MODE_PRIVATE).getString(KEY_IP, "");
        String token = getPreferences(MODE_PRIVATE).getString(KEY_TOKEN, "");
        if (ip.isEmpty() || token.isEmpty()) {
            showSetup();
        } else {
            sendShutdown(ip, token);
        }
    }

    private void buildBase(String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(26), dp(42), dp(26), dp(28));
        root.setBackgroundColor(Color.rgb(8, 13, 22));
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("BÜRT PC CONTROL");
        title.setTextColor(Color.rgb(237, 244, 255));
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView sub = new TextView(this);
        sub.setText(subtitle);
        sub.setTextColor(Color.rgb(255, 130, 145));
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = matchWrap();
        sp.topMargin = dp(8);
        sp.bottomMargin = dp(30);
        root.addView(sub, sp);
    }

    private void showSetup() {
        buildBase("BİLGİSAYARI KAPAT");
        TextView info = makeText(
            "İlk kullanımda bilgisayarının yerel IP adresini ve BÜRT PC Control güvenlik anahtarını bir kez gir. Sonraki açılışlarda kapatma komutu otomatik gönderilir.",
            15, Color.rgb(196, 211, 232));
        root.addView(info, matchWrap());

        ipInput = makeInput("Bilgisayarın IPv4 adresi (ör. 192.168.1.50)", false);
        LinearLayout.LayoutParams ipParams = matchWrap();
        ipParams.topMargin = dp(22);
        root.addView(ipInput, ipParams);

        tokenInput = makeInput("BÜRT PC Control güvenlik anahtarı", true);
        LinearLayout.LayoutParams tokenParams = matchWrap();
        tokenParams.topMargin = dp(12);
        root.addView(tokenInput, tokenParams);

        Button save = makeButton("KAYDET VE BİLGİSAYARI KAPAT");
        LinearLayout.LayoutParams saveParams = matchWrap();
        saveParams.topMargin = dp(18);
        root.addView(save, saveParams);
        save.setOnClickListener(v -> {
            String ip = ipInput.getText().toString().trim();
            String token = tokenInput.getText().toString().trim();
            if (!isPrivateIPv4(ip)) {
                ipInput.setError("Ev ağındaki özel IPv4 adresini gir (192.168.x.x gibi).");
                return;
            }
            if (token.length() < 12) {
                tokenInput.setError("Güvenlik anahtarı eksik veya çok kısa.");
                return;
            }
            getPreferences(MODE_PRIVATE).edit()
                .putString(KEY_IP, ip)
                .putString(KEY_TOKEN, token)
                .apply();
            sendShutdown(ip, token);
        });
    }

    private void sendShutdown(String ip, String token) {
        buildBase("BİLGİSAYAR KAPATMA KOMUTU");
        status = makeText("Bilgisayara güvenli kapatma komutu gönderiliyor…", 16, Color.rgb(196, 211, 232));
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(22);
        root.addView(status, statusParams);

        Button retry = makeButton("TEKRAR KAPAT");
        LinearLayout.LayoutParams retryParams = matchWrap();
        retryParams.topMargin = dp(18);
        root.addView(retry, retryParams);
        retry.setOnClickListener(v -> sendShutdown(ip, token));

        Button settings = makeButton("BAĞLANTI AYARLARINI DEĞİŞTİR");
        LinearLayout.LayoutParams settingsParams = matchWrap();
        settingsParams.topMargin = dp(8);
        root.addView(settings, settingsParams);
        settings.setOnClickListener(v -> showSetup());

        worker.execute(() -> {
            String message;
            boolean ok = false;
            HttpURLConnection connection = null;
            try {
                URL url = new URL("http://" + ip + ":" + PC_PORT + "/api/shutdown");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("X-Burt-Token", token);
                connection.setRequestProperty("Accept", "application/json");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(0);

                int code = connection.getResponseCode();
                InputStream stream = (code >= 200 && code < 400)
                    ? connection.getInputStream() : connection.getErrorStream();
                String body = readAll(stream);
                if (code >= 200 && code < 300) {
                    JSONObject json = new JSONObject(body);
                    message = json.optString("message", "Kapatma komutu gönderildi. Bilgisayar 10 saniye içinde kapanacak.");
                    ok = true;
                } else if (code == 401) {
                    message = "Güvenlik anahtarı hatalı. Ayarları açıp anahtarı yeniden gir.";
                } else if (code == 403) {
                    message = "Bu telefon aynı yerel ağda görünmüyor. Telefon ve PC aynı modeme bağlı olmalı.";
                } else {
                    message = "PC uygulamasından yanıt alınamadı (HTTP " + code + "). BÜRT PC Control çalışıyor mu kontrol et.";
                }
            } catch (Exception e) {
                message = "Bağlantı kurulamadı. PC açık mı, IP adresi doğru mu ve BÜRT PC Control çalışıyor mu kontrol et.";
            } finally {
                if (connection != null) connection.disconnect();
            }

            final String result = message;
            final boolean success = ok;
            runOnUiThread(() -> {
                if (status != null) {
                    status.setText(result);
                    status.setTextColor(success
                        ? Color.rgb(112, 225, 167)
                        : Color.rgb(255, 153, 153));
                }
            });
        });
    }

    private boolean isPrivateIPv4(String value) {
        try {
            String[] p = value.split("\\.");
            if (p.length != 4) return false;
            int[] n = new int[4];
            for (int i = 0; i < 4; i++) {
                n[i] = Integer.parseInt(p[i]);
                if (n[i] < 0 || n[i] > 255) return false;
            }
            return n[0] == 10
                || (n[0] == 192 && n[1] == 168)
                || (n[0] == 172 && n[1] >= 16 && n[1] <= 31);
        } catch (Exception e) {
            return false;
        }
    }

    private EditText makeInput(String hint, boolean password) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(hint);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(135, 151, 172));
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackgroundColor(Color.rgb(20, 32, 49));
        if (password) input.setInputType(129);
        else input.setInputType( android.text.InputType.TYPE_CLASS_TEXT );
        return input;
    }

    private TextView makeText(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        view.setLineSpacing(dp(4), 1.0f);
        return view;
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(Color.rgb(32, 83, 130)));
        return button;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private String readAll(InputStream input) throws Exception {
        if (input == null) return "";
        try (InputStream in = input;
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[2048];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return out.toString("UTF-8");
        }
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
