# SMS Reader

An Android app that shows your received SMS and chat (RCS) messages and adds each
new message to the top of the list the moment it arrives.

Package name: `io.reader.messages`

## Screenshots

| Messages | Permission prompt | Permission denied |
| :---: | :---: | :---: |
| <img src="docs/screenshots/messages.png" width="240" alt="Message list with four SMS, newest first"> | <img src="docs/screenshots/permission_dialog.png" width="240" alt="System dialog asking to allow SMS access"> | <img src="docs/screenshots/permission_screen.png" width="240" alt="Screen explaining why SMS access is needed, with an Allow button"> |

## Features

- Shows the existing SMS inbox, newest first.
- Also shows chat (RCS) messages received in Google Messages.
- New messages appear at the top while the app is open, with no refresh.
- Shows a notification for a new message when the app is not open; tapping it opens the app.
- Messages that arrive while the app is closed are there the next time it opens.
- Long (multi-part) messages are shown as a single entry.
- Asks for SMS access on first launch and explains why if it is denied.
- Light and dark themes, with dynamic colour on Android 12 and later.

## How it works

The app follows MVVM with one source of truth for the message list.

```
SMS arrives ──► SmsReceiver ──┬─► SmsRepository ──► MessagesViewModel ──► MessagesScreen
                              │   (StateFlow)        (MessagesUiState)     (Compose)
                              └─► SmsNotifier ──► system notification (only when the app is not open)
```

Chat (RCS) messages are not SMS, so Android sends no "SMS received" broadcast for
them. Google Messages keeps a copy of each one in the phone's MMS store, and the app
reads that copy:

- While the app is open, the repository watches the phone's messages for changes and
  reloads the list.
- While the app is closed, Android starts `ChatMessageJob` when the messages change,
  and the job shows a notification for each chat message it has not seen before.

| Layer | File | Responsibility |
| --- | --- | --- |
| Model | `data/model/SmsMessage.kt` | One message: sender, body, timestamp |
| Repository | `data/repository/SmsRepository.kt` | Holds the message list, loads the inbox, accepts new messages, reports changes |
| Chat inbox | `data/repository/ChatInbox.kt` | Reads chat messages from the MMS store and remembers which ones are new |
| Receiver | `receiver/SmsReceiver.kt` | Listens for `SMS_RECEIVED`, hands the message to the repository, and to the notifier when the app is not on screen |
| Notifier | `notification/SmsNotifier.kt` | Shows a notification for a new message |
| Chat job | `notification/ChatMessageJob.kt` | Runs when the phone's messages change and notifies about new chat messages |
| ViewModel | `ui/messages/MessagesViewModel.kt` | Combines permission state and messages into `MessagesUiState` |
| View | `ui/messages/MessagesScreen.kt`, `MessageItem.kt` | Stateless Compose screens that render the UI state |

`SmsReaderApp` creates the single `SmsRepository`, `ChatInbox` and `SmsNotifier`
that the UI and the background parts share.

## Permissions

| Permission | Why |
| --- | --- |
| `RECEIVE_SMS` | To be told when a new message arrives |
| `READ_SMS` | To read the SMS and chat messages already on the phone |
| `POST_NOTIFICATIONS` | To show a notification for new messages while the app is not open (Android 13 and later; optional) |
| `RECEIVE_BOOT_COMPLETED` | To keep watching for chat messages after the phone restarts |

The app only reads messages. It does not send, delete, or upload them, and it
does not need to be the default SMS app.

## Limits for chat messages

- They are shown only if the messaging app keeps a copy in the phone's MMS store.
  Google Messages on a Pixel does; other apps or phones may not.
- Chat messages without plain text are skipped: a picture on its own, or a business
  message with buttons and cards.
- Only the 200 most recent are loaded.
- With the app closed, the notification can be late, because Android decides when
  to run the background job.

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
