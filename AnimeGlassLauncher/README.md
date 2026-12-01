# AnimeGlass Launcher

A lightweight, no-root Android launcher and theme studio designed around anime artwork and a dark liquid-glass visual style.

## Initial feature set

- Standalone Home app with an app drawer.
- Search installed launcher apps.
- Four local color themes: Koi Glass, Sakura Night, Sunset Soul and Midnight Oni.
- Import a wallpaper from the Android document picker and apply it to the home screen, lock screen or both.
- Per-app custom icon images. Long-press an app tile to change or reset its icon.
- Adjustable app-grid columns and icon size.
- Import and share small JSON color-theme files.
- A system TextClock widget inside the launcher screen.
- No ads, analytics SDK, crash-reporting SDK, internet permission, or persistent background service.

## Device target

The project targets Android API 35, supports Android 8.0 and later, and is intended to be tested first on the TECNO Spark 40 Pro+ (KM7), HiOS 15.1.2.

OEM behavior can differ. In particular, direct wallpaper application may be restricted by a vendor build; the app falls back to the Android wallpaper flow when possible.

## Build locally

Install Android Studio with JDK 17 and Android SDK Platform 35, then open this folder as a Gradle project and run the app configuration.

You can also run:

~~~bash
gradle --no-daemon :app:assembleDebug
~~~

The debug APK is created at:

app/build/outputs/apk/debug/app-debug.apk

## Build on GitHub

The workflow at .github/workflows/build-animeglass.yml builds the debug APK when this branch is pushed or when manually dispatched. Download the AnimeGlass-debug-apk artifact from the Actions run.

## Importable theme JSON

Choose Style → Import theme JSON and select a file such as:

~~~json
{
  "name": "My Teal Anime Theme",
  "background": "#071A20",
  "surface": "#12313A",
  "accent": "#62E7D4",
  "text": "#F0FFFC"
}
~~~

## Important Android limitations

This is a launcher, not a replacement for the HiOS theme engine. Without root or privileged OEM integration, a third-party app cannot fully replace TECNO Settings, globally restyle the system status bar, control the Always-On Display, or guarantee every lock-screen element. The app only changes the status/navigation bar colors while it is the foreground Home app.

The app uses Android's launcher-app visibility query rather than the broad QUERY_ALL_PACKAGES permission. It does not run a live wallpaper or background animation service, to keep battery use low.

## Current status

This is the first implementation milestone. It needs a real build and on-device verification on the KM7 before being described as a tested release.
