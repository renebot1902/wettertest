const CACHE_NAME = 'wetterblick-app-v20';
const CONFIG_CACHE = 'wetterblick-alert-config-v1';
const CONFIG_URL = './__wetterblick_alert_config.json';
const PERIODIC_SYNC_TAG = 'wetterblick-weather-check';

const SHELL_ASSETS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-maskable-512.png'
];

self.addEventListener('install', function (event) {
  event.waitUntil(
    caches.open(CACHE_NAME).then(function (cache) {
      return cache.addAll(SHELL_ASSETS).catch(function () {
        return Promise.resolve();
      });
    })
  );
  self.skipWaiting();
});

self.addEventListener('activate', function (event) {
  event.waitUntil(
    caches.keys().then(function (keys) {
      return Promise.all(
        keys.map(function (key) {
          if (key !== CACHE_NAME && key !== CONFIG_CACHE) {
            return caches.delete(key);
          }
          return Promise.resolve();
        })
      );
    }).then(function () {
      return self.clients.claim();
    })
  );
});

self.addEventListener('fetch', function (event) {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);
  if (url.origin !== self.location.origin) {
    return;
  }

  const fetchReq = req.mode === 'navigate'
    ? new Request(req, { cache: 'no-cache' })
    : req;

  event.respondWith(
    fetch(fetchReq)
      .then(function (networkRes) {
        if (networkRes && networkRes.status === 200) {
          const copy = networkRes.clone();
          caches.open(CACHE_NAME).then(function (cache) {
            cache.put(req, copy);
          });
        }
        return networkRes;
      })
      .catch(function () {
        return caches.match(req).then(function (cached) {
          return cached || caches.match('./index.html');
        });
      })
  );
});

self.addEventListener('notificationclick', function (event) {
  event.notification.close();
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(function (clientsList) {
      for (let i = 0; i < clientsList.length; i++) {
        const client = clientsList[i];
        if ('focus' in client) {
          return client.focus();
        }
      }
      if (self.clients.openWindow) {
        return self.clients.openWindow('./');
      }
      return Promise.resolve();
    })
  );
});

function saveAlertConfig(cfg) {
  if (!cfg || typeof cfg !== 'object') return Promise.resolve();
  return caches.open(CONFIG_CACHE).then(function (cache) {
    const res = new Response(JSON.stringify(cfg), {
      headers: { 'Content-Type': 'application/json' }
    });
    return cache.put(CONFIG_URL, res);
  }).catch(function () {});
}

function loadAlertConfig() {
  return caches.open(CONFIG_CACHE).then(function (cache) {
    return cache.match(CONFIG_URL).then(function (res) {
      if (!res) return null;
      return res.json();
    });
  }).catch(function () {
    return null;
  });
}

function isInsideAustria(lat, lon) {
  return lat >= 46.35 && lat <= 49.03 && lon >= 9.52 && lon <= 17.17;
}

function formatEta(minutes) {
  const rounded = Math.max(15, Math.round(minutes / 15) * 15);
  if (rounded < 60) return 'in ca. ' + rounded + ' Min.';
  const h = Math.floor(rounded / 60);
  const rem = rounded % 60;
  return rem > 0 ? ('in ca. ' + h + ' Std. ' + rem + ' Min.') : ('in ca. ' + h + ' Std.');
}

function buildDedupeKey(type, locationName, now) {
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  const bucket = Math.floor(now.getHours() / 3);
  return type + '_' + (locationName || 'loc') + '_' + y + m + d + '_' + bucket;
}

function todayIsoDate(now) {
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return y + '-' + m + '-' + d;
}

function fmtTemp(c, useFahrenheit) {
  const v = useFahrenheit ? (c * 9 / 5) + 32 : c;
  return Math.round(v) + '\u00B0';
}

function broadcastBgCheckDone(alerts) {
  return self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(function (list) {
    list.forEach(function (client) {
      client.postMessage({
        type: 'BG_CHECK_DONE',
        lastBgCheckMs: alerts.lastBgCheckMs || Date.now(),
        lastNotifiedKey: alerts.lastNotifiedKey || '',
        lastMorningDate: alerts.lastMorningDate || ''
      });
    });
  }).catch(function () {});
}

