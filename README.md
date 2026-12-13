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

The app is plain Java + the Android framework, no Gradle and no libraries
(Leaflet and its CSS for the map are bundled in `assets/`).

```sh
# needs JDK 17, aapt2, d8, apksigner and android.jar
aapt2 compile --dir res -o build/res.zip
# ...or use the included simple build script from Buddy's android-app skill
```

A prebuilt, signed APK is attached to each [release](https://github.com/RealFakeGitter/ip-check/releases).

## License

MIT
