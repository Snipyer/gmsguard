<img src="icon/gmsguard-icon.png" width="96" align="right" alt="GMS Guard app icon">

# GMS Guard: fix delayed notifications on Xiaomi HyperOS

[![Latest release](https://img.shields.io/github/v/release/Snipyer/gmsguard)](https://github.com/Snipyer/gmsguard/releases)
![Platform](https://img.shields.io/badge/platform-Android%20%7C%20HyperOS-blue)
[![Downloads](https://img.shields.io/github/downloads/Snipyer/gmsguard/total)](https://github.com/Snipyer/gmsguard/releases)

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/S8J22B5N6K)

GMS Guard is a small Android app that fixes **notifications arriving only after you unlock a Xiaomi phone**. It stops HyperOS from freezing Google Play Services (`com.google.android.gms`), so push notifications arrive while the screen is off. No root or Shizuku needed.

**[Download the APK](https://github.com/Snipyer/gmsguard/releases/latest)** · [Setup](#setup) · [FAQ](#faq)

|                                    |                                                                            |
| ---------------------------------- | -------------------------------------------------------------------------- |
| **Fixes**                          | Push notifications (FCM) delayed until the phone is unlocked               |
| **Tested on**                      | One Xiaomi phone with HyperOS 4, Android 16                                |
| **Needs**                          | "Modify system settings", No restrictions and Autostart, all for GMS Guard |
| **Root, Shizuku, internet access** | Not needed                                                                 |

## The problem: notifications arrive only after unlocking

On a Xiaomi phone running HyperOS 4, notifications from Gmail, Telegram and other apps arrived only after unlocking. With the phone on the charger they arrived instantly.

## The cause: HyperOS freezes Google Play Services

HyperOS freezes background apps a few seconds after the screen turns off, including **Google Play Services**, which delivers push notifications for most apps through Firebase Cloud Messaging (FCM). While it's frozen, notifications wait until the screen turns on again. HyperOS doesn't freeze apps while charging, which is why plugging in helped.

Apps set to **Battery saver → No restrictions** are never frozen. They're kept in the system setting `MILLET_NO_RESTRICT_APP`. HyperOS hides that option for Play Services. Adding it to the list by hand works, but HyperOS rebuilds the list whenever any app's battery setting changes, and Play Services drops out again.

## The fix

GMS Guard watches that list and puts Play Services back within about a second whenever it disappears. It also checks after a reboot and every 15 minutes as a backup. It uses Android's job scheduler, so no service runs constantly.

## Install the APK

Download `gmsguard-<version>.apk` from the [Releases page](https://github.com/Snipyer/gmsguard/releases) on your phone and open it to install.

If your phone refuses because the app targets an old Android version (it does on purpose), install it with adb from a PC or phone via [aShell You](https://ashellyou.com/#download) instead:

```bash
adb install --bypass-low-target-sdk-block -r gmsguard-<version>.apk
```

## Setup

<img src="docs/status-screen.png" width="260" align="right" alt="GMS Guard status screen showing whether Google Play Services is protected from the HyperOS freezer">

1. Open GMS Guard and allow **Modify system settings**.
2. In GMS Guard's app info, set **Battery saver → No restrictions**.
3. In the same place, turn on **Autostart**.

The app's screen shows whether everything is set up and Play Services is protected, with buttons to fix anything that's missing.

<br clear="right">

## FAQ

### Why do my Xiaomi notifications only arrive when I unlock the phone?

One cause is HyperOS freezing Google Play Services shortly after the screen turns off. If notifications arrive on time while the phone is charging, this is probably it, because HyperOS doesn't freeze apps while charging.

### Which apps does it help?

Apps that get their notifications through Google Play Services (FCM), such as Gmail and Telegram. If only one app is late, check that app's own Battery saver and Autostart settings first.

### Does it work on Redmi and POCO phones, or on MIUI and older HyperOS versions?

Unknown. It has only been tested on one Xiaomi phone with HyperOS 4. If you try it on something else, please [open an issue](https://github.com/Snipyer/gmsguard/issues) with your model, HyperOS version and result.

### Can I do this without the app?

Yes, but it doesn't last. You can add `com.google.android.gms` to `MILLET_NO_RESTRICT_APP` by hand, and HyperOS drops it the next time any app's battery setting changes.

### What can the app access?

It has two permissions: modify system settings, and run after a reboot. It has no internet permission.

## Build from source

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

- Tested on one device (HyperOS 4, Android 17). The APK installs on Android 7.0 or newer, but the fix only does anything on HyperOS versions that use this list.
- If one of the settings above is turned off or a HyperOS update changes this behaviour, the fix stops working. You'll only see it when you open the app.
