package me.kdeyyds.miuicameraeis;

import android.hardware.camera2.CaptureRequest;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!lpparam.packageName.equals("com.android.camera")) return;

        try {
            // Hook applyAntiShake to force EIS on for any video mode
            Class<?> captureRequestBuilderClass = lpparam.classLoader.loadClass("com.android.camera2.CaptureRequestBuilder");
            Class<?> captureRequestBuilder = android.hardware.camera2.CaptureRequest.Builder.class;
            Class<?> cameraCapabilities = lpparam.classLoader.loadClass("com.android.camera2.CameraCapabilities");
            Class<?> cameraConfigs = lpparam.classLoader.loadClass("com.android.camera2.CameraConfigs");

            XposedHelpers.findAndHookMethod(
                    captureRequestBuilderClass,
                    "applyAntiShake",
                    captureRequestBuilder,
                    cameraCapabilities,
                    cameraConfigs,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                            Object builder = param.args[0];
                            if (builder == null) {
                                XposedBridge.log("miuicameraeis: applyAntiShake hook - builder is null, skipping.");
                                return;
                            }
                            // Force CONTROL_VIDEO_STABILIZATION_MODE to ON (1)
                            builder.getClass()
                                    .getMethod("set", CaptureRequest.Key.class, Object.class)
                                    .invoke(builder, CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, 1);
                            XposedBridge.log("miuicameraeis: applyAntiShake hook - forced EIS ON via Xposed");
                        }
                    }
            );
        } catch (Throwable t) {
            XposedBridge.log("miuicameraeis: Exception in applyAntiShake hook: " + t);
        }
    }
}