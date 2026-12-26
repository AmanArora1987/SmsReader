# SMS Reader

An Android app that shows your SMS inbox and adds each new message to the top of
the list the moment it arrives.

Package name: `io.reader.messages`

## Screenshots

| Messages | Permission prompt | Permission denied |
| :---: | :---: | :---: |
| <img src="docs/screenshots/messages.png" width="240" alt="Message list with four SMS, newest first"> | <img src="docs/screenshots/permission_dialog.png" width="240" alt="System dialog asking to allow SMS access"> | <img src="docs/screenshots/permission_screen.png" width="240" alt="Screen explaining why SMS access is needed, with an Allow button"> |

## Features

- Shows the existing SMS inbox, newest first.
- New messages appear at the top while the app is open, with no refresh.
- Shows a notification for each new message; tapping it opens the app.
- Messages that arrive while the app is closed are there the next time it opens.
- Long (multi-part) messages are shown as a single entry.
- Asks for SMS access on first launch and explains why if it is denied.
- Light and dark themes, with dynamic colour on Android 12 and later.

## How it works

The app follows MVVM with one source of truth for the message list.

```
SMS arrives ──► SmsReceiver ──┬─► SmsRepository ──► MessagesViewModel ──► MessagesScreen
                              │   (StateFlow)        (MessagesUiState)     (Compose)
                              └─► SmsNotifier ──► system notification
```

| Layer | File | Responsibility |
| --- | --- | --- |
| Model | `data/model/SmsMessage.kt` | One message: sender, body, timestamp |
| Repository | `data/repository/SmsRepository.kt` | Holds the message list, loads the inbox, accepts new messages |
| Receiver | `receiver/SmsReceiver.kt` | Listens for `SMS_RECEIVED`, hands the message to the repository and the notifier |
| Notifier | `notification/SmsNotifier.kt` | Shows a notification for a new message |
| ViewModel | `ui/messages/MessagesViewModel.kt` | Combines permission state and messages into `MessagesUiState` |
| View | `ui/messages/MessagesScreen.kt`, `MessageItem.kt` | Stateless Compose screens that render the UI state |

`SmsReaderApp` creates the single `SmsRepository` that the receiver and the
ViewModel share, and the `SmsNotifier` the receiver uses.

## Permissions

| Permission | Why |
| --- | --- |
| `RECEIVE_SMS` | To be told when a new message arrives |
| `READ_SMS` | To read the messages already in the inbox |
| `POST_NOTIFICATIONS` | To show a notification for each new message (Android 13 and later; optional) |

The app only reads messages. It does not send, delete, or upload them, and it
does not need to be the default SMS app.

## Build and run

Requirements:

- JDK 17 or newer
- Android SDK Platform 37.1 (the app compiles against API 37.1; minimum Android version is 8.0, API 26)

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

Install it on a connected device or emulator:

```bash
./gradlew :app:installDebug
```

Or open the project in Android Studio and press Run.

## Try it on an emulator

With the app open on an emulator, send it a test message:

```bash
adb emu sms send 5551234567 "Hello from the emulator"
```

The message appears at the top of the list.

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- AndroidX Lifecycle (ViewModel, `StateFlow`, `collectAsStateWithLifecycle`)
- Android Gradle Plugin 9.2.1, Gradle 9.4.1

## Note on Google Play

Google Play restricts the `READ_SMS` and `RECEIVE_SMS` permissions to apps with
an approved use, such as the default SMS app. This project is intended for
personal use and side-loading.
