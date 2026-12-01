package io.github.iammaplezeng.neversleep;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class NeverSleepHook implements IXposedHookLoadPackage {

    public static final String MODULE_PKG = "io.github.iammaplezeng.neversleep";
    public static final String PREFS_NAME = "never_sleep_prefs";
    public static final String KEY_IDLE_DIM_ENABLED = "idle_dim_enabled";
    public static final String KEY_IDLE_DIM_DELAY_MS = "idle_dim_delay_ms";
    public static final long DEFAULT_IDLE_DIM_DELAY_MS = 5 * 60_000L; // 5 minutes

    public static final String ACTION_UPDATE_CONFIG =
            "io.github.iammaplezeng.neversleep.ACTION_UPDATE_CONFIG";
    public static final String SYS_KEY_IDLE_DIM_ENABLED = "neversleep_idle_dim_enabled";
    public static final String SYS_KEY_IDLE_DIM_DELAY_MS = "neversleep_idle_dim_delay_ms";

    private static final String TAG = "NeverSleep";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String SYSTEM_PKG = "android";

    private static final String[] SETTINGS_TARGET_CLASSES = new String[]{
            "com.android.settings.KeyguardTimeoutDropDownPreference",
            "com.android.settings.KeyguardTimeoutListPreference"
    };

    private static volatile boolean idleDimEnabled = false;
    private static volatile long idleDimDelayMs = DEFAULT_IDLE_DIM_DELAY_MS;
    private static volatile boolean configLoadedFromSystem = false;
    private static volatile boolean receiverRegistered = false;
    private static volatile boolean lastNeverModeActive = false;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (SETTINGS_PKG.equals(lpparam.packageName)) {
            for (String className : SETTINGS_TARGET_CLASSES) {
                hookTimeoutPreference(lpparam.classLoader, className);
            }
        } else if (SYSTEM_PKG.equals(lpparam.packageName)) {
            hookPowerManagerIdleDim(lpparam.classLoader);
            hookDisplayDimMinimumBrightness(lpparam.classLoader);
        }
    }

    private void hookTimeoutPreference(ClassLoader classLoader, String className) {
        Class<?> clazz = XposedHelpers.findClassIfExists(className, classLoader);
        if (clazz == null) {
            return;
        }

        clearIsOledField(clazz);

        try {
            XposedHelpers.findAndHookMethod(clazz, "disableUnusableTimeouts", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    clearIsOledField(param.thisObject.getClass());
                }
            });
            XposedBridge.log(TAG + ": Hooked " + className + ".disableUnusableTimeouts()");
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": Failed to hook " + className + ": " + t);
        }
    }

    private void hookPowerManagerIdleDim(ClassLoader classLoader) {
        Class<?> pmsClass = XposedHelpers.findClassIfExists(
                "com.android.server.power.PowerManagerService", classLoader);
        if (pmsClass == null) {
            Log.w(TAG, "PowerManagerService not found");
            return;
        }

        try {
            XposedBridge.hookAllMethods(pmsClass, "systemReady", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    ensureInitialized(param.thisObject);
                }
            });

            XposedHelpers.findAndHookMethod(pmsClass, "getScreenDimDurationLocked", long.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (!configLoadedFromSystem) {
                                ensureInitialized(param.thisObject);
                            }

                            long screenOffTimeout = (Long) param.args[0];
                            boolean isNever = screenOffTimeout >= Integer.MAX_VALUE;
                            lastNeverModeActive = isNever;
                            if (!isNever || !idleDimEnabled) {
                                return;
                            }

                            long delayMs = idleDimDelayMs;
                            if (delayMs >= 5_000L && screenOffTimeout > delayMs) {
                                // dimTime = lastUserActivity + screenOffTimeout - screenDimDuration
                                //         = lastUserActivity + delayMs
                                // Screen stays in POLICY_DIM (never locks) until user touches it.
                                param.setResult(screenOffTimeout - delayMs);
                            }
                        }
                    });
            Log.i(TAG, "Hooked PowerManagerService.getScreenDimDurationLocked(long)");
        } catch (Throwable t) {
            Log.e(TAG, "Failed to hook PowerManagerService", t);
        }
    }

    private void hookDisplayDimMinimumBrightness(ClassLoader classLoader) {
        Class<?> dimModifierClass = XposedHelpers.findClassIfExists(
                "com.android.server.display.brightness.clamper.DisplayDimModifier", classLoader);
        if (dimModifierClass == null) {
            Log.w(TAG, "DisplayDimModifier not found");
            return;
        }

        try {
            XposedBridge.hookAllMethods(dimModifierClass, "getBrightnessAdjusted", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!lastNeverModeActive || !idleDimEnabled) {
                        return;
                    }
                    try {
                        float minBrightness = XposedHelpers.getFloatField(
                                param.thisObject, "mScreenBrightnessMinimumConfig");
                        if (minBrightness > 0f && !Float.isNaN(minBrightness)) {
                            param.setResult(minBrightness);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            Log.i(TAG, "Hooked DisplayDimModifier.getBrightnessAdjusted()");
        } catch (Throwable t) {
            Log.e(TAG, "Failed to hook DisplayDimModifier", t);
        }
    }

    private static synchronized void ensureInitialized(Object pmsInstance) {
        if (configLoadedFromSystem && receiverRegistered) {
            return;
        }
        try {
            Context ctx = (Context) XposedHelpers.getObjectField(pmsInstance, "mContext");
            if (ctx == null) {
                return;
            }

            if (!configLoadedFromSystem) {
                ContentResolver cr = ctx.getContentResolver();
                int sysEnabled = Settings.System.getInt(cr, SYS_KEY_IDLE_DIM_ENABLED, -1);
                if (sysEnabled != -1) {
                    idleDimEnabled = (sysEnabled == 1);
                    idleDimDelayMs = Settings.System.getLong(
                            cr, SYS_KEY_IDLE_DIM_DELAY_MS, DEFAULT_IDLE_DIM_DELAY_MS);
                } else {
                    // Fallback: read from XSharedPreferences if available
                    try {
                        XSharedPreferences xprefs = new XSharedPreferences(MODULE_PKG, PREFS_NAME);
                        xprefs.reload();
                        idleDimEnabled = xprefs.getBoolean(KEY_IDLE_DIM_ENABLED, false);
                        idleDimDelayMs = xprefs.getLong(KEY_IDLE_DIM_DELAY_MS, DEFAULT_IDLE_DIM_DELAY_MS);
                    } catch (Throwable ignored) {
                    }
                }
                configLoadedFromSystem = true;
                Log.i(TAG, "Loaded config: idleDimEnabled=" + idleDimEnabled + ", delayMs=" + idleDimDelayMs);
            }

            if (!receiverRegistered) {
                IntentFilter filter = new IntentFilter(ACTION_UPDATE_CONFIG);
                BroadcastReceiver receiver = new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        if (intent == null || !ACTION_UPDATE_CONFIG.equals(intent.getAction())) {
                            return;
                        }
                        boolean enabled = intent.getBooleanExtra(KEY_IDLE_DIM_ENABLED, false);
                        long delayMs = intent.getLongExtra(KEY_IDLE_DIM_DELAY_MS, DEFAULT_IDLE_DIM_DELAY_MS);
                        if (delayMs < 5_000L) delayMs = 5_000L;
                        if (delayMs > 3_600_000L) delayMs = 3_600_000L;

                        idleDimEnabled = enabled;
                        idleDimDelayMs = delayMs;

                        long token = Binder.clearCallingIdentity();
                        try {
                            ContentResolver cr = context.getContentResolver();
                            Settings.System.putInt(cr, SYS_KEY_IDLE_DIM_ENABLED, enabled ? 1 : 0);
                            Settings.System.putLong(cr, SYS_KEY_IDLE_DIM_DELAY_MS, delayMs);
                        } catch (Throwable t) {
                            Log.e(TAG, "Failed to persist config to Settings.System", t);
                        } finally {
                            Binder.restoreCallingIdentity(token);
                        }
                        Log.i(TAG, "Config updated via broadcast: enabled=" + enabled + ", delayMs=" + delayMs);
                    }
                };

                if (Build.VERSION.SDK_INT >= 33) {
                    ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
                } else {
                    ctx.registerReceiver(receiver, filter);
                }
                receiverRegistered = true;
                Log.i(TAG, "Registered config BroadcastReceiver in system_server");
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to initialize NeverSleep in system_server", t);
        }
    }

    private void clearIsOledField(Class<?> clazz) {
        try {
            XposedHelpers.setStaticBooleanField(clazz, "IS_OLED", false);
        } catch (Throwable ignored) {
        }
    }
}
