<img src="docs/logo.png" width="96" alt="KeepUp logo: a map arrow with sound waves">

# KeepUp

**KeepUp fixes Android Auto lag in cars where the picture falls further and further behind the sound.**

If your map shows a turn after you've already passed it, but the voice directions are on time, this may help. KeepUp limits your phone to 30 pictures a second while Android Auto is connected, then puts your normal setting back when you unplug.

- No root, and no computer needed once an APK is on the Releases page
- Works by itself after a one-time setup
- No ads, tracking or accounts

> [!WARNING]
> **This is an early test version.** It has been tested on one phone and one car, including a 2-hour drive with Google Maps. Follow voice directions until you have checked, while parked, that the map keeps up in your car.

## Will it help my car?

It's likely to help if **all** of these are true:

- The map and touch response are late, but **sound is on time**.
- The lag **grows** while the map is moving, and **clears** after about a minute on a still screen, such as the app menu.
- It happens with a cable and with more than one phone.

**Quick test, while parked:** move the map around with your finger for 30 seconds, then let go. If the car's map keeps moving for several seconds afterwards, you probably have this problem. KeepUp can also time it for you: install it, then tap **Test my car for lag first**.

### Tested so far

| Car | Phone | Android | Result |
|---|---|---|---|
| MG4 Urban, Australia, 2026 (software SWI227-29176-1100R33) | Pixel 7 Pro | 17 | Lag gone at 1080p. No lag on a 2-hour drive with Google Maps. Still works after restarting the phone |

