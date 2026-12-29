import vibrator from '@system.vibrator';
import geolocation from '@system.geolocation';
import file from '@system.file';
// Wear Engine JS SDK for lite wearables. The exact module is NOT yet
// verified: official indications are a manually downloaded wearengine.js
// placed into the project (see watch-harmonyos/README.md). Adjust this
// import to the real SDK file on first DevEco build; everything below is
// guarded so a missing/changed API degrades to the waiting state.
import { P2pClient } from 'wearengine';
import { PEER_CONFIG } from './peer-config.js';

const ARROW_GLYPHS = {
  STRAIGHT: '▲',
  LEFT: '◀',
  RIGHT: '▶',
  SLIGHT_LEFT: '◤',
  SLIGHT_RIGHT: '◥',
  SHARP_LEFT: '◀▼',
  SHARP_RIGHT: '▼▶',
  KEEP_LEFT: '◤▲',
  KEEP_RIGHT: '▲◥',
  U_TURN_LEFT: '▼▲',
  U_TURN_RIGHT: '▲▼',
  ROUNDABOUT: '○',
  MERGE: '◤◥',
  ARRIVE: '●',
};

const DIR_LABELS_ID = {
  STRAIGHT: 'LURUS',
  LEFT: 'KIRI',
  RIGHT: 'KANAN',
  SLIGHT_LEFT: 'S. KIRI',
  SLIGHT_RIGHT: 'S. KANAN',
  SHARP_LEFT: 'T. KIRI',
  SHARP_RIGHT: 'T. KANAN',
  KEEP_LEFT: 'J. KIRI',
  KEEP_RIGHT: 'J. KANAN',
  U_TURN_LEFT: 'P. BALIK',
  U_TURN_RIGHT: 'P. BALIK',
  ROUNDABOUT: 'BUNDARAN',
  MERGE: 'GABUNG',
  ARRIVE: 'TIBA',
};

const MODES = ['text', 'hud', 'map'];
const OFFLINE_ROUTE_URI = 'internal://app/offline_route.json';
const MAP_SNAPSHOT_URI = 'internal://app/map_snapshot.png';
// Fixed file names sent by the phone (HarmonyOsWearEngineBridge).
const ROUTE_FILE_NAME = 'offline_route.json';
const MAP_FILE_NAME = 'map_snapshot.png';
// Telemetry older than 10 s is stale; no message for 30 s = disconnected.
const STALE_AFTER_MS = 10000;
const DISCONNECT_AFTER_MS = 30000;
// Vibration thresholds (metres to the turn), edge-triggered once each.
const VIBRATE_WITHIN_M = 200;
const DOUBLE_VIBRATE_WITHIN_M = 60;

function haversineMeters(lat1, lon1, lat2, lon2) {
  const R = 6371000;
  const toRad = (deg) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) *
    Math.sin(dLon / 2) * Math.sin(dLon / 2);
  return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function parseDistanceMeters(distStr) {
  const raw = String(distStr || '').toLowerCase().replace(',', '.').trim();
  const num = parseFloat(raw);
  if (isNaN(num)) return null;
  return raw.indexOf('km') >= 0 ? num * 1000 : num;
}

function formatDistance(meters) {
  if (meters === null || meters === undefined || meters < 0) return '';
  return meters >= 1000
    ? `${(meters / 1000).toFixed(1)} km`
    : `${Math.round(meters)} m`;
}

function segmentsForMeters(meters) {
  if (meters === null || meters === undefined) return 0;
  if (meters <= 50) return 5;
  if (meters <= 100) return 4;
  if (meters <= 200) return 3;
  if (meters <= 500) return 2;
  return 1;
}

