package com.kugadrive.app.car;

import android.content.ComponentName;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import android.support.v4.media.MediaBrowserCompat;
import android.support.v4.media.MediaDescriptionCompat;
import android.support.v4.media.session.MediaControllerCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import com.google.android.apps.auto.sdk.CarActivity;
import com.kugadrive.app.KugaMediaService;

import java.util.ArrayList;
import java.util.List;

public class MainCarActivity extends CarActivity {
    private LinearLayout content;
    private LinearLayout items;
    private MediaBrowserCompat browser;
    private MediaControllerCompat controller;
    private String selectedFolder = "kuga_root";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildDashboard();
        browser = new MediaBrowserCompat(this,
                new ComponentName(this, KugaMediaService.class),
                new MediaBrowserCompat.ConnectionCallback() {
                    @Override public void onConnected() {
                        try {
                            controller = new MediaControllerCompat(MainCarActivity.this, browser.getSessionToken());
                            MediaControllerCompat.setMediaController(MainCarActivity.this, controller);
                            showFolder("kuga_root");
                        } catch (Exception ignored) { }
                    }
                    @Override public void onConnectionFailed() { showMessage("Medya servisine bağlanılamadı"); }
                }, null);
        browser.connect();
    }

    private void buildDashboard() {
        int bg = 0xFF111315, copper = 0xFFC47B4B, panel = 0xFF202326, text = 0xFFF3EDE7;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(bg);
        root.setPadding(22, 18, 22, 18);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.VERTICAL);
        nav.setBackgroundColor(0xFF191C1F);
        nav.setPadding(12, 12, 12, 12);
        TextView brand = new TextView(this);
        brand.setText("KUGA\nCOPPER EDITION");
        brand.setTextColor(copper);
        brand.setTextSize(20);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(8, 12, 8, 28);
        nav.addView(brand);
        addNav(nav, "ANA SAYFA", false);
        addNav(nav, "MEDYA", true);
        addNav(nav, "TELEFON", false);
        addNav(nav, "ARAÇ BİLGİSİ", false);
        addNav(nav, "AYARLAR", false);
        root.addView(nav, new LinearLayout.LayoutParams(230, -1));

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(26, 8, 18, 8);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1f));

        TextView heading = new TextView(this);
        heading.setText("KUGA  |  MEDYA MERKEZİ");
        heading.setTextColor(copper);
        heading.setTextSize(26);
        heading.setPadding(0, 0, 0, 18);
        content.addView(heading);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setBackgroundColor(panel);
        controls.setPadding(12, 12, 12, 12);
        addControl(controls, "RADYO", v -> showFolder("folder_radio"));
        addControl(controls, "MÜZİK ARŞİVİM", v -> showFolder("folder_music"));
        addControl(controls, "▶ / ❚❚", v -> togglePlayback());
        content.addView(controls);

        TextView now = new TextView(this);
        now.setText("MEDYA KAYNAKLARI");
        now.setTextColor(text);
        now.setTextSize(18);
        now.setPadding(0, 24, 0, 12);
        content.addView(now);
        items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        content.addView(items);
        setContentView(root);
    }

    private void addNav(LinearLayout nav, String label, boolean active) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setTextSize(15);
        item.setTextColor(active ? 0xFFC47B4B : 0xFFB9B5B0);
        item.setPadding(12, 18, 12, 18);
        nav.addView(item);
    }

    private void addControl(LinearLayout row, String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(listener);
        row.addView(b, new LinearLayout.LayoutParams(0, 64, 1f));
    }

    private void showFolder(String id) {
        selectedFolder = id;
        if (browser == null || !browser.isConnected()) return;
        items.removeAllViews();
        browser.unsubscribe(id);
        browser.subscribe(id, new MediaBrowserCompat.SubscriptionCallback() {
            @Override public void onChildrenLoaded(@NonNull String parentId,
                    @NonNull List<MediaBrowserCompat.MediaItem> children) {
                items.removeAllViews();
                for (MediaBrowserCompat.MediaItem child : children) {
                    MediaDescriptionCompat d = child.getDescription();
                    Button b = new Button(MainCarActivity.this);
                    b.setText(d.getTitle() == null ? "Medya" : d.getTitle().toString());
                    b.setAllCaps(false);
                    b.setOnClickListener(v -> {
                        if (child.isBrowsable()) showFolder(child.getMediaId());
                        else if (controller != null) controller.getTransportControls().playFromMediaId(child.getMediaId(), null);
                    });
                    items.addView(b, new LinearLayout.LayoutParams(-1, 58));
                }
                if (children.isEmpty()) showMessage("Bu bölümde içerik bulunamadı");
            }
        });
    }

    private void togglePlayback() {
        if (controller == null) return;
        PlaybackStateCompat state = controller.getPlaybackState();
        if (state != null && state.getState() == PlaybackStateCompat.STATE_PLAYING)
            controller.getTransportControls().pause();
        else controller.getTransportControls().play();
    }

    private void showMessage(String message) {
        if (items == null) return;
        items.removeAllViews();
        TextView t = new TextView(this);
        t.setText(message);
        t.setTextColor(0xFFF3EDE7);
        t.setTextSize(16);
        t.setPadding(12, 20, 12, 20);
        items.addView(t);
    }

    @Override protected void onDestroy() {
        if (browser != null) {
            try { browser.disconnect(); } catch (Exception ignored) { }
        }
        super.onDestroy();
    }
}