function fetchGeoSphereNowcast(lat, lon) {
  if (!isInsideAustria(lat, lon)) return Promise.resolve(null);
  const url = 'https://dataset.api.hub.geosphere.at/v1/timeseries/forecast/nowcast-v1-15min-1km'
    + '?parameters=RR,T2M&lat_lon=' + lat.toFixed(4) + ',' + lon.toFixed(4);
  return fetch(url)
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (json) {
      if (!json || !json.timestamps || !json.features || !json.features.length) return null;
      const params = json.features[0].properties && json.features[0].properties.parameters;
      if (!params) return null;
      const rr = (params.RR && params.RR.data) || [];
      const t2m = (params.T2M && params.T2M.data) || [];
      const nowMs = Date.now();
      const steps = [];
      for (let i = 0; i < json.timestamps.length; i++) {
        const tsMs = Date.parse(json.timestamps[i]);
        if (!isFinite(tsMs)) continue;
        const minsAhead = Math.round((tsMs - nowMs) / 60000);
        if (minsAhead < 5 || minsAhead > 360) continue;
        const precip = Number(rr[i]);
        const temp = Number(t2m[i]);
        steps.push({
          minutesAhead: minsAhead,
          precipMm: isFinite(precip) ? Math.max(0, precip / 4) : 0,
          tempC: isFinite(temp) ? temp : 5
        });
      }
      return steps.length ? steps : null;
    })
    .catch(function () { return null; });
}

