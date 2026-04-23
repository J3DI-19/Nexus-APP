# Nexus APP

A secure all-in-one Android productivity ecosystem built for personal management, privacy, and reliability.

Nexus combines encrypted notes, task scheduling, alarms, timers, biometric security, secure backups, and full activity logging into a single application designed to function as a private digital second brain.

Unlike standard productivity apps, Nexus is built with security-first architecture using SQLCipher database encryption, Android Keystore integration, biometric authentication, PIN protection, and encrypted backup export/import.

---

## Core Features

### Secure Authentication

* PIN-based app lock
* Fingerprint / biometric authentication
* Authentication failure protection flow
* Secure splash authentication system
* Controlled database unlock only after successful authentication

---

### Encrypted Notes System

* Create, edit, and delete notes
* Block-based note editor
* Text blocks
* Checklist blocks
* Reorder note blocks using drag-and-drop
* Delete mode / reorder mode / edit mode
* Full note history logging

---

### Task Management

* Calendar-based task scheduling
* Quick task creation
* Priority-based task system
* Task categories/types
* Upcoming tasks dashboard
* Smart task sorting

  * nearest date
  * latest date
  * high to low priority
  * low to high priority

---

### Alarms & Timers

* One-time alarms
* Repeating weekday alarms
* Named alarms
* Named timers
* Full-screen alarm alert activity
* Full-screen timer completion activity
* Exact alarm scheduling
* Alarm/timer enable-disable controls
* Automatic boot restoration for alarms after device restart

---

### Smart Notifications

* Midnight task due notifications
* Daily due-task reminders
* Automatic cleanup of expired tasks
* Notification channels for alarms, timers, and task reminders

---

### Security & Backup

* SQLCipher encrypted local database
* Android Keystore secured encryption keys
* AES-GCM encrypted backup export/import
* Password-protected secure export
* Safe encrypted import recovery
* Database locked at rest
* Runtime unlock-only access model

---

### Activity Logging

* Full history tracking
* Task deletion logs
* Note deletion logs
* App action logs
* Detailed operation history viewer

---

## Tech Stack

### Mobile

* Java
* Android SDK
* AndroidX
* RecyclerView
* Broadcast Receivers
* AlarmManager
* NotificationManager
* BiometricPrompt

### Security

* SQLCipher
* Android Keystore
* AES-GCM Encryption
* PBKDF2 Key Derivation
* SecureRandom

### Storage

* SQLite (encrypted via SQLCipher)
* SharedPreferences

---

## Architecture Overview

```text
SplashActivity
   ↓
Authentication (PIN / Fingerprint)
   ↓
SecureDatabaseManager
   ↓
Encrypted SQLCipher Database
   ↓
DatabaseHelper
   ↓
Modules
 ├── Notes
 ├── Tasks
 ├── Calendar
 ├── Alarms
 ├── Timers
 ├── Logs
 └── Settings
```

The app follows a security-first access model where the database cannot be accessed until authentication succeeds.

---

## Security Model

### Database Security

* Database is always encrypted at rest
* SQLCipher protects all stored data
* Encryption keys are stored using Android Keystore
* Database opens only after successful user authentication
* Broadcast receivers explicitly unlock and relock the database when required

### Export Security

* Exported backups are encrypted using AES-GCM
* User-defined export key required for import
* No plaintext database export

### Authentication Security

* Fingerprint + PIN fallback
* Failed authentication protection
* App closes after repeated failures

---

## Example Use Cases

### Student Productivity

* Track assignments
* Schedule exams
* Manage deadlines
* Create study notes
* Maintain secure academic planning

### Personal Productivity

* Daily reminders
* Secure journaling
* Personal task system
* Alarm and timer management
* Protected private planning

---

## Why This Project Exists

Most productivity apps force users to choose between convenience and privacy.

Nexus was built to provide both.

The goal was to create a productivity system where:

* personal data remains private
* backups remain secure
* reminders remain reliable
* notes remain structured
* the app behaves like a true personal operating system

---

## Future Improvements

Planned upgrades:

* Rich text note editor
* Image attachments inside notes
* Voice notes
* Cloud encrypted sync
* Widget support
* AI-assisted task prioritization
* Analytics dashboard
* Cross-device encrypted sync
* Better UI animations and transitions
* Material You redesign

---

## Installation

### Clone Repository

```bash
git clone https://github.com/J3DI-19/Nexus-APP.git
```

### Open in Android Studio

* Open project folder
* Sync Gradle
* Install dependencies
* Build and run on Android device or emulator

### Required Permissions

* Notifications
* Exact Alarm Scheduling
* Biometric Authentication
* Storage access for backup export/import

---

## License

MIT License

Copyright (c) 2026

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

---

## Author

Built as a secure productivity ecosystem — designed to be more than an app, but a personal operating system.
-J3DI
