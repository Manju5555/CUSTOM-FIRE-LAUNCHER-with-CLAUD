package com.prasad.firehome;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 5-column wide rectangular banner launcher with top Wi-Fi & Settings buttons. */
public class HomeActivity extends Activity {

    private static final String PREFS = "firehome";
    private static final String KEY_ORDER = "order";
    private static final String KEY_HIDDEN = "hidden";
    private static final String KEY_WALL = "wall";
    private static final String KEY_LAT = "lat";
    private static final String KEY_LON = "lon";
    private static final String KEY_CITY = "city";
    private static final String KEY_CORNER_PCT = "corner_pct";
    private static final String KEY_CRICKET_ENABLED = "cricket_pill";

    private static final int ID_BTN_CLEAN = 2000;
    private static final int ID_BTN_WIFI = 2001;
    private static final int ID_BTN_SETTINGS = 2002;
    private static final int ID_BTN_OPTIONS = 2003;
    private static final int ID_GRID = 2004;
    private static final int ID_BTN_WEATHER = 2005;
    private static final int ID_BTN_TV_SETTINGS = 2006;
    private static final int ID_BTN_CRICKET = 2007;

    private static final int[][] GRADIENTS = {
            {0xFF0D9488, 0xFF064E3B}, // 1. Emerald Mint & Deep Teal
            {0xFF0284C7, 0xFF1E3A8A}, // 2. Ocean Cyan & Royal Blue
            {0xFF06B6D4, 0xFF312E81}, // 3. Tropical Aqua & Midnight Indigo
            {0xFFE11D48, 0xFF4C0519}, // 4. Sunset Coral & Deep Berry
            {0xFF7C3AED, 0xFF2E1065}, // 5. Electric Violet & Deep Plum
            {0xFF16A34A, 0xFF14532D}, // 6. Forest Sage & Pine Green
            {0xFFD97706, 0xFF78350F}, // 7. Golden Amber & Warm Bronze
            {0xFF2563EB, 0xFF0F172A}, // 8. Sky Azure & Sapphire Night
            {0xFFDB2777, 0xFF500724}, // 9. Rose Magenta & Velvet Wine
            {0xFF14B8A6, 0xFF0F172A}, // 10. Lagoon Turquoise & Sea Slate
            {0xFF65A30D, 0xFF064E3B}, // 11. Aurora Lime & Deep Emerald
            {0xFFEA580C, 0xFF431407}, // 12. Tangerine Copper & Espresso
            {0xFF0EA5E9, 0xFF1E293B}, // 13. Nordic Ice & Steel Blue
            {0xFF9333EA, 0xFF172554}, // 14. Amethyst Orchid & Royal Navy
            {0xFF334155, 0xFF090D16}, // 15. Classic Carbon & Obsidian
    };

    private static final String[] WALLPAPER_NAMES = {
            "1. Emerald Mint & Deep Teal",
            "2. Ocean Cyan & Royal Blue",
            "3. Tropical Aqua & Midnight Indigo",
            "4. Sunset Coral & Deep Berry",
            "5. Electric Violet & Deep Plum",
            "6. Forest Sage & Pine Green",
            "7. Golden Amber & Warm Bronze",
            "8. Sky Azure & Sapphire Night",
            "9. Rose Magenta & Velvet Wine",
            "10. Lagoon Turquoise & Sea Slate",
            "11. Aurora Lime & Deep Emerald",
            "12. Tangerine Copper & Espresso",
            "13. Nordic Ice & Steel Blue",
            "14. Amethyst Orchid & Royal Navy",
            "15. Classic Carbon & Obsidian"
    };

    private static final int[] BANNER_ACCENTS = {
            0xFF1E3A5F, 0xFF2D234A, 0xFF1B4332, 0xFF4A1D24, 0xFF2C3E50, 0xFF3B2F2F
    };

    private static class AppItem {
        String id;
        String label;
        Drawable banner;
        Drawable icon;
        int[] cardColors;
        Intent launch;
    }

    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<AppItem> items = new ArrayList<>();
    private AppAdapter adapter;
    private GridView grid;
    private ImageView wallpaper;
    private TextView weatherView;
    private TextView ramStoragePill;
    private TextView wifiBtn;
    private TextView cricketPill;
    private TextView screensaverCricketView;
    private Typeface thickFont;
    private final List<String> cricketMatchLines = new ArrayList<>();
    private JSONObject lastWeatherJson;
    private String lastWeatherCity = "Mysore";
    private FrameLayout screensaverOverlay;
    private LinearLayout screensaverCard;
    private TextView screensaverWeatherView;
    private boolean screensaverActive = false;
    private long screensaverStartMs = 0;
    private int driftStep = 0;
    private static final long SCREENSAVER_IDLE_MS = 5 * 60 * 1000L; // 5 minutes
    private int selectedAfterMove = -1;

    private final Runnable screensaverIdleTrigger = new Runnable() {
        @Override
        public void run() {
            startScreensaver();
        }
    };

    private final Runnable screensaverDriftTick = new Runnable() {
        @Override
        public void run() {
            if (!screensaverActive || screensaverCard == null) return;
            driftStep++;
            double angle = driftStep * 0.65;
            float dx = (float) (Math.sin(angle) * dp(210));
            float dy = (float) (Math.cos(angle * 0.75) * dp(115));
            screensaverCard.animate()
                    .translationX(dx)
                    .translationY(dy)
                    .setDuration(4200)
                    .start();
            handler.postDelayed(this, 4200);
        }
    };

    private final Runnable weatherTick = new Runnable() {
        @Override
        public void run() {
            applyWallpaper();
            fetchWeather();
            handler.postDelayed(this, 30 * 60 * 1000L);
        }
    };

    private final Runnable ramStatsTick = new Runnable() {
        @Override
        public void run() {
            updateRamStoragePill();
            updateNetworkAndBluetoothBadges();
            handler.postDelayed(this, 5000L);
        }
    };

