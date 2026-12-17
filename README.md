# Home Appliances Control — Android Mobile App (CSE322)

Android (Kotlin + Material 3) mobile app for the **CSE322: Introduction to Embedded Systems (Fall 2026)** Home Appliances Control project. Connects to the TM4C123GH6PM LaunchPad over **HC-05 Bluetooth Classic (SPP, 9600 baud, newline-terminated ASCII)**.

## Features
- **HC-05 Bluetooth Connection**: Lists paired Bluetooth devices, connects via SPP (`00001101-0000-1000-8000-00805F9B34FB`), and immediately sends `STATUS?` to sync all states.
- **220 V Lamp & Power Plug Switches**: Sends `LAMP:1`/`LAMP:0` and `PLUG:1`/`PLUG:0` and stays synced with board `ACK:` / `STATUS?` responses.
- **PIR Motion & Smart Auto-Lamp**: Displays live `MOTION:1`/`MOTION:0` status and toggles `AUTOLAMP:1`/`AUTOLAMP:0` to automatically turn the lamp ON when motion is detected and OFF after 10 s of no motion.
- **Live Room Temperature**: Updates every second from `TEMP:<x.y>` messages.
- **Temperature Limit & High-Temp Alert**: Sends `LIMIT:<whole number>` (`0`–`150` °C) and displays a red alert banner + alert beep on `ALARM:1` (clears on `ALARM:0`).
- **Door Status & Timestamped Log**: Shows live `OPEN`/`CLOSED` badge, stamps every `DOOR:OPEN`/`DOOR:CLOSED` change with the phone's clock, saves the history locally across restarts, and includes a Clear Log button.

## How to Build & Install on Your Android Phone

1. **Install Android Studio** (from [developer.android.com/studio](https://developer.android.com/studio)).
2. Open Android Studio → **File → Open** → select this `HomeAppliancesApp` folder.
3. Wait for Gradle Sync to finish.
4. **Install on your phone** (choose either method):
   - **Direct USB install**: Enable **Developer Options → USB Debugging** on your Android phone, plug it into your PC, and click the green **Run (▶)** button in Android Studio.
   - **APK file install**: Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**, copy `app/build/outputs/apk/debug/app-debug.apk` to your phone, and tap it to install.
5. **Pair & Connect**:
   - Pair your phone with **HC-05** in Android **Settings → Bluetooth** (default PIN `1234` or `0000`).
   - Open **Home Appliances Control** → tap **Connect HC-05** → allow Bluetooth permission → select **HC-05**.
