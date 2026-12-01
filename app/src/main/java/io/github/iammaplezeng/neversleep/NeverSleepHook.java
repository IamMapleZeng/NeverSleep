package io.github.iammaplezeng.neversleep;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class NeverSleepHook implements IXposedHookLoadPackage {

    private static final String TAG = "NeverSleep";
    private static final String SETTINGS_PKG = "com.android.settings";
    private static final String[] TARGET_CLASSES = new String[]{
            "com.android.settings.KeyguardTimeoutDropDownPreference",
            "com.android.settings.KeyguardTimeoutListPreference"
    };

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!SETTINGS_PKG.equals(lpparam.packageName)) {
            return;
        }

        for (String className : TARGET_CLASSES) {
            hookTimeoutPreference(lpparam.classLoader, className);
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

    private void clearIsOledField(Class<?> clazz) {
        try {
            XposedHelpers.setStaticBooleanField(clazz, "IS_OLED", false);
        } catch (Throwable ignored) {
            // Field may not exist on some ROM variants
        }
    }
}