Tried another car or phone? Please reply in the [MG EVs forum thread](https://www.mgevs.com/threads/android-auto-picture-lagging-behind-the-sound-what-i-found-and-a-free-app-that-fixed-mine.29436/) or [open an issue](../../issues) here. **Share a report** in KeepUp writes most of it for you. Please include your car, its software version, your phone, your Android version, and whether it helped. **Before attaching a screenshot or video, check that it doesn't show your home or recent destinations.**

## Install

You need **Android 11 or later** and a Wi-Fi connection. Setup takes a few minutes.

**Prefer to watch first?** [This 2-minute video](https://www.youtube.com/watch?v=JdpyNbKT-ns) shows the full setup, then the car screen with KeepUp on. It was made with version 0.2, so the screens look different now, but the steps are the same.

### Before you start: expect a Google warning

When the helper is installed, Google Play Protect will probably say **"Unsafe app blocked"**. KeepUp's helper is new to Google, and it is built in an old style because Android doesn't let newer apps change this setting ([why](#how-it-works)).

Don't ignore a warning like this just because a web page tells you to. The helper's full source code is in [`helper/`](helper/src/main/java/io/github/bgkavinga/keepup/helper), and you can [build it yourself](#build-it-yourself). If you're not comfortable, use the [computer method](#computer-method-no-app) instead, which installs nothing.

### 1. Install KeepUp

1. On your phone, download the APK from the [Releases page](../../releases). If there isn't one yet, [build it yourself](#build-it-yourself).
2. Open it. If Android asks, allow your browser or file app to install apps.

### 2. Turn on Developer options

Skip this if you already have them.

1. Open KeepUp and tap **Turn on Developer options**.
2. Find **Build number** and tap it 7 times. On some phones it's under **Software information**.
3. Go back to KeepUp.

### 3. Pair and install the helper

You have about 3 minutes from the first step. If time runs out, start again.

1. Connect to Wi-Fi, then go through KeepUp's steps and tap **Start setup**. Allow notifications if asked.
2. In Developer options, turn on **Wireless debugging**, then tap its **name** to open it.
3. Tap **Pair device with pairing code**. Leave the 6-digit code on screen.
4. Pull down your notifications, tap **Enter code** on the KeepUp notification, and type the code. If you can't see the button, expand the notification.
5. If Play Protect blocks the helper and you've decided to continue, tap **More details**, then **Install anyway**.

### 4. Open the helper once

**Don't skip this.** Android won't start the helper automatically until you have opened it.

1. Go back to KeepUp and tap **Open helper**.
2. If Android shows a permission screen, tap **Continue**. If it says the app was built for an older version of Android, tap **OK**.
3. Check that the top of the screen says **Ready**, then tap **Check the limit**. It takes about 2 seconds and tells you whether your phone really slows down.

### 5. Tidy up and test

1. Turn **Wireless debugging** off. KeepUp only needs it during setup. If Android says "Please enable developer options first", it's already off and there's nothing to do.
2. Connect your phone to the car. While parked, tap **Start the lag test** in KeepUp to check that the map keeps up.
3. Open the helper. It should say **Limit is on**. After you unplug, it should go back to your normal rate.

### Optional: limit the phone all the time

The helper normally limits the phone only while Android Auto is connected, which suits most people. If it doesn't notice your car, or the phone stays in the car, open the helper and choose **All the time**.

Scrolling, games and videos on the phone will look less smooth. To go back, choose **Only with Android Auto**.

**You won't be stuck at 30.** The limit is removed if you uninstall KeepUp or remove the helper.

## Update from an earlier version

1. Install the new KeepUp over the old one.
2. Open it. If it says a newer helper is available, tap **Update helper** and follow the setup steps again. You only need this for the newer helper features, such as **Check the limit**, **Connection history** and **All the time**. Your settings are kept.

## Something not working?

| Problem | Try this |
|---|---|
| No **Enter code** button | It only appears while the 6-digit code is on screen. Check that Wi-Fi is on, and tap **Pair device with pairing code** again. |
| "Setup timed out" | Tap **Try again** and use the new code. |
| "Play Protect blocked the helper" | See [Expect a Google warning](#before-you-start-expect-a-google-warning). |
| KeepUp says "One last step" | Open the helper once. This also happens after **Force stop**. |
| Helper says "Your phone ignores the limit" | Your phone saved the setting but didn't slow down, so KeepUp probably won't help. Please share a report. |
| Android Auto keeps disconnecting | KeepUp doesn't fix this, but **Connection history** in the helper shows how often it happens. Try another cable and compare. |
| Helper says "Limit is on" but the map still lags | Your car may have a different problem. Please open an issue. |
| Helper doesn't say "Limit is on" in the car | Open the helper. Check that **Never** isn't chosen, and allow the permission if it asks. If it says "Not limited", your phone may not support this setting. |

## Uninstall

1. Unplug from the car.
2. In KeepUp, tap **Remove helper**, then uninstall KeepUp.
3. Check **Smooth display**, or your phone's similar option, under **Settings > Display**. Android resets the refresh rate to the phone's default when the helper is removed.

If you uninstall only KeepUp, the helper stays on the phone and keeps working with Android Auto, but an **All the time** limit is switched off.

## Computer method (no app)

This makes the same change with one command. The phone then stays at 30 **all the time**, so scrolling looks less smooth until you undo it.

1. Install Google's [platform-tools](https://developer.android.com/tools/releases/platform-tools) on your computer.
2. Turn on **USB debugging** in Developer options, connect the phone by USB, and accept the prompt on the phone.
3. Note your current value, so you can put it back later:
   ```
   adb shell settings get system peak_refresh_rate
   ```
4. Limit the phone to 30:
   ```
   adb shell settings put system peak_refresh_rate 30.0
   ```

**To undo it**, put your value back, for example:
```
adb shell settings put system peak_refresh_rate 60.0
```
If step 3 printed `null`, use this instead:
```
adb shell settings delete system peak_refresh_rate
```

## Build it yourself

### What you need

- **JDK 17 or later** (tested with 21)
- **Android SDK** with platform 37. The easiest way to get it is [Android Studio](https://developer.android.com/studio).
- An internet connection for the first build

### Build

1. Download the code and open a terminal in its folder:
   ```
   git clone https://github.com/bgkavinga/keepup-android-auto-lag-fix.git
   cd keepup-android-auto-lag-fix
   ```
2. Tell the build where your Android SDK is. Android Studio does this for you when you open the project. Otherwise, on Linux:
   ```
   export ANDROID_HOME="$HOME/Android/Sdk"
   ```
   On macOS the usual location is `$HOME/Library/Android/sdk`.
3. Build both apps:
   ```
   ./gradlew assembleDebug
   ```
   On Windows, use `gradlew.bat assembleDebug`.

The finished app is **`app/build/outputs/apk/debug/app-debug.apk`**. The helper is already packed inside it.

### Install your build

Copy the APK to your phone and open it, or use USB debugging:
```
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Then follow the setup from [step 2](#2-turn-on-developer-options).

If you see `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, a copy signed with a different key is already installed. [Uninstall](#uninstall) KeepUp and the helper first.

### Install only the helper from a computer

This skips the pairing steps. Leave out `--bypass-low-target-sdk-block` on Android 13 and earlier.
```
adb install --bypass-low-target-sdk-block helper/build/outputs/apk/debug/helper-debug.apk
adb shell appops set io.github.bgkavinga.keepup.helper WRITE_SETTINGS allow
```
Then open **KeepUp helper** on the phone once.

### Make a release build

Android only accepts updates signed with the same key, so use one private key for every release. **Back it up, and never commit it.**

1. Create a key, choosing your own password when asked:
   ```
   keytool -genkeypair -keystore release.jks -alias keepup -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Create `keystore.properties` in the project folder. Git ignores both files.
   ```
   storeFile=release.jks
   storePassword=your password
   keyAlias=keepup
   keyPassword=your password
   ```
3. Run `./gradlew assembleRelease`. The result is `app/build/outputs/apk/release/app-release.apk`.

## What causes the lag?

<img src="docs/keepup-explained.png" width="540" alt="Two-part illustration. The problem: the car asks the phone for 60 pictures a second but shows only about 30, so pictures pile up and the map falls behind the voice. The fix: the car still asks for 60, but KeepUp limits the phone to 30 a second, so nothing piles up and the map matches the voice.">

In the car we tested:

1. The car offers Android Auto video only at **60 pictures a second**, whatever the picture size.
2. Its screen shows only **about 30**. In a frame-by-frame video analysis, a bouncing ball took twice as long on screen as its sound effect.
3. The extra pictures seem to **queue up** instead of being skipped. Each second of fast movement adds about half a second of delay.
4. Sound is handled separately, so it stays on time.

Limiting the phone to 30 stops the queue from building. Lowering the picture size to 720p and turning on Battery Saver did not help.

We measured this from the phone and from video, not from inside the car's software. **The proper fix is for the car maker** to offer 30 pictures a second, or to skip late ones. If you have this problem, please report it to your dealer too.

## How it works

KeepUp is two small apps:

| App | What it does |
|---|---|
| **KeepUp** ([`app/`](app)) | Guides the setup. It pairs with your phone's own Wireless debugging service, installs the helper, and gives it permission to change system settings. |
| **KeepUp helper** ([`helper/`](helper)) | Android starts it when Android Auto connects or disconnects. It saves your current `peak_refresh_rate`, sets it to 30, and restores it afterwards. It can also keep the limit on all the time. |

**Why a separate helper?** Android refuses to let apps built for Android 6 or later change `peak_refresh_rate`. The helper is built for Android 5.1 (target SDK 22), where it's still allowed. Recent Android versions also block installing apps that old in the normal way, which is why setup uses Wireless debugging. A future Android version could stop this from working.

**Why does it affect Android Auto?** On the phone we tested, Android Auto's picture follows the drawing rate of the phone's own screen, even when that screen is off.

## Privacy and security

- **The helper has no internet access.** It can change system settings and start after a restart, and that's all.
- **KeepUp uses its network permission only** to find and connect to your phone's own Wireless debugging service.
- **KeepUp can ask to uninstall apps**, which it uses only for the **Remove helper** button. Android always asks you to confirm.
- **The pairing key is kept only in memory** and is gone when setup ends. Your phone may still list "KeepUp setup" under **Wireless debugging > Paired devices**, where you can remove it.
- **Connection history stays on your phone.** The helper keeps the start and end times of your last 40 Android Auto connections, with no locations. You can clear it at any time.
- **Reports are only sent if you share them.** You can read and change all of the text first. It includes your phone model, app versions, test results and how many times Android Auto connected in the last 7 days, but not when.
- Neither app uses your location, contacts or files.

## Licence

KeepUp is released under the [Apache License 2.0](LICENSE). It uses other open-source libraries, listed in [THIRD_PARTY.md](THIRD_PARTY.md).

KeepUp is an independent project. It isn't made or endorsed by Google, MG or SAIC. Android and Android Auto are trademarks of Google LLC. It comes with no warranty, and you use it at your own risk.
