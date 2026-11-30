# Toolbox Calculator

An Android calculator in the Toolbox design system: hard-hat yellow and ink, sticker-style keys, Oswald / Archivo / JetBrains Mono.

- Everyday sums with a live answer as you type and Indian digit grouping (12,50,000)
- Scientific keys: sin/cos/tan and inverses (degrees or radians), ln, log, eˣ, 10ˣ, √, x², ^, !, π, e
- History of results; tap one to keep calculating from it
- Adapts to phones, tablets, foldables, landscape and split screen
- No internet permission, no ads, no tracking — [privacy policy](https://shahnwz-commits.github.io/toolbox-calculator-privacy/)

Package: `in.toolbox.calculator` · min Android 8.0 (API 26) · target API 36

## Build

Requires Android Studio (for its bundled JDK) and the Android SDK.

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug
```

Install on a running emulator or connected phone with `./gradlew installDebug`.

## Release

1. Copy `keystore.properties.example` to `keystore.properties` and set `storeFile` and `keyAlias` (leave passwords blank).
2. Raise `versionCode` in `app/build.gradle.kts`.
3. Run `./release.sh` — it asks for the upload-key password and builds `app/build/outputs/bundle/release/app-release.aab`.

Store listing text, graphics, screenshots and Play Console answers are in [`play-store/`](play-store/); see [`play-store/RELEASE.md`](play-store/RELEASE.md).

## Code

| Path | What it is |
|---|---|
| `app/src/main/java/com/toolbox/calculator/engine/Calculator.kt` | Input rules, parser/evaluator, formatting (pure Kotlin, unit-tested) |
| `app/src/main/java/com/toolbox/calculator/ui/CalculatorScreen.kt` | Compose UI and adaptive layouts |
| `app/src/main/java/com/toolbox/calculator/ui/Toolbox.kt` | Design tokens: colours and fonts |
| `app/src/test/.../CalculatorTest.kt` | Engine tests |

Fonts are under the SIL Open Font License (`licenses/`). Icons in `res/drawable` are from Lucide (ISC).
