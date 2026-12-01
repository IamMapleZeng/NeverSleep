package io.github.iammaplezeng.neversleep;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final String KEY_LANG = "app_language";
    private static final String LANG_SYSTEM = "system";
    private static final String LANG_ZH = "zh";
    private static final String LANG_EN = "en";

    private static final long[] DELAY_VALUES_MS = new long[]{
            15_000L,
            30_000L,
            60_000L,
            2 * 60_000L,
            5 * 60_000L,
            10 * 60_000L,
            15 * 60_000L,
            30 * 60_000L
    };

    private TextView timeoutValueView;
    private TextView idleDimDelayValueView;
    private LinearLayout delayRow;
    private boolean worldReadableAvailable = false;

    @SuppressWarnings("deprecation")
    @SuppressLint("WorldReadableFiles")
    private SharedPreferences getModulePrefs(Context ctx) {
        try {
            SharedPreferences p = ctx.getSharedPreferences(
                    NeverSleepHook.PREFS_NAME, Context.MODE_WORLD_READABLE);
            worldReadableAvailable = true;
            return p;
        } catch (SecurityException ignored) {
            worldReadableAvailable = false;
            return ctx.getSharedPreferences(NeverSleepHook.PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = getModulePrefs(newBase);
        String lang = prefs.getString(KEY_LANG, LANG_SYSTEM);
        if (LANG_ZH.equals(lang) || LANG_EN.equals(lang)) {
            Locale locale = LANG_ZH.equals(lang) ? Locale.SIMPLIFIED_CHINESE : Locale.ENGLISH;
            Locale.setDefault(locale);
            Configuration config = new Configuration(newBase.getResources().getConfiguration());
            config.setLocale(locale);
            super.attachBaseContext(newBase.createConfigurationContext(config));
        } else {
            super.attachBaseContext(newBase);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getModulePrefs(this);

        FrameLayout outer = new FrameLayout(this);
        outer.setBackgroundColor(Color.parseColor("#0F1221"));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        outer.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        root.setPadding(pad, dp(72), pad, dp(36));
        scroll.addView(root);

        // Top-right language icon button
        ImageButton langBtn = new ImageButton(this);
        langBtn.setImageResource(R.drawable.ic_language);
        langBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        langBtn.setContentDescription(getString(R.string.language_desc));
        GradientDrawable langBg = new GradientDrawable();
        langBg.setColor(Color.parseColor("#1E2542"));
        langBg.setShape(GradientDrawable.OVAL);
        langBg.setStroke(dp(1), Color.parseColor("#323D66"));
        langBtn.setBackground(langBg);
        int iconPad = dp(10);
        langBtn.setPadding(iconPad, iconPad, iconPad, iconPad);
        langBtn.setOnClickListener(v -> showLanguageDialog());

        FrameLayout.LayoutParams langLp = new FrameLayout.LayoutParams(dp(44), dp(44));
        langLp.gravity = Gravity.TOP | Gravity.END;
        langLp.topMargin = dp(44);
        langLp.rightMargin = dp(20);
        outer.addView(langBtn, langLp);

        // App icon
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(84), dp(84));
        iconLp.bottomMargin = dp(14);
        root.addView(icon, iconLp);

        // Title
        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        // Subtitle
        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.subtitle);
        subtitle.setTextColor(Color.parseColor("#A5B0D6"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        subLp.bottomMargin = dp(24);
        root.addView(subtitle, subLp);

        // Current timeout card
        LinearLayout statusCard = makeCard();
        TextView statusLabel = new TextView(this);
        statusLabel.setText(R.string.current_timeout_label);
        statusLabel.setTextColor(Color.parseColor("#9BA6CC"));
        statusLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusCard.addView(statusLabel);

        timeoutValueView = new TextView(this);
        timeoutValueView.setTextColor(Color.parseColor("#FFCA57"));
        timeoutValueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        timeoutValueView.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        valLp.topMargin = dp(6);
        statusCard.addView(timeoutValueView, valLp);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(14);
        root.addView(statusCard, cardLp);

        // Anti-Burn-in Idle Dim settings card
        LinearLayout dimCard = makeCard();

        TextView dimTitle = new TextView(this);
        dimTitle.setText(R.string.idle_dim_title);
        dimTitle.setTextColor(Color.WHITE);
        dimTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        dimTitle.setTypeface(Typeface.DEFAULT_BOLD);
        dimCard.addView(dimTitle);

        TextView dimDesc = new TextView(this);
        dimDesc.setText(R.string.idle_dim_desc);
        dimDesc.setTextColor(Color.parseColor("#9BA6CC"));
        dimDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        dimDesc.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams dimDescLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dimDescLp.topMargin = dp(6);
        dimDescLp.bottomMargin = dp(14);
        dimCard.addView(dimDesc, dimDescLp);

        // Toggle row
        LinearLayout switchRow = new LinearLayout(this);
        switchRow.setOrientation(LinearLayout.HORIZONTAL);
        switchRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView switchLabel = new TextView(this);
        switchLabel.setText(R.string.idle_dim_switch);
        switchLabel.setTextColor(Color.parseColor("#E8EEFF"));
        switchLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams switchLabelLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        switchLabelLp.rightMargin = dp(12);
        switchRow.addView(switchLabel, switchLabelLp);

        boolean idleDimEnabled = readIdleDimEnabled(prefs);
        Switch dimSwitch = new Switch(this);
        dimSwitch.setChecked(idleDimEnabled);
        dimSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(NeverSleepHook.KEY_IDLE_DIM_ENABLED, isChecked).apply();
            updateDelayRowEnabled(isChecked);
            long currentDelay = readIdleDimDelay(prefs);
            broadcastConfig(isChecked, currentDelay);
        });
        switchRow.addView(dimSwitch);
        dimCard.addView(switchRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Divider
        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#2A3357"));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        divLp.topMargin = dp(14);
        divLp.bottomMargin = dp(14);
        dimCard.addView(divider, divLp);

        // Delay selector row
        delayRow = new LinearLayout(this);
        delayRow.setOrientation(LinearLayout.HORIZONTAL);
        delayRow.setGravity(Gravity.CENTER_VERTICAL);
        delayRow.setPadding(0, dp(4), 0, dp(4));
        delayRow.setOnClickListener(v -> showIdleDelayDialog());

        TextView delayLabel = new TextView(this);
        delayLabel.setText(R.string.idle_dim_delay_label);
        delayLabel.setTextColor(Color.parseColor("#E8EEFF"));
        delayLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        delayRow.addView(delayLabel, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        idleDimDelayValueView = new TextView(this);
        idleDimDelayValueView.setTextColor(Color.parseColor("#FFCA57"));
        idleDimDelayValueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        idleDimDelayValueView.setTypeface(Typeface.DEFAULT_BOLD);
        long savedDelay = readIdleDimDelay(prefs);
        idleDimDelayValueView.setText(formatDuration(savedDelay) + "  ›");
        delayRow.addView(idleDimDelayValueView);
        dimCard.addView(delayRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        updateDelayRowEnabled(idleDimEnabled);

        TextView scopeNote = new TextView(this);
        scopeNote.setText(R.string.idle_dim_scope_note);
        scopeNote.setTextColor(Color.parseColor("#7E89B0"));
        scopeNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        noteLp.topMargin = dp(10);
        dimCard.addView(scopeNote, noteLp);

        LinearLayout.LayoutParams dimCardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dimCardLp.bottomMargin = dp(14);
        root.addView(dimCard, dimCardLp);

        // Usage card
        LinearLayout guideCard = makeCard();
        TextView guideTitle = new TextView(this);
        guideTitle.setText(R.string.usage_title);
        guideTitle.setTextColor(Color.WHITE);
        guideTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        guideTitle.setTypeface(Typeface.DEFAULT_BOLD);
        guideCard.addView(guideTitle);

        TextView guideBody = new TextView(this);
        guideBody.setText(R.string.usage_steps);
        guideBody.setTextColor(Color.parseColor("#C7D0EE"));
        guideBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        guideBody.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyLp.topMargin = dp(10);
        guideCard.addView(guideBody, bodyLp);

        LinearLayout.LayoutParams guideLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        guideLp.bottomMargin = dp(22);
        root.addView(guideCard, guideLp);

        // Action button
        Button openBtn = new Button(this);
        openBtn.setText(R.string.btn_open_settings);
        openBtn.setAllCaps(false);
        openBtn.setTextColor(Color.parseColor("#111322"));
        openBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        openBtn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable btnBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#FFD166"), Color.parseColor("#FFA93B")}
        );
        btnBg.setCornerRadius(dp(16));
        openBtn.setBackground(btnBg);
        openBtn.setPadding(dp(20), dp(14), dp(20), dp(14));
        openBtn.setOnClickListener(this::openLockScreenSettings);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.bottomMargin = dp(18);
        root.addView(openBtn, btnLp);

        // OLED tip
        TextView tip = new TextView(this);
        tip.setText(R.string.oled_tip);
        tip.setTextColor(Color.parseColor("#7E89B0"));
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tip.setGravity(Gravity.CENTER);
        root.addView(tip);

        setContentView(outer);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateTimeoutDisplay();
        SharedPreferences prefs = getModulePrefs(this);
        broadcastConfig(readIdleDimEnabled(prefs), readIdleDimDelay(prefs));
    }

    private boolean readIdleDimEnabled(SharedPreferences prefs) {
        int sys = Settings.System.getInt(
                getContentResolver(), NeverSleepHook.SYS_KEY_IDLE_DIM_ENABLED, -1);
        if (sys != -1) {
            return sys == 1;
        }
        return prefs.getBoolean(NeverSleepHook.KEY_IDLE_DIM_ENABLED, false);
    }

    private long readIdleDimDelay(SharedPreferences prefs) {
        long sys = Settings.System.getLong(
                getContentResolver(), NeverSleepHook.SYS_KEY_IDLE_DIM_DELAY_MS, -1L);
        if (sys > 0L) {
            return sys;
        }
        return prefs.getLong(
                NeverSleepHook.KEY_IDLE_DIM_DELAY_MS, NeverSleepHook.DEFAULT_IDLE_DIM_DELAY_MS);
    }

    private void broadcastConfig(boolean enabled, long delayMs) {
        Intent intent = new Intent(NeverSleepHook.ACTION_UPDATE_CONFIG);
        intent.putExtra(NeverSleepHook.KEY_IDLE_DIM_ENABLED, enabled);
        intent.putExtra(NeverSleepHook.KEY_IDLE_DIM_DELAY_MS, delayMs);
        intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        sendBroadcast(intent);
    }

    private void updateDelayRowEnabled(boolean enabled) {
        if (delayRow != null) {
            delayRow.setAlpha(enabled ? 1.0f : 0.45f);
            delayRow.setEnabled(enabled);
            delayRow.setClickable(enabled);
        }
    }

    private void showIdleDelayDialog() {
        SharedPreferences prefs = getModulePrefs(this);
        long current = readIdleDimDelay(prefs);
        CharSequence[] labels = new CharSequence[DELAY_VALUES_MS.length];
        int checked = 4; // default 5 minutes
        for (int i = 0; i < DELAY_VALUES_MS.length; i++) {
            labels[i] = formatDuration(DELAY_VALUES_MS[i]);
            if (DELAY_VALUES_MS[i] == current) {
                checked = i;
            }
        }

        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.idle_dim_delay_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    long selected = DELAY_VALUES_MS[which];
                    prefs.edit().putLong(NeverSleepHook.KEY_IDLE_DIM_DELAY_MS, selected).apply();
                    idleDimDelayValueView.setText(formatDuration(selected) + "  ›");
                    broadcastConfig(readIdleDimEnabled(prefs), selected);
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showLanguageDialog() {
        SharedPreferences prefs = getModulePrefs(this);
        String current = prefs.getString(KEY_LANG, LANG_SYSTEM);
        final String[] values = new String[]{LANG_SYSTEM, LANG_ZH, LANG_EN};
        final CharSequence[] labels = new CharSequence[]{
                getString(R.string.language_system),
                getString(R.string.language_zh),
                getString(R.string.language_en)
        };
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                checked = i;
                break;
            }
        }

        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.language_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    String selected = values[which];
                    if (!selected.equals(current)) {
                        prefs.edit().putString(KEY_LANG, selected).apply();
                        dialog.dismiss();
                        recreate();
                    } else {
                        dialog.dismiss();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void updateTimeoutDisplay() {
        long ms = Settings.System.getLong(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 30000L);
        if (ms >= Integer.MAX_VALUE) {
            timeoutValueView.setText(R.string.timeout_never);
        } else {
            timeoutValueView.setText(formatDuration(ms));
        }
    }

    private String formatDuration(long ms) {
        if (ms >= 60_000L) {
            long mins = ms / 60_000L;
            return getString(mins == 1 ? R.string.timeout_minute_single : R.string.timeout_minutes, mins);
        } else {
            long secs = ms / 1000L;
            return getString(R.string.timeout_seconds, secs);
        }
    }

    private void openLockScreenSettings(View v) {
        Intent[] intents = new Intent[]{
                new Intent().setComponent(new ComponentName(
                        "com.android.settings",
                        "com.android.settings.Settings$LockScreenSettingsActivity")),
                new Intent(Settings.ACTION_DISPLAY_SETTINGS),
                new Intent(Settings.ACTION_SETTINGS)
        };
        for (Intent intent : intents) {
            try {
                startActivity(intent);
                return;
            } catch (Throwable ignored) {
            }
        }
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(18);
        card.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A2038"));
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), Color.parseColor("#2A3357"));
        card.setBackground(bg);
        return card;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
