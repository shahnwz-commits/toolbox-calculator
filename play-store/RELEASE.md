# Releasing Toolbox Calculator on Google Play

Step-by-step, using the files in this folder. Play Console menu names shift slightly over time; the sections stay the same.

## 0. Build the signed bundle

The upload key is `~/keys/toolbox-calculator-play-upload.jks` (alias `upload`), set in `keystore.properties` (git-ignored, passwords left blank). Keep the `.jks` file and its password backed up — every update must be signed with it.

```bash
./release.sh
```

It asks for the upload-key password (hidden), checks it against the key, and builds:
`app/build/outputs/bundle/release/app-release.aab`

To make a new upload key (only if the old one is lost before the first upload):

```bash
"/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" -genkeypair -keystore ~/keys/toolbox-calculator-play-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Toolbox, O=Toolbox, L=Siliguri, ST=West Bengal, C=IN"
```

## 1. Create the app

1. Open play.google.com/console → **Create app**.
2. App name **Toolbox Calculator** · default language **English (India) – en-IN** · **App** · **Free**.
3. Tick the Developer Program Policies and US export laws declarations → **Create app**.

## 2. App content (Policy → App content)

Fill every section and **Save** each one.

| Section | Answer |
|---|---|
| Privacy policy | https://shahnwz-commits.github.io/toolbox-calculator-privacy/ |
| App access | All functionality is available without special access |
| Ads | No, my app does not contain ads |
| Content rating | Category **Utility, productivity, communication or other**; answer **No** to every question → expect Everyone / 3+ |
| Target audience | **18 and over** (younger ages bring Families-policy requirements) |
| Data safety | Collects or shares any required user data types? **No** |
| Government apps | No |
| Financial features | None |
| Health | No / none |

## 3. Store listing (Grow users → Store presence → Main store listing)

Text from `LISTING.md`:

- Short description · full description
- App icon: `graphics/icon-512.png`
- Feature graphic: `graphics/feature-graphic-1024x500.jpg`
- Phone screenshots: all of `screenshots/phone/` (5)
- 7-inch and 10-inch tablet screenshots: both of `screenshots/tablet/`

**Store settings:** category **Tools**, contact email **admin@urban.limited**.

## 4. First upload and testing

Check your account type under Settings → Developer account.

### Personal account created after November 2023 — closed test first

1. **Test and release → Testing → Closed testing → Create track** → **Create new release**.
2. Keep **Play App Signing** on (default). Google holds the app-signing key; you keep the upload key.
3. Upload `app-release.aab`. Release name `1.0 (1)`, notes "First release."
4. **Testers:** an email list of **at least 12** Google accounts.
5. **Countries/regions:** India (and any others).
6. **Review release → Start rollout to Closed testing.**
7. Send testers the opt-in link from the Testers tab: they tap *Become a tester*, then install from Play.
8. Keep **12+ testers opted in for 14 days in a row**.
9. **Dashboard → Apply for production access** and answer the questionnaire about the test.

### Organisation account

Go straight to **Test and release → Production → Create new release** and upload `app-release.aab` with notes "First release."

## 5. Release to production

1. **Production → Countries/regions:** add India and any others.
2. **Create new release** → **Add from library** (pick the bundle from the closed test) → release notes.
3. **Review release → Start rollout to Production.**
4. **Publishing overview → Send for review.** First reviews usually take a few days; you get an email when it's live.

## 6. Updates

1. In `app/build.gradle.kts`, raise `versionCode` by 1 (e.g. `2`) and set `versionName` (e.g. `"1.1"`).
2. `./release.sh`
3. **Production → Create new release** → upload the new `.aab` → notes → roll out.

## Avoiding rejection

- Privacy policy must load publicly — it's on GitHub Pages, no sign-in.
- Data safety must match the app — the release build has no internet permission and no SDKs that collect data, so "No" is accurate.
- Screenshots must show the real app — these are real captures.
- Don't imply another company's brand in the name or icon.
