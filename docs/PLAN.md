# Rhythm - plan
**Goal:** premium, smooth personal routine app (Android APK, offline-first).
**Stack:** React+TS+Vite -> Capacitor Android; CSS-only motion; localStorage; GitHub Actions -> signed APK Release.

## Features
- [x] Routines: name/emoji, "From-To" or "At time", weekdays, unlimited tasks
- [x] Today list (Now/Start/done badge), edit/delete
- [x] Full-screen runner: one task at a time, Next / Skip / Back, progress bars, summary
- [x] Analytics: 7-day adherence ring + chart, streak (>=80%), per-routine 30-day rate
- [x] In-app update: checks GitHub latest release -> downloads APK -> system installer (native plugin `ApkInstaller`)
- [x] CI + signing (below)
- [ ] Reminder notifications at routine time (@capacitor/local-notifications)
- [ ] Per-task timers, haptics, sounds
- [ ] Heatmap/calendar, per-task analytics, best time of day
- [ ] Backup export/import, themes, widget
- [ ] App icon + splash

## Release
1. PC: `sh tools/make-keystore.sh` -> add 4 secrets to repo (KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD). Back up `rhythm.jks`.
2. `git tag v1.0.0 && git push --tags` -> Actions builds signed APK -> GitHub Release.
3. Installed apps see newer tag -> banner -> Install. Same key required (else Android rejects update).
Versions: tag `vA.B.C` -> versionName A.B.C, versionCode A*1e6+B*1e3+C. PRs/manual runs build a debug APK artifact.
