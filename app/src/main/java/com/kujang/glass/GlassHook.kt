package com.kujang.glass

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.View
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class GlassHook : IXposedHookLoadPackage {
    private var bgColorCalls = 0
    private var bgDrawableCalls = 0
    private var bgResourceCalls = 0

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.whatsapp") return

        guard("PhoneWindow") {
            XposedHelpers.findAndHookMethod(
                "com.android.internal.policy.PhoneWindow",
                lpparam.classLoader,
                "setBackgroundDrawable",
                Drawable::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = ColorDrawable(Color.argb(24, 0, 0, 0))
                    }
                }
            )
        }

        guard("setBackgroundColor") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackgroundColor", Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        logCall("setBackgroundColor") { bgColorCalls++ }
                        val color = param.args[0] as? Int ?: return
                        if (Color.alpha(color) == 255) {
                            param.args[0] = Color.argb(218, Color.red(color), Color.green(color), Color.blue(color))
                        }
                    }
                }
            )
        }

        guard("setBackground") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackground", Drawable::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        logCall("setBackground") { bgDrawableCalls++ }
                        (param.args[0] as? Drawable)?.alpha = 218
                    }
                }
            )
        }

        guard("setBackgroundResource") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackgroundResource", Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        logCall("setBackgroundResource") { bgResourceCalls++ }
                        val view = param.thisObject as? View ?: return
                        view.background?.alpha = 218
                    }
                }
            )
        }

        XposedBridge.log("Kujang Glass: hooks installed for ${lpparam.packageName}")
    }

    private fun logCall(name: String, inc: () -> Unit) {
        inc()
        if (bgColorCalls + bgDrawableCalls + bgResourceCalls <= 15) {
            XposedBridge.log("Kujang Glass: $name called")
        }
    }

    private inline fun guard(name: String, block: () -> Unit) {
        try {
            block()
            XposedBridge.log("Kujang Glass: hook $name OK")
        } catch (t: Throwable) {
            XposedBridge.log("Kujang Glass: hook $name FAILED: ${t.message}")
        }
    }
}
