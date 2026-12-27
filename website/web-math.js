(function (root, factory) {
  "use strict";
  var api = factory();
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  else root.TrillWebMath = api;
}(typeof globalThis !== "undefined" ? globalThis : this, function () {
  "use strict";
  function distanceMeters(a, b) {
    var radius = 6371000;
    var lat1 = a.latitude * Math.PI / 180;
    var lat2 = b.latitude * Math.PI / 180;
    var dLat = (b.latitude - a.latitude) * Math.PI / 180;
    var dLon = (b.longitude - a.longitude) * Math.PI / 180;
    var h = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
    h = Math.max(0, Math.min(1, h));
    return 2 * radius * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
  }
  function bearingBetween(a, b) {
    var lat1 = a.latitude * Math.PI / 180;
    var lat2 = b.latitude * Math.PI / 180;
    var dLon = (b.longitude - a.longitude) * Math.PI / 180;
    var y = Math.sin(dLon) * Math.cos(lat2);
    var x = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);
    return (Math.atan2(y, x) * 180 / Math.PI + 360) % 360;
  }
  function compassLabel(degrees) {
    var labels = ["N", "NE", "E", "SE", "S", "SW", "W", "NW"];
    return labels[Math.round(degrees / 45) % 8];
  }
  function formatSpeed(speed, metric) {
    var value = metric ? speed * 3.6 : speed * 2.2369363;
    return value < 10 ? value.toFixed(1) : Math.round(value).toString();
  }
  return { distanceMeters: distanceMeters, bearingBetween: bearingBetween, compassLabel: compassLabel, formatSpeed: formatSpeed };
}));
