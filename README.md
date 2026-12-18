<img src="icon/gmsguard-icon.png" width="96" align="right" alt="GMS Guard icon">

# GMS Guard

A tiny Android app that stops Xiaomi HyperOS from freezing Google Play Services, so push notifications arrive while the phone is locked.

## The problem

On a Xiaomi phone running HyperOS 3, notifications from Gmail, Telegram and other apps arrived only after unlocking. With the phone on the charger they arrived instantly.

## The cause

HyperOS freezes background apps a few seconds after the screen turns off, including **Google Play Services**, which delivers push notifications for most apps. While it's frozen, notifications wait until the screen turns on again. HyperOS doesn't freeze apps while charging, which is why plugging in helped.

Apps set to **Battery saver → No restrictions** are never frozen. They're kept in the system setting `MILLET_NO_RESTRICT_APP`. HyperOS hides that option for Play Services. Adding it to the list by hand works, but HyperOS rebuilds the list whenever any app's battery setting changes, and Play Services drops out again.

## The fix

GMS Guard watches that list and puts Play Services back within about a second whenever it disappears. No root or Shizuku needed, and nothing runs in the background between changes.

## Install

Requires the Android SDK and a JDK.

```bash
./build.sh
adb install --bypass-low-target-sdk-block -r gmsguard.apk
```

Keep the `debug.keystore` that `build.sh` creates: updates signed with a different key can't be installed over the app.

## Setup

<img src="docs/status-screen.png" width="260" align="right" alt="GMS Guard status screen">

1. Open GMS Guard and allow **Modify system settings**.
2. App info → **Battery saver → No restrictions**.
3. App info → **Autostart → on**.

The app's screen shows whether everything is set up and Play Services is protected, with buttons to fix anything that's missing.

<br clear="right">

## Limitations

- Tested on one device (HyperOS 3, Android 16).
- If one of the settings above is turned off or a HyperOS update changes this behaviour, the fix stops working. You'll only see it when you open the app.
