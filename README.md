# Kujang Glass (Xposed / Vector)

Experimental Xposed module that makes the WhatsApp UI translucent / glass-like.

## How it works

- Hooks `Window.setBackgroundDrawable` inside `com.whatsapp` and forces a translucent window background.
- Hooks `View.setBackgroundColor` and softens opaque backgrounds to ~85% opacity.

This is a generic approach, so it does not depend on WhatsApp internal class names and should survive app updates better than a resource overlay. It is **not true blur** — it is alpha translucency over the wallpaper.

## Requirements

- KernelSU with **Vector** (LSPosed-compatible framework) installed and active
- WhatsApp (`com.whatsapp`) selected in Vector's app scope
- Module enabled in Vector

## Build

GitHub Actions: `.github/workflows/build.yml` (`workflow_dispatch`).
Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24, compileSdk 35, JDK 17, Xposed API 82.

## Install

1. Install Vector framework ZIP from KernelSU manager, then reboot.
2. Install `Kujang-Glass-Xposed.apk` as a normal app.
3. Open Vector → Modules → enable **Kujang Glass**.
4. Set app scope to **WhatsApp**.
5. Force-stop WhatsApp and reopen it.

## Risk

- Visual glitches / reduced text contrast are possible — disable the module if unreadable.
- WhatsApp updates may still break the effect; hook is generic but not guaranteed.
