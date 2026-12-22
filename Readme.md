# Person Finance V2

Hello everyone! This is my pesonal finance android app built with kotlin to bring expense tracking, google keep style note and calender events with real alarm. everything in 1 place.

# What this project does

it an android personal finance, notes and alarm app build with kotlin with voice input feature.

# Voice and Assistant commands

* `expense <amount> <title>` -> logs a expense entry eg: expense 100 lunch.
* `new note <title>` / `create note <title>` -> Adds a new note.
* `stop alarm` -> stops the active ringtone and dismiss the alarm.
* `open finance` / `open notes` / `open home` / `dashboard` -> brings the correspondind screen to front.

Explore and what more.

# To Build, Install and Test Locally

```
git clone https://github.com/lucks-13/personal-finance-apk.git
cd personal-finance-apk
```
```
$env:PATH = "$env:LOCALAPPDATA\Android\Sdk\platform-tools;" + $env:PATH
gradle assembleDebug
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
gradle connectedDebugAndroidTest
```

# What I learned

* Building a multi screen android app
* saving expenses, paycheck splits, funds, notes and alarm locally
* to set a reliable alarm where it works even the is in sleep or hibernation and also works phone is in mute.
* to connect outside voice shortcuts and deep links into one command handler


# Ai Disclosure

used AI alot this a very complicated project so technically i cannot build them without using ai { here ai means chatgpt, gemini, claude not ai agent like claude code, codex } so i use ai as learning.

i choose color pallete and told ai to restructure the ui for professional and presentable use case, the ai also helped me to identify bugs, formatting the code etc.