package com.burtio.bilgisayarimiac;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.Gravity;
import android.view.ViewGroup;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "burt_wol_settings";
    private static final String KEY_MAC = "ethernet_mac";
    private static final int WOL_PORT = 9;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LinearLayout root;
    private TextView status;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(0);
        String mac = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_MAC, "");
        if (mac == null || mac.trim().isEmpty()) showSetup();
        else sendWake(mac);
    }

    private void baseLayout() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(40), dp(28), dp(28));
        root.setBackgroundColor(Color.rgb(8, 13, 22));
        setContentView(root);
        TextView title = new TextView(this);
        title.setText("BÜRT PC CONTROL");
        title.setTextColor(Color.rgb(237, 244, 255));
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());
        TextView subtitle = new TextView(this);
        subtitle.setText("BİLGİSAYARIMI AÇ");
        subtitle.setTextColor(Color.rgb(57, 198, 216));
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = matchWrap(); sp.topMargin = dp(8); sp.bottomMargin = dp(32);
        root.addView(subtitle, sp);
    }

    private void showSetup() {
        baseLayout();
        TextView info = text("İlk kullanım: Bilgisayarının Ethernet MAC adresini bir kez gir. Sonraki açılışlarda uygulama sinyali otomatik gönderecek.", 16, Color.rgb(196, 211, 232));
        root.addView(info, matchWrap());
        EditText macInput = new EditText(this);
        macInput.setSingleLine(true);
        macInput.setHint("AA:BB:CC:DD:EE:FF");
        macInput.setTextColor(Color.WHITE);
        macInput.setHintTextColor(Color.GRAY);
        macInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        macInput.setBackgroundColor(Color.rgb(20, 32, 49));
        LinearLayout.LayoutParams ep = matchWrap(); ep.topMargin = dp(24);
        root.addView(macInput, ep);
        Button save = button("MAC ADRESİNİ KAYDET VE PC'Yİ AÇ");
        LinearLayout.LayoutParams bp = matchWrap(); bp.topMargin = dp(14);
        root.addView(save, bp);
        save.setOnClickListener(v -> {
            String normalized = normalizeMac(macInput.getText().toString());
            if (normalized == null) {
                macInput.setError("12 haneli geçerli Ethernet MAC adresi gir.");
                return;
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_MAC, normalized).apply();
            sendWake(normalized);
        });
    }

    private void sendWake(String mac) {
        baseLayout();
        status = text("Bilgisayarına uyandırma sinyali gönderiliyor…", 17, Color.rgb(196, 211, 232));
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = matchWrap(); st.topMargin = dp(30);
        root.addView(status, st);
        Button edit = button("MAC ADRESİNİ DEĞİŞTİR");
        LinearLayout.LayoutParams ep = matchWrap(); ep.topMargin = dp(26);
        root.addView(edit, ep);
        edit.setOnClickListener(v -> showSetup());

        worker.execute(() -> {
            String result;
            try {
                int count = sendMagicPackets(mac);
                result = "Uyandırma paketi gönderildi. (" + count + " gönderim)";
            } catch (Exception e) {
                result = "Sinyal gönderilemedi: " + (e.getMessage() == null ? "Ağ bağlantısını kontrol et." : e.getMessage());
            }
            final String message = result;
            runOnUiThread(() -> {
                if (status != null) {
                    status.setText(message);
                    status.setTextColor(message.startsWith("Uyandırma") ? Color.rgb(112, 225, 167) : Color.rgb(255, 153, 153));
                }
                if (message.startsWith("Uyandırma")) {
                    root.postDelayed(() -> { if (!isFinishing()) finish(); }, 1800);
                }
            });
        });
    }

    private int sendMagicPackets(String macText) throws Exception {
        byte[] mac = parseMac(macText);
        byte[] packet = new byte[102];
        for (int i = 0; i < 6; i++) packet[i] = (byte) 0xFF;
        for (int i = 0; i < 16; i++) System.arraycopy(mac, 0, packet, 6 + (i * 6), 6);

        Set<InetAddress> destinations = new LinkedHashSet<>();
        destinations.add(InetAddress.getByName("255.255.255.255"));
        destinations.addAll(findDirectedBroadcasts());

        int sent = 0;
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            for (InetAddress destination : destinations) {
                for (int i = 0; i < 3; i++) {
                    DatagramPacket datagram = new DatagramPacket(packet, packet.length, destination, WOL_PORT);
                    socket.send(datagram);
                    sent++;
                    try { Thread.sleep(120); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                }
            }
        }
        return sent;
    }

    private List<InetAddress> findDirectedBroadcasts() {
        List<InetAddress> result = new ArrayList<>();
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            Network network = cm.getActiveNetwork();
            if (network == null) return result;
            LinkProperties lp = cm.getLinkProperties(network);
            if (lp == null) return result;
            for (LinkAddress link : lp.getLinkAddresses()) {
                if (!(link.getAddress() instanceof Inet4Address)) continue;
                byte[] addr = link.getAddress().getAddress();
                int prefix = link.getPrefixLength();
                if (prefix < 1 || prefix > 30) continue;
                byte[] broadcast = new byte[4];
                for (int i = 0; i < 4; i++) {
                    int bits = Math.max(0, Math.min(8, prefix - (i * 8)));
                    int mask = bits == 0 ? 0 : (0xFF << (8 - bits)) & 0xFF;
                    broadcast[i] = (byte) ((addr[i] & 0xFF & mask) | (0xFF & (~mask)));
                }
                result.add(InetAddress.getByAddress(broadcast));
            }
        } catch (Exception ignored) { }
        return result;
    }

    private String normalizeMac(String value) {
        String hex = value == null ? "" : value.replace(":", "").replace("-", "").replace(".", "").replace(" ", "").toUpperCase();
        return hex.matches("[0-9A-F]{12}") ? hex : null;
    }

    private byte[] parseMac(String value) {
        String hex = normalizeMac(value);
        if (hex == null) throw new IllegalArgumentException("Geçerli bir Ethernet MAC adresi girilmemiş.");
        byte[] bytes = new byte[6];
        for (int i = 0; i < 6; i++) bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        return bytes;
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setGravity(Gravity.CENTER); view.setLineSpacing(dp(4), 1f);
        return view;
    }

    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        b.setTextColor(Color.WHITE); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(32, 83, 130)));
        return b;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
}
