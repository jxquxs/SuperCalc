# Privacy

SuperCalc does not collect data about you. There is no analytics, crash reporting, advertising or account system in the app, and the project contains no code that sends usage information anywhere.

## Network use

The app declares the internet permission for two features: the markets tabs of the Finance and Markets screen, and the profile picture in Credits. Requests are made when you open those tabs with no data loaded, press refresh, or run a currency conversion, and go to:

- api.frankfurter.dev for currency exchange rates
- api.coingecko.com for crypto prices, with api.exchange.coinbase.com as a fallback
- api.metals.dev for metals and commodities, only if you enter your own API key in Settings

These are plain HTTPS requests for public rate data. They contain the currency or asset being asked for and nothing that identifies you, but like any web request they expose your IP address to the service that answers. If you do not want that, do not use the markets screen. Everything else in the app works without a connection.

The Credits card in Settings loads the developer's GitHub profile picture from github.com when you open Settings. The last image is kept in the app cache so it still shows offline. This is skipped when Allow Background Refresh is turned off. Like any web request it exposes your IP address to GitHub.

A metals API key, if you add one, is stored on the device encrypted with a key held in the Android Keystore.

## Data on the device

- Calculation history, custom units and settings are stored locally.
- Safe Space contents are encrypted on the device with AES-256-GCM. The encryption key is protected by your PIN or password and by a recovery code. Neither is stored in plain text. If you lose both, the vault cannot be opened. Keep your recovery code somewhere safe.
- Android backups are disabled, and the database and vault are excluded from device transfer.

## Permissions

- Internet and network state: market data, as described above.
- Vibrate: haptic feedback.
- Biometric: optional fingerprint or face unlock for Safe Space.

## Changes

If this changes, it will be written here and noted in the release notes.
