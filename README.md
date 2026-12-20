<img src="icon/gmsguard-icon.png" width="96" align="right" alt="GMS Guard icon">

# GMS Guard

[![Latest release](https://img.shields.io/github/v/release/Snipyer/gmsguard)](https://github.com/Snipyer/gmsguard/releases)
![Platform](https://img.shields.io/badge/platform-Android%20%7C%20HyperOS-blue)
[![Downloads](https://img.shields.io/github/downloads/Snipyer/gmsguard/total)](https://github.com/Snipyer/gmsguard/releases)

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/S8J22B5N6K)

A tiny Android app that stops Xiaomi HyperOS from freezing Google Play Services, so push notifications arrive while the phone is locked.

## The problem

On a Xiaomi phone running HyperOS 4, notifications from Gmail, Telegram and other apps arrived only after unlocking. With the phone on the charger they arrived instantly.

## The cause

HyperOS freezes background apps a few seconds after the screen turns off, including **Google Play Services**, which delivers push notifications for most apps. While it's frozen, notifications wait until the screen turns on again. HyperOS doesn't freeze apps while charging, which is why plugging in helped.

Apps set to **Battery saver → No restrictions** are never frozen. They're kept in the system setting `MILLET_NO_RESTRICT_APP`. HyperOS hides that option for Play Services. Adding it to the list by hand works, but HyperOS rebuilds the list whenever any app's battery setting changes, and Play Services drops out again.

## The fix

GMS Guard watches that list and puts Play Services back within about a second whenever it disappears. No root or Shizuku needed, and nothing runs in the background between changes.

## Install

Download `gmsguard-<version>.apk` from the [Releases page](https://github.com/Snipyer/gmsguard/releases) on your phone and open it to install.

If your phone refuses because the app targets an old Android version (it does on purpose), install it with adb from a PC or phone via [aShell You](https://ashellyou.com/#download) instead:

```bash
adb install --bypass-low-target-sdk-block -r gmsguard-<version>.apk
```

## Setup

<img src="docs/status-screen.png" width="260" align="right" alt="GMS Guard status screen">

1. Open GMS Guard and allow **Modify system settings**.
2. App info → **Battery saver → No restrictions**.
3. App info → **Autostart → on**.

The app's screen shows whether everything is set up and Play Services is protected, with buttons to fix anything that's missing.

<br clear="right">

## Build it

1. Install a JDK (17 or newer) and the Android SDK with **build-tools 36.0.0** and **platform android-36**:

   ```bash
   sdkmanager "build-tools;36.0.0" "platforms;android-36"
   ```

2. Point `ANDROID_HOME` at the SDK and build:

   ```bash
   export ANDROID_HOME=~/Android/Sdk
   ./build.sh
   ```

3. Install the result:

   ```bash
   adb install --bypass-low-target-sdk-block -r gmsguard.apk
   ```

The first build creates `debug.keystore` to sign the app. Keep it: an update signed with a different key can't be installed over the app.

Releases are made by running the **Release** workflow from the Actions tab, with a version like `1.2.0` and optional release notes.

## Limitations

- Tested on one device (HyperOS 4, Android 16).
- If one of the settings above is turned off or a HyperOS update changes this behaviour, the fix stops working. You'll only see it when you open the app.
