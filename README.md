# IP Check

A small Android app that tells you whether an IP address belongs to a VPN, proxy,
Tor exit node or datacenter, and shows where it is on an interactive map.

## What it does

- Look up any IPv4 or IPv6 address, or your own connection with **My IP**.
- Verdict card: **VPN / PROXY DETECTED**, **DATACENTER NETWORK** (often a VPN host),
  or **NO VPN DETECTED**.
- Details: country, city, ISP, organisation, ASN, hostname, coordinates.
- **Show on map** opens a full-screen OpenStreetMap map with the predicted location,
  pinch/drag zoom, +/− controls, a pin and a ~12 km radius circle.
- Private/local addresses (10.x, 192.168.x, …) are recognised and explained.

## Data sources (all free, no API key)

| Source | Used for |
| --- | --- |
| [proxycheck.io](https://proxycheck.io) | VPN / proxy / Tor classification and connection type |
| [ip-api.com](https://ip-api.com) | proxy + hosting flags, ISP, ASN, coordinates |
| [Tor exit-node list](https://check.torproject.org/torbulkexitlist) | authoritative Tor exit check (cached for a day) |
| [OpenStreetMap](https://www.openstreetmap.org) | map tiles |

Detection is based on public data, so it is a strong hint rather than proof:
residential proxies often look like normal connections, and the coordinates are
city-level, not an exact address.

## Building

The app is plain Java + the Android framework: no Gradle, no AndroidX, no Kotlin,
no external libraries (Leaflet and its CSS for the map are bundled in `assets/`).

It builds with the bare SDK tools (`aapt2 link`, `javac --release 8`, `d8`, `apksigner`)
against `android.jar` for API 36, targeting minSdk 26. A prebuilt, signed APK is
attached to each [release](https://github.com/RealFakeGitter/ip-check/releases), so you
can just install that if you only want the app.

## Project layout

```
AndroidManifest.xml                    manifest, permissions, activities
app.properties                         versionCode / versionName / minSdk
java/com/buddyapps/ipcheck/MainActivity.java   UI, lookups, verdict
java/com/buddyapps/ipcheck/MapActivity.java    full-screen map screen
assets/map.html, leaflet.js, leaflet.css       offline Leaflet map page
res/drawable/ic_launcher.xml           app icon
```

## License

MIT
