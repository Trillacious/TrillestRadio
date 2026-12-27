(function () {
  "use strict";

  var CLEVELAND_FEED = {
    name: "Cleveland, TN · Broadcastify 9119",
    url: "https://hls-o2.broadcastify.com/t/v1.eyJjIjoid2ViIiwidSI6MjUzMzg4NCwiZiI6OTExOSwidCI6MTc3OTc3OTc5NiwibiI6ImFlZTQ3Y2RkMjgzOWI3YjgifQ.UZhGGqbFuOw4iss92YlRCQ/feed/9119/playlist.m3u8"
  };
  var STORAGE_KEY = "trill-neighborhood-informer-feeds-v1";
  var state = {
    hls: null,
    currentUrl: "",
    currentName: "",
    map: null,
    marker: null,
    watchId: null,
    metric: false,
    follow: true,
    lastFix: null,
    speed: 0,
    speedKnown: false,
    heading: null,
    accuracy: null,
    suppressClick: false
  };

  function byId(id) { return document.getElementById(id); }
  function audio() { return byId("radio"); }
  function showToast(message) {
    var toast = byId("toast");
    toast.textContent = message;
    toast.classList.add("show");
    window.clearTimeout(showToast.timer);
    showToast.timer = window.setTimeout(function () { toast.classList.remove("show"); }, 3200);
  }
  function setPlayerStatus(message, isError) {
    var element = byId("player-status");
    element.textContent = message;
    element.classList.toggle("error", Boolean(isError));
  }
  function setPlaybackState(label) { byId("playback-state").textContent = label; }

  function showView(name) {
    ["receiver", "hud", "guide"].forEach(function (view) {
      var section = byId("view-" + view);
      var selected = view === name;
      section.hidden = !selected;
      section.classList.toggle("active", selected);
    });
    document.querySelectorAll(".nav-button").forEach(function (button) {
      button.classList.toggle("active", button.getAttribute("data-view") === name);
    });
    if (name === "hud") ensureMap();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }
  document.querySelectorAll("[data-view]").forEach(function (button) {
    button.addEventListener("click", function () { showView(button.getAttribute("data-view")); });
  });

  function validStreamUrl(value) {
    try {
      var parsed = new URL(value);
      return parsed.protocol === "https:" || parsed.protocol === "http:";
    } catch (_) { return false; }
  }

  function tuneFeed(feed) {
    if (!feed || !validStreamUrl(feed.url)) {
      setPlayerStatus("Enter a valid HTTP or HTTPS stream URL.", true);
      return;
    }
    if (state.hls) {
      state.hls.destroy();
      state.hls = null;
    }
    audio().pause();
    audio().removeAttribute("src");
    audio().load();
    state.currentUrl = feed.url;
    state.currentName = feed.name || "HLS integration";
    setPlaybackState("TUNING");
    setPlayerStatus("Tuning " + state.currentName + "…");

    if (window.Hls && window.Hls.isSupported()) {
      var hls = new window.Hls({ enableWorker: true, lowLatencyMode: true });
      state.hls = hls;
      hls.on(window.Hls.Events.MANIFEST_PARSED, function () {
        setPlaybackState("READY");
        setPlayerStatus("Ready · " + state.currentName + " · press play if your browser paused autoplay.");
        audio().play().catch(function () {
          setPlaybackState("READY");
          setPlayerStatus("Ready · press the play button to start " + state.currentName + ".");
        });
      });
      hls.on(window.Hls.Events.ERROR, function (_, data) {
        if (!data.fatal) return;
        setPlaybackState("ERROR");
        setPlayerStatus("The stream could not be loaded. Check the URL, network, and stream CORS policy.", true);
      });
      hls.loadSource(feed.url);
      hls.attachMedia(audio());
    } else if (audio().canPlayType("application/vnd.apple.mpegurl")) {
      audio().src = feed.url;
      audio().load();
      setPlaybackState("READY");
      audio().play().catch(function () {
        setPlayerStatus("Ready · press the play button to start " + state.currentName + ".");
      });
    } else {
      setPlaybackState("ERROR");
      setPlayerStatus("This browser cannot play HLS directly. Use a current Chrome, Edge, Firefox, or Safari with hls.js available.", true);
    }
  }

  byId("tune-cleveland").addEventListener("click", function () { tuneFeed(CLEVELAND_FEED); });
  byId("play-pause").addEventListener("click", function () {
    if (!state.currentUrl) {
      tuneFeed(CLEVELAND_FEED);
      return;
    }
    if (audio().paused) {
      audio().play().catch(function () { setPlayerStatus("Playback was blocked. Check the stream and try again.", true); });
    } else {
      audio().pause();
    }
  });
  audio().addEventListener("playing", function () { setPlaybackState("LIVE"); setPlayerStatus("Playing · " + state.currentName); byId("play-pause").textContent = "Ⅱ"; });
  audio().addEventListener("pause", function () { if (state.currentUrl) setPlaybackState("PAUSED"); byId("play-pause").textContent = "▶"; });
  audio().addEventListener("error", function () { if (state.currentUrl) { setPlaybackState("ERROR"); setPlayerStatus("The audio stream stopped or could not be decoded.", true); } });
  byId("volume").addEventListener("input", function (event) { audio().volume = Number(event.target.value); });
  byId("mute").addEventListener("click", function () {
    audio().muted = !audio().muted;
    byId("mute").textContent = audio().muted ? "Unmute" : "Mute";
  });

  function readSavedFeeds() {
    try {
      var value = JSON.parse(window.localStorage.getItem(STORAGE_KEY) || "[]");
      return Array.isArray(value) ? value.filter(function (feed) { return feed && typeof feed.name === "string" && validStreamUrl(feed.url); }) : [];
    } catch (_) { return []; }
  }
  function saveFeed(feed) {
    var feeds = readSavedFeeds().filter(function (item) { return item.url !== feed.url; });
    feeds.push(feed);
    try { window.localStorage.setItem(STORAGE_KEY, JSON.stringify(feeds)); } catch (_) { showToast("Browser storage is unavailable; this feed will last for this session only."); }
    renderSavedFeeds();
  }
  function removeFeed(url) {
    var feeds = readSavedFeeds().filter(function (feed) { return feed.url !== url; });
    try { window.localStorage.setItem(STORAGE_KEY, JSON.stringify(feeds)); } catch (_) { /* storage is optional */ }
    renderSavedFeeds();
  }
  function renderSavedFeeds() {
    var container = byId("saved-feeds");
    container.textContent = "";
    var feeds = readSavedFeeds();
    if (!feeds.length) {
      var empty = document.createElement("p");
      empty.className = "empty-note";
      empty.textContent = "No custom integrations saved yet.";
      container.appendChild(empty);
      return;
    }
    feeds.forEach(function (feed) {
      var row = document.createElement("div");
      row.className = "feed-item";
      var tune = document.createElement("button");
      tune.type = "button";
      tune.textContent = feed.name;
      tune.addEventListener("click", function () { tuneFeed(feed); });
      var remove = document.createElement("button");
      remove.type = "button";
      remove.className = "remove-feed";
      remove.textContent = "Remove";
      remove.setAttribute("aria-label", "Remove " + feed.name);
      remove.addEventListener("click", function () { removeFeed(feed.url); });
      row.appendChild(tune);
      row.appendChild(remove);
      container.appendChild(row);
    });
  }
  byId("feed-form").addEventListener("submit", function (event) {
    event.preventDefault();
    var feed = { name: byId("feed-name").value.trim(), url: byId("feed-url").value.trim() };
    if (!feed.name || !validStreamUrl(feed.url)) {
      setPlayerStatus("Enter a feed name and a valid HTTP or HTTPS URL.", true);
      return;
    }
    saveFeed(feed);
    byId("feed-form").reset();
    tuneFeed(feed);
  });
  renderSavedFeeds();

  var math = window.TrillWebMath;
  function updateHud() {
    var hasFix = Boolean(state.lastFix);
    var hasSpeed = hasFix && state.speedKnown;
    byId("speed-value").textContent = hasSpeed ? math.formatSpeed(state.speed, state.metric) : "—";
    byId("speed-unit").textContent = state.metric ? "KM/H" : "MPH";
    byId("units-button").textContent = state.metric ? "Switch to MPH" : "Switch to KM/H";
    byId("hud-status").textContent = hasFix ? "LIVE" : "WAITING";
    if (state.heading === null || !hasFix) {
      byId("direction-value").textContent = "DIRECTION —";
      byId("compass-arrow").style.transform = "rotate(0deg)";
    } else {
      byId("direction-value").textContent = math.compassLabel(state.heading) + "  " + Math.round(state.heading) + "°";
      byId("compass-arrow").style.transform = "rotate(" + state.heading + "deg)";
    }
    byId("movement-value").textContent = !hasFix ? "WAITING FOR A FIX" : !hasSpeed ? "SPEED UNKNOWN" : state.speed < 0.25 ? "STATIONARY" : "MOVING";
    byId("coordinates-value").textContent = hasFix ? "Coordinates " + state.lastFix.latitude.toFixed(5) + ", " + state.lastFix.longitude.toFixed(5) : "Coordinates —";
    byId("accuracy-value").textContent = state.accuracy === null ? "Accuracy —" : "Accuracy ±" + Math.round(state.accuracy) + " m";
    if (state.marker && hasFix) {
      state.marker.setLngLat([state.lastFix.longitude, state.lastFix.latitude]);
      var arrow = state.marker.getElement().querySelector(".map-arrow-inner");
      if (arrow) arrow.style.transform = "rotate(" + (state.heading || 0) + "deg)";
      if (state.follow && state.map) state.map.easeTo({ center: [state.lastFix.longitude, state.lastFix.latitude], duration: 450 });
    }
  }
  function onPosition(position) {
    var coords = position.coords;
    var fix = { latitude: coords.latitude, longitude: coords.longitude, timestamp: position.timestamp };
    var previous = state.lastFix;
    var calculatedSpeed = null;
    var calculatedHeading = null;
    if (previous) {
      var elapsed = Math.max(0.1, (fix.timestamp - previous.timestamp) / 1000);
      var distance = math.distanceMeters(previous, fix);
      if (distance > 1.5) {
        calculatedSpeed = distance / elapsed;
        calculatedHeading = math.bearingBetween(previous, fix);
      } else if (distance < 0.5) {
        calculatedSpeed = 0;
      }
    }
    var rawSpeed = Number.isFinite(coords.speed) ? coords.speed : calculatedSpeed;
    if (rawSpeed !== null && Number.isFinite(rawSpeed)) {
      var safeSpeed = Math.max(0, rawSpeed);
      state.speed = state.lastFix ? state.speed + (safeSpeed - state.speed) * 0.35 : safeSpeed;
    }
    state.speedKnown = rawSpeed !== null && Number.isFinite(rawSpeed);
    var rawHeading = Number.isFinite(coords.heading) ? coords.heading : calculatedHeading;
    state.heading = rawHeading === null ? null : (rawHeading + 360) % 360;
    state.accuracy = Number.isFinite(coords.accuracy) ? coords.accuracy : null;
    state.lastFix = fix;
    byId("location-message").textContent = "Live browser location · updates as your device provides a fix";
    byId("location-message").classList.remove("error");
    updateHud();
  }
  function onLocationError(error) {
    byId("location-message").textContent = error.message || "Location is unavailable. Check browser permission and location services.";
    byId("location-message").classList.add("error");
    byId("hud-status").textContent = "UNAVAILABLE";
  }
  function toggleLocation() {
    if (!navigator.geolocation) {
      onLocationError({ message: "This browser does not provide geolocation." });
      return;
    }
    if (state.watchId !== null) {
      navigator.geolocation.clearWatch(state.watchId);
      state.watchId = null;
      byId("location-button").textContent = "Enable location";
      byId("location-message").textContent = "Location watching stopped.";
      return;
    }
    state.watchId = navigator.geolocation.watchPosition(onPosition, onLocationError, {
      enableHighAccuracy: true,
      maximumAge: 1000,
      timeout: 15000
    });
    byId("location-button").textContent = "Stop location";
    byId("location-message").textContent = "Waiting for browser location permission and a fix…";
  }
  byId("location-button").addEventListener("click", toggleLocation);
  byId("units-button").addEventListener("click", function () { state.metric = !state.metric; updateHud(); });
  byId("follow-button").addEventListener("click", function () {
    state.follow = !state.follow;
    byId("follow-button").textContent = "Following: " + (state.follow ? "on" : "off");
    if (state.follow && state.lastFix && state.map) state.map.easeTo({ center: [state.lastFix.longitude, state.lastFix.latitude] });
  });

  function ensureMap() {
    if (state.map) return;
    if (!window.maplibregl) {
      byId("map-fallback").innerHTML = "Map library unavailable.<br><small>The speedometer still works without the map.</small>";
      return;
    }
    try {
      state.map = new window.maplibregl.Map({
        container: "hud-map",
        style: "https://tiles.openfreemap.org/styles/dark",
        center: [-84.8765, 35.1595],
        zoom: 12,
        attributionControl: { compact: true }
      });
      state.map.on("load", function () {
        byId("map-fallback").hidden = true;
        var element = document.createElement("div");
        element.className = "map-arrow";
        var arrow = document.createElement("span");
        arrow.className = "map-arrow-inner";
        arrow.textContent = "↑";
        element.appendChild(arrow);
        state.marker = new window.maplibregl.Marker({ element: element })
          .setLngLat([-84.8765, 35.1595])
          .addTo(state.map);
        updateHud();
      });
    } catch (_) {
      byId("map-fallback").innerHTML = "Map could not start.<br><small>The speedometer still works without the map.</small>";
    }
  }

  var dial = byId("speed-dial");
  dial.tabIndex = 0;
  var touchStartY = 0;
  dial.addEventListener("pointerdown", function (event) { touchStartY = event.clientY; });
  dial.addEventListener("pointerup", function (event) {
    if (Math.abs(event.clientY - touchStartY) > 60) {
      byId("hud-details").hidden = !byId("hud-details").hidden;
      state.suppressClick = true;
      window.setTimeout(function () { state.suppressClick = false; }, 350);
    }
  });
  dial.addEventListener("click", function () {
    if (state.suppressClick) return;
    state.metric = !state.metric;
    updateHud();
  });
  dial.addEventListener("dblclick", function () {
    state.follow = true;
    byId("follow-button").textContent = "Following: on";
    if (state.lastFix && state.map) state.map.easeTo({ center: [state.lastFix.longitude, state.lastFix.latitude] });
  });
  dial.addEventListener("keydown", function (event) {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      state.metric = !state.metric;
      updateHud();
    }
  });
  updateHud();

  window.addEventListener("beforeunload", function () {
    if (state.watchId !== null && navigator.geolocation) navigator.geolocation.clearWatch(state.watchId);
    if (state.hls) state.hls.destroy();
    if (state.map) state.map.remove();
  });
}());
