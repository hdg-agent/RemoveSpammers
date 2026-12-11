### Table of Contents

- [Introduction](#introduction)
- [Compliance with Data Regulations](#compliance-with-data-regulations)
- [100% Offline & Zero-Network Guarantee](#100-offline--zero-network-guarantee)
- [Android Permissions Requested by the Application](#android-permissions-requested-by-the-application)

## Introduction
This privacy policy covers the use of the **RemoveSpammers** (`https://github.com/hdg-agent/RemoveSpammers`) Android application.

RemoveSpammers is a derivative fork of **SpamBlocker** (`https://github.com/aj3423/SpamBlocker`), created by **aj3423** under the MIT License, operating entirely offline on your device.

## Compliance with Data Regulations

RemoveSpammers is designed to comply with [GDPR](https://commission.europa.eu/law/law-topic/data-protection_en), [HIPAA](https://www.hhs.gov/hipaa/index.html), and [CCPA](https://oag.ca.gov/privacy/ccpa/regs) privacy principles:

* RemoveSpammers does not collect, process on external servers, sell, or share any personal data or usage analytics.
* RemoveSpammers contains **no advertising SDK, no analytics SDK, and no telemetry library**.
* All call history, SMS filtering rules, Naive Bayes models, and preferences stay strictly in local app storage on your device and are deleted when you clear app data or uninstall the app (unless you manually export a backup file to a folder you choose).

## 100% Offline & Zero-Network Guarantee

Unlike online call-lookup apps, **RemoveSpammers has zero network capability**:

* All network and Wi-Fi permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `CHANGE_WIFI_STATE`, `NEARBY_WIFI_DEVICES`) are explicitly stripped from the merged Android manifest via `tools:node="remove"` in [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml).
* Every CI build and GitHub Release runs [`scripts/verify_release_artifacts.sh`](../scripts/verify_release_artifacts.sh) to verify that the final `.apk` and Google Play `.aab` contain zero network permissions.
* RemoveSpammers cannot initiate outbound connections, download remote blocklists, contact cloud caller-ID APIs, or transmit phone numbers off your device.

## Android Permissions Requested by the Application

RemoveSpammers __optionally__ requests only local permissions required for the screening features you enable:

* `ANSWER_PHONE_CALLS` — reject or answer-and-hang-up blocked spam calls.
* `POST_NOTIFICATIONS` — display local call/SMS screening alerts.
* `READ_CONTACTS` — allow calls/SMS matching saved contacts or contact groups.
* `PACKAGE_USAGE_STATS` — detect recently used apps for the Recent Apps allow rule.
* `RECEIVE_SMS` and `RECEIVE_MMS` — receive and screen incoming SMS/MMS locally.
* `SEND_SMS` — send automatic local replies only if explicitly configured in user rules/workflows.
* `READ_CALL_LOG` and `READ_SMS` — evaluate repeated-call rules and train the local Naive Bayes SMS classifier.
* `READ_PHONE_NUMBERS` — display SIM slot numbers when filtering multi-SIM devices.
* `READ_CALENDAR` — adjust local screening rules during calendar events if configured.
* `READ_PHONE_STATE` — observe ringing state for Answer + Hang-up blocking.
* `BIND_NOTIFICATION_LISTENER_SERVICE` — filter incoming message/app notifications locally for Push Alert / SMS rules.
* `WRITE_SETTINGS` — customize local ringtones when configured by a user workflow.
* `READ_LOGS` — collect local logcat output solely when you explicitly export a manual bug report.
* `SYSTEM_ALERT_WINDOW` — show a local caller-info overlay when configured.
* `SCHEDULE_EXACT_ALARM` — repeat local notification reminders if enabled.
* `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — keep local background screening reliable against aggressive OS battery restrictions.
