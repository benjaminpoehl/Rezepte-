# Rezepte

Simple Rezepte-App für Android (ab Android 10). Die Oberfläche ist eine einzelne HTML-Datei (`assets/index.html`) in einer WebView.

- `rezepte.apk` – fertige, signierte App zum Installieren
- `assets/index.html` – Oberfläche und eingebaute Rezepte (`BUILTIN`)
- `build.sh` – baut die APK ohne Gradle; braucht JDK und Android-SDK (`platforms;android-35`, `build-tools;35.0.0`), Pfad über `ANDROID_HOME`

Der Signaturschlüssel (`rezepte.keystore`) liegt nicht im Repo. Fehlt er, erzeugt `build.sh` einen neuen; eine damit gebaute APK lässt sich nicht über eine ältere Installation drüberinstallieren.
