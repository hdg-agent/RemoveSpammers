### Table of Contents

- [Introduction](#introduction)
- [Compliance with data regulations](#compliance-with-data-regulations)
- [Third party cloud service dependencies](#third-party-cloud-service-dependencies)
- [Android permissions requested by the application](#android-permissions-requested-by-the-application)

## Introduction
This privacy policy covers the use of the **RemoveSpammers** (`https://github.com/hdg-agent/RemoveSpammers`) Android application.

RemoveSpammers is a derivative fork of **SpamBlocker** (`https://github.com/aj3423/SpamBlocker`), created by **aj3423** under the MIT License, and preserves all of its local-first privacy guarantees.

## Compliance with data regulations

RemoveSpammers is designed to comply with [GDPR](https://commission.europa.eu/law/law-topic/data-protection_en), [HIPAA](https://www.hhs.gov/hipaa/index.html), and [CCPA](https://oag.ca.gov/privacy/ccpa/regs) privacy principles.

RemoveSpammers does not collect, sell, or share any personal data or usage analytics.

RemoveSpammers does not contain any advertising SDK or tracking SDK.

As indirect identification data, RemoveSpammers only stores user-configured external API keys locally on the user's device and solely upon explicit user action.

All external network interactions require explicit user action or explicit user configuration (all automated online workflows and API queries are disabled by default).

## Third party cloud service dependencies

Note that RemoveSpammers:

* Allows downloading online spam databases upon user configuration and activation, relying on external database providers chosen by the user. Downloaded databases are stored and evaluated locally on the user's device. External database hosts may log standard network connection metadata; please refer to the chosen provider's privacy policy for details.

* Allows online caller phone number verification, validation, or spam reporting upon user configuration and activation, relying on external cloud services (such as API presets configured by the user). User credentials (API keys/tokens) are stored locally on the user's device and are only sent to the configured service endpoints for authentication. Please refer to each external service's privacy policy for details on how it handles request data.

#### Data possibly processed by third party services

No personal data is sent to or shared with RemoveSpammers maintainers or any analytics service. When optional online features are explicitly enabled by the user, third-party API endpoints contacted by the device may observe:
1. User's credentials _(API key or token, if configured for that service)_.
2. User's IP address.
3. The phone number being queried or reported.
4. Country code _(either auto-detected or set manually)_.
5. Operating system characteristics _(inferable from TCP/TLS fingerprints or HTTP headers)_.

Third-party services do not necessarily retain all of this data _(always refer to the respective service's privacy policy)_.

## Android permissions requested by the application
RemoveSpammers __optionally__ requests only the permissions required for the screening features you enable:

* "INTERNET" - in order to download spam databases, query APIs, or report numbers when explicitly configured.
* "ANSWER_PHONE_CALLS" - in order to reject, answer, and hang up calls.
* "POST_NOTIFICATIONS" - in order to show call/SMS notifications.
* "READ_CONTACTS" - in order to match contacts and contact groups.
* "PACKAGE_USAGE_STATS" - in order to check recently used apps for the Recent Apps allow rule.
* "RECEIVE_SMS" and "RECEIVE_MMS" - in order to receive and screen incoming SMS/MMS notifications.
* "SEND_SMS" - in order to auto-reply when configured by user workflows/rules.
* "READ_CALL_LOG" and "READ_SMS" - in order to check repeated calls and train the local Naive Bayes filter.
* "READ_PHONE_NUMBERS" - in order to display SIM phone numbers when choosing SIM slots.
* "READ_CALENDAR" - in order to dynamically adjust rules based on calendar events.
* "READ_PHONE_STATE" - in order to monitor ringing state for Answer + Hang-up blocking.
* "NOTIFICATION_ACCESS" - in order to monitor notifications from other apps for Push Alert rules.
* "WRITE_SETTINGS" - in order to customize call ringtones.
* "READ_LOGS" - in order to collect local logcat output when exporting a bug report.
* "SYSTEM_ALERT_WINDOW" - in order to display a floating caller ID window.
* "SCHEDULE_EXACT_ALARM" - in order to repeat notifications for important messages.
* "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" - in order to ensure reliable screening when the app is restricted by battery optimization.
