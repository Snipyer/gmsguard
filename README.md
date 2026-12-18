<img src="icon/gmsguard-icon.png" width="96" align="right" alt="GMS Guard icon">

# GMS Guard

A tiny Android app that stops Xiaomi HyperOS from freezing Google Play Services, so push notifications arrive while the phone is locked.

## The problem

On a Xiaomi phone running HyperOS 3 (Android 16), notifications from Gmail, Telegram and other apps arrived late: only when the phone was unlocked. With the phone on the charger they arrived instantly.

## The cause

HyperOS has its own app freezer ("Greezer", part of Millet/SmartPower). A few seconds after the screen turns off, it freezes background processes, **including `com.google.android.gms`**, the Play Services process that keeps the push connection (FCM) to Google open. While Play Services is frozen, pushes pile up and are only delivered when the screen turns on and the freezer thaws it. The freezer doesn't freeze apps while the phone is charging, which is why plugging in made notifications instant.

The freezer leaves alone any app listed in the system setting `MILLET_NO_RESTRICT_APP`. That list is written by `com.miui.powerkeeper` and contains exactly the apps set to **Battery saver → No restrictions**. HyperOS hides that option for Play Services, so it can never be on the list. Adding it with adb works, but **PowerKeeper rebuilds the list from scratch every time any app's battery setting changes**, which drops Play Services again.

Approaches that don't work without root:
- `dumpsys greezer` commands, PowerKeeper's settings store, and `setprop persist.sys.powmillet.enable false` are all blocked for adb (`shell` uid 2000) and therefore for Shizuku as well.

## The fix

GMS Guard watches `MILLET_NO_RESTRICT_APP` and adds `com.google.android.gms` back whenever PowerKeeper rebuilds it, keeping the rest of PowerKeeper's latest list as it is.

- **Writing the setting:** the app targets **SDK 22**. Old-style apps that hold "Modify system settings" may still write non-public system settings, which current apps can't. No root and no Shizuku are needed.
- **Reacting to changes:** a JobScheduler content-trigger job fires when the setting changes (re-added within about a second in testing). A 15-minute periodic job is a backup, and a boot receiver re-arms both. Nothing runs in the background in between.
- **Not getting frozen itself:** set GMS Guard to **No restrictions**. PowerKeeper then keeps it on the list, so the freezer never freezes it.

## Build and install

Requires the Android SDK (build-tools 36, platform android-36) and a JDK. No Gradle.

```bash
./build.sh
adb install --bypass-low-target-sdk-block -r gmsguard.apk
```

`--bypass-low-target-sdk-block` is needed because Android 14+ refuses apps that target old SDK versions. `build.sh` creates `debug.keystore` on first run. Keep it: reinstalling with a different key means uninstalling first, which loses the permissions below.

The version code is the git commit count + 1, so it rises with every commit.

**Launcher icon on HyperOS:** HyperOS's launcher rejects an adaptive icon whose background layer is a `@color` resource and shows its grey grid default instead. The background is therefore a transparent shape drawable (`res/drawable/ic_launcher_background.xml`). The launcher also keeps a failed icon in its cache per launcher entry (component), even across version updates. If the icon ever gets stuck, renaming the `activity-alias` in the manifest forces a fresh load. Uninstalling also works but loses the app's permissions and settings.

## Setup on the phone

1. Open GMS Guard once. On the HyperOS permission review screen, turn on **Modify system settings**.
2. App info → **Battery saver → No restrictions**.
3. App info → **Autostart → on**.

The app's status screen shows which of these are still missing, with buttons that open the right settings page.

## Status screen

<img src="docs/status-screen.png" width="300" align="right" alt="GMS Guard status screen">

Open GMS Guard to see whether the fix is working:

- **Protected / Action needed:** the overall state at a glance.
- **Setup checks:**
  - **Modify system settings:** Android's write-settings permission.
  - **Battery saver: No restrictions:** whether GMS Guard is in `MILLET_NO_RESTRICT_APP`. That list is exactly the No-restrictions apps.
  - **Autostart:** MIUI app op 10008. It shows "?" if a ROM doesn't let the app read it.
  - **Play Services protected:** whether `com.google.android.gms` is in the list right now.
- **Last check / Last re-added:** when GMS Guard last ran and when it last had to put Play Services back. The background job records its runs too.
- **Buttons:** open App info, the Modify system settings page, and HyperOS's Autostart list.

The screen uses Material 3 styling with Material You colours on Android 12+, and follows light and dark mode. Opening it also runs a check.

<br clear="right">

## Check that it works from a computer

```bash
adb shell settings get system MILLET_NO_RESTRICT_APP      # should end with com.google.android.gms
adb logcat -s GmsGuard                                     # "RE-ADDED: ..." after each PowerKeeper rebuild
adb shell dumpsys greezer | grep "uid = <gms uid>"         # no "FZ ... screen off" for Play Services
```

Find the Play Services uid with `adb shell pm list packages -U | grep "com.google.android.gms "`.

## Limitations

- Tested on one device (HyperOS 3.0, Android 16). Other HyperOS versions may use different keys or freezer behaviour.
- If any of the three settings above is switched off, or a HyperOS update changes how PowerKeeper works, the fix stops working. The status screen shows it, but only when you open the app; nothing notifies you.
- The app targets SDK 22 on purpose (see above), so it declares `resizeableActivity` and `android.max_aspect`. Without them, Android letterboxes it as a legacy app.
