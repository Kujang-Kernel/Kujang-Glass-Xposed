package com.kujang.glass

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class GlassHook : IXposedHookLoadPackage {
    companion object {
        private const val ALPHA = 140
        private const val RADIUS = 26f
        private val TARGETS = listOf(
            "home_tab_", "navigation_bar", "mtrl_navigation_bar",
            "toolbar", "action_bar", "action_mode", "action_menu",
            "menu_", "header", "conversation_row", "conversations_row",
            "status_bar", "top_bar"
        )
        private const val FLAG = "kujangGlassApplied"
    }

    private var calls = 0
    private var styled = 0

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
                        val c = csl.defaultColor
                        param.args[0] = ColorStateList.valueOf(
                            Color.argb(ALPHA, Color.red(c), Color.green(c), Color.blue(c))
                        )
                    }
                }
            )
        }

        guard("Activity.onCreate") {
            XposedHelpers.findAndHookMethod(
                Activity::class.java, "onCreate", Bundle::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        activity.window.decorView.viewTreeObserver.addOnGlobalLayoutListener {
                            try {
                                styleTree(activity.window.decorView)
                            } catch (t: Throwable) {
                                XposedBridge.log("Kujang Glass: styleTree error: ${t.message}")
                            }
                        }
                    }
                }
            )
        }

        XposedBridge.log("Kujang Glass: hooks installed (alpha=$ALPHA, per-view glass enabled)")
    }

    private fun styleTree(root: View) {
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) styleTree(root.getChildAt(i))
        }
        val id = root.id
        if (id == View.NO_ID) return
        val name = try {
            root.resources.getResourceEntryName(id)
        } catch (e: Exception) {
            return
        }
        if (!TARGETS.any { name.contains(it, ignoreCase = true) }) return
        if (XposedHelpers.getAdditionalInstanceField(root, FLAG) != null) return
        XposedHelpers.setAdditionalInstanceField(root, FLAG, true)

        val base = when (val bg = root.background) {
            is ColorDrawable -> bg.color
            else -> Color.rgb(245, 245, 245)
        }
        val glass = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(RADIUS, RADIUS, RADIUS, RADIUS, RADIUS, RADIUS, RADIUS, RADIUS)
            setColor(Color.argb(ALPHA, Color.red(base), Color.green(base), Color.blue(base)))
        }
        root.background = glass
        styled++
        if (styled <= 15) XposedBridge.log("Kujang Glass: styled view=$name")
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