function runBackgroundWeatherCheck() {
  return loadAlertConfig().then(function (cfg) {
    if (!cfg || !cfg.alerts || !cfg.location) return;
    const alerts = cfg.alerts;
    const loc = cfg.location;
    if (typeof loc.lat !== 'number' || typeof loc.lon !== 'number') return;
    if (alerts.backgroundEnabled === false) return;

    const anyEnabled = !!(alerts.rain || alerts.snow || alerts.ice || alerts.storm || alerts.morningBriefing);
    if (!anyEnabled) return;

    const omUrl = 'https://api.open-meteo.com/v1/forecast'
      + '?latitude=' + loc.lat.toFixed(4)
      + '&longitude=' + loc.lon.toFixed(4)
      + '&current=temperature_2m,relative_humidity_2m,weather_code,wind_gusts_10m'
      + '&hourly=temperature_2m,dew_point_2m,precipitation_probability,weather_code,wind_gusts_10m'
      + '&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max'
      + '&forecast_days=2&timezone=auto';

    return Promise.all([
      fetch(omUrl).then(function (r) { return r.ok ? r.json() : null; }).catch(function () { return null; }),
      fetchGeoSphereNowcast(loc.lat, loc.lon)
    ]).then(function (results) {
      const om = results[0];
      const geoSteps = results[1];
      if (!om || !om.hourly || !om.hourly.time) return;

      const now = new Date();
      const nowHour = now.getHours();
      const leadMin = Math.min(360, Math.max(30, Number(alerts.leadMinutes) || 120));
      const threshold = Math.min(90, Math.max(15, Number(alerts.thresholdPct) || 45));
      const placeName = loc.headline || loc.name || 'deinem Standort';

      // Locate current hour index in Open-Meteo hourly array
      const nowMs = now.getTime();
      let startIdx = 0;
      for (let i = 0; i < om.hourly.time.length; i++) {
        const tMs = Date.parse(om.hourly.time[i]);
        if (isFinite(tMs) && tMs >= nowMs - 30 * 60000) {
          startIdx = i;
          break;
        }
      }

      let topHazard = null;

      // 1. GeoSphere Austria 1x1 km INCA Nowcast
      if (geoSteps && geoSteps.length) {
        for (let i = 0; i < geoSteps.length; i++) {
          const st = geoSteps[i];
          if (st.minutesAhead < 10 || st.minutesAhead > leadMin) continue;
          if (st.precipMm >= 0.12) {
            if (alerts.ice && st.tempC <= 1.2 && st.tempC >= -4.5) {
              topHazard = {
                type: 'ice',
                title: 'Glatteis- & Frostwarnung (GeoSphere 1\u00D71 km)',
                body: 'Niederschlag bei ' + st.tempC.toFixed(1).replace('.', ',') + '\u00B0C ' + formatEta(st.minutesAhead) + ' in ' + placeName + ' \u2013 Rutschgefahr!'
              };
              break;
            } else if (alerts.snow && st.tempC <= 1.0) {
              topHazard = {
                type: 'snow',
                title: 'Schneefall-Vorwarnung (GeoSphere 1\u00D71 km)',
                body: 'Schneefall (' + st.precipMm.toFixed(1).replace('.', ',') + ' mm) ' + formatEta(st.minutesAhead) + ' in ' + placeName + '.'
              };
              break;
            } else if (alerts.rain && st.tempC > 1.0) {
              topHazard = {
                type: 'rain',
                title: 'Regen-Vorwarnung (GeoSphere 1\u00D71 km)',
                body: 'Regen zieht ' + formatEta(st.minutesAhead) + ' in ' + placeName + ' auf.'
              };
              break;
            }
          }
        }
      }

      // 2. Open-Meteo hourly forecast
      if (!topHazard) {
        const maxHours = Math.max(1, Math.ceil(leadMin / 60));
        const curGusts = Number(om.current && om.current.wind_gusts_10m) || 0;
        for (let offset = 1; offset <= maxHours; offset++) {
          const idx = startIdx + offset;
          if (idx >= om.hourly.time.length) break;
          const eta = offset * 60;
          const tempC = Number(om.hourly.temperature_2m[idx]);
          const rainChance = Number(om.hourly.precipitation_probability[idx]) || 0;
          const code = Number(om.hourly.weather_code[idx]) || 0;
          const hourStr = String(om.hourly.time[idx]).slice(11, 16);

          const isFreezing = code === 56 || code === 57 || code === 66 || code === 67;
          const isSnow = code === 71 || code === 73 || code === 75 || code === 77 || code === 85 || code === 86;
          const isRain = (code >= 51 && code <= 65) || (code >= 80 && code <= 82);
          const isStorm = code === 95 || code === 96 || code === 99;

          if (alerts.ice && (isFreezing || (rainChance >= threshold && tempC <= 1.5))) {
            topHazard = {
              type: 'ice',
              title: 'Glatteis-Vorwarnung',
              body: 'Gefrierende N\u00E4sse bei ' + Math.round(tempC) + '\u00B0C ' + formatEta(eta) + ' (' + hourStr + ' Uhr) in ' + placeName + '.'
            };
            break;
          }
          if (alerts.snow && (isSnow || (rainChance >= threshold && tempC <= 0.8))) {
            topHazard = {
              type: 'snow',
              title: 'Schnee-Vorwarnung',
              body: 'Schneefall (' + rainChance + '% Risiko) ' + formatEta(eta) + ' ab ' + hourStr + ' Uhr in ' + placeName + '.'
            };
            break;
          }
          if (alerts.rain && !isSnow && !isFreezing && (rainChance >= threshold || (isRain && rainChance >= 25))) {
            topHazard = {
              type: 'rain',
              title: 'Regen-Vorwarnung',
              body: 'Regen (' + rainChance + '% Risiko) ' + formatEta(eta) + ' ab ' + hourStr + ' Uhr in ' + placeName + '.'
            };
            break;
          }
          if (alerts.storm && (isStorm || (curGusts >= 55 && offset === 1))) {
            topHazard = {
              type: 'storm',
              title: 'Sturm- & Gewitterwarnung',
              body: (isStorm ? 'Gewitter ' + formatEta(eta) : 'Starke Windb\u00F6en (' + Math.round(curGusts) + ' km/h)') + ' in ' + placeName + '.'
            };
            break;
          }
        }
      }

      const promises = [];
      const quietNow = alerts.quietHours !== false && (nowHour >= 22 || nowHour < 7);

      if (topHazard) {
        const suppressed = quietNow && topHazard.type !== 'storm' && topHazard.type !== 'ice';
        const dedupeKey = buildDedupeKey(topHazard.type, placeName, now);
        if (!suppressed && alerts.lastNotifiedKey !== dedupeKey && self.registration) {
          alerts.lastNotifiedKey = dedupeKey;
          promises.push(
            self.registration.showNotification(topHazard.title, {
              body: topHazard.body,
              icon: './icons/icon-192.png',
              badge: './icons/icon-192.png',
              tag: 'wetterblick-' + topHazard.type,
              renotify: true,
              vibrate: [220, 110, 220, 110, 320]
            })
          );
        }
      }

      // 3. Daily Morning Briefing + Eiskratz check (06:30 - 09:30)
      const minsOfDay = nowHour * 60 + now.getMinutes();
      const todayIso = todayIsoDate(now);
      if (alerts.morningBriefing !== false && minsOfDay >= 390 && minsOfDay <= 570 && alerts.lastMorningDate !== todayIso && self.registration) {
        const useF = !!cfg.useFahrenheit;
        const curTemp = Number(om.current && om.current.temperature_2m);
        const curHum = Number(om.current && om.current.relative_humidity_2m) || 60;
        const dayMax = Number(om.daily && om.daily.temperature_2m_max && om.daily.temperature_2m_max[0]);
        const dayMin = Number(om.daily && om.daily.temperature_2m_min && om.daily.temperature_2m_min[0]);
        const dayRain = Number(om.daily && om.daily.precipitation_probability_max && om.daily.precipitation_probability_max[0]) || 0;

        let minNextTemp = isFinite(curTemp) ? curTemp : 5;
        let minSpread = 4;
        for (let k = 0; k < 6; k++) {
          const idx = startIdx + k;
          if (idx >= om.hourly.time.length) break;
          const t = Number(om.hourly.temperature_2m[idx]);
          const dp = Number(om.hourly.dew_point_2m && om.hourly.dew_point_2m[idx]);
          if (isFinite(t) && t < minNextTemp) minNextTemp = t;
          if (isFinite(t) && isFinite(dp) && (t - dp) < minSpread) minSpread = t - dp;
        }
        const frostRisk = minNextTemp <= 1.5 && (minSpread <= 2.5 || curHum >= 78);
        const title = frostRisk
          ? 'Guten Morgen \u00B7 Eiskratz-Warnung (' + placeName + ')'
          : 'Morgen-Wetter f\u00FCr ' + placeName;
        const frostNote = frostRisk ? ' \u2744\uFE0F Autoscheiben k\u00F6nnen vereist sein.' : '';
        const rainNote = dayRain >= 35 ? (' Regenrisiko ' + dayRain + '%.') : ' Meist trocken.';
        const body = 'Jetzt ' + fmtTemp(isFinite(curTemp) ? curTemp : 0, useF)
          + ', heute ' + fmtTemp(isFinite(dayMin) ? dayMin : 0, useF) + ' bis ' + fmtTemp(isFinite(dayMax) ? dayMax : 0, useF)
          + '.' + rainNote + frostNote;

        alerts.lastMorningDate = todayIso;
        promises.push(
          self.registration.showNotification(title, {
            body: body,
            icon: './icons/icon-192.png',
            badge: './icons/icon-192.png',
            tag: 'wetterblick-morning',
            renotify: true
          })
        );
      }

      alerts.lastBgCheckMs = Date.now();
      cfg.alerts = alerts;
      promises.push(saveAlertConfig(cfg));
      promises.push(broadcastBgCheckDone(alerts));
      return Promise.all(promises);
    });
  }).catch(function () {});
}

self.addEventListener('periodicsync', function (event) {
  if (event.tag === PERIODIC_SYNC_TAG) {
    event.waitUntil(runBackgroundWeatherCheck());
  }
});

self.addEventListener('message', function (event) {
  const msg = event.data;
  if (!msg) return;
  if (msg.type === 'SHOW_WEATHER_ALERT' && self.registration) {
    self.registration.showNotification(msg.title || 'WetterBlick Alarm', {
      body: msg.body || '',
      icon: './icons/icon-192.png',
      badge: './icons/icon-192.png',
      tag: msg.tag || 'wetterblick-hazard',
      renotify: true,
      vibrate: [220, 110, 220, 110, 320]
    });
  } else if (msg.type === 'SYNC_ALERT_CONFIG' && msg.payload) {
    event.waitUntil(saveAlertConfig(msg.payload));
  } else if (msg.type === 'RUN_BG_CHECK_NOW') {
    event.waitUntil(runBackgroundWeatherCheck());
  }
});
