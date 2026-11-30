# Releasing Toolbox Calculator on Google Play

## 1. Create your upload key (once — you do this, not Claude)

The upload key signs every build you send to Play. Keep the `.jks` file and both passwords somewhere safe (a password manager plus a backup). If you lose it, Play support can reset it, but it takes days.

```bash
mkdir -p ~/keys && "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" -genkeypair -v -keystore ~/keys/toolbox-calculator-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

It asks for a password and your name/organisation details. Keep the key outside the project folder.

Then copy `keystore.properties.example` to `keystore.properties` in the project root and fill in the path and passwords. That file is git-ignored.

## 2. Build the release bundle

```bash
cd ~/AndroidStudioProjects/ToolboxCalculator && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew clean bundleRelease
```

Upload this file: `app/build/outputs/bundle/release/app-release.aab`

For every later update, raise `versionCode` by 1 (and `versionName` as you like) in `app/build.gradle.kts` first.

## 3. Play Console

1. **Create app**: name *Toolbox Calculator*, default language English (India), App, Free; accept the declarations.
2. **App content** (left menu → Policy → App content), using `LISTING.md`:
   - Privacy policy URL: https://shahnwz-commits.github.io/toolbox-calculator-privacy/ (GitHub Pages; to change it, edit `index.html` in the repo shahnwz-commits/toolbox-calculator-privacy)
   - Ads: No · App access: all functionality available · Content rating · Target audience · Data safety · Government apps: No · Financial features: none · Health: No
3. **Store listing** (Grow users → Store presence → Main store listing): short and full description, icon, feature graphic, phone and tablet screenshots from this folder.
4. **Release**:
   - New **personal** developer accounts (created after Nov 2023) must first run a **closed test with at least 12 testers opted in for 14 days in a row** before production access is granted. Create a closed testing track, add testers' Google accounts, upload the `.aab`, and share the opt-in link.
   - **Organisation** accounts can go straight to Production.
   - When you create the first release, keep **Play App Signing** on (the default). Play holds the app-signing key; you only keep the upload key.
5. Send for review. First reviews usually take a few days.
