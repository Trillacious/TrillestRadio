const test = require('node:test');
const assert = require('node:assert/strict');
const math = require('../website/web-math.js');

test('distance and bearing use geographic coordinates', () => {
  const origin = { latitude: 0, longitude: 0 };
  const east = { latitude: 0, longitude: 1 };
  assert.ok(Math.abs(math.distanceMeters(origin, east) - 111195) < 100);
  assert.ok(Math.abs(math.bearingBetween(origin, east) - 90) < 0.001);
});

test('compass labels and speed units are stable', () => {
  assert.equal(math.compassLabel(90), 'E');
  assert.equal(math.compassLabel(350), 'N');
  assert.equal(math.formatSpeed(10, false), '22');
  assert.equal(math.formatSpeed(10, true), '36');
  assert.equal(math.formatSpeed(1, false), '2.2');
});
