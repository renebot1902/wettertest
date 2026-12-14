const CACHE_NAME = 'wetterblick-app-v11';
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
          if (key !== CACHE_NAME) {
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

self.addEventListener('message', function (event) {
  const msg = event.data;
  if (msg && msg.type === 'SHOW_WEATHER_ALERT' && self.registration) {
    self.registration.showNotification(msg.title || 'WetterBlick Alarm', {
      body: msg.body || '',
      icon: './icons/icon-192.png',
      badge: './icons/icon-192.png',
      tag: msg.tag || 'wetterblick-hazard',
      renotify: true,
      vibrate: [220, 110, 220, 110, 320]
    });
  }
});
