# SuperCalc
<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" />
  <img src="https://img.shields.io/github/license/jxquxs/SuperCalc?style=flat-square" />
  <img src="https://img.shields.io/badge/Open--Source-Yes-blue?style=flat-square&logo=github" />
  <img src="https://img.shields.io/badge/Format-APK-green?style=flat-square&logo=android" />
</p>

<p align="center">
  <img src="https://img.shields.io/github/last-commit/jxquxs/SuperCalc?style=flat-square&logo=git" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Ads-None-success?style=flat-square" />
  <img src="https://img.shields.io/badge/Telemetry-None-success?style=flat-square" />
  <img src="https://img.shields.io/badge/Account-Not%20Required-success?style=flat-square" />
  <img src="https://img.shields.io/badge/Privacy-First-2EA44F?style=flat-square&logo=shield" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Languages-English%20%7C%20Spanish-purple?style=flat-square" />
</p>
A calculator for Android that does a lot and keeps everything on your phone. No ads, no telemetry, no account.

### Screenshots

<p align="center">
  <img src="https://github.com/user-attachments/assets/1c36e35a-a96f-4f92-81f1-258b9dde5d12" width="30%" />
  <img src="https://github.com/user-attachments/assets/6c52c93a-a787-461f-bfc0-11291f58a218" width="30%" />
  <img src="https://github.com/user-attachments/assets/e289ed9b-461b-4626-be7b-c1099dbe696f" width="30%" />
</p>
<p align="center">
  <img src="https://github.com/user-attachments/assets/ac506a59-95cc-4bd9-924d-a542086d616e" width="30%" />
  <img src="https://github.com/user-attachments/assets/afdf90d3-2261-4d1c-8b82-387f2e6ffa98" width="30%" />
  <img src="https://github.com/user-attachments/assets/ce184c1e-3c15-41c3-a17e-bc383aa1e578" width="30%" />
</p>


[![Get it on Orion Store](https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png)](https://rookieenough.github.io/Orion-Data/app/?id=supercalc)

## Download

Get the latest APK from the [Releases page](https://github.com/jxquxs/SuperCalc/releases/latest). Open the file on your phone and allow installs from your browser or file manager when Android asks.

SuperCalc needs Android 7.0 (API 24) or newer.

## What it does

- Basic and scientific calculators with a full history.
- Graphing.
- Advanced math: linear, quadratic and polynomial equations, 2x2 systems, inequalities, matrices (determinant, inverse, transpose, multiplication), vector operations, numerical derivatives, integrals, limits and sums, differential equations (RK4) and root finding.
- Statistics: summary values, percentiles, linear and polynomial regression, normal, binomial and Poisson distributions, histograms.
- Programmer mode.
- Unit converters, with support for your own units.
- Finance: compound and simple interest, loan payments, investment growth, inflation, margin, ROI, discounts and tax. Live currency, crypto and metals rates on the markets screen.
- Chemistry tools and a periodic table.
- Safe Space, an encrypted vault protected by a PIN or password, with a recovery code and optional biometric unlock.
- Natural language search: type what you want to calculate and the app opens the right tool.
- Export results as text files or PDF reports.
- A home screen widget to jump straight to a tool.
- An iOS-style Liquid Glass look: translucent layers with a soft glow. It is optional and off by default: you can turn it on or off and set its intensity (subtle, balanced or deep) in Settings.
- Click sounds and haptic feedback on keys and controls, with switches for both in Settings.
- English and Spanish.

## Privacy

- No ads and no ad SDKs.
- No analytics, crash reporting or telemetry of any kind.
- No account, no sign-in.
- Your history and settings stay on the device and are excluded from Android backups.

Two things use the network: the Finance and Markets screen, which fetches exchange rates and prices from public APIs, and the Credits card in Settings, which loads the developer's GitHub profile picture. Turn off Allow Background Refresh in Settings to stop automatic requests. Everything else works offline. Details are in [PRIVACY.md](PRIVACY.md).

## Build from source

Requirements:

- JDK 21
- Android SDK with platform 37
- Gradle 9.3.1, or Android Studio, which handles both

```
git clone https://github.com/jxquxs/SuperCalc.git
cd SuperCalc
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. Run the unit tests with:

```
gradle :app:testDebugUnitTest
```

## Project layout

- `app/src/main/java/com/supercalc/app/core` - calculation engines, models, localization and export.
- `app/src/main/java/com/supercalc/app/data` - Room database, preferences and the market data client.
- `app/src/main/java/com/supercalc/app/security` - encryption for Safe Space.
- `app/src/main/java/com/supercalc/app/ui` - Compose screens, components and theme.
- `app/src/test` - unit tests for the engines and the view model.

## License

MIT. See [LICENSE](LICENSE).

## Star history

[![Star History Chart](https://api.star-history.com/svg?repos=jxquxs/SuperCalc&type=Date)](https://star-history.com/#jxquxs/SuperCalc&Date)