    private final Runnable cricketTick = new Runnable() {
        @Override
        public void run() {
            if (isCricketEnabled()) {
                fetchCricketScores();
                handler.postDelayed(this, 30 * 1000L);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!prefs.contains(KEY_WALL)) {
            prefs.edit().putInt(KEY_WALL, -2).apply(); // Default to Auto Day/Night Mode
        }
        buildUi();
        applyWallpaper();
        if (getIntent() != null && getIntent().getBooleanExtra("screensaver", false)) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    startScreensaver();
                }
            }, 300);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ensureAccessibilityEnabled();
        applyWallpaper();
        loadApps();
        handler.removeCallbacks(weatherTick);
        handler.post(weatherTick);
        handler.removeCallbacks(ramStatsTick);
        handler.post(ramStatsTick);
        handler.removeCallbacks(cricketTick);
        updateCricketPillVisibility();
        if (isCricketEnabled()) {
            handler.post(cricketTick);
        }
        resetIdleTimer();
    }

    private void ensureAccessibilityEnabled() {
        try {
            String svc = getPackageName() + "/" + HomeAccessibilityService.class.getName();
            String cur = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (cur == null || !cur.contains(svc)) {
                Settings.Secure.putString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, svc);
            }
            Settings.Secure.putInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(weatherTick);
        handler.removeCallbacks(ramStatsTick);
        handler.removeCallbacks(cricketTick);
        handler.removeCallbacks(screensaverIdleTrigger);
        handler.removeCallbacks(screensaverDriftTick);
        if (screensaverActive) {
            stopScreensaverImmediate();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        ensureAccessibilityEnabled();
        loadApps();
        if (intent != null && intent.getBooleanExtra("screensaver", false)) {
            startScreensaver();
            return;
        }
        if (intent != null && intent.getBooleanExtra("clean_ram", false)) {
            if (screensaverActive) stopScreensaverImmediate();
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    cleanRam();
                }
            }, 250);
            return;
        }
        if (screensaverActive) {
            stopScreensaver();
        }
        resetIdleTimer();
        if (intent != null && Intent.ACTION_MAIN.equals(intent.getAction()) && grid != null) {
            grid.smoothScrollToPosition(0);
            grid.requestFocus();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (screensaverActive) {
            if (System.currentTimeMillis() - screensaverStartMs > 600
                    && event.getAction() == KeyEvent.ACTION_DOWN) {
                stopScreensaver();
            }
            return true;
        }
        resetIdleTimer();
        return super.dispatchKeyEvent(event);
    }

    private void resetIdleTimer() {
        handler.removeCallbacks(screensaverIdleTrigger);
        handler.postDelayed(screensaverIdleTrigger, SCREENSAVER_IDLE_MS);
    }

    private void startScreensaver() {
        if (screensaverOverlay == null || screensaverActive) return;
        screensaverActive = true;
        screensaverStartMs = System.currentTimeMillis();
        handler.removeCallbacks(screensaverIdleTrigger);
        handler.removeCallbacks(screensaverDriftTick);
        if (weatherView != null && weatherView.getText().length() > 0 && screensaverWeatherView != null) {
            screensaverWeatherView.setText(weatherView.getText());
        }
        screensaverCard.setTranslationX(0f);
        screensaverCard.setTranslationY(0f);
        screensaverOverlay.setAlpha(0f);
        screensaverOverlay.setVisibility(View.VISIBLE);
        screensaverOverlay.animate().alpha(1f).setDuration(800).start();
        handler.postDelayed(screensaverDriftTick, 400);
    }

    private void stopScreensaver() {
        if (!screensaverActive || screensaverOverlay == null) return;
        screensaverActive = false;
        handler.removeCallbacks(screensaverDriftTick);
        screensaverOverlay.animate().alpha(0f).setDuration(320).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (!screensaverActive && screensaverOverlay != null) {
                    screensaverOverlay.setVisibility(View.GONE);
                }
            }
        }).start();
        resetIdleTimer();
    }

    private void stopScreensaverImmediate() {
        screensaverActive = false;
        handler.removeCallbacks(screensaverDriftTick);
        if (screensaverOverlay != null) {
            screensaverOverlay.animate().cancel();
            screensaverOverlay.setAlpha(0f);
            screensaverOverlay.setVisibility(View.GONE);
        }
    }

    @Override
    public void onBackPressed() {
        // Home screen: do nothing.
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showMainMenu();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // ---------------------------------------------------------------- UI

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private Typeface getThickFont() {
        if (thickFont != null) return thickFont;
        Typeface tf = Typeface.create("sans-serif-black", Typeface.BOLD);
        try {
            tf = Typeface.create(Typeface.createFromAsset(getAssets(), "fonts/clock_thick.ttf"), Typeface.BOLD);
        } catch (Throwable ignored) {
        }
        thickFont = tf;
        return thickFont;
    }

    private TextView makeTopButton(int id, String text, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setId(id);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setPadding(dp(11), dp(7), dp(11), dp(7));
        b.setFocusable(true);
        b.setFocusableInTouchMode(false);
        b.setClickable(true);
        b.setNextFocusDownId(ID_GRID);

        StateListDrawable bg = new StateListDrawable();
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0x66FFFFFF);
        focused.setCornerRadius(dp(22));
        focused.setStroke(dp(2), Color.WHITE);

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(0x38FFFFFF);
        normal.setCornerRadius(dp(22));
        normal.setStroke(dp(1), 0x44FFFFFF);

        bg.addState(new int[]{android.R.attr.state_focused}, focused);
        bg.addState(new int[]{android.R.attr.state_selected}, focused);
        bg.addState(new int[]{}, normal);
        b.setBackground(bg);
        b.setOnClickListener(click);
        b.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.animate()
                        .scaleX(hasFocus ? 1.07f : 1.0f)
                        .scaleY(hasFocus ? 1.07f : 1.0f)
                        .translationZ(hasFocus ? dp(8) : 0f)
                        .setDuration(150)
                        .start();
            }
        });
        return b;
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        wallpaper = new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaper, new FrameLayout.LayoutParams(-1, -1));

        View dim = new View(this);
        dim.setBackgroundColor(0x1C000000);
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(28), dp(22), dp(28), dp(14));
        column.setClipChildren(false);
        column.setClipToPadding(false);
        root.addView(column, new FrameLayout.LayoutParams(-1, -1));

        // Top Header Row: Clock/Date on left, Weather + Wi-Fi & Settings buttons on right
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setClipChildren(false);
        header.setClipToPadding(false);
        column.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout clockWrap = new LinearLayout(this);
        clockWrap.setOrientation(LinearLayout.HORIZONTAL);
        clockWrap.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        header.addView(clockWrap, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);
        clockBox.setPadding(dp(14), dp(6), dp(14), dp(6));
        GradientDrawable clockBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x2E0F172A, 0x1EFFFFFF});
        clockBg.setCornerRadius(dp(16));
        clockBg.setStroke(dp(1), 0x44FFFFFF);
        clockBox.setBackground(clockBg);
        clockWrap.addView(clockBox, new LinearLayout.LayoutParams(-2, -2));

        Typeface clockTf = getThickFont();

        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm:ss a");
        clock.setFormat24Hour("h:mm:ss a");
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(26);
        clock.setSingleLine(true);
        clock.setTypeface(clockTf);
        clock.setShadowLayer(4f, 0f, 2f, 0x66000000);
        clockBox.addView(clock);

        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEE, d MMM");
        date.setFormat24Hour("EEE, d MMM");
        date.setTextColor(0xDDE0F2FE);
        date.setTextSize(13);
        date.setSingleLine(true);
        date.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        clockBox.addView(date);

        weatherView = new TextView(this);
        weatherView.setId(ID_BTN_WEATHER);
        weatherView.setTextColor(Color.WHITE);
        weatherView.setTextSize(15);
        weatherView.setSingleLine(true);
        weatherView.setGravity(Gravity.CENTER);
        weatherView.setPadding(dp(10), dp(6), dp(10), dp(6));
        weatherView.setFocusable(true);
        weatherView.setFocusableInTouchMode(false);
        weatherView.setClickable(true);
        weatherView.setNextFocusDownId(ID_GRID);
        weatherView.setNextFocusRightId(ID_BTN_CLEAN);
        StateListDrawable wBg = new StateListDrawable();
        GradientDrawable wFocus = new GradientDrawable();
        wFocus.setColor(0x5538BDF8);
        wFocus.setCornerRadius(dp(20));
        wFocus.setStroke(dp(2), Color.WHITE);
        GradientDrawable wNorm = new GradientDrawable();
        wNorm.setColor(0x22FFFFFF);
        wNorm.setCornerRadius(dp(20));
        wNorm.setStroke(dp(1), 0x33FFFFFF);
        wBg.addState(new int[]{android.R.attr.state_focused}, wFocus);
        wBg.addState(new int[]{android.R.attr.state_selected}, wFocus);
        wBg.addState(new int[]{}, wNorm);
        weatherView.setBackground(wBg);
        weatherView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openWeatherDialog();
            }
        });
        weatherView.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.animate()
                        .scaleX(hasFocus ? 1.07f : 1.0f)
                        .scaleY(hasFocus ? 1.07f : 1.0f)
                        .translationZ(hasFocus ? dp(8) : 0f)
                        .setDuration(150)
                        .start();
            }
        });
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-2, -2);
        wp.rightMargin = dp(6);
        header.addView(weatherView, wp);

        // Live RAM & Storage Status Pill right next to Clean RAM
        ramStoragePill = new TextView(this);
        ramStoragePill.setTextColor(0xFFE8FFF3);
        ramStoragePill.setTextSize(12);
        ramStoragePill.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        ramStoragePill.setGravity(Gravity.CENTER);
        ramStoragePill.setSingleLine(true);
        ramStoragePill.setPadding(dp(9), dp(6), dp(9), dp(6));
        ramStoragePill.setFocusable(false);
        ramStoragePill.setClickable(false);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.rightMargin = dp(6);
        header.addView(ramStoragePill, rp);
        updateRamStoragePill();

        // Top Bar Action Buttons: Clean RAM, Wi-Fi, Settings, Options
        TextView cleanBtn = makeTopButton(ID_BTN_CLEAN, "\uD83E\uDDF9 Clean RAM", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cleanRam();
            }
        });
        LinearLayout.LayoutParams bp0 = new LinearLayout.LayoutParams(-2, -2);
        bp0.rightMargin = dp(6);
        header.addView(cleanBtn, bp0);

        wifiBtn = makeTopButton(ID_BTN_WIFI, "\uD83D\uDCF6 Wi-Fi", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openWifiSettings();
            }
        });
        LinearLayout.LayoutParams bp1 = new LinearLayout.LayoutParams(-2, -2);
        bp1.rightMargin = dp(6);
        header.addView(wifiBtn, bp1);

        TextView tvSettingsBtn = makeTopButton(ID_BTN_TV_SETTINGS, "\uD83D\uDD27 Fire TV", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSystemSettingsDirect();
            }
        });
        LinearLayout.LayoutParams bpTv = new LinearLayout.LayoutParams(-2, -2);
        bpTv.rightMargin = dp(6);
        header.addView(tvSettingsBtn, bpTv);

        TextView settingsBtn = makeTopButton(ID_BTN_SETTINGS, "\u2699\uFE0F Settings", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMainSettings();
            }
        });
        LinearLayout.LayoutParams bp2 = new LinearLayout.LayoutParams(-2, -2);
        bp2.rightMargin = dp(6);
        header.addView(settingsBtn, bp2);

        TextView optionsBtn = makeTopButton(ID_BTN_OPTIONS, "\u2630 Options", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMainMenu();
            }
        });
        header.addView(optionsBtn, new LinearLayout.LayoutParams(-2, -2));

        cleanBtn.setNextFocusLeftId(ID_BTN_WEATHER);
        cleanBtn.setNextFocusRightId(ID_BTN_WIFI);
        wifiBtn.setNextFocusLeftId(ID_BTN_CLEAN);
        wifiBtn.setNextFocusRightId(ID_BTN_TV_SETTINGS);
        tvSettingsBtn.setNextFocusLeftId(ID_BTN_WIFI);
        tvSettingsBtn.setNextFocusRightId(ID_BTN_SETTINGS);
        settingsBtn.setNextFocusLeftId(ID_BTN_TV_SETTINGS);
        settingsBtn.setNextFocusRightId(ID_BTN_OPTIONS);
        optionsBtn.setNextFocusLeftId(ID_BTN_SETTINGS);
        updateNetworkAndBluetoothBadges();

        // 5-column wide rectangular app grid
        grid = new GridView(this);
        grid.setId(ID_GRID);
        grid.setNumColumns(5);
        grid.setHorizontalSpacing(dp(18));
        grid.setVerticalSpacing(dp(12));
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(dp(8), dp(14), dp(8), dp(10));
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setDrawSelectorOnTop(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setFocusable(true);
        grid.setNextFocusUpId(ID_BTN_CLEAN);
        adapter = new AppAdapter();
        grid.setAdapter(adapter);
        column.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1f));

        grid.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateGridZoom();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                updateGridZoom();
            }
        });
        grid.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                updateGridZoom();
            }
        });

        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                launch(items.get(pos));
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                showItemMenu(pos);
                return true;
            }
        });

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setClipChildren(false);
        bottomBar.setClipToPadding(false);

        TextView hint = new TextView(this);
        hint.setText("Hold OK on an app: move / hide   \u2022   Press UP for Top Bar   \u2022   Menu: options");
        hint.setTextColor(0x99FFFFFF);
        hint.setTextSize(13);
        hint.setSingleLine(true);
        bottomBar.addView(hint, new LinearLayout.LayoutParams(0, -2, 1f));

        cricketPill = new TextView(this);
        cricketPill.setId(ID_BTN_CRICKET);
        cricketPill.setText("\uD83C\uDFCF Loading cricket...");
        cricketPill.setTextColor(0xFFE0F2FE);
        cricketPill.setTextSize(13);
        cricketPill.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        cricketPill.setSingleLine(true);
        cricketPill.setGravity(Gravity.CENTER);
        cricketPill.setPadding(dp(14), dp(6), dp(14), dp(6));
        cricketPill.setFocusable(true);
        cricketPill.setFocusableInTouchMode(false);
        cricketPill.setClickable(true);
        cricketPill.setNextFocusUpId(ID_GRID);
        StateListDrawable cBg = new StateListDrawable();
        GradientDrawable cFocus = new GradientDrawable();
        cFocus.setColor(0x660284C7);
        cFocus.setCornerRadius(dp(18));
        cFocus.setStroke(dp(2), Color.WHITE);
        GradientDrawable cNorm = new GradientDrawable();
        cNorm.setColor(0x400F172A);
        cNorm.setCornerRadius(dp(18));
        cNorm.setStroke(dp(1), 0x6638BDF8);
        cBg.addState(new int[]{android.R.attr.state_focused}, cFocus);
        cBg.addState(new int[]{android.R.attr.state_selected}, cFocus);
        cBg.addState(new int[]{}, cNorm);
        cricketPill.setBackground(cBg);
        cricketPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCricketDialog();
            }
        });
        cricketPill.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.animate()
                        .scaleX(hasFocus ? 1.06f : 1.0f)
                        .scaleY(hasFocus ? 1.06f : 1.0f)
                        .setDuration(140)
                        .start();
            }
        });
        bottomBar.addView(cricketPill, new LinearLayout.LayoutParams(-2, -2));
        column.addView(bottomBar, new LinearLayout.LayoutParams(-1, -2));
        updateCricketPillVisibility();

        // Full-Screen Ambient Screensaver Overlay (fades in after 5 minutes idle)
        screensaverOverlay = new FrameLayout(this);
        screensaverOverlay.setBackgroundColor(0xF604060B);
        screensaverOverlay.setVisibility(View.GONE);
        screensaverOverlay.setAlpha(0f);

        screensaverCard = new LinearLayout(this);
        screensaverCard.setOrientation(LinearLayout.VERTICAL);
        screensaverCard.setGravity(Gravity.CENTER);
        screensaverCard.setPadding(dp(48), dp(34), dp(48), dp(34));
        GradientDrawable ssBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x22FFFFFF, 0x0CFFFFFF});
        ssBg.setCornerRadius(dp(34));
        ssBg.setStroke(dp(1), 0x33FFFFFF);
        screensaverCard.setBackground(ssBg);

        TextClock ssClock = new TextClock(this);
        ssClock.setFormat12Hour("h:mm a");
        ssClock.setFormat24Hour("h:mm a");
        ssClock.setTextColor(0xF5FFFFFF);
        ssClock.setTextSize(82);
        ssClock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        ssClock.setGravity(Gravity.CENTER);
        screensaverCard.addView(ssClock, new LinearLayout.LayoutParams(-2, -2));

        TextClock ssDate = new TextClock(this);
        ssDate.setFormat12Hour("EEEE, d MMMM");
        ssDate.setFormat24Hour("EEEE, d MMMM");
        ssDate.setTextColor(0xBBFFFFFF);
        ssDate.setTextSize(22);
        ssDate.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ssDateLp = new LinearLayout.LayoutParams(-2, -2);
        ssDateLp.topMargin = dp(4);
        screensaverCard.addView(ssDate, ssDateLp);

        screensaverWeatherView = new TextView(this);
        screensaverWeatherView.setText("\u26C5  26\u00B0C  Mysore");
        screensaverWeatherView.setTextColor(0xEEFFFFFF);
        screensaverWeatherView.setTextSize(28);
        screensaverWeatherView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        screensaverWeatherView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ssWeatherLp = new LinearLayout.LayoutParams(-2, -2);
        ssWeatherLp.topMargin = dp(18);
        screensaverCard.addView(screensaverWeatherView, ssWeatherLp);

        screensaverCricketView = new TextView(this);
        screensaverCricketView.setText("");
        screensaverCricketView.setTextColor(0xCC7DD3FC);
        screensaverCricketView.setTextSize(18);
        screensaverCricketView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        screensaverCricketView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ssCricketLp = new LinearLayout.LayoutParams(-2, -2);
        ssCricketLp.topMargin = dp(10);
        screensaverCard.addView(screensaverCricketView, ssCricketLp);

        TextView ssHint = new TextView(this);
        ssHint.setText("\uD83C\uDF19  Ambient Anti-Burn-In Mode   \u2022   Press any button to wake");
        ssHint.setTextColor(0x77FFFFFF);
        ssHint.setTextSize(13);
        ssHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ssHintLp = new LinearLayout.LayoutParams(-2, -2);
        ssHintLp.topMargin = dp(20);
        screensaverCard.addView(ssHint, ssHintLp);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(-2, -2);
        cardLp.gravity = Gravity.CENTER;
        screensaverOverlay.addView(screensaverCard, cardLp);
        root.addView(screensaverOverlay, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
    }

    private void cleanRam() {
        ensureAccessibilityEnabled();
        final ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return;
        ActivityManager.MemoryInfo miBefore = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(miBefore);
        final long beforeMB = miBefore.availMem / (1024L * 1024L);
        final long totalMB = miBefore.totalMem / (1024L * 1024L);

        // Find all running user apps (and launchable heavy apps) where FLAG_STOPPED == 0
        final List<String> runningApps = new ArrayList<>();
        String myPkg = getPackageName();
        PackageManager pm = getPackageManager();
        for (PackageInfo pi : pm.getInstalledPackages(0)) {
            if (pi == null || pi.applicationInfo == null) continue;
            String pkg = pi.packageName;
            if (pkg == null || myPkg.equals(pkg)) continue;
            am.killBackgroundProcesses(pkg);
            ApplicationInfo ai = pi.applicationInfo;
            boolean isSystem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean isStopped = (ai.flags & ApplicationInfo.FLAG_STOPPED) != 0;
            boolean isOverlay = pkg.contains(".overlay.");
            if (!isStopped && !isOverlay && !isSystem) {
                runningApps.add(pkg);
            }
        }
        System.gc();

        if (!runningApps.isEmpty()) {
            Toast.makeText(this, "\uD83E\uDDF9 Closing " + runningApps.size() + " background app"
                    + (runningApps.size() == 1 ? "..." : "s..."), Toast.LENGTH_SHORT).show();
            if (HomeAccessibilityService.startForceStopAll(this, runningApps, beforeMB, totalMB)) {
                return;
            }
        }

        ActivityManager.MemoryInfo miAfter = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(miAfter);
        long afterMB = miAfter.availMem / (1024L * 1024L);
        long freed = Math.max(0L, afterMB - beforeMB);
        String msg = "\uD83E\uDDF9 0 background apps running \u2022 RAM clean ("
                + afterMB + " / " + totalMB + " MB free" + (freed > 0 ? ", +" + freed + " MB" : "") + ")";
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        updateRamStoragePill();
    }

    private void updateRamStoragePill() {
        if (ramStoragePill == null) return;
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            int usedPct = 0;
            boolean lowMem = false;
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                long totalMB = Math.max(1L, mi.totalMem / (1024L * 1024L));
                long availMB = mi.availMem / (1024L * 1024L);
                usedPct = (int) Math.min(100L, Math.max(0L, Math.round(((totalMB - availMB) * 100.0) / totalMB)));
                lowMem = mi.lowMemory;
            }
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            double freeGB = stat.getAvailableBytes() / (1024.0 * 1024.0 * 1024.0);
            String text = String.format(Locale.getDefault(), "RAM %d%% \u2022 %.1fGB", usedPct, freeGB);
            ramStoragePill.setText(text);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(20));
            if (usedPct >= 90 || lowMem) {
                bg.setColor(0x66F44336);
                bg.setStroke(dp(1), 0xCCFF8A80);
                ramStoragePill.setTextColor(Color.WHITE);
            } else if (usedPct >= 78) {
                bg.setColor(0x55FF9800);
                bg.setStroke(dp(1), 0xCCFFB74D);
                ramStoragePill.setTextColor(0xFFFFF8E1);
            } else {
                bg.setColor(0x3300E676);
                bg.setStroke(dp(1), 0x6669F0AE);
                ramStoragePill.setTextColor(0xFFE8FFF3);
            }
            ramStoragePill.setBackground(bg);
        } catch (Throwable ignored) {
        }
    }

    private void openWifiSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_WIFI_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            try {
                Intent i = new Intent();
                i.setClassName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.network.NetworkActivity");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable t2) {
                Toast.makeText(this, "Unable to open Wi-Fi settings", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateNetworkAndBluetoothBadges() {
        if (wifiBtn != null) {
            try {
                ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo ni = cm != null ? cm.getActiveNetworkInfo() : null;
                if (ni != null && ni.isConnected() && ni.getType() == ConnectivityManager.TYPE_WIFI) {
                    WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                    WifiInfo wi = wm != null ? wm.getConnectionInfo() : null;
                    int freq = wi != null ? wi.getFrequency() : 0;
                    String band = freq >= 4900 ? "5G" : (freq >= 2400 ? "2.4G" : "Wi-Fi");
                    int bars = wi != null ? WifiManager.calculateSignalLevel(wi.getRssi(), 4) : 3;
                    String dots = bars >= 3 ? "" : (bars == 2 ? " \u2022\u2022" : " \u2022");
                    wifiBtn.setText("\uD83D\uDCF6 " + band + dots);
                } else if (ni != null && ni.isConnected() && ni.getType() == ConnectivityManager.TYPE_ETHERNET) {
                    wifiBtn.setText("\uD83C\uDF10 LAN");
                } else {
                    wifiBtn.setText("\uD83D\uDCF6 Off");
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private int getCornerPercent() {
        int pct = prefs.getInt(KEY_CORNER_PCT, 25);
        if (pct < 5) pct = 5;
        if (pct > 50) pct = 50;
        return pct;
    }

    private void showCornerRoundnessDialog() {
        final int[] values = {5, 10, 15, 20, 25, 30, 35, 40, 45, 50};
        final String[] labels = new String[values.length];
        int current = getCornerPercent();
        int checkedIdx = 4; // default 25%
        for (int i = 0; i < values.length; i++) {
            int v = values[i];
            if (v == 5) {
                labels[i] = "5%  (Slight roundness)";
            } else if (v == 25) {
                labels[i] = "25%  (Medium rounded)";
            } else if (v == 50) {
                labels[i] = "50%  (Maximum pill / circle)";
            } else {
                labels[i] = v + "%";
            }
            if (v == current) {
                checkedIdx = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Round App Icon Edges (5% - 50%)")
                .setSingleChoiceItems(labels, checkedIdx, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        int chosen = values[which];
                        prefs.edit().putInt(KEY_CORNER_PCT, chosen).apply();
                        if (adapter != null) {
                            adapter.notifyDataSetChanged();
                        }
                        d.dismiss();
                        Toast.makeText(HomeActivity.this,
                                "App icon edges rounded to " + chosen + "%",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openSystemSettingsDirect() {
        HomeAccessibilityService.allowSettingsWindow(4000);
        try {
            Intent i = new Intent("amazon.intent.action.MAINSETTINGS");
            i.setClassName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            try {
                Intent i = new Intent(Settings.ACTION_SETTINGS);
                i.setClassName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.SettingsActivity");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable t2) {
                try {
                    Intent i = new Intent();
                    i.setClassName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.device.DeviceActivity");
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable t3) {
                    Toast.makeText(this, "Unable to open Settings", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void updateGridZoom() {
        if (grid == null) return;
        boolean gridFocused = grid.hasFocus();
        View selected = gridFocused ? grid.getSelectedView() : null;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            boolean isTarget = (child == selected);
            float targetScale = isTarget ? 1.08f : 1.0f;
            float targetZ = isTarget ? dp(14) : 0f;
            child.animate()
                    .scaleX(targetScale)
                    .scaleY(targetScale)
                    .translationZ(targetZ)
                    .setDuration(160)
                    .start();
        }
    }

    private String getCurrentWallpaperName() {
        int cur = prefs.getInt(KEY_WALL, -2);
        if (cur == -2) {
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            boolean isDay = (hour >= 6 && hour < 18);
            return "Auto Day/Night \u2022 " + (isDay ? "Day" : "Night");
        }
        if (cur == -1) return "Custom Photo";
        return WALLPAPER_NAMES[Math.max(0, cur) % WALLPAPER_NAMES.length];
    }

    private void showWallpaperPickerDialog() {
        final String[] options = new String[WALLPAPER_NAMES.length + 1];
        options[0] = "\uD83C\uDF17  Auto Day / Night Mode (Day: Bright Teal \u2022 Night: Electric Violet)";
        for (int i = 0; i < WALLPAPER_NAMES.length; i++) {
            options[i + 1] = WALLPAPER_NAMES[i];
        }
        int cur = prefs.getInt(KEY_WALL, -2);
        int checked = (cur == -2) ? 0 : (Math.max(0, cur) % WALLPAPER_NAMES.length) + 1;
        new AlertDialog.Builder(this)
                .setTitle("Choose Wallpaper (Auto Day/Night + 15 Dual-Color Themes)")
                .setSingleChoiceItems(options, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            prefs.edit().putInt(KEY_WALL, -2).apply();
                            applyWallpaper();
                            d.dismiss();
                            Toast.makeText(HomeActivity.this,
                                    "Auto Day / Night Wallpaper Mode enabled",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            int idx = which - 1;
                            prefs.edit().putInt(KEY_WALL, idx).apply();
                            applyWallpaper();
                            d.dismiss();
                            Toast.makeText(HomeActivity.this,
                                    "Wallpaper: " + WALLPAPER_NAMES[idx],
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String getSleepTimerLabel() {
        int rem = HomeAccessibilityService.getSleepRemainingMinutes();
        return rem > 0 ? (rem + " min left") : "Off";
    }

    private void showSleepTimerDialog() {
        final String[] labels = {
                "Off (Cancel Sleep Timer)",
                "15 minutes",
                "30 minutes",
                "60 minutes (1 hour)",
                "90 minutes (1.5 hours)",
                "120 minutes (2 hours)"
        };
        final int[] mins = {0, 15, 30, 60, 90, 120};
        int cur = HomeAccessibilityService.getSleepRemainingMinutes();
        int checked = (cur == 0) ? 0 : -1;
        new AlertDialog.Builder(this)
                .setTitle("\uD83C\uDF19  Sleep Timer (" + getSleepTimerLabel() + ")")
                .setSingleChoiceItems(labels, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        ensureAccessibilityEnabled();
                        int m = mins[which];
                        HomeAccessibilityService.setSleepTimerMinutes(m);
                        d.dismiss();
                        Toast.makeText(HomeActivity.this,
                                m == 0 ? "\uD83C\uDF19 Sleep Timer turned OFF"
                                        : "\uD83C\uDF19 Sleep Timer set for " + m + " minutes",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openMainSettings() {
        final String[] opts = {
                "\uD83C\uDF19  Sleep Timer (" + getSleepTimerLabel() + ")",
                "\uD83C\uDFA8  Choose Dual-Color Wallpaper (" + getCurrentWallpaperName() + ")",
                "\uD83D\uDD32  Round App Icon Edges (" + getCornerPercent() + "%  \u2022  5% to 50%)",
                "\uD83C\uDFCF  Live Cricket Score Pill: " + (isCricketEnabled() ? "ON" : "OFF"),
                "\uD83C\uDF19  Start Ambient Screensaver Now (Auto: 5 min idle)",
                "\u2630  More Fire Home Options (Hidden Apps, Weather)",
                "\u2699\uFE0F  Fire TV System Settings"
        };
        new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setItems(opts, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            showSleepTimerDialog();
                        } else if (which == 1) {
                            showWallpaperPickerDialog();
                        } else if (which == 2) {
                            showCornerRoundnessDialog();
                        } else if (which == 3) {
                            toggleCricketPill();
                        } else if (which == 4) {
                            startScreensaver();
                        } else if (which == 5) {
                            showMainMenu();
                        } else if (which == 6) {
                            openSystemSettingsDirect();
                        }
                    }
                })
                .show();
    }

    private void applyWallpaper() {
        int mode = prefs.getInt(KEY_WALL, -2);
        File dir = getExternalFilesDir(null);
        File custom = dir == null ? null : new File(dir, "wallpaper.jpg");
        if (custom != null && custom.exists() && mode == -1) {
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 1;
                o.inPreferredConfig = Bitmap.Config.RGB_565;
                Bitmap b = BitmapFactory.decodeFile(custom.getAbsolutePath(), o);
                if (b != null) {
                    wallpaper.setImageBitmap(b);
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
        int idx;
        if (mode == -2) {
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            // Daytime (6 AM - 6 PM): Emerald Mint & Deep Teal (0); Nighttime: Electric Violet & Deep Plum (4)
            idx = (hour >= 6 && hour < 18) ? 0 : 4;
        } else {
            idx = Math.max(0, mode) % GRADIENTS.length;
        }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, GRADIENTS[idx]);
        wallpaper.setImageDrawable(g);
    }

    private void showMainMenu() {
        final String[] opts = {
                "Choose Dual-Color Wallpaper (" + getCurrentWallpaperName() + ")",
                "Next Dual-Color Wallpaper",
                "Round App Icon Edges (" + getCornerPercent() + "%  \u2022  5% to 50%)",
                "Start Ambient Screensaver Now (Auto: 5 min idle)",
                "Use custom wallpaper (wallpaper.jpg)",
                "Show hidden apps",
                "Refresh weather",
                "Fire TV System Settings"
        };
        new AlertDialog.Builder(this).setTitle("Fire Home Options").setItems(opts, new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface d, int which) {
                switch (which) {
                    case 0:
                        showWallpaperPickerDialog();
                        break;
                    case 1:
                        int cur = prefs.getInt(KEY_WALL, 0);
                        int next = cur < 0 ? 0 : (cur + 1) % GRADIENTS.length;
                        prefs.edit().putInt(KEY_WALL, next).apply();
                        applyWallpaper();
                        Toast.makeText(HomeActivity.this,
                                "Wallpaper: " + WALLPAPER_NAMES[next],
                                Toast.LENGTH_SHORT).show();
                        break;
                    case 2:
                        showCornerRoundnessDialog();
                        break;
                    case 3:
                        startScreensaver();
                        break;
                    case 4:
                        File dir = getExternalFilesDir(null);
                        File f = dir == null ? null : new File(dir, "wallpaper.jpg");
                        if (f != null && f.exists()) {
                            prefs.edit().putInt(KEY_WALL, -1).apply();
                            applyWallpaper();
                        } else {
                            Toast.makeText(HomeActivity.this,
                                    "Copy a JPG to: " + (dir == null ? "app files" : dir.getAbsolutePath()) + "/wallpaper.jpg",
                                    Toast.LENGTH_LONG).show();
                        }
                        break;
                    case 5:
                        showHiddenApps();
                        break;
                    case 6:
                        fetchWeather();
                        break;
                    case 7:
                        openSystemSettingsDirect();
                        break;
                }
            }
        }).show();
    }

    private void showItemMenu(final int pos) {
        final AppItem it = items.get(pos);
        final String[] opts = {
                "\u2139\uFE0F  App Info / Clear Cache / Force Stop",
                "\u2B05\uFE0F  Move left",
                "\u27A1\uFE0F  Move right",
                "\uD83D\uDE48  Hide",
                "Cancel"
        };
        new AlertDialog.Builder(this).setTitle(it.label).setItems(opts, new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface d, int which) {
                if (which == 0) {
                    openAppDetails(it);
                } else if (which == 1 && pos > 0) {
                    Collections.swap(items, pos, pos - 1);
                    saveOrder();
                    selectedAfterMove = pos - 1;
                    adapter.notifyDataSetChanged();
                    restoreSelection();
                } else if (which == 2 && pos < items.size() - 1) {
                    Collections.swap(items, pos, pos + 1);
                    saveOrder();
                    selectedAfterMove = pos + 1;
                    adapter.notifyDataSetChanged();
                    restoreSelection();
                } else if (which == 3) {
                    Set<String> hidden = new HashSet<>(prefs.getStringSet(KEY_HIDDEN, new HashSet<String>()));
                    hidden.add(it.id);
                    prefs.edit().putStringSet(KEY_HIDDEN, hidden).apply();
                    loadApps();
                }
            }
        }).show();
    }

    private void openAppDetails(AppItem it) {
        try {
            String pkg = (it.launch != null && it.launch.getComponent() != null)
                    ? it.launch.getComponent().getPackageName()
                    : (it.id != null && it.id.contains("/") ? it.id.substring(0, it.id.indexOf('/')) : it.id);
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(android.net.Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "Unable to open App Info", Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreSelection() {
        final int p = selectedAfterMove;
        grid.post(new Runnable() {
            @Override
            public void run() {
                grid.requestFocus();
                grid.setSelection(p);
            }
        });
    }

    private void showHiddenApps() {
        final Set<String> hidden = new HashSet<>(prefs.getStringSet(KEY_HIDDEN, new HashSet<String>()));
        if (hidden.isEmpty()) {
            Toast.makeText(this, "No hidden apps", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<AppItem> all = queryAll();
        final List<AppItem> hiddenItems = new ArrayList<>();
        for (AppItem a : all) {
            if (hidden.contains(a.id)) hiddenItems.add(a);
        }
        final String[] names = new String[hiddenItems.size()];
        final boolean[] checked = new boolean[hiddenItems.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = hiddenItems.get(i).label;
            checked[i] = true;
        }
        new AlertDialog.Builder(this).setTitle("Hidden apps (uncheck to unhide)")
                .setMultiChoiceItems(names, checked, new android.content.DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("Apply", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        for (int i = 0; i < checked.length; i++) {
                            if (!checked[i]) hidden.remove(hiddenItems.get(i).id);
                        }
                        prefs.edit().putStringSet(KEY_HIDDEN, hidden).apply();
                        loadApps();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------------------------------------------------------- apps

    private List<AppItem> queryAll() {
        PackageManager pm = getPackageManager();
        Map<String, AppItem> map = new HashMap<>();
        String[] cats = {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER};
        for (String cat : cats) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || "com.netflix.ninja".equals(pkg) || map.containsKey(pkg)) continue;
                AppItem a = new AppItem();
                a.id = pkg;
                a.label = String.valueOf(ri.loadLabel(pm));
                Drawable banner = null;
                try {
                    banner = ri.activityInfo.loadBanner(pm);
                    if (banner == null) banner = pm.getApplicationBanner(pkg);
                } catch (Throwable ignored) {
                }
                if (banner != null && banner.getIntrinsicWidth() > 0 && banner.getIntrinsicHeight() > 0) {
                    // Only treat as wide banner if noticeably wider than tall
                    if (banner.getIntrinsicWidth() >= banner.getIntrinsicHeight() * 1.25f) {
                        a.banner = banner;
                    }
                }
                a.icon = ri.loadIcon(pm);
                a.cardColors = extractCardGradientFromIcon(a.icon, a.id);
                Intent l = new Intent(Intent.ACTION_MAIN).addCategory(cat);
                l.setClassName(pkg, ri.activityInfo.name);
                l.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                a.launch = l;
                map.put(pkg, a);
            }
        }
        List<AppItem> list = new ArrayList<>(map.values());
        Collections.sort(list, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem x, AppItem y) {
                return x.label.compareToIgnoreCase(y.label);
            }
        });
        return list;
    }

    private int[] extractCardGradientFromIcon(Drawable d, String fallbackId) {
        int fallbackAccent = BANNER_ACCENTS[Math.abs(fallbackId.hashCode()) % BANNER_ACCENTS.length];
        if (d == null) {
            return new int[]{fallbackAccent, 0xFF141820};
        }
        try {
            int size = 32;
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            d.setBounds(0, 0, size, size);
            d.draw(canvas);

            float sumR = 0f, sumG = 0f, sumB = 0f, totalWeight = 0f;
            float[] hsv = new float[3];
            for (int y = 2; y < size - 2; y++) {
                for (int x = 2; x < size - 2; x++) {
                    int px = bmp.getPixel(x, y);
                    int alpha = (px >>> 24) & 0xFF;
                    if (alpha < 140) continue;
                    Color.colorToHSV(px, hsv);
                    float sat = hsv[1];
                    float val = hsv[2];
                    // Favor rich, saturated brand colors over pure white or pure black backgrounds
                    if (sat >= 0.22f && val >= 0.18f) {
                        float weight = sat * sat * (0.4f + val);
                        sumR += ((px >> 16) & 0xFF) * weight;
                        sumG += ((px >> 8) & 0xFF) * weight;
                        sumB += (px & 0xFF) * weight;
                        totalWeight += weight;
                    }
                }
            }
            bmp.recycle();

            if (totalWeight > 0.05f) {
                int avgR = Math.round(sumR / totalWeight);
                int avgG = Math.round(sumG / totalWeight);
                int avgB = Math.round(sumB / totalWeight);
                Color.RGBToHSV(avgR, avgG, avgB, hsv);
                float hue = hsv[0];
                float sat = Math.min(0.86f, Math.max(0.55f, hsv[1]));
                int topColor = Color.HSVToColor(new float[]{hue, sat, 0.56f});
                int bottomColor = Color.HSVToColor(new float[]{hue, Math.min(0.92f, sat + 0.08f), 0.20f});
                return new int[]{topColor, bottomColor};
            }
        } catch (Throwable ignored) {
        }
        return new int[]{fallbackAccent, 0xFF141820};
    }

    private boolean initialFocusSet = false;

    private void loadApps() {
        Set<String> hidden = prefs.getStringSet(KEY_HIDDEN, null);
        if (hidden == null) {
            hidden = new HashSet<>();
            hidden.add("com.amazon.tv.launcher");
            hidden.add("com.amazon.ftv.profilepicker");
            prefs.edit().putStringSet(KEY_HIDDEN, hidden).apply();
        }
        List<AppItem> all = queryAll();
        List<AppItem> visible = new ArrayList<>();
        for (AppItem a : all) {
            if (!hidden.contains(a.id)) visible.add(a);
        }
        String saved = prefs.getString(KEY_ORDER, "");
        if (saved.isEmpty()) {
            saved = "org.smarttube.stable,com.amazon.firetv.youtube,com.jio.media.jiotvplus,"
                    + "app.netmirror.newtv,com.cricfytv.sports,com.playfy.tv,"
                    + "org.videolan.vlc,com.mxtech.videoplayer.television,cm.aptoide.pt,"
                    + "com.esaba.downloader,com.yablio.sendfilestotv,io.github.visnkmr.bapl,"
                    + "com.wolf.minilm,com.spocky.projengmenu";
            prefs.edit().putString(KEY_ORDER, saved).apply();
        }
        final List<String> order = new ArrayList<>();
        Collections.addAll(order, saved.split(","));
        Collections.sort(visible, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem x, AppItem y) {
                int ix = order.indexOf(x.id), iy = order.indexOf(y.id);
                if (ix < 0 && iy < 0) return x.label.compareToIgnoreCase(y.label);
                if (ix < 0) return 1;
                if (iy < 0) return -1;
                return ix - iy;
            }
        });
        items.clear();
        items.addAll(visible);
        adapter.notifyDataSetChanged();
        if (!initialFocusSet && grid != null) {
            initialFocusSet = true;
            grid.post(new Runnable() {
                @Override
                public void run() {
                    grid.requestFocus();
                    grid.setSelection(0);
                    updateGridZoom();
                }
            });
        } else if (grid != null) {
            grid.post(new Runnable() {
                @Override
                public void run() {
                    updateGridZoom();
                }
            });
        }
    }

    private void saveOrder() {
        StringBuilder sb = new StringBuilder();
        for (AppItem a : items) {
            if (sb.length() > 0) sb.append(',');
            sb.append(a.id);
        }
        prefs.edit().putString(KEY_ORDER, sb.toString()).apply();
    }

    private void launch(AppItem a) {
        try {
            startActivity(a.launch);
        } catch (Throwable t) {
            Toast.makeText(this, "Can't open " + a.label, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- weather

    private void fetchWeather() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    double lat = Double.parseDouble(prefs.getString(KEY_LAT, "12.2958"));
                    double lon = Double.parseDouble(prefs.getString(KEY_LON, "76.6394"));
                    String city = prefs.getString(KEY_CITY, "Mysore");
                    if (!"Mysore".equals(city)) {
                        lat = 12.2958;
                        lon = 76.6394;
                        city = "Mysore";
                        prefs.edit().putString(KEY_LAT, "12.2958")
                                .putString(KEY_LON, "76.6394")
                                .putString(KEY_CITY, "Mysore").apply();
                    }
                    String url = String.format(Locale.US,
                            "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f"
                                    + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
                                    + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                                    + "&timezone=auto&forecast_days=3",
                            lat, lon);
                    final JSONObject rootJson = new JSONObject(httpGet(url));
                    final JSONObject cur = rootJson.getJSONObject("current");
                    final String finalCity = city;
                    final String text = String.format(Locale.getDefault(), "%s  %d\u00B0C  %s",
                            icon(cur.getInt("weather_code")), Math.round(cur.getDouble("temperature_2m")), city);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            lastWeatherJson = rootJson;
                            lastWeatherCity = finalCity;
                            weatherView.setText(text);
                            if (screensaverWeatherView != null) {
                                screensaverWeatherView.setText(text);
                            }
                        }
                    });
                } catch (Throwable t) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (weatherView.getText().length() == 0) weatherView.setText("");
                        }
                    });
                }
            }
        }).start();
    }

    private boolean isCricketEnabled() {
        return prefs == null || prefs.getBoolean(KEY_CRICKET_ENABLED, true);
    }

    private void updateCricketPillVisibility() {
        boolean on = isCricketEnabled();
        if (cricketPill != null) {
            cricketPill.setVisibility(on ? View.VISIBLE : View.GONE);
        }
        if (screensaverCricketView != null) {
            screensaverCricketView.setVisibility(on && screensaverCricketView.getText().length() > 0
                    ? View.VISIBLE : View.GONE);
        }
    }

    private void toggleCricketPill() {
        boolean next = !isCricketEnabled();
        prefs.edit().putBoolean(KEY_CRICKET_ENABLED, next).apply();
        updateCricketPillVisibility();
        handler.removeCallbacks(cricketTick);
        if (next) {
            handler.post(cricketTick);
        }
        Toast.makeText(this, "Live Cricket Score Pill: " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
    }

    private static boolean isIndiaMatch(String abbr0, String abbr1, String shortName) {
        String u0 = abbr0 == null ? "" : abbr0.toUpperCase(Locale.US);
        String u1 = abbr1 == null ? "" : abbr1.toUpperCase(Locale.US);
        String sn = shortName == null ? "" : shortName.toUpperCase(Locale.US);
        return u0.startsWith("IND") || u0.startsWith("INW")
                || u1.startsWith("IND") || u1.startsWith("INW")
                || sn.contains("INDIA");
    }

    private void fetchCricketScores() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String bestIndiaLive = null;
                    String bestAnyLive = null;
                    String bestIndiaRecent = null;
                    String bestAnyRecent = null;
                    final List<String> liveLines = new ArrayList<>();
                    final List<String> recentLines = new ArrayList<>();
                    final List<String> upcomingLines = new ArrayList<>();

                    String raw = httpGet("https://site.api.espn.com/apis/site/v2/sports/cricket/scorepanel");
                    JSONObject root = new JSONObject(raw);
                    org.json.JSONArray scores = root.optJSONArray("scores");
                    if (scores != null) {
                        for (int s = 0; s < scores.length(); s++) {
                            JSONObject scoreObj = scores.getJSONObject(s);
                            org.json.JSONArray leagues = scoreObj.optJSONArray("leagues");
                            String leagueAbbr = (leagues != null && leagues.length() > 0)
                                    ? leagues.getJSONObject(0).optString("abbreviation", "").trim()
                                    : "";
                            org.json.JSONArray events = scoreObj.optJSONArray("events");
                            if (events == null) continue;
                            for (int e = 0; e < events.length(); e++) {
                                JSONObject ev = events.getJSONObject(e);
                                String shortName = ev.optString("shortName", "");
                                JSONObject stType = ev.getJSONObject("status").getJSONObject("type");
                                String state = stType.optString("state", "");
                                String detail = stType.optString("shortDetail", "");
                                org.json.JSONArray comps = ev.optJSONArray("competitions");
                                if (comps == null || comps.length() == 0) continue;
                                org.json.JSONArray competitors = comps.getJSONObject(0).optJSONArray("competitors");
                                if (competitors == null || competitors.length() < 2) continue;
                                JSONObject c0 = competitors.getJSONObject(0);
                                JSONObject c1 = competitors.getJSONObject(1);
                                String a0 = c0.getJSONObject("team").optString("abbreviation", "");
                                String a1 = c1.getJSONObject("team").optString("abbreviation", "");
                                boolean india = isIndiaMatch(a0, a1, shortName);
                                // Keep only Cricinfo-featured major/international tours & leagues (or any India match)
                                if (leagueAbbr.isEmpty() && !india) continue;

                                String sc0 = c0.optString("score", "").trim();
                                String sc1 = c1.optString("score", "").trim();
                                String summary = a0 + (sc0.isEmpty() ? "" : " " + sc0)
                                        + " vs " + a1 + (sc1.isEmpty() ? "" : " " + sc1);
                                if ("in".equals(state)) {
                                    String line = "\uD83D\uDD34 LIVE \u2022 " + summary;
                                    if (india) {
                                        liveLines.add(0, line);
                                        if (bestIndiaLive == null) {
                                            bestIndiaLive = "\uD83C\uDDEE\uD83C\uDDF3 LIVE \u2022 " + summary;
                                        }
                                    } else {
                                        liveLines.add(line);
                                        if (bestAnyLive == null) {
                                            bestAnyLive = "\uD83C\uDFCF LIVE \u2022 " + summary;
                                        }
                                    }
                                } else if ("post".equals(state)) {
                                    String line = summary + " (" + detail + ")";
                                    if (india) {
                                        recentLines.add(0, "\uD83C\uDDEE\uD83C\uDDF3 " + line);
                                        if (bestIndiaRecent == null) {
                                            bestIndiaRecent = "\uD83C\uDDEE\uD83C\uDDF3 " + detail + " \u2022 " + summary;
                                        }
                                    } else {
                                        recentLines.add(line);
                                        if (bestAnyRecent == null) {
                                            bestAnyRecent = "\uD83C\uDFCF " + detail + " \u2022 " + summary;
                                        }
                                    }
                                } else if ("pre".equals(state)) {
                                    String line = "\uD83D\uDCC5 " + a0 + " vs " + a1 + " (" + detail + ")";
                                    if (india) upcomingLines.add(0, "\uD83C\uDDEE\uD83C\uDDF3 " + line);
                                    else upcomingLines.add(line);
                                }
                            }
                        }
                    }

                    final List<String> allLines = new ArrayList<>(liveLines);
                    allLines.addAll(recentLines);
                    allLines.addAll(upcomingLines);

                    final String pillText = bestIndiaLive != null ? bestIndiaLive
                            : (bestAnyLive != null ? bestAnyLive
                            : (bestIndiaRecent != null ? bestIndiaRecent
                            : (bestAnyRecent != null ? bestAnyRecent : "\uD83C\uDFCF No live cricket match")));
                    final String compact = pillText.length() > 54 ? pillText.substring(0, 51) + "..." : pillText;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            cricketMatchLines.clear();
                            cricketMatchLines.addAll(allLines);
                            if (cricketPill != null) {
                                cricketPill.setText(compact);
                            }
                            if (screensaverCricketView != null) {
                                screensaverCricketView.setText(compact);
                                updateCricketPillVisibility();
                            }
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    private void openCricketDialog() {
        fetchCricketScores();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(24), dp(20), dp(24), dp(18));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0F172A, 0xFF1E293B});
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(2), 0x6638BDF8);
        card.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("\uD83C\uDFCF  ESPN Live & Recent Cricket");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.bottomMargin = dp(12);
        card.addView(title, tlp);

        if (cricketMatchLines.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No live India match right now. Open Cricinfo or CRICFy TV for full schedules.");
            empty.setTextColor(0xFFCBD5E1);
            empty.setTextSize(14);
            card.addView(empty);
        } else {
            int max = Math.min(6, cricketMatchLines.size());
            for (int i = 0; i < max; i++) {
                TextView row = new TextView(this);
                row.setText(cricketMatchLines.get(i));
                row.setTextColor(cricketMatchLines.get(i).contains("LIVE") ? 0xFFE0F2FE : 0xFFCBD5E1);
                row.setTextSize(14);
                row.setPadding(dp(14), dp(10), dp(14), dp(10));
                GradientDrawable rBg = new GradientDrawable();
                rBg.setColor(cricketMatchLines.get(i).contains("LIVE") ? 0x260284C7 : 0x16FFFFFF);
                rBg.setCornerRadius(dp(12));
                row.setBackground(rBg);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = dp(8);
                card.addView(row, rlp);
            }
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);
        LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(-1, -2);
        brp.topMargin = dp(10);

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(card).create();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextView refreshCbBtn = makeTopButton(2018, "\uD83D\uDD04 Refresh", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                fetchCricketScores();
                Toast.makeText(HomeActivity.this, "Refreshing India cricket scores...", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams rcbp = new LinearLayout.LayoutParams(-2, -2);
        rcbp.rightMargin = dp(8);
        btnRow.addView(refreshCbBtn, rcbp);

        TextView cricfyBtn = makeTopButton(2020, "\uD83D\uDCFA CRICFy TV", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                try {
                    Intent launch = getPackageManager().getLaunchIntentForPackage("com.cricfytv.sports");
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(launch);
                    } else {
                        Toast.makeText(HomeActivity.this, "CRICFy TV not installed", Toast.LENGTH_SHORT).show();
                    }
                } catch (Throwable ignored) {
                }
            }
        });
        LinearLayout.LayoutParams cbp = new LinearLayout.LayoutParams(-2, -2);
        cbp.rightMargin = dp(8);
        btnRow.addView(cricfyBtn, cbp);

        TextView cricinfoBtn = makeTopButton(2023, "\uD83C\uDF10 Cricinfo", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                try {
                    Intent launch = getPackageManager().getLaunchIntentForPackage("com.july.cricinfo");
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(launch);
                    } else {
                        Intent web = new Intent(Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://www.espncricinfo.com/live-cricket-score"));
                        web.setPackage("com.phlox.tvwebbrowser");
                        web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(web);
                    }
                } catch (Throwable ignored) {
                }
            }
        });
        btnRow.addView(cricinfoBtn, new LinearLayout.LayoutParams(-2, -2));
        card.addView(btnRow, brp);

        LinearLayout btnRow2 = new LinearLayout(this);
        btnRow2.setOrientation(LinearLayout.HORIZONTAL);
        btnRow2.setGravity(Gravity.END);
        LinearLayout.LayoutParams brp2 = new LinearLayout.LayoutParams(-1, -2);
        brp2.topMargin = dp(8);

        TextView hideBtn = makeTopButton(2021, "Hide Pill", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                toggleCricketPill();
            }
        });
        LinearLayout.LayoutParams hbp = new LinearLayout.LayoutParams(-2, -2);
        hbp.rightMargin = dp(8);
        btnRow2.addView(hideBtn, hbp);

        final TextView closeBtn = makeTopButton(2022, "Close", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        btnRow2.addView(closeBtn, new LinearLayout.LayoutParams(-2, -2));
        card.addView(btnRow2, brp2);

        dlg.show();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setLayout(dp(640), -2);
        }
        closeBtn.post(new Runnable() {
            @Override
            public void run() {
                closeBtn.requestFocus();
            }
        });
    }

    private static String weatherCondition(int code) {
        if (code == 0) return "Clear Sky";
        if (code == 1) return "Mainly Clear";
        if (code == 2) return "Partly Cloudy";
        if (code == 3) return "Overcast";
        if (code <= 48) return "Foggy";
        if (code <= 57) return "Drizzle";
        if (code <= 67) return "Rainy";
        if (code <= 77) return "Snowy";
        if (code >= 80 && code <= 82) return "Showers";
        return "Thunderstorm";
    }

    private void openWeatherDialog() {
        if (lastWeatherJson == null) {
            Toast.makeText(this, "Fetching latest weather forecast...", Toast.LENGTH_SHORT).show();
            fetchWeather();
            return;
        }
        try {
            JSONObject cur = lastWeatherJson.getJSONObject("current");
            JSONObject daily = lastWeatherJson.getJSONObject("daily");
            int curCode = cur.optInt("weather_code", 0);
            long curTemp = Math.round(cur.optDouble("temperature_2m", 24));
            long feelsLike = Math.round(cur.optDouble("apparent_temperature", curTemp));
            int humidity = cur.optInt("relative_humidity_2m", 0);
            long wind = Math.round(cur.optDouble("wind_speed_10m", 0));

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(26), dp(22), dp(26), dp(20));
            GradientDrawable cardBg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{0xFF0F172A, 0xFF1E293B});
            cardBg.setCornerRadius(dp(24));
            cardBg.setStroke(dp(2), 0x6638BDF8);
            card.setBackground(cardBg);

            // Hero Current Weather Banner
            LinearLayout hero = new LinearLayout(this);
            hero.setOrientation(LinearLayout.HORIZONTAL);
            hero.setGravity(Gravity.CENTER_VERTICAL);
            hero.setPadding(dp(20), dp(16), dp(20), dp(16));
            GradientDrawable heroBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0x380284C7, 0x2838BDF8});
            heroBg.setCornerRadius(dp(18));
            heroBg.setStroke(dp(1), 0x447DD3FC);
            hero.setBackground(heroBg);

            TextView bigIcon = new TextView(this);
            bigIcon.setText(icon(curCode));
            bigIcon.setTextSize(42);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-2, -2);
            ip.rightMargin = dp(16);
            hero.addView(bigIcon, ip);

            LinearLayout curInfo = new LinearLayout(this);
            curInfo.setOrientation(LinearLayout.VERTICAL);
            TextView tempTitle = new TextView(this);
            tempTitle.setText(curTemp + "\u00B0C  \u2022  " + lastWeatherCity);
            tempTitle.setTextColor(Color.WHITE);
            tempTitle.setTextSize(24);
            tempTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            curInfo.addView(tempTitle);

            TextView condSub = new TextView(this);
            condSub.setText(weatherCondition(curCode) + "  \u2022  Feels like " + feelsLike + "\u00B0C");
            condSub.setTextColor(0xFFBAE6FD);
            condSub.setTextSize(14);
            curInfo.addView(condSub);
            hero.addView(curInfo, new LinearLayout.LayoutParams(0, -2, 1f));

            LinearLayout metaCol = new LinearLayout(this);
            metaCol.setOrientation(LinearLayout.VERTICAL);
            metaCol.setGravity(Gravity.END);

            TextView humView = new TextView(this);
            humView.setText("\uD83D\uDCA7 Humidity  " + humidity + "%");
            humView.setTextColor(0xFFE0F2FE);
            humView.setTextSize(14);
            humView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            metaCol.addView(humView);

            TextView windView = new TextView(this);
            windView.setText("\uD83D\uDCA8 Wind  " + wind + " km/h");
            windView.setTextColor(0xFFBAE6FD);
            windView.setTextSize(14);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-2, -2);
            wlp.topMargin = dp(4);
            metaCol.addView(windView, wlp);
            hero.addView(metaCol, new LinearLayout.LayoutParams(-2, -2));

            LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(-1, -2);
            heroLp.bottomMargin = dp(16);
            card.addView(hero, heroLp);

            // Section Title
            TextView sec = new TextView(this);
            sec.setText("3-DAY FORECAST");
            sec.setTextColor(0x99CBD5E1);
            sec.setTextSize(12);
            sec.setLetterSpacing(0.12f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
            slp.bottomMargin = dp(10);
            card.addView(sec, slp);

            // 3-Day Forecast Cards Row
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            org.json.JSONArray times = daily.getJSONArray("time");
            org.json.JSONArray codes = daily.getJSONArray("weather_code");
            org.json.JSONArray maxs = daily.getJSONArray("temperature_2m_max");
            org.json.JSONArray mins = daily.getJSONArray("temperature_2m_min");
            org.json.JSONArray rains = daily.getJSONArray("precipitation_probability_max");

            java.text.SimpleDateFormat inFmt = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
            java.text.SimpleDateFormat outFmt = new java.text.SimpleDateFormat("EEE, d MMM", Locale.getDefault());

            int count = Math.min(3, times.length());
            for (int i = 0; i < count; i++) {
                LinearLayout dayCard = new LinearLayout(this);
                dayCard.setOrientation(LinearLayout.VERTICAL);
                dayCard.setGravity(Gravity.CENTER_HORIZONTAL);
                dayCard.setPadding(dp(14), dp(14), dp(14), dp(14));
                GradientDrawable dBg = new GradientDrawable();
                dBg.setColor(i == 0 ? 0x2638BDF8 : 0x16FFFFFF);
                dBg.setCornerRadius(dp(16));
                dBg.setStroke(dp(1), i == 0 ? 0x557DD3FC : 0x28FFFFFF);
                dayCard.setBackground(dBg);

                String dayLabel;
                if (i == 0) dayLabel = "Today";
                else if (i == 1) dayLabel = "Tomorrow";
                else {
                    try {
                        dayLabel = outFmt.format(inFmt.parse(times.getString(i)));
                    } catch (Throwable e) {
                        dayLabel = times.getString(i);
                    }
                }

                TextView dl = new TextView(this);
                dl.setText(dayLabel);
                dl.setTextColor(i == 0 ? 0xFF7DD3FC : Color.WHITE);
                dl.setTextSize(15);
                dl.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                dayCard.addView(dl);

                int dCode = codes.optInt(i, 0);
                TextView di = new TextView(this);
                di.setText(icon(dCode));
                di.setTextSize(30);
                LinearLayout.LayoutParams dilp = new LinearLayout.LayoutParams(-2, -2);
                dilp.topMargin = dp(6);
                dilp.bottomMargin = dp(4);
                dayCard.addView(di, dilp);

                TextView dc = new TextView(this);
                dc.setText(weatherCondition(dCode));
                dc.setTextColor(0xFFCBD5E1);
                dc.setTextSize(13);
                dayCard.addView(dc);

                long hi = Math.round(maxs.optDouble(i, 0));
                long lo = Math.round(mins.optDouble(i, 0));
                TextView dt = new TextView(this);
                dt.setText(hi + "\u00B0  /  " + lo + "\u00B0");
                dt.setTextColor(Color.WHITE);
                dt.setTextSize(17);
                dt.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                LinearLayout.LayoutParams dtlp = new LinearLayout.LayoutParams(-2, -2);
                dtlp.topMargin = dp(8);
                dtlp.bottomMargin = dp(8);
                dayCard.addView(dt, dtlp);

                int rain = rains.optInt(i, 0);
                TextView dr = new TextView(this);
                dr.setText("\u2614 " + rain + "% rain");
                dr.setTextColor(0xFFBAE6FD);
                dr.setTextSize(12);
                dr.setPadding(dp(10), dp(4), dp(10), dp(4));
                GradientDrawable rBg = new GradientDrawable();
                rBg.setColor(0x330284C7);
                rBg.setCornerRadius(dp(12));
                dr.setBackground(rBg);
                dayCard.addView(dr);

                LinearLayout.LayoutParams dclp = new LinearLayout.LayoutParams(0, -2, 1f);
                if (i < count - 1) dclp.rightMargin = dp(12);
                row.addView(dayCard, dclp);
            }
            card.addView(row, new LinearLayout.LayoutParams(-1, -2));

            // Bottom Action Buttons
            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setGravity(Gravity.END);
            LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(-1, -2);
            brp.topMargin = dp(18);

            final AlertDialog dlg = new AlertDialog.Builder(this).setView(card).create();
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                dlg.getWindow().getDecorView().setBackgroundColor(Color.TRANSPARENT);
                dlg.getWindow().getDecorView().setPadding(0, 0, 0, 0);
                dlg.getWindow().setDimAmount(0.65f);
            }

            TextView refreshBtn = makeTopButton(2010, "\uD83D\uDD04 Refresh", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                    fetchWeather();
                    Toast.makeText(HomeActivity.this, "Refreshing weather...", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams rbp = new LinearLayout.LayoutParams(-2, -2);
            rbp.rightMargin = dp(10);
            btnRow.addView(refreshBtn, rbp);

            final TextView closeBtn = makeTopButton(2011, "Close", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                }
            });
            btnRow.addView(closeBtn, new LinearLayout.LayoutParams(-2, -2));
            card.addView(btnRow, brp);

            dlg.show();
            if (dlg.getWindow() != null) {
                dlg.getWindow().setLayout(dp(640), -2);
            }
            closeBtn.post(new Runnable() {
                @Override
                public void run() {
                    closeBtn.requestFocus();
                }
            });
        } catch (Throwable t) {
            Toast.makeText(this, "Unable to parse forecast", Toast.LENGTH_SHORT).show();
        }
    }

    private static String icon(int code) {
        if (code == 0) return "\u2600\uFE0F";
        if (code <= 3) return "\u26C5";
        if (code <= 48) return "\uD83C\uDF2B\uFE0F";
        if (code <= 67 || (code >= 80 && code <= 82)) return "\uD83C\uDF27\uFE0F";
        if (code <= 77) return "\u2744\uFE0F";
        return "\u26C8\uFE0F";
    }

    private static String httpGet(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setUseCaches(false);
        c.setRequestProperty("Cache-Control", "no-cache");
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0");
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        return sb.toString();
    }

    // ---------------------------------------------------------------- adapter

    private class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int i) {
            return items.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            LinearLayout rootTile;
            FrameLayout cardBox;
            ImageView fullBannerView;
            LinearLayout fallbackWideBox;
            ImageView smallIconView;
            TextView insideTitleView;
            TextView bottomLabelView;

            if (convert == null) {
                rootTile = new LinearLayout(HomeActivity.this);
                rootTile.setOrientation(LinearLayout.VERTICAL);
                rootTile.setGravity(Gravity.CENTER_HORIZONTAL);
                rootTile.setPadding(dp(4), dp(4), dp(4), dp(4));
                rootTile.setLayoutParams(new AbsListViewLayout(dp(122)));

                // Wide 16:9 rectangular card container
                cardBox = new FrameLayout(HomeActivity.this);
                cardBox.setId(1000);
                cardBox.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        int w = view.getWidth();
                        int h = view.getHeight();
                        if (w > 0 && h > 0) {
                            float r = h * (getCornerPercent() / 100f);
                            outline.setRoundRect(0, 0, w, h, r);
                        }
                    }
                });
                cardBox.setClipToOutline(true);
                rootTile.addView(cardBox, new LinearLayout.LayoutParams(-1, dp(86)));

                // Mode A: Full 16:9 TV Banner image
                fullBannerView = new ImageView(HomeActivity.this);
                fullBannerView.setId(1001);
                fullBannerView.setScaleType(ImageView.ScaleType.FIT_XY);
                fullBannerView.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        int w = view.getWidth();
                        int h = view.getHeight();
                        if (w > 0 && h > 0) {
                            float r = h * (getCornerPercent() / 100f);
                            outline.setRoundRect(0, 0, w, h, r);
                        }
                    }
                });
                fullBannerView.setClipToOutline(true);
                cardBox.addView(fullBannerView, new FrameLayout.LayoutParams(-1, -1));

                // Mode B: Wide horizontal banner card for apps that only supply a square icon
                fallbackWideBox = new LinearLayout(HomeActivity.this);
                fallbackWideBox.setId(1002);
                fallbackWideBox.setOrientation(LinearLayout.HORIZONTAL);
                fallbackWideBox.setGravity(Gravity.CENTER_VERTICAL);
                fallbackWideBox.setPadding(dp(14), dp(10), dp(14), dp(10));
                cardBox.addView(fallbackWideBox, new FrameLayout.LayoutParams(-1, -1));

                smallIconView = new ImageView(HomeActivity.this);
                smallIconView.setId(1003);
                smallIconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                smallIconView.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View view, Outline outline) {
                        int w = view.getWidth();
                        int h = view.getHeight();
                        if (w > 0 && h > 0) {
                            float r = h * (getCornerPercent() / 100f);
                            outline.setRoundRect(0, 0, w, h, r);
                        }
                    }
                });
                smallIconView.setClipToOutline(true);
                fallbackWideBox.addView(smallIconView, new LinearLayout.LayoutParams(dp(48), dp(48)));

                insideTitleView = new TextView(HomeActivity.this);
                insideTitleView.setId(1004);
                insideTitleView.setTextColor(Color.WHITE);
                insideTitleView.setTextSize(14);
                insideTitleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                insideTitleView.setMaxLines(2);
                insideTitleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                insideTitleView.setPadding(dp(10), 0, 0, 0);
                fallbackWideBox.addView(insideTitleView, new LinearLayout.LayoutParams(0, -2, 1f));

                // App name caption under the wide rectangle
                bottomLabelView = new TextView(HomeActivity.this);
                bottomLabelView.setId(1005);
                bottomLabelView.setTextColor(0xEEFFFFFF);
                bottomLabelView.setTextSize(13);
                bottomLabelView.setSingleLine(true);
                bottomLabelView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                bottomLabelView.setGravity(Gravity.CENTER);
                bottomLabelView.setPadding(dp(4), dp(4), dp(4), 0);
                rootTile.addView(bottomLabelView, new LinearLayout.LayoutParams(-1, -2));
            } else {
                rootTile = (LinearLayout) convert;
                cardBox = rootTile.findViewById(1000);
                fullBannerView = rootTile.findViewById(1001);
                fallbackWideBox = rootTile.findViewById(1002);
                smallIconView = rootTile.findViewById(1003);
                insideTitleView = rootTile.findViewById(1004);
                bottomLabelView = rootTile.findViewById(1005);
            }

            float pct = getCornerPercent() / 100f;
            float cardRadius = dp(86) * pct;
            float outerRadius = Math.min(dp(36), cardRadius + dp(4));

            StateListDrawable outerBg = new StateListDrawable();
            GradientDrawable focused = new GradientDrawable();
            focused.setColor(0x33FFFFFF);
            focused.setCornerRadius(outerRadius);
            focused.setStroke(dp(3), Color.WHITE);
            GradientDrawable normal = new GradientDrawable();
            normal.setColor(Color.TRANSPARENT);
            normal.setCornerRadius(outerRadius);
            outerBg.addState(new int[]{android.R.attr.state_focused}, focused);
            outerBg.addState(new int[]{android.R.attr.state_selected}, focused);
            outerBg.addState(new int[]{}, normal);
            rootTile.setBackground(outerBg);

            AppItem a = items.get(pos);
            GradientDrawable cardBg = new GradientDrawable();
            if (a.cardColors != null && a.cardColors.length == 2) {
                cardBg.setColors(a.cardColors);
            } else {
                int accent = BANNER_ACCENTS[Math.abs(a.id.hashCode()) % BANNER_ACCENTS.length];
                cardBg.setColors(new int[]{accent, 0xFF141820});
            }
            cardBg.setOrientation(GradientDrawable.Orientation.TL_BR);
            cardBg.setCornerRadius(cardRadius);
            cardBg.setStroke(dp(1), 0x44FFFFFF);
            cardBox.setBackground(cardBg);
            cardBox.invalidateOutline();
            fullBannerView.invalidateOutline();
            smallIconView.invalidateOutline();

            boolean isSelectedTile = (grid != null && grid.hasFocus() && grid.getSelectedItemPosition() == pos);
            rootTile.setScaleX(isSelectedTile ? 1.08f : 1.0f);
            rootTile.setScaleY(isSelectedTile ? 1.08f : 1.0f);
            rootTile.setTranslationZ(isSelectedTile ? dp(14) : 0f);

            if (a.banner != null) {
                fullBannerView.setVisibility(View.VISIBLE);
                fullBannerView.setImageDrawable(a.banner);
                fallbackWideBox.setVisibility(View.GONE);
            } else {
                fullBannerView.setVisibility(View.GONE);
                fallbackWideBox.setVisibility(View.VISIBLE);
                smallIconView.setImageDrawable(a.icon);
                insideTitleView.setText(a.label);
            }
            bottomLabelView.setText(a.label);
            return rootTile;
        }
    }

    private static class AbsListViewLayout extends android.widget.AbsListView.LayoutParams {
        AbsListViewLayout(int h) {
            super(ViewGroup.LayoutParams.MATCH_PARENT, h);
        }
    }
}
