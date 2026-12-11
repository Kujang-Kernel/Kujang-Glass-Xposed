package com.kujang.glass

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.view.Window
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class GlassHook : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.whatsapp") return

        // Make the app window translucent so the wallpaper shows through.
        XposedHelpers.findAndHookMethod(
            Window::class.java,
            "setBackgroundDrawable",
            Drawable::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.args[0] = ColorDrawable(Color.argb(24, 0, 0, 0))
                }
            }
        )

        // Soften every solid view background to ~85% opacity (glass-like).
        XposedHelpers.findAndHookMethod(
            View::class.java,
            "setBackgroundColor",
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val color = param.args[0] as? Int ?: return
                    if (Color.alpha(color) == 255) {
                        param.args[0] = Color.argb(
                            218,
                            Color.red(color),
                            Color.green(color),
                            Color.blue(color)
                        )
                    }
                }
            }
        )
    }
}
