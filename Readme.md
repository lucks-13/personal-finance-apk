# Person Finance V2

Hello everyone! This is my pesonal finance android app built with kotlin to bring expense tracking, google keep style note and calender events with real alarm. everything in 1 place.

# What this project does

it an android personal finance, notes and alarm app build with kotlin with voice input feature.

# Voice and Assistant commands

* `expense <amount> <title>` -> logs a expense entry eg: expense 100 lunch.
* `new note <title>` / `create note <title>` -> Adds a new note.
* `stop alarm` -> stops the active ringtone and dismiss the alarm.
* `open finance` / `open notes` / `open home` / `dashboard` -> brings the correspondind screen to front.

# To Build, Install and Test Locally

```
cd 
```
```
$env:PATH = "$env:LOCALAPPDATA\Android\Sdk\platform-tools;" + $env:PATH
gradle assembleDebug
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
gradle connectedDebugAndroidTest
```

# Ai Disclosure

used AI alot this a very complicated project so technically i cannot build them without using ai { here ai means chatgpt, gemini, claude not ai agent like claude code, codex } so i use ai as learning.

the ai helped me to identify bugs, formatting the code etc.