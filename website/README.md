# Trill Neighborhood Informer — web edition

An official **Trill Productions** static web companion for **Trill Neighborhood Informer**. It provides browser HLS playback, saved custom integrations, a live browser-geolocation speed/direction HUD, a faint OpenFreeMap map, and the usage/safety tutorial.

The Android app remains the full receiver: on-device transcription, clips, jail-report viewing, incident maps, and opt-in LAN transcript casting are native features. This static site does not claim to provide those native capabilities or silently enable hosted transcription.

## Run locally

No npm install or compilation is required. From the repository root:

```sh
python3 -m http.server 8080 --bind 0.0.0.0 --directory website
```

Open `http://localhost:8080`. The page uses pinned hls.js and MapLibre CDN assets and the key-free OpenFreeMap dark style, so an internet connection is needed for HLS playback, map tiles, and those libraries. Feeds must permit browser playback/CORS. Custom feed names and URLs are stored only in this browser's `localStorage`.

## Temporary cloudflared quick tunnel

With the server running in another terminal:

```sh
cloudflared tunnel --url http://localhost:8080
```

Cloudflare prints a temporary `trycloudflare.com` URL. It works only while the process is running and is intended for previews, not a permanent production hostname. See [Cloudflare's Quick Tunnels documentation](https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/).

## Permanent named tunnel

1. Create a Cloudflare Tunnel and route a hostname you own to it.
2. Replace `your-hostname.example.com` in `cloudflared/config.yml` with that hostname. Do not use a placeholder hostname in production.
3. Keep the static server listening on `0.0.0.0:8080` (or change the ingress `service` to match your server).
4. Start the named tunnel with your existing cloudflared credentials:

```sh
cloudflared tunnel --config website/cloudflared/config.yml run YOUR_TUNNEL_NAME
```

The final `http_status:404` ingress rule is intentional. For a public site, consider Cloudflare Access if the receiver or saved-feed page should not be public. The site itself does not transmit your location to a Trill server; browser geolocation is used locally to draw the HUD.

## Tutorial and controls

- **Receiver:** tune the built-in Cleveland feed or add an authorized HLS URL. Use play/pause, volume, and mute.
- **Speed HUD:** enable browser location. Tap the dial for MPH/KM/H, double-tap to follow, and swipe vertically for coordinates and accuracy.
- **Guide:** review safe-use, privacy, Android companion, and hosting instructions in the app.
- **Daylight readability:** the instrument panel uses an almost opaque dark surface and bright white/amber text; the map is intentionally faint.

This is not an emergency dispatch service. Follow local laws and the terms of every stream you add.
