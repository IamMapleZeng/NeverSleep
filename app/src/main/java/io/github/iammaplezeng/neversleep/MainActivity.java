package io.github.iammaplezeng.neversleep;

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
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "never_sleep_prefs";
    private static final String KEY_LANG = "app_language";
    private static final String LANG_SYSTEM = "system";
    private static final String LANG_ZH = "zh";
    private static final String LANG_EN = "en";

    private TextView timeoutValueView;

    @Override
    protected void attachBaseContext(Context newBase) {
        SharedPreferences prefs = newBase.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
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
        iconLp.bottomMargin = dp(16);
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
        subLp.bottomMargin = dp(28);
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
        cardLp.bottomMargin = dp(16);
        root.addView(statusCard, cardLp);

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
        guideLp.bottomMargin = dp(24);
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
        btnLp.bottomMargin = dp(20);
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
    }

    private void showLanguageDialog() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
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
        } else if (ms >= 60_000L) {
            long mins = ms / 60_000L;
            timeoutValueView.setText(getString(
                    mins == 1 ? R.string.timeout_minute_single : R.string.timeout_minutes, mins));
        } else {
            long secs = ms / 1000L;
            timeoutValueView.setText(getString(R.string.timeout_seconds, secs));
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
