# Sanntid

Departure times for public transport anywhere in Norway, on the Light Phone III.

Opens straight onto the stop you used last. Built with the
[Light SDK](https://github.com/lightphone/light-sdk) over [Entur's](https://developer.entur.org)
national APIs. It covers bus, tram, metro, train, coach and ferry, countrywide.

| Departures | Change stop | Near me |
|---|---|---|
| ![Departures](docs/screenshots/departures.png) | ![Change stop](docs/screenshots/change-stop.png) | ![Near me](docs/screenshots/near-me.png) |

Pictures are from 1.0.0. Since then, departures also show the platform, and the settings have their
own page.

## Features

- Departures is the home screen, so there is no navigation to reach what you opened the app for
- Favourite stops, starred from the departures bar
- **Nær meg**: nearest stops with distances (see below)
- Search any stop in Norway, disambiguated by place ("Torshov, Oslo" vs "Torshov, Hamar")
- Realtime: delays, cancellations, `⚠` for service messages (tap the departure to read them), `~` for timetabled-only
- Platform, track or stop letter on each departure, where Entur has one
- Live position: tap a departure to see which stops it is between and how many are left to yours,
  and tap again for the whole line. It is based on the stops the vehicle has reported, not GPS, so
  it can run a minute or so behind.
- Settings, under Change stop: platforms and live position on or off, departures per direction,
  walking time (hides departures you can't reach), and which transport to show
- Norwegian or English, also in Settings. Stop names come from Entur and stay Norwegian in both.

## Install

From Light's Tool Library, which has the current version. To sideload your own build instead, see [Building](#building). There is
also an APK under Releases, signed with the SDK's dev key, so it can't update a Tool Library install or the other way round.

## Nær meg

Asks for location in the app the first time, and reads the position through LightOS.

There's no IP-geolocation fallback: measured on both broadband and mobile, the providers return the
same Oslo city centroid ~2.8 km off, with no overlap with the real nearest stops. Favourites and
search are the fallback instead.

## Building

Needs JDK 17. See [the SDK README](docs/LIGHT_SDK_README.md).

```sh
./gradlew :tool:assembleDebug
```

## Forking

**Change `CLIENT_NAME`** in
[`SanntidApi.kt`](tool/src/main/kotlin/com/thelightphone/sanntid/SanntidApi.kt). Entur
requires an `ET-Client-Name` of the form `<company>-<application>` and blocks unidentified
consumers. The default is shared by every unmodified build, so all that traffic is rate-limited as
one consumer.

**Other countries:** every network call is in that same file behind `searchStopPlaces`,
`nearbyStopPlaces`, `fetchDepartures` and `fetchTrip`. Swap those and the rest of the app doesn't care. PRs
welcome; there's deliberately no configurable API setting.

## Layout

A fork of [`lightphone/light-sdk`](https://github.com/lightphone/light-sdk), which is how SDK tools
are distributed. The app is in `tool/` and builds against the unmodified SDK. The few additions under
`sdk/` (a location helper and keyboard layouts) are not needed by it.

## Credits

Data from [Entur](https://developer.entur.org) ([NLOD](https://data.norge.no/nlod/en/2.0)). Built on
the [Light SDK](https://github.com/lightphone/light-sdk). MIT, matching upstream.

Not affiliated with The Light Phone, Entur, or Ruter.
