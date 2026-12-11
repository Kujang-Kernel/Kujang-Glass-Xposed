package com.kujang.glass

import android.content.res.ColorStateList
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
    companion object {
        private const val ALPHA = 140 // ~55% opacity, visibly glass
    }

    private var calls = 0

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.whatsapp") return

        guard("PhoneWindow") {
            XposedHelpers.findAndHookMethod(
                "com.android.internal.policy.PhoneWindow", lpparam.classLoader,
                "setBackgroundDrawable", Drawable::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = ColorDrawable(Color.argb(10, 0, 0, 0))
                    }
                }
            )
        }

        guard("setBackgroundColor") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackgroundColor", Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        tick("setBackgroundColor")
                        val c = param.args[0] as? Int ?: return
                        if (Color.alpha(c) == 255) {
                            param.args[0] = Color.argb(ALPHA, Color.red(c), Color.green(c), Color.blue(c))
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
                        tick("setBackground")
                        (param.args[0] as? Drawable)?.alpha = ALPHA
                    }
                }
            )
        }

        guard("setBackgroundResource") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackgroundResource", Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        tick("setBackgroundResource")
                        (param.thisObject as? View)?.background?.alpha = ALPHA
                    }
                }
            )
        }

        guard("setBackgroundTintList") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackgroundTintList", ColorStateList::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        tick("setBackgroundTintList")
                        val csl = param.args[0] as? ColorStateList ?: return
                        val color = csl.defaultColor
                        param.args[0] = ColorStateList.valueOf(
                            Color.argb(ALPHA, Color.red(color), Color.green(color), Color.blue(color))
                        )
                    }
                }
            )
        }

        guard("setBackgroundDrawable") {
            XposedHelpers.findAndHookMethod(
                View::class.java, "setBackgroundDrawable", Drawable::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        tick("setBackgroundDrawable")
                        (param.args[0] as? Drawable)?.alpha = ALPHA
                    }
                }
            )
        }

        XposedBridge.log("Kujang Glass: hooks installed for ${lpparam.packageName} (alpha=$ALPHA)")
    }

    private fun tick(name: String) {
        calls++
        if (calls <= 10) XposedBridge.log("Kujang Glass: $name called")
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