export default {
  data: {
    clock: '--:--',
    mode: 'hud',
    sourceTag: '—',
    dirLabel: 'MENUNGGU',
    arrowGlyph: '○',
    distanceText: '',
    streetName: 'Menunggu HP…',
    etaText: '',
    speedKmh: 0,
    filledSegments: 0,
    hasMapImage: false,
    mapFrameAt: 0,
    mapStale: false,
    telemetryStale: false,
    hasRouteOverlay: false,
    mapImagePath: MAP_SNAPSHOT_URI,
    offlineWaypoints: [],
    currentWaypointIdx: 0,
    lastAlertedWpIdx: -1,
    phoneConnected: false,
    lastMessageAt: 0,
    // Edge-trigger bookkeeping: identity of the current maneuver plus
    // which thresholds already buzzed for it.
    maneuverKey: '',
    buzzedNear: false,
    buzzedVeryNear: false,
    gpsActive: false,
    p2pClient: null,
    clockTimer: null,
  },

  onInit() {
    this.updateClock();
    this.clockTimer = setInterval(() => {
      const now = Date.now();
      // Heading-up frames should arrive every few seconds in map mode;
      // older than 10 s is marked stale instead of pretending to be live.
      this.mapStale = this.hasMapImage && this.mapFrameAt > 0 &&
        (now - this.mapFrameAt > STALE_AFTER_MS);
      this.telemetryStale = this.lastMessageAt > 0 &&
        (now - this.lastMessageAt > STALE_AFTER_MS);
      if (this.phoneConnected && this.lastMessageAt > 0 &&
          now - this.lastMessageAt > DISCONNECT_AFTER_MS) {
        this.phoneConnected = false;
        this.sourceTag = '—';
        this.dirLabel = 'TERPUTUS';
        this.streetName = 'HP terputus';
        this.distanceText = '';
        this.etaText = '';
        this.filledSegments = 0;
      }
      this.updateClock();
    }, 1000);
    this.loadOfflineRoute();
    this.initWearEngine();
    this.startStandaloneGps();
  },

  onDestroy() {
    if (this.clockTimer !== null) {
      clearInterval(this.clockTimer);
      this.clockTimer = null;
    }
    try {
      geolocation.unsubscribe();
    } catch (e) {}
    try {
      if (this.p2pClient && this.p2pClient.unregisterReceiver) {
        this.p2pClient.unregisterReceiver();
      }
    } catch (e) {}
  },

  updateClock() {
    const now = new Date();
    const hh = String(now.getHours()).padStart(2, '0');
    const mm = String(now.getMinutes()).padStart(2, '0');
    this.clock = `${hh}:${mm}`;
  },

  triggerVibrate(isDouble) {
    try {
      vibrator.vibrate({ mode: 'short' });
      if (isDouble) {
        setTimeout(() => {
          try {
            vibrator.vibrate({ mode: 'short' });
          } catch (e) {}
        }, 280);
      }
    } catch (e) {}
  },

  /**
   * Edge-triggered vibration: buzz once when entering the 200 m band and
   * once (double) when entering the 60 m band, per maneuver. Repeated
   * 1x/second messages for the same maneuver never re-buzz.
   */
  maybeVibrate(maneuverKey, meters, arrive) {
    if (maneuverKey !== this.maneuverKey) {
      this.maneuverKey = maneuverKey;
      this.buzzedNear = false;
      this.buzzedVeryNear = false;
    }
    if (arrive) {
      if (!this.buzzedVeryNear) {
        this.buzzedVeryNear = true;
        this.buzzedNear = true;
        this.triggerVibrate(true);
      }
      return;
    }
    if (meters === null || meters === undefined) return;
    if (meters <= DOUBLE_VIBRATE_WITHIN_M && !this.buzzedVeryNear) {
      this.buzzedVeryNear = true;
      this.buzzedNear = true;
      this.triggerVibrate(true);
    } else if (meters <= VIBRATE_WITHIN_M && !this.buzzedNear) {
      this.buzzedNear = true;
      this.triggerVibrate(false);
    }
  },

  /**
   * Loads pre-transferred offline route JSON (waypoints + turn cues) so the
   * watch can navigate using built-in GPS even when disconnected from the phone.
   */
  loadOfflineRoute() {
    try {
      file.readText({
        uri: OFFLINE_ROUTE_URI,
        success: (res) => {
          this.applyOfflineRoute(JSON.parse(res.text || '{}'), false);
        },
        fail: () => {
          console.info('No offline route stored on watch yet');
        },
      });
    } catch (e) {
      console.info('Offline file API unavailable in preview');
    }
  },

  applyOfflineRoute(parsed, persist) {
    if (!parsed || !Array.isArray(parsed.waypoints)) return;
    // offline_route v2: real maneuvers drive the cues; waypoints are geometry only.
    const cues = Array.isArray(parsed.maneuvers) && parsed.maneuvers.length > 0
      ? parsed.maneuvers
      : parsed.waypoints;
    if (cues.length === 0) return;
    this.offlineWaypoints = cues;
    this.currentWaypointIdx = 0;
    this.lastAlertedWpIdx = -1;
    this.hasRouteOverlay = parsed.waypoints.length >= 2;
    if (persist) {
      try {
        file.writeText({
          uri: OFFLINE_ROUTE_URI,
          text: JSON.stringify(parsed),
        });
      } catch (e) {}
    }
  },

  /**
   * Uses the watch's built-in GPS directly when no live phone stream is active.
   */
  startStandaloneGps() {
    try {
      geolocation.subscribe({
        coordType: 'wgs84',
        success: (loc) => {
          this.gpsActive = true;
          if (this.phoneConnected) return;
          this.updateClock();
          if (typeof loc.speed === 'number' && loc.speed >= 0) {
            this.speedKmh = Math.round(loc.speed * 3.6);
          }
          if (this.offlineWaypoints.length === 0) {
            // Honest waiting state; coordinates only once GPS is real.
            this.streetName =
              `${loc.latitude.toFixed(4)}, ${loc.longitude.toFixed(4)}`;
            this.etaText = 'GPS Mandiri';
            this.sourceTag = 'GPS';
            return;
          }
          this.advanceOfflineWaypoint(loc.latitude, loc.longitude);
        },
        fail: () => {
          this.gpsActive = false;
          console.warn('Watch GPS subscription failed');
        },
      });
    } catch (e) {
      console.info('Geolocation API unavailable in preview');
    }
  },

  advanceOfflineWaypoint(lat, lon) {
    const wp = this.offlineWaypoints[this.currentWaypointIdx];
    if (!wp) return;

    const distM = haversineMeters(lat, lon, wp.lat, wp.lon);
    const dirKey = wp.dir || 'STRAIGHT';
    this.sourceTag = 'GPX';
    this.arrowGlyph = ARROW_GLYPHS[dirKey] || '▲';
    this.dirLabel = DIR_LABELS_ID[dirKey] || dirKey.replace('_', ' ');
    this.streetName = wp.street || '';
    this.distanceText = formatDistance(distM);
    this.filledSegments = segmentsForMeters(distM);

    // Double buzz when approaching <= 100 m (once per waypoint)
    if (distM <= 100 && this.lastAlertedWpIdx !== this.currentWaypointIdx) {
      this.lastAlertedWpIdx = this.currentWaypointIdx;
      this.triggerVibrate(true);
    }

    if (distM < 25 && this.currentWaypointIdx < this.offlineWaypoints.length - 1) {
      this.currentWaypointIdx += 1;
      this.triggerVibrate(false);
    }
  },

  initWearEngine() {
    if (!PEER_CONFIG.phoneFingerprint) {
      // Not configured yet: stay in the honest waiting state. Fill
      // peer-config.js after the phone signing certificate exists.
      console.warn('Wear Engine peer fingerprint empty; P2P disabled');
      return;
    }
    try {
      this.p2pClient = new P2pClient();
      this.p2pClient.setPeerPkgName(PEER_CONFIG.phonePackage);
      this.p2pClient.setPeerFingerPrint(PEER_CONFIG.phoneFingerprint);

      this.p2pClient.registerReceiver({
        onSuccess: () => {
          console.info('WristRoute P2P receiver registered');
          this.sendHello();
        },
        onFailure: () => {
          console.warn('WristRoute P2P receiver registration failed');
        },
        onReceiveMessage: (data) => {
          this.handleIncomingMessage(data);
        },
      });
    } catch (e) {
      console.warn('Wear Engine unavailable in preview environment');
    }
  },

  /** Handshake so the phone knows the watch app is alive (guarded). */
  sendHello() {
    try {
      if (!this.p2pClient) return;
      const hello = JSON.stringify({
        v: 1,
        type: 'hello',
        seq: 0,
        ts: Date.now(),
        session: 'handshake',
        payload: { app: 'com.awd.wristroute.watch', version: '1.1.0' },
      });
      if (typeof this.p2pClient.send === 'function') {
        this.p2pClient.send(hello);
      }
    } catch (e) {
      console.warn('Wear Engine hello failed');
    }
  },

  markPhoneAlive() {
    this.phoneConnected = true;
    this.lastMessageAt = Date.now();
    this.telemetryStale = false;
  },

  handleIncomingMessage(data) {
    if (!data) return;
    if (data.isFileType) {
      this.handleIncomingFile(data);
      return;
    }
    let payload;
    try {
      payload = JSON.parse(typeof data === 'string' ? data : String(data));
    } catch (err) {
      console.error('Failed to parse WristRoute payload');
      return;
    }
    if (!payload || !payload.type) return;

    if (payload.type === 'offline_route') {
      this.markPhoneAlive();
      this.applyOfflineRoute(payload, true);
      return;
    }
    if (payload.type === 'hello_ack') {
      this.markPhoneAlive();
      return;
    }
    if (payload.type === 'telemetry' && payload.payload) {
      this.applyTelemetry(payload.payload);
      return;
    }
    if (payload.type === 'nav_state') {
      this.applyNavState(payload);
    }
  },

  /**
   * Files branch strictly by name: the route package must never be shown
   * as a map image and vice versa. Unknown files are ignored.
   */
  handleIncomingFile(data) {
    const name = String(data.name || '');
    if (name.indexOf(ROUTE_FILE_NAME) >= 0) {
      this.markPhoneAlive();
      try {
        file.readText({
          uri: OFFLINE_ROUTE_URI,
          success: (res) => {
            try {
              this.applyOfflineRoute(JSON.parse(res.text || '{}'), false);
            } catch (e) {
              console.error('Failed to parse offline_route.json');
            }
          },
          fail: () => console.warn('offline_route.json not readable yet'),
        });
      } catch (e) {}
      return;
    }
    if (name.indexOf(MAP_FILE_NAME) >= 0 || name.indexOf('.png') >= 0 ||
        name.indexOf('.jpg') >= 0) {
      this.markPhoneAlive();
      const rawName = String(data.name || '').trim();
      this.mapImagePath = rawName.indexOf('internal://') === 0
        ? rawName
        : MAP_SNAPSHOT_URI;
      this.hasMapImage = true;
      this.mapFrameAt = Date.now();
      this.mapStale = false;
    }
  },

  /** Legacy flat nav_state shape (Google Maps forwarding + live nav). */
  applyNavState(payload) {
    this.markPhoneAlive();
    this.mode = MODES.indexOf(payload.mode) >= 0 ? payload.mode : this.mode;
    this.sourceTag = payload.source === 'wristroute' ? 'GPX' : 'MAPS';
    const dirKey = payload.dir || 'STRAIGHT';
    this.dirLabel = DIR_LABELS_ID[dirKey] || dirKey.replace('_', ' ');
    this.arrowGlyph = ARROW_GLYPHS[dirKey] || '▲';
    this.distanceText = payload.dist || '';
    this.streetName = payload.street || '';
    this.etaText = payload.eta || '';
    this.speedKmh = payload.speed || 0;

    const meters = parseDistanceMeters(payload.dist);
    this.filledSegments = segmentsForMeters(meters);
    this.hasMapImage = Boolean(payload.hasMap && this.hasMapImage);
    this.hasRouteOverlay =
      payload.source === 'wristroute' && this.offlineWaypoints.length >= 2;
    this.updateClock();

    // The phone's vib flags are level signals (true for many seconds);
    // convert them to edge triggers keyed by maneuver identity.
    const key = `${dirKey}|${this.streetName}`;
    if (payload.vib || payload.doubleVib) {
      this.maybeVibrate(key, meters, dirKey === 'ARRIVE');
    } else if (key !== this.maneuverKey) {
      this.maneuverKey = key;
      this.buzzedNear = false;
      this.buzzedVeryNear = false;
    }
  },

  /** Versioned telemetry envelope payload (live route navigation). */
  applyTelemetry(p) {
    this.markPhoneAlive();
    this.sourceTag = 'GPX';
    const dirKey = p.maneuver || 'STRAIGHT';
    this.dirLabel = DIR_LABELS_ID[dirKey] || dirKey.replace('_', ' ');
    this.arrowGlyph = ARROW_GLYPHS[dirKey] || '▲';
    const meters = typeof p.distToTurnM === 'number' && p.distToTurnM >= 0
      ? p.distToTurnM
      : null;
    this.distanceText = formatDistance(meters);
    this.streetName = p.street || '';
    const remainKm = ((p.remainM || 0) / 1000).toFixed(1);
    this.etaText = `${p.etaMin || 0} mnt · ${remainKm} km`;
    this.speedKmh = p.speedKmh || 0;
    this.filledSegments = segmentsForMeters(meters);
    this.hasRouteOverlay = this.offlineWaypoints.length >= 2;
    this.updateClock();

    const key = `${dirKey}|${this.streetName}`;
    this.maybeVibrate(key, meters, dirKey === 'ARRIVE' || p.phase === 'arrived');
  },

  cycleMode() {
    const nextIdx = (MODES.indexOf(this.mode) + 1) % MODES.length;
    this.mode = MODES[nextIdx];
  },
};
