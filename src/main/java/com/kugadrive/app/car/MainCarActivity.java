package com.kugadrive.app.car;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.support.v4.media.MediaBrowserCompat;
import android.support.v4.media.MediaDescriptionCompat;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaControllerCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import com.google.android.apps.auto.sdk.CarActivity;
import com.kugadrive.app.KugaMediaService;
import com.kugadrive.app.NavigationLauncher;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainCarActivity extends CarActivity {
    private static final String TAG = "KugaMainCarActivity";
    private static final int BG = 0xFF111315;
    private static final int PANEL = 0xFF202326;
    private static final int PANEL_ALT = 0xFF292D30;
    private static final int COPPER = 0xFFC47B4B;
    private static final int TEXT = 0xFFF3EDE7;
    private static final int MUTED = 0xFFB9B5B0;

    private LinearLayout content;
    private LinearLayout items;
    private MediaBrowserCompat browser;
    private MediaControllerCompat controller;
    private String selectedFolder = "kuga_root";
    private String currentPage = "ANA SAYFA";
    private EditText phoneNumber;
    private EditText destinationInput;
    private LinearLayout phoneItems;
    private String phoneListMode = "SON ARAMALAR";
    private ImageView heroImage;
    private ImageView playerArt;
    private TextView playerTitle;
    private TextView playerArtist;
    private TextView playerStatus;
    private TextView playerPlay;
    private SeekBar playerSeek;
    private boolean userSeeking = false;
    private final Handler mediaHandler = new Handler(Looper.getMainLooper());
    private final Runnable playerRefresh = new Runnable() {
        @Override public void run() {
            updatePlayerUi();
            mediaHandler.postDelayed(this, 750L);
        }
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        Log.i(TAG, "onCreate: Android Auto host launched MainCarActivity");
        super.onCreate(savedInstanceState);
        buildDashboard();
        browser = new MediaBrowserCompat(this,
                new ComponentName(this, KugaMediaService.class),
                new MediaBrowserCompat.ConnectionCallback() {
                    @Override public void onConnected() {
                        try {
                            controller = new MediaControllerCompat(MainCarActivity.this, browser.getSessionToken());
                            updatePlayerUi();
                            if ("RADYO".equals(currentPage)) showFolder("folder_radio");
                            else if ("MEDYA".equals(currentPage)) showFolder("folder_music");
                        } catch (Exception ignored) { }
                    }
                    @Override public void onConnectionFailed() {
                        if ("RADYO".equals(currentPage) || "MEDYA".equals(currentPage))
                            showMessage("Medya servisine bağlanılamadı");
                    }
                }, null);
        browser.connect();
    }

    private void buildDashboard() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(12, 8, 12, 8);

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(main, new LinearLayout.LayoutParams(-1, 0, 1f));

        ScrollView navScroll = new ScrollView(this);
        navScroll.setFillViewport(true);
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.VERTICAL);
        nav.setBackgroundColor(0xFF191C1F);
        nav.setPadding(10, 8, 10, 8);

        TextView brand = new TextView(this);
        brand.setText("KUGA\nCOPPER EDITION");
        brand.setTextColor(COPPER);
        brand.setTextSize(15);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(4, 6, 4, 10);
        nav.addView(brand);
        addNav(nav, "ANA SAYFA");
        addNav(nav, "YOUTUBE");
        addNav(nav, "EKRAN YANSITMA");
        addNav(nav, "RADYO");
        addNav(nav, "MEDYA");
        addNav(nav, "TELEFONU KULLAN");
        addNav(nav, "WEB");
        addNav(nav, "YOL TARİFİ");
        addNav(nav, "ARAÇ UYGULAMALARI");
        addNav(nav, "AYARLAR");
        navScroll.addView(nav);
        main.addView(navScroll, new LinearLayout.LayoutParams(184, -1));

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(14, 4, 6, 8);
        pageScroll.addView(content);
        main.addView(pageScroll, new LinearLayout.LayoutParams(0, -1, 1f));

        LinearLayout shortcuts = new LinearLayout(this);
        shortcuts.setOrientation(LinearLayout.HORIZONTAL);
        shortcuts.setGravity(Gravity.CENTER_VERTICAL);
        shortcuts.setPadding(4, 10, 4, 0);
        addShortcut(shortcuts, "EV");
        addShortcut(shortcuts, "İŞ");
        addShortcut(shortcuts, "BENZİNLİK");
        addShortcut(shortcuts, "OTOPARK");
        root.addView(shortcuts, new LinearLayout.LayoutParams(-1, 48));

        setContentView(root);
        showHome();
    }

    private void addNav(LinearLayout nav, String label) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setTextSize(11);
        item.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        item.setTextColor(MUTED);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(8, 9, 6, 9);
        item.setBackgroundColor(0xFF191C1F);
        item.setOnClickListener(v -> openPage(label));
        nav.addView(item, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addShortcut(LinearLayout row, String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setOnClickListener(v -> openShortcut(label));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 42, 1f);
        lp.setMargins(5, 0, 5, 0);
        row.addView(button, lp);
    }

    private void openShortcut(String label) {
        showNavigationPage("");
    }

    private void openPage(String label) {
        currentPage = label;
        if ("ANA SAYFA".equals(label)) { showHome(); return; }
        if ("RADYO".equals(label)) { showMediaPage("RADYO", "folder_radio"); return; }
        if ("MEDYA".equals(label)) { showMediaPage("MEDYA", "folder_music"); return; }
        if ("TELEFONU KULLAN".equals(label)) { showPhonePage(); return; }
        if ("YOL TARİFİ".equals(label)) { showNavigationPage(""); return; }
        if ("YOUTUBE".equals(label)) { showYoutubePage(); return; }
        if ("EKRAN YANSITMA".equals(label)) { showMirrorPage(); return; }

        content.removeAllViews();
        addHeading(label);
        String description;
        switch (label) {
            case "YOUTUBE": description = "YouTube entegrasyonu için ekran hazır. Oynatıcı ve hesap/izin bağlantıları sonraki aşamada eklenecek."; break;
            case "EKRAN YANSITMA": description = "Desteklenen ekran yansıtma yöntemi ve bağlantı kontrolleri burada yer alacak."; break;
            case "TELEFONU KULLAN": description = "Araç ekranında kullanılabilecek telefon uygulamaları ve Shizuku bağlantısı burada yönetilecek."; break;
            case "WEB": description = "Araç ekranına uygun web tarayıcısı burada açılacak."; break;
            case "YOL TARİFİ": description = "Google Maps, Yandex Navigasyon ve kayıtlı konumlar burada yer alacak."; break;
            case "ARAÇ UYGULAMALARI": description = "Desteklenen ve araç ekranında açılabilen uygulamalar burada listelenecek."; break;
            case "AYARLAR": description = "Arayüz, ses ve asistan, oynatma, ana ekran, araç uygulamaları, eklentiler ve bağlantı ayarları burada toplanacak."; break;
            default: description = "Bu bölüm hazırlanıyor."; break;
        }
        addInfoCard("BÖLÜM HAZIR", description);
    }

    private int mirrorDp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showMirrorPage() {
        currentPage = "EKRAN YANSITMA";
        content.removeAllViews();
        addHeading("EKRAN YANSITMA");
        TextView intro = new TextView(this);
        intro.setText("Shizuku ile telefondaki uygulamaları Kuga ekranında ayrı bir sanal ekranda aç. İlk bağlantıda Shizuku izni vermen gerekir.");
        intro.setTextColor(MUTED);
        intro.setTextSize(12);
        content.addView(intro, new LinearLayout.LayoutParams(-1, -2));

        mirrorStatus = new TextView(this);
        mirrorStatus.setTextColor(COPPER);
        mirrorStatus.setTextSize(13);
        mirrorStatus.setPadding(0, mirrorDp(8), 0, mirrorDp(8));
        mirrorStatus.setText(KugaShizukuMirror.INSTANCE.isRunning()
                ? (KugaShizukuMirror.INSTANCE.hasPermission() ? "SHIZUKU HAZIR • BAĞLANMAYA HAZIR" : "SHIZUKU AÇIK • UYGULAMA İZNİ BEKLİYOR")
                : "SHIZUKU BAĞLI DEĞİL");
        content.addView(mirrorStatus, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(actions, new LinearLayout.LayoutParams(-1, mirrorDp(50)));
        addControl(actions, "SHIZUKU İLE BAĞLAN", v -> connectShizukuMirror());
        addControl(actions, "GERİ", v -> sendMirrorKey(4));
        addControl(actions, "ANA EKRAN", v -> launchMirrorHome());

        mirrorSurface = new SurfaceView(this);
        mirrorSurface.setBackgroundColor(0xFF090B0D);
        content.addView(mirrorSurface, new LinearLayout.LayoutParams(-1, mirrorDp(235)));
        mirrorSurface.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(@NonNull SurfaceHolder holder) {
                mirrorSurfaceReady = true;
                if (mirrorStartRequested) createMirrorDisplay();
            }
            @Override public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
                if (mirrorDisplayId >= 0 && mirrorStartRequested) {
                    KugaShizukuMirror.INSTANCE.release();
                    mirrorDisplayId = -1;
                    createMirrorDisplay();
                }
            }
            @Override public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
                mirrorSurfaceReady = false;
                KugaShizukuMirror.INSTANCE.release();
                mirrorDisplayId = -1;
            }
        });
        mirrorSurface.setOnTouchListener((view, event) -> {
            if (mirrorDisplayId < 0) return true;
            MotionEvent copy = MotionEvent.obtain(event);
            mirrorInputExecutor.execute(() -> {
                try { KugaShizukuMirror.INSTANCE.sendTouch(copy); }
                catch (Throwable error) {
                    mediaHandler.post(() -> setMirrorStatus("Dokunma aktarımı başarısız: " + error.getMessage()));
                } finally { copy.recycle(); }
            });
            return true;
        });

        TextView appsHeading = new TextView(this);
        appsHeading.setText("TELEFON UYGULAMALARI");
        appsHeading.setTextColor(COPPER);
        appsHeading.setTextSize(13);
        appsHeading.setPadding(0, mirrorDp(8), 0, mirrorDp(4));
        content.addView(appsHeading);
        HorizontalScrollView appScroll = new HorizontalScrollView(this);
        appScroll.setHorizontalScrollBarEnabled(true);
        LinearLayout appRow = new LinearLayout(this);
        appRow.setOrientation(LinearLayout.HORIZONTAL);
        appScroll.addView(appRow);
        content.addView(appScroll, new LinearLayout.LayoutParams(-1, mirrorDp(54)));
        populateMirrorApps(appRow);
        if (mirrorDisplayId >= 0) setMirrorStatus("SANAL EKRAN AKTİF • UYGULAMA SEÇEBİLİRSİN");
    }

    private void setMirrorStatus(String value) {
        if (mirrorStatus != null) mirrorStatus.setText(value);
    }

    private void connectShizukuMirror() {
        if (!KugaShizukuMirror.INSTANCE.isRunning()) {
            setMirrorStatus("Önce Shizuku'yu başlat. Ardından KugaDrive'a dönüp yeniden bağlan.");
            try {
                Intent launch = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                if (launch != null) startActivity(launch);
                else startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")));
            } catch (Exception error) {
                setMirrorStatus("Shizuku açılamadı: " + error.getMessage());
            }
            return;
        }
        if (!KugaShizukuMirror.INSTANCE.hasPermission()) {
            setMirrorStatus("Shizuku izni isteniyor. Açılan pencerede KugaDrive'a izin ver, sonra tekrar bağlan.");
            try { rikka.shizuku.Shizuku.requestPermission(MIRROR_SHIZUKU_PERMISSION); }
            catch (Throwable error) { setMirrorStatus("Shizuku izin isteği başarısız: " + error.getMessage()); }
            return;
        }
        mirrorStartRequested = true;
        setMirrorStatus("Shizuku servisine bağlanılıyor…");
        try {
            KugaShizukuMirror.INSTANCE.bind(this, () -> { mediaHandler.post(this::createMirrorDisplay); });
            if (mirrorSurfaceReady) createMirrorDisplay();
        } catch (Throwable error) {
            setMirrorStatus("Shizuku servisi başlatılamadı: " + error.getMessage());
        }
    }

    private void createMirrorDisplay() {
        if (!mirrorStartRequested || !mirrorSurfaceReady || mirrorSurface == null || mirrorDisplayId >= 0) return;
        try {
            android.view.Surface surface = mirrorSurface.getHolder().getSurface();
            int width = Math.max(1, mirrorSurface.getWidth());
            int height = Math.max(1, mirrorSurface.getHeight());
            int density = getResources().getDisplayMetrics().densityDpi;
            mirrorDisplayId = KugaShizukuMirror.INSTANCE.createDisplay(surface, width, height, density);
            if (mirrorDisplayId < 0) {
                setMirrorStatus("Sanal ekran oluşturulamadı. Shizuku iznini ve Android sürümünü kontrol et.");
            } else {
                setMirrorStatus("SANAL EKRAN AKTİF • EKRAN KİMLİĞİ: " + mirrorDisplayId);
            }
        } catch (Throwable error) {
            mirrorDisplayId = -1;
            setMirrorStatus("Sanal ekran hatası: " + error.getMessage());
        }
    }

    private void sendMirrorKey(int keyCode) {
        if (mirrorDisplayId < 0) { setMirrorStatus("Önce Shizuku ile bağlan."); return; }
        mirrorInputExecutor.execute(() -> {
            try { KugaShizukuMirror.INSTANCE.key(keyCode); }
            catch (Throwable error) { mediaHandler.post(() -> setMirrorStatus("Tuş aktarımı başarısız: " + error.getMessage())); }
        });
    }

    private void launchMirrorHome() {
        if (mirrorDisplayId < 0) { setMirrorStatus("Önce Shizuku ile bağlan."); return; }
        mirrorInputExecutor.execute(() -> {
            try {
                String error = KugaShizukuMirror.INSTANCE.launch("__HOME__");
                mediaHandler.post(() -> setMirrorStatus(error.isEmpty() ? "Telefon ana ekranı açılıyor…" : error));
            } catch (Throwable error) {
                mediaHandler.post(() -> setMirrorStatus("Ana ekran açılamadı: " + error.getMessage()));
            }
        });
    }

    private void populateMirrorApps(LinearLayout row) {
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = new ArrayList<>(getPackageManager().queryIntentActivities(query, 0));
        Collections.sort(apps, Comparator.comparing(info -> info.loadLabel(getPackageManager()).toString().toLowerCase()));
        for (ResolveInfo info : apps) {
            if (info.activityInfo == null || getPackageName().equals(info.activityInfo.packageName)) continue;
            Button app = new Button(this);
            app.setText(info.loadLabel(getPackageManager()));
            app.setTextSize(10);
            app.setOnClickListener(v -> {
                if (mirrorDisplayId < 0) { setMirrorStatus("Önce Shizuku ile sanal ekranı başlat."); return; }
                String component = info.activityInfo.packageName + "/" + info.activityInfo.name;
                mirrorInputExecutor.execute(() -> {
                    try {
                        String error = KugaShizukuMirror.INSTANCE.launch(component);
                        mediaHandler.post(() -> setMirrorStatus(error.isEmpty()
                                ? info.loadLabel(getPackageManager()) + " açılıyor…"
                                : "Uygulama açılamadı: " + error));
                    } catch (Throwable error) {
                        mediaHandler.post(() -> setMirrorStatus("Uygulama açılamadı: " + error.getMessage()));
                    }
                });
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(mirrorDp(142), mirrorDp(48));
            params.setMargins(mirrorDp(3), 0, mirrorDp(3), 0);
            row.addView(app, params);
        }
    }

    private void showNavigationPage(String preset) {
        currentPage = "YOL TARİFİ";
        content.removeAllViews();
        addHeading("YOL TARİFİ");

        TextView prompt = new TextView(this);
        prompt.setText("Önce kullanmak istediğin navigasyon uygulamasını seç.");
        prompt.setTextColor(MUTED);
        prompt.setTextSize(14);
        content.addView(prompt);

        LinearLayout googleRow = new LinearLayout(this);
        googleRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(googleRow);
        addControl(googleRow, "GOOGLE HARİTALAR", v -> NavigationLauncher.openGoogle(this));

        LinearLayout yandexRow = new LinearLayout(this);
        yandexRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(yandexRow);
        addControl(yandexRow, "YANDEX HARİTALAR", v -> NavigationLauncher.openYandexMaps(this));

        LinearLayout navigatorRow = new LinearLayout(this);
        navigatorRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(navigatorRow);
        addControl(navigatorRow, "YANDEX NAVİGASYON", v -> NavigationLauncher.openYandexNavigator(this));

        addInfoCard("BİLGİ", "Seçtiğin navigasyon uygulaması açılır. Gideceğin adresi uygulamanın kendi arama alanına yazabilirsin.");
    }


    private WebView youtubeWebView;
    private SurfaceView mirrorSurface;
    private TextView mirrorStatus;
    private int mirrorDisplayId = -1;
    private boolean mirrorStartRequested = false;
    private boolean mirrorSurfaceReady = false;
    private final ExecutorService mirrorInputExecutor = Executors.newSingleThreadExecutor();
    private static final int MIRROR_SHIZUKU_PERMISSION = 3817;


    private void showYoutubePage() {
        currentPage = "YOUTUBE";
        content.removeAllViews();
        addHeading("YOUTUBE");

        TextView safety = new TextView(this);
        safety.setText("YouTube • Video ve müzik arama  |  Video izlemeyi yalnızca araç park halindeyken kullan.");
        safety.setTextColor(MUTED);
        safety.setTextSize(12);
        content.addView(safety);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(controls, new LinearLayout.LayoutParams(-1, 52));
        addControl(controls, "GERİ", v -> {
            if (youtubeWebView != null && youtubeWebView.canGoBack()) youtubeWebView.goBack();
        });
        addControl(controls, "YENİLE", v -> {
            if (youtubeWebView != null) youtubeWebView.reload();
        });
        addControl(controls, "ANA SAYFA", v -> {
            if (youtubeWebView != null) youtubeWebView.loadUrl("https://m.youtube.com/");
        });

        youtubeWebView = new WebView(this);
        WebSettings settings = youtubeWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        android.webkit.CookieManager.getInstance().setAcceptCookie(true);
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(youtubeWebView, true);
        youtubeWebView.setWebViewClient(new WebViewClient());
        youtubeWebView.setWebChromeClient(new WebChromeClient());
        youtubeWebView.setBackgroundColor(BG);
        content.addView(youtubeWebView, new LinearLayout.LayoutParams(-1, 0, 1f));
        youtubeWebView.loadUrl("https://m.youtube.com/");
    }

    private void showPhonePage() {
        currentPage = "TELEFONU KULLAN";
        content.removeAllViews();
        addHeading("TELEFON");
        phoneNumber = new EditText(this);
        phoneNumber.setSingleLine(true);
        phoneNumber.setHint("Telefon numarası");
        phoneNumber.setTextColor(TEXT);
        phoneNumber.setHintTextColor(MUTED);
        phoneNumber.setTextSize(20);
        phoneNumber.setPadding(12, 8, 12, 8);
        phoneNumber.setBackgroundColor(PANEL);
        content.addView(phoneNumber, new LinearLayout.LayoutParams(-1, 52));
        String[] keys = {"1","2","3","4","5","6","7","8","9","*","0","#"};
        for (int r = 0; r < 4; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            content.addView(row);
            for (int col = 0; col < 3; col++) {
                final String key = keys[r * 3 + col];
                addControl(row, key, v -> phoneNumber.append(key));
            }
        }
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(actions);
        addControl(actions, "SİL", v -> {
            if (phoneNumber.length() > 0)
                phoneNumber.getText().delete(phoneNumber.length() - 1, phoneNumber.length());
        });
        addControl(actions, "ARA", v -> dialPhone(phoneNumber.getText().toString()));
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(tabs);
        addControl(tabs, "SON ARAMALAR", v -> loadPhoneList("SON ARAMALAR"));
        addControl(tabs, "REHBER", v -> loadPhoneList("REHBER"));
        phoneItems = new LinearLayout(this);
        phoneItems.setOrientation(LinearLayout.VERTICAL);
        content.addView(phoneItems);
        loadPhoneList("SON ARAMALAR");
    }

    private void dialPhone(String value) {
        String number = value == null ? "" : value.trim();
        if (number.isEmpty()) return;
        try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))); }
        catch (Exception ignored) { }
    }

    private void loadPhoneList(String mode) {
        phoneListMode = mode;
        if (phoneItems == null) return;
        phoneItems.removeAllViews();
        boolean contacts = "REHBER".equals(mode);
        String permission = contacts ? android.Manifest.permission.READ_CONTACTS : android.Manifest.permission.READ_CALL_LOG;
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            addInfoCard("İZİN GEREKLİ", contacts ? "Rehberi göstermek için KugaDrive'a Rehber izni ver." :
                    "Son aramaları göstermek için KugaDrive'a Arama geçmişi izni ver.");
            return;
        }
        android.net.Uri uri = contacts ? ContactsContract.CommonDataKinds.Phone.CONTENT_URI : CallLog.Calls.CONTENT_URI;
        String[] projection = contacts ?
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER} :
                new String[]{CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE};
        String order = contacts ? ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC" :
                CallLog.Calls.DATE + " DESC";
        android.database.Cursor cursor = getContentResolver().query(uri, projection, null, null, order);
        if (cursor == null) return;
        int count = 0;
        try {
            while (cursor.moveToNext() && count < 40) {
                String name = cursor.getString(0);
                String number = cursor.getString(1);
                String detail = number == null ? "" : number;
                if (!contacts) {
                    int type = cursor.getInt(2);
                    String kind = type == CallLog.Calls.MISSED_TYPE ? "Cevapsız" :
                            type == CallLog.Calls.INCOMING_TYPE ? "Gelen" : "Giden";
                    detail = kind + "  •  " + detail;
                }
                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setBackgroundColor(PANEL);
                item.setPadding(12, 7, 12, 7);
                TextView title = new TextView(this);
                title.setText(name == null ? detail : name);
                title.setTextColor(COPPER);
                title.setTextSize(14);
                item.addView(title);
                TextView subtitle = new TextView(this);
                subtitle.setText(detail);
                subtitle.setTextColor(TEXT);
                subtitle.setTextSize(11);
                item.addView(subtitle);
                item.setOnClickListener(v -> {
                    if (phoneNumber != null) phoneNumber.setText(number == null ? "" : number);
                    dialPhone(number);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = 5;
                phoneItems.addView(item, lp);
                count++;
            }
        } finally { cursor.close(); }
        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText("Kayıt bulunamadı");
            empty.setTextColor(TEXT);
            phoneItems.addView(empty);
        }
    }

    public void onResume() {
        Log.i(TAG, "onResume: Kuga dashboard visible");
        super.onResume();
        applyHeroImage();
    }

    private void applyHeroImage() {
        if (heroImage == null) return;
        String savedImage = getSharedPreferences("kuga_dashboard", MODE_PRIVATE)
                .getString("hero_image_uri", null);
        if (savedImage == null) {
            heroImage.setImageResource(com.kugadrive.app.R.drawable.kuga_copper_hero);
            return;
        }
        try {
            heroImage.setImageURI(Uri.parse(savedImage));
            if (heroImage.getDrawable() == null) {
                heroImage.setImageResource(com.kugadrive.app.R.drawable.kuga_copper_hero);
            }
        } catch (Exception ignored) {
            heroImage.setImageResource(com.kugadrive.app.R.drawable.kuga_copper_hero);
        }
    }

    private void showHome() {
        currentPage = "ANA SAYFA";
        content.removeAllViews();
        TextView eyebrow = new TextView(this);
        eyebrow.setText("2017 FORD KUGA  |  COPPER EDITION");
        eyebrow.setTextColor(COPPER);
        eyebrow.setTextSize(15);
        eyebrow.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        content.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("YOLCULUĞA\nHOŞ GELDİNİZ");
        title.setTextColor(TEXT);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(0, 14, 0, 10);
        content.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("KUGA COPPER EDITION");
        subtitle.setTextColor(COPPER);
        subtitle.setTextSize(15);
        content.addView(subtitle);

        heroImage = new ImageView(this);
        applyHeroImage();
        ImageView hero = heroImage;
        hero.setScaleType(ImageView.ScaleType.FIT_CENTER);
        hero.setAdjustViewBounds(true);
        hero.setContentDescription("Ford Kuga Copper Edition - tam araç görünümü");
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, 0);
        heroParams.height = (int) (190 * getResources().getDisplayMetrics().density);
        heroParams.topMargin = (int) (4 * getResources().getDisplayMetrics().density);
        heroParams.bottomMargin = (int) (4 * getResources().getDisplayMetrics().density);
        content.addView(hero, heroParams);

        TextView section = new TextView(this);
        section.setText("HIZLI ERİŞİM");
        section.setTextColor(MUTED);
        section.setTextSize(14);
        section.setPadding(0, 8, 0, 4);
        content.addView(section);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row1);
        addHomeCard(row1, "YOUTUBE", "Video uygulaması");
        addHomeCard(row1, "EKRAN YANSITMA", "Telefon ekranı");

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row2);
        addHomeCard(row2, "RADYO", "İnternet radyosu");
        addHomeCard(row2, "MEDYA", "Müzik arşivi");

        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row3);
        addHomeCard(row3, "TELEFONU KULLAN", "Uygulamalar");
        addHomeCard(row3, "WEB", "İnternet");

        LinearLayout row4 = new LinearLayout(this);
        row4.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row4);
        addHomeCard(row4, "YOL TARİFİ", "Navigasyon");
        addHomeCard(row4, "ARAÇ UYGULAMALARI", "Uygulama listesi");
    }

    private void addHomeCard(LinearLayout row, String title, String subtitle) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundColor(PANEL);
        card.setPadding(10, 6, 8, 6);
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(COPPER);
        heading.setTextSize(12);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.addView(heading);
        TextView detail = new TextView(this);
        detail.setText(subtitle);
        detail.setTextColor(MUTED);
        detail.setTextSize(10);
        card.addView(detail);
        card.setOnClickListener(v -> openPage(title));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 62, 1f);
        lp.setMargins(0, 5, 10, 5);
        row.addView(card, lp);
    }

    private void showMediaPage(String title, String folderId) {
        currentPage = title;
        content.removeAllViews();
        addHeading(title);
        boolean isRadio = "RADYO".equals(title);

        LinearLayout playerCard = new LinearLayout(this);
        playerCard.setOrientation(LinearLayout.HORIZONTAL);
        playerCard.setGravity(Gravity.CENTER_VERTICAL);
        playerCard.setBackgroundColor(PANEL);
        playerCard.setPadding(12, 10, 12, 10);

        playerArt = new ImageView(this);
        playerArt.setImageResource(android.R.drawable.ic_media_play);
        playerArt.setColorFilter(COPPER);
        playerArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        playerArt.setBackgroundColor(PANEL_ALT);
        LinearLayout.LayoutParams artParams = new LinearLayout.LayoutParams(116, 116);
        artParams.rightMargin = 14;
        playerCard.addView(playerArt, artParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setGravity(Gravity.CENTER_VERTICAL);
        playerTitle = new TextView(this);
        playerTitle.setText(isRadio ? "Henüz istasyon seçilmedi" : "Henüz parça seçilmedi");
        playerTitle.setTextColor(TEXT);
        playerTitle.setTextSize(18);
        playerTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        details.addView(playerTitle);

        playerArtist = new TextView(this);
        playerArtist.setText(isRadio ? "Canlı yayın listesinden bir istasyon seç" : "Müzik listesinden bir parça seç");
        playerArtist.setTextColor(MUTED);
        playerArtist.setTextSize(13);
        details.addView(playerArtist);

        playerStatus = new TextView(this);
        playerStatus.setText("KUGA COPPER PLAYER");
        playerStatus.setTextColor(COPPER);
        playerStatus.setTextSize(10);
        playerStatus.setPadding(0, 5, 0, 0);
        details.addView(playerStatus);

        playerSeek = new SeekBar(this);
        playerSeek.setMax(100);
        if (isRadio) playerSeek.setVisibility(View.GONE);
        playerSeek.setProgressTintList(android.content.res.ColorStateList.valueOf(COPPER));
        playerSeek.setThumbTintList(android.content.res.ColorStateList.valueOf(COPPER));
        playerSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { userSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                userSeeking = false;
                if (controller != null) controller.getTransportControls().seekTo(seekBar.getProgress() * 1000L);
            }
        });
        details.addView(playerSeek);

        LinearLayout transport = new LinearLayout(this);
        transport.setOrientation(LinearLayout.HORIZONTAL);
        addControl(transport, "|◀", v -> { if (controller != null) controller.getTransportControls().skipToPrevious(); });
        if (!isRadio) addControl(transport, "◀◀", v -> { if (controller != null) controller.getTransportControls().rewind(); });
        playerPlay = new TextView(this);
        playerPlay.setText("▶");
        playerPlay.setTextColor(BG);
        playerPlay.setTextSize(18);
        playerPlay.setGravity(Gravity.CENTER);
        playerPlay.setBackgroundColor(COPPER);
        playerPlay.setOnClickListener(v -> togglePlayback());
        transport.addView(playerPlay, new LinearLayout.LayoutParams(0, 44, 1.2f));
        if (!isRadio) addControl(transport, "▶▶", v -> { if (controller != null) controller.getTransportControls().fastForward(); });
        addControl(transport, "▶|", v -> { if (controller != null) controller.getTransportControls().skipToNext(); });
        details.addView(transport);
        playerCard.addView(details, new LinearLayout.LayoutParams(0, -1, 1f));
        content.addView(playerCard, new LinearLayout.LayoutParams(-1, -2));

        TextView label = new TextView(this);
        label.setText(isRadio ? "CANLI İSTASYONLAR" : "MÜZİK ARŞİVİ");
        label.setTextColor(COPPER);
        label.setTextSize(13);
        label.setPadding(0, 12, 0, 6);
        content.addView(label);
        items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        content.addView(items);
        showFolder(folderId);
        updatePlayerUi();
        mediaHandler.removeCallbacks(playerRefresh);
        mediaHandler.post(playerRefresh);
    }

    private void updatePlayerUi() {
        if (controller == null || playerTitle == null) return;
        MediaMetadataCompat metadata = controller.getMetadata();
        if (metadata != null) {
            CharSequence title = metadata.getText(MediaMetadataCompat.METADATA_KEY_TITLE);
            CharSequence artist = metadata.getText(MediaMetadataCompat.METADATA_KEY_ARTIST);
            playerTitle.setText(title == null ? "Bilinmeyen parça" : title);
            playerArtist.setText(artist == null ? "Bilinmeyen sanatçı" : artist);
            String art = metadata.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI);
            if (art == null) art = metadata.getString(MediaMetadataCompat.METADATA_KEY_ART_URI);
            if (art != null && playerArt != null) {
                try { playerArt.setColorFilter(null); playerArt.setImageURI(Uri.parse(art)); }
                catch (Exception ignored) { }
            }
            long duration = metadata.getLong(MediaMetadataCompat.METADATA_KEY_DURATION);
            if (playerSeek != null && duration > 0) playerSeek.setMax((int) Math.min(Integer.MAX_VALUE, duration / 1000L));
        }
        PlaybackStateCompat state = controller.getPlaybackState();
        boolean playing = state != null && state.getState() == PlaybackStateCompat.STATE_PLAYING;
        playerPlay.setText(playing ? "❚❚" : "▶");
        if (playerStatus != null) {
            playerStatus.setText(playing ? ("RADYO".equals(currentPage) ? "CANLI YAYIN" : "ŞİMDİ ÇALIYOR") :
                    state != null && state.getState() == PlaybackStateCompat.STATE_BUFFERING ? "YAYINA BAĞLANIYOR" :
                    state != null && state.getState() == PlaybackStateCompat.STATE_ERROR ? "YAYIN HATASI" :
                    state != null && state.getState() == PlaybackStateCompat.STATE_PAUSED ? "DURAKLATILDI" : "KUGA COPPER PLAYER");
        }
        if (state != null && playerSeek != null && !userSeeking) {
            long position = state.getPosition();
            if (playing && state.getLastPositionUpdateTime() > 0)
                position += Math.max(0L, SystemClock.elapsedRealtime() - state.getLastPositionUpdateTime());
            playerSeek.setProgress((int) Math.min(Integer.MAX_VALUE, Math.max(0L, position / 1000L)));
        }
    }

    private void addHeading(String title) {
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(COPPER);
        heading.setTextSize(25);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setPadding(0, 0, 0, 16);
        content.addView(heading);
    }

    private void addInfoCard(String title, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(PANEL);
        card.setPadding(18, 16, 18, 16);
        TextView h = new TextView(this);
        h.setText(title);
        h.setTextColor(COPPER);
        h.setTextSize(17);
        h.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.addView(h);
        TextView d = new TextView(this);
        d.setText(description);
        d.setTextColor(TEXT);
        d.setTextSize(15);
        d.setPadding(0, 8, 0, 0);
        card.addView(d);
        content.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addControl(LinearLayout row, String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(listener);
        row.addView(button, new LinearLayout.LayoutParams(0, 58, 1f));
    }

    private void showFolder(String id) {
        selectedFolder = id;
        if (browser == null || !browser.isConnected() || items == null) return;
        items.removeAllViews();
        browser.unsubscribe(id);
        browser.subscribe(id, new MediaBrowserCompat.SubscriptionCallback() {
            @Override public void onChildrenLoaded(@NonNull String parentId,
                    @NonNull List<MediaBrowserCompat.MediaItem> children) {
                if (items == null) return;
                items.removeAllViews();
                for (MediaBrowserCompat.MediaItem child : children) {
                    MediaDescriptionCompat description = child.getDescription();
                    LinearLayout row = new LinearLayout(MainCarActivity.this);
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setBackgroundColor(PANEL);
                    row.setPadding(14, 9, 12, 9);
                    TextView title = new TextView(MainCarActivity.this);
                    title.setText(description.getTitle() == null ? "Medya" : description.getTitle().toString());
                    title.setTextColor(TEXT);
                    title.setTextSize(15);
                    title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    row.addView(title);
                    if (description.getSubtitle() != null) {
                        TextView subtitle = new TextView(MainCarActivity.this);
                        subtitle.setText("RADYO".equals(currentPage) ? "CANLI • " + description.getSubtitle() : description.getSubtitle());
                        subtitle.setTextColor(MUTED);
                        subtitle.setTextSize(12);
                        row.addView(subtitle);
                    }
                    row.setOnClickListener(v -> {
                        if (child.isBrowsable()) showFolder(child.getMediaId());
                        else if (controller != null) controller.getTransportControls()
                                .playFromMediaId(child.getMediaId(), null);
                    });
                    LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                    rowParams.bottomMargin = 6;
                    items.addView(row, rowParams);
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
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextColor(TEXT);
        text.setTextSize(16);
        text.setPadding(12, 20, 12, 20);
        items.addView(text);
    }

    @Override public void onDestroy() {
        mirrorStartRequested = false;
        mirrorDisplayId = -1;
        KugaShizukuMirror.INSTANCE.release();
        mirrorInputExecutor.shutdownNow();
        mediaHandler.removeCallbacks(playerRefresh);
        if (youtubeWebView != null) {
            youtubeWebView.stopLoading();
            youtubeWebView.loadUrl("about:blank");
            youtubeWebView.destroy();
            youtubeWebView = null;
        }
        if (browser != null) {
            try { browser.disconnect(); } catch (Exception ignored) { }
        }
        super.onDestroy();
    }
}