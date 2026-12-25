# PURE — Privacy: what the code actually does

A factual inventory of what the app touches and what leaves the device, so you can check it
against the source. The published (Korean) privacy policy is at
<https://artgourmet.cloud/privacy/pure>.

## 1. What PURE accesses on the device

| Data | Accessed? | How | Code |
|---|---|---|---|
| Installed apps | Yes | `LauncherApps.getActivityList()` over all user profiles, via the standard MAIN/LAUNCHER `<queries>` declaration — **not** `QUERY_ALL_PACKAGES` | `data/repository/PureAppRepository.kt` |
| Approximate location | Only if you tap "Use current location" in Settings | Framework `LocationManager` (no Play Services), `ACCESS_COARSE_LOCATION` | `data/location/PureLocationProvider.kt` |
| Precise / background location | Never | `ACCESS_FINE_LOCATION` and background location are not declared or used | — |
| Contacts, SMS, storage, camera, microphone | Never | No such permissions are declared | `AndroidManifest.xml` |
| Device or advertising identifiers | Never | Nothing reads them | — |

Declared permissions: `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, and
`com.android.alarm.permission.SET_ALARM` (a normal permission some OEM clock apps require before
they let you open them from the home-screen clock — PURE never creates or edits alarms).

## 2. What PURE stores on the device

Everything is kept with Jetpack DataStore in the app's private storage (`pure_settings`).

- Theme mode, home size
- Four favorite slots (package + activity names)
- Personal Line text, position, alignment (local only)
- SPACE page ids (random UUIDs, not tied to any account) and widget placements
- Ambient settings; a manual location (coordinates + name) only if you search for and pick one
- One cached weather reading (overwritten on each refresh, not a history)
- Recently launched apps from search (local ordering only)

No account system, no cloud storage, no backend run by us. `allowBackup="true"` means this
data may be included in your own Google account's Android Auto Backup; nothing is shared with us.

## 3. What leaves the device

Only when you enable Ambient weather / air quality, over HTTPS, to
[Open-Meteo](https://open-meteo.com/):

- `api.open-meteo.com` — weather, `air-quality-api.open-meteo.com` — PM10/PM2.5: sends the
  latitude/longitude as query parameters.
- `geocoding-api.open-meteo.com` — place search: sends the text you typed.

No API key, no account, no device identifier. Open-Meteo's own retention is described in their
terms (<https://open-meteo.com/en/terms>). Attribution ("Weather data by Open-Meteo.com") is
shown in Settings → Ambient info, as their CC BY 4.0 license requires.

There is no analytics, ads, crash-reporting or attribution SDK. The only dependencies are
AndroidX / Jetpack libraries — see `gradle/libs.versions.toml`.

## 4. Location behavior

- **Manual location** needs no location permission at all.
- **Current location** asks for `ACCESS_COARSE_LOCATION` only at the moment you tap it — never at
  launch, never re-prompted after a denial.
- One one-shot lookup per refresh (last known location first, then one fix request with a
  15-second timeout). No continuous updates, no background location.
- Refresh at most every 30 minutes while the app is in the foreground
  (`AmbientCacheLogic.REFRESH_INTERVAL_MILLIS`). No background jobs, services or alarms exist.

## 5. Deleting your data

Uninstalling PURE deletes everything above; there is no server-side copy. Turning Ambient off
stops all related network activity immediately (the last cached reading stays on the device
until replaced or uninstalled).
