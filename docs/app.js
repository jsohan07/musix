(() => {
  "use strict";

  // Branded SVG fallback matching ic_generic_cover.xml (#2094E2 -> #1572CD -> #0255BE)
  const GENERIC_COVER_URI =
    "data:image/svg+xml;utf8," +
    encodeURIComponent(
      `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 240">
        <defs>
          <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="#2094E2"/>
            <stop offset="0.55" stop-color="#1572CD"/>
            <stop offset="1" stop-color="#0255BE"/>
          </linearGradient>
        </defs>
        <rect width="240" height="240" fill="url(#g)"/>
        <circle cx="120" cy="120" r="82" fill="none" stroke="rgba(255,255,255,0.18)" stroke-width="2"/>
        <circle cx="120" cy="120" r="58" fill="rgba(255,255,255,0.08)" stroke="rgba(255,255,255,0.24)" stroke-width="1.5"/>
        <path fill="#fff" d="M150,70 L102,80 C99.8,80.5 98,82.5 98,84.8 L98,138.6 C94.8,136.9 90.8,136.3 86.8,137.4 C79.1,139.5 74.4,146.7 76.4,153.6 C78.4,160.5 86.2,164.4 93.9,162.3 C100.8,160.4 105.4,154.4 105.4,148 L105.4,104.2 L144.6,95.8 L144.6,129.6 C141.4,127.9 137.4,127.3 133.4,128.4 C125.7,130.5 121,137.7 123,144.6 C125,151.5 132.8,155.4 140.5,153.3 C147.4,151.4 152,145.4 152,139 L152,74.5 C152,71.6 151.5,69.7 150,70 Z"/>
      </svg>`
    );

  const CATEGORIES = ["Popular", "Downloaded", "Fiction", "Mystery", "Science Fiction", "Philosophy", "History", "Poetry"];
  const MUSIC_CATEGORIES = ["Trending", "Bollywood", "Hindi", "Punjabi", "Indian Radio", "Lo-Fi", "Pop", "Electronic", "Hip-Hop", "Chill"];
  const SPEED_STEPS = [0.5, 1.0, 1.5, 2.0, 2.5, 3.0];

  const STORAGE = {
    THEME: "musix_theme_mode",
    PLAYLISTS: "musix_playlists",
    POSITIONS: "musix_track_positions",
    LAST_PLAYED: "musix_last_played",
    SPEED: "musix_playback_speed"
  };

  // --- IndexedDB wrapper for local tracks & offline audiobook chapters ---
  const DB_NAME = "musix_web_db";
  const DB_VERSION = 1;
  let dbPromise = null;

  function openDb() {
    if (dbPromise) return dbPromise;
    dbPromise = new Promise((resolve, reject) => {
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains("localTracks")) {
          db.createObjectStore("localTracks", { keyPath: "id" });
        }
        if (!db.objectStoreNames.contains("downloadedChapters")) {
          db.createObjectStore("downloadedChapters", { keyPath: "id" });
        }
        if (!db.objectStoreNames.contains("downloadedBooks")) {
          db.createObjectStore("downloadedBooks", { keyPath: "id" });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
    return dbPromise;
  }

  async function idbPut(storeName, value) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, "readwrite");
      tx.objectStore(storeName).put(value);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  }

  async function idbGet(storeName, key) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, "readonly");
      const req = tx.objectStore(storeName).get(key);
      req.onsuccess = () => resolve(req.result || null);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbGetAll(storeName) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, "readonly");
      const req = tx.objectStore(storeName).getAll();
      req.onsuccess = () => resolve(req.result || []);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbDelete(storeName, key) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, "readwrite");
      tx.objectStore(storeName).delete(key);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  }

  // --- Utilities ---
  function escapeHtml(str) {
    return String(str || "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function formatDuration(ms) {
    const safeSec = Math.max(0, Math.floor((ms || 0) / 1000));
    const hrs = Math.floor(safeSec / 3600);
    const mins = Math.floor((safeSec % 3600) / 60);
    const secs = safeSec % 60;
    const pad = (n) => String(n).padStart(2, "0");
    return hrs > 0 ? `${hrs}:${pad(mins)}:${pad(secs)}` : `${pad(mins)}:${pad(secs)}`;
  }

  function formatTimer(totalSec) {
    const safe = Math.max(0, Math.floor(totalSec || 0));
    const hrs = Math.floor(safe / 3600);
    const mins = Math.floor((safe % 3600) / 60);
    const secs = safe % 60;
    const pad = (n) => String(n).padStart(2, "0");
    return hrs > 0 ? `${hrs}:${pad(mins)}:${pad(secs)}` : `${pad(mins)}:${pad(secs)}`;
  }

  function formatSpeedLabel(speed) {
    const hundredths = Math.round(speed * 100);
    if (hundredths % 100 === 0) return `${hundredths / 100}x`;
    if (hundredths % 10 === 0) return `${(hundredths / 100).toFixed(1)}x`;
    return `${(hundredths / 100).toFixed(2)}x`;
  }

  function formatPlays(n) {
    if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
    if (n >= 1_000) return `${Math.round(n / 1_000)}K`;
    return String(n);
  }

  function readJsonStorage(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function writeJsonStorage(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch {
      // ignore quota errors
    }
  }

  function cleanDescription(raw) {
    if (!raw) return "";
    return String(raw)
      .replace(/<br\s*\/?>/gi, "\n")
      .replace(/<[^>]*>/g, " ")
      .replace(/&amp;/g, "&")
      .replace(/&quot;/g, '"')
      .replace(/&#39;|&apos;/g, "'")
      .replace(/&lt;/g, "<")
      .replace(/&gt;/g, ">")
      .replace(/&nbsp;/g, " ")
      .replace(/[ \t]+/g, " ")
      .trim();
  }

  function parseDurationMs(rawLen) {
    if (!rawLen) return 0;
    const str = String(rawLen).trim();
    if (str.includes(":")) {
      const parts = str.split(":").map(Number).filter((n) => !Number.isNaN(n));
      if (parts.length === 2) return Math.round((parts[0] * 60 + parts[1]) * 1000);
      if (parts.length === 3) return Math.round((parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000);
      return 0;
    }
    const sec = Number(str);
    return Number.isFinite(sec) ? Math.round(sec * 1000) : 0;
  }

  function parseTrackNum(rawTrack, fallback) {
    if (!rawTrack) return fallback;
    const num = parseInt(String(rawTrack).split("/")[0].trim(), 10);
    return Number.isFinite(num) ? num : fallback;
  }

  function stableChapterId(bookId, fileName) {
    const input = `${bookId}/${fileName}`;
    let hash = 2166136261;
    for (let i = 0; i < input.length; i++) {
      hash ^= input.charCodeAt(i);
      hash = Math.imul(hash, 16777619);
    }
    return `book_${(hash >>> 0).toString(36)}_${fileName.replace(/[^a-z0-9]/gi, "").slice(0, 12)}`;
  }

  // --- Application State ---
  const audio = new Audio();
  audio.preload = "metadata";

  const state = {
    themeMode: localStorage.getItem(STORAGE.THEME) || "system",
    activeTab: "tracks",
    tracksMode: "local", // local | live
    isLibraryExpanded: false,
    searchQuery: "",
    tracks: [],
    playlists: readJsonStorage(STORAGE.PLAYLISTS, []),
    savedPositions: readJsonStorage(STORAGE.POSITIONS, {}),
    queue: [],
    currentIndex: -1,
    currentSong: null,
    isPlaying: false,
    isBuffering: false,
    playbackSpeed: Math.min(3.0, Math.max(0.5, Number(localStorage.getItem(STORAGE.SPEED) || "1"))),
    shuffle: false,
    repeatMode: "off", // off | all | one
    playbackError: null,
    isSeeking: false,
    activeObjectUrl: null,
    lastPersistAt: 0,
    sleepTimer: {
      active: false,
      remainingSec: 0,
      endOfTrack: false,
      intervalId: null
    },
    explore: {
      books: [],
      downloadedBooks: [],
      downloadedChapterIds: new Set(),
      downloadingIds: new Map(), // id -> progress (0..1)
      searchQuery: "",
      category: "Popular",
      isLoading: false,
      error: null,
      selectedBook: null,
      isLoadingChapters: false,
      chaptersError: null,
      downloadError: null
    },
    music: {
      tracks: [],
      searchQuery: "",
      category: "Trending",
      offset: 0,
      hasMore: false,
      isLoading: false,
      isLoadingMore: false,
      error: null,
      fetchSeq: 0,
      feedKey: ""
    }
  };

  // --- DOM Refs ---
  const $ = (id) => document.getElementById(id);
  const els = {
    songCountLabel: $("songCountLabel"),
    aboutBtn: $("aboutBtn"),
    themeBtn: $("themeBtn"),
    addFilesBtn: $("addFilesBtn"),
    fileInput: $("fileInput"),
    searchInput: $("searchInput"),
    clearSearchBtn: $("clearSearchBtn"),
    playbackErrorBanner: $("playbackErrorBanner"),
    playbackErrorText: $("playbackErrorText"),
    playbackRetryBtn: $("playbackRetryBtn"),
    playbackDismissBtn: $("playbackDismissBtn"),
    heroCard: $("heroCard"),
    heroCover: $("heroCover"),
    heroTitle: $("heroTitle"),
    heroSubtitle: $("heroSubtitle"),
    heroResume: $("heroResume"),
    queueBtn: $("queueBtn"),
    queueLabel: $("queueLabel"),
    speedBtn: $("speedBtn"),
    speedLabel: $("speedLabel"),
    timerBtn: $("timerBtn"),
    timerLabel: $("timerLabel"),
    seekSlider: $("seekSlider"),
    elapsedLabel: $("elapsedLabel"),
    remainingLabel: $("remainingLabel"),
    shuffleBtn: $("shuffleBtn"),
    prevBtn: $("prevBtn"),
    rew30Btn: $("rew30Btn"),
    playPauseBtn: $("playPauseBtn"),
    fwd30Btn: $("fwd30Btn"),
    nextBtn: $("nextBtn"),
    repeatBtn: $("repeatBtn"),
    compactBar: $("compactBar"),
    compactCover: $("compactCover"),
    compactTitle: $("compactTitle"),
    compactSubtitle: $("compactSubtitle"),
    compactPlayBtn: $("compactPlayBtn"),
    compactNextBtn: $("compactNextBtn"),
    expandPlayerBtn: $("expandPlayerBtn"),
    gripHeader: $("gripHeader"),
    dragGrip: $("dragGrip"),
    tabTracks: $("tabTracks"),
    tabPlaylists: $("tabPlaylists"),
    tabBooks: $("tabBooks"),
    tracksView: $("tracksView"),
    modeLocalBtn: $("modeLocalBtn"),
    modeLiveBtn: $("modeLiveBtn"),
    tracksSourceActionBtn: $("tracksSourceActionBtn"),
    localTracksPane: $("localTracksPane"),
    liveMusicPane: $("liveMusicPane"),
    tracksEmpty: $("tracksEmpty"),
    tracksList: $("tracksList"),
    emptyAddBtn: $("emptyAddBtn"),
    playlistsView: $("playlistsView"),
    newPlaylistBtn: $("newPlaylistBtn"),
    emptyNewPlaylistBtn: $("emptyNewPlaylistBtn"),
    playlistsEmpty: $("playlistsEmpty"),
    playlistsList: $("playlistsList"),
    musicCategories: $("musicCategories"),
    musicBanner: $("musicBanner"),
    musicBannerText: $("musicBannerText"),
    musicRetryBtn: $("musicRetryBtn"),
    musicDismissBtn: $("musicDismissBtn"),
    musicLoading: $("musicLoading"),
    musicErrorBox: $("musicErrorBox"),
    musicErrorMsg: $("musicErrorMsg"),
    musicErrorRetryBtn: $("musicErrorRetryBtn"),
    musicEmptyBox: $("musicEmptyBox"),
    musicList: $("musicList"),
    booksView: $("booksView"),
    booksCategories: $("booksCategories"),
    booksBanner: $("booksBanner"),
    booksBannerText: $("booksBannerText"),
    booksRetryBtn: $("booksRetryBtn"),
    booksDismissBtn: $("booksDismissBtn"),
    booksLoading: $("booksLoading"),
    booksErrorBox: $("booksErrorBox"),
    booksErrorMsg: $("booksErrorMsg"),
    booksErrorRetryBtn: $("booksErrorRetryBtn"),
    booksViewDownloadedBtn: $("booksViewDownloadedBtn"),
    booksEmptyBox: $("booksEmptyBox"),
    booksEmptyMsg: $("booksEmptyMsg"),
    booksList: $("booksList"),
    modalBackdrop: $("modalBackdrop"),
    modalCard: $("modalCard")
  };

  // --- Theme Engine ---
  const systemDarkQuery = window.matchMedia("(prefers-color-scheme: dark)");

  function applyTheme() {
    const isDark =
      state.themeMode === "dark" || (state.themeMode === "system" && systemDarkQuery.matches);
    document.documentElement.setAttribute("data-theme", isDark ? "dark" : "light");
    const themeMeta = document.querySelector('meta[name="theme-color"]');
    if (themeMeta) themeMeta.setAttribute("content", isDark ? "#08111E" : "#1572CD");

    const icons = {
      system: `<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/></svg>`,
      light: `<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="5"/><path d="M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"/></svg>`,
      dark: `<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>`
    };
    els.themeBtn.innerHTML = icons[state.themeMode] || icons.system;
    els.themeBtn.title = `Theme: ${state.themeMode}`;
  }

  systemDarkQuery.addEventListener("change", () => {
    if (state.themeMode === "system") applyTheme();
  });

  function toggleTheme() {
    const order = ["system", "light", "dark"];
    state.themeMode = order[(order.indexOf(state.themeMode) + 1) % order.length];
    localStorage.setItem(STORAGE.THEME, state.themeMode);
    applyTheme();
  }

  // --- Cover Image Helper ---
  function setCoverImage(imgEl, url) {
    imgEl.onerror = () => {
      imgEl.onerror = null;
      imgEl.src = GENERIC_COVER_URI;
    };
    imgEl.src = url || GENERIC_COVER_URI;
  }

  // --- Audio & Media Session ---
  function playIconSvg(size, isPlaying, isBuffering) {
    if (isBuffering) {
      return `<div class="spinner small" style="border-color: rgba(255,255,255,0.3); border-top-color: currentColor;"></div>`;
    }
    return isPlaying
      ? `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>`
      : `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>`;
  }

  function repeatIconSvg() {
    if (state.repeatMode === "one") {
      return `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/><text x="12" y="15" text-anchor="middle" font-size="8" font-weight="bold" fill="currentColor" stroke="none">1</text></svg>`;
    }
    return `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/></svg>`;
  }

  function persistPosition(songId, posMs, durMs) {
    if (!songId || !Number.isFinite(posMs)) return;
    if (state.currentSong && state.currentSong.id === songId && state.currentSong.isLiveStream) return;
    if (durMs > 0 && posMs >= durMs - 3000) {
      delete state.savedPositions[songId];
    } else if (posMs > 3000) {
      state.savedPositions[songId] = Math.floor(posMs);
      writeJsonStorage(STORAGE.LAST_PLAYED, { id: songId, posMs: Math.floor(posMs) });
    }
    writeJsonStorage(STORAGE.POSITIONS, state.savedPositions);
  }

  function updateMediaSession(song) {
    if (!("mediaSession" in navigator) || !song) return;
    navigator.mediaSession.metadata = new MediaMetadata({
      title: song.title,
      artist: song.artist || "Unknown Artist",
      album: song.album || "Musix",
      artwork: song.coverUrl ? [{ src: song.coverUrl }] : []
    });
    navigator.mediaSession.setActionHandler("play", () => togglePlayPause());
    navigator.mediaSession.setActionHandler("pause", () => togglePlayPause());
    navigator.mediaSession.setActionHandler("previoustrack", () => skipPrev());
    navigator.mediaSession.setActionHandler("nexttrack", () => skipNext());
    navigator.mediaSession.setActionHandler("seekbackward", (d) => seekBy(-((d && d.seekOffset) || 30) * 1000));
    navigator.mediaSession.setActionHandler("seekforward", (d) => seekBy(((d && d.seekOffset) || 30) * 1000));
    navigator.mediaSession.setActionHandler("seekto", (d) => {
      if (d && Number.isFinite(d.seekTime)) seekToMs(d.seekTime * 1000);
    });
  }

  async function resolveSongSrc(song) {
    if (song.isBookChapter) {
      const offline = await idbGet("downloadedChapters", song.id);
      if (offline && offline.blob) {
        return { url: URL.createObjectURL(offline.blob), isObjectUrl: true };
      }
      return { url: song.streamUrl, isObjectUrl: false };
    }
    if (song.isRemoteStream) {
      return { url: song.streamUrl, isObjectUrl: false };
    }
    const local = await idbGet("localTracks", song.id);
    if (local && local.blob) {
      return { url: URL.createObjectURL(local.blob), isObjectUrl: true };
    }
    return null;
  }

  async function playSong(song, queueList, customStartMs = null, autoplay = true) {
    state.playbackError = null;
    if (queueList && queueList.length) {
      state.queue = queueList.slice();
    } else if (!state.queue.some((s) => s.id === song.id)) {
      state.queue = [song];
    }
    state.currentIndex = Math.max(0, state.queue.findIndex((s) => s.id === song.id));
    state.currentSong = song;

    if (state.activeObjectUrl) {
      URL.revokeObjectURL(state.activeObjectUrl);
      state.activeObjectUrl = null;
    }

    const resolved = await resolveSongSrc(song);
    if (!resolved) {
      state.playbackError = "Audio file is no longer available locally.";
      renderPlayer();
      return;
    }
    if (resolved.isObjectUrl) state.activeObjectUrl = resolved.url;

    const savedPos = customStartMs !== null ? customStartMs : (state.savedPositions[song.id] || 0);
    const dur = song.durationMs || 0;
    const startSec =
      savedPos > 3000 && (dur <= 0 || savedPos < dur - 3000) ? savedPos / 1000 : 0;

    state.isBuffering = autoplay;
    audio.src = resolved.url;
    audio.playbackRate = state.playbackSpeed;

    const applyStartTime = () => {
      if (startSec > 0 && Number.isFinite(audio.duration) && startSec < audio.duration - 2) {
        audio.currentTime = startSec;
      } else if (startSec > 0 && !Number.isFinite(audio.duration)) {
        audio.currentTime = startSec;
      }
      renderPlayer();
    };

    audio.addEventListener("loadedmetadata", applyStartTime, { once: true });

    updateMediaSession(song);
    renderPlayer();
    renderActiveView();

    if (autoplay) {
      try {
        await audio.play();
      } catch (err) {
        state.isBuffering = false;
        state.isPlaying = false;
        if (err && err.name !== "AbortError") {
          state.playbackError = "Tap Play to start audio playback.";
        }
        renderPlayer();
      }
    }
  }

  async function togglePlayPause() {
    state.playbackError = null;
    if (!state.currentSong) {
      if (state.tracks.length > 0) {
        await playSong(state.tracks[0], state.tracks);
      }
      return;
    }
    if (!audio.src) {
      await playSong(state.currentSong, state.queue, state.savedPositions[state.currentSong.id] || 0, true);
      return;
    }
    if (audio.paused) {
      try {
        audio.playbackRate = state.playbackSpeed;
        await audio.play();
      } catch {
        state.playbackError = "Unable to resume playback. Tap Play to retry.";
        renderPlayer();
      }
    } else {
      audio.pause();
    }
  }

  function seekToMs(ms) {
    if (!state.currentSong || !audio.src) return;
    const durMs = getCurrentDurationMs();
    const clamped = Math.max(0, durMs > 0 ? Math.min(ms, durMs) : ms);
    audio.currentTime = clamped / 1000;
    persistPosition(state.currentSong.id, clamped, durMs);
    renderTimeUI();
  }

  function seekBy(deltaMs) {
    const posMs = (audio.currentTime || 0) * 1000;
    seekToMs(posMs + deltaMs);
  }

  async function skipNext(auto = false) {
    if (!state.queue.length) return;
    if (state.repeatMode === "one" && auto) {
      seekToMs(0);
      audio.play().catch(() => {});
      return;
    }
    if (state.shuffle && state.queue.length > 1) {
      let nextIdx = state.currentIndex;
      while (nextIdx === state.currentIndex) {
        nextIdx = Math.floor(Math.random() * state.queue.length);
      }
      playSong(state.queue[nextIdx], state.queue);
      return;
    }
    const nextIdx = state.currentIndex + 1;
    if (nextIdx < state.queue.length) {
      playSong(state.queue[nextIdx], state.queue);
    } else if (
      state.currentSong &&
      state.currentSong.musicFeedKey &&
      state.currentSong.musicFeedKey === state.music.feedKey &&
      state.music.hasMore
    ) {
      state.isBuffering = true;
      renderPlayer();
      const loadedMore = await fetchLiveMusic({ append: true });
      state.isBuffering = false;
      if (loadedMore && nextIdx < state.queue.length) {
        playSong(state.queue[nextIdx], state.queue);
      } else if (state.repeatMode === "all" && state.queue.length) {
        playSong(state.queue[0], state.queue);
      } else {
        state.isPlaying = false;
        renderPlayer();
      }
    } else if (state.repeatMode === "all") {
      playSong(state.queue[0], state.queue);
    } else {
      state.isPlaying = false;
      renderPlayer();
    }
  }

  function skipPrev() {
    if ((audio.currentTime || 0) > 3) {
      seekToMs(0);
      return;
    }
    if (!state.queue.length) return;
    const prevIdx = state.currentIndex - 1;
    if (prevIdx >= 0) {
      playSong(state.queue[prevIdx], state.queue);
    } else {
      seekToMs(0);
    }
  }

  function setSpeed(speed) {
    const clamped = Math.min(3.0, Math.max(0.5, Number(speed) || 1.0));
    state.playbackSpeed = clamped;
    audio.playbackRate = clamped;
    localStorage.setItem(STORAGE.SPEED, String(clamped));
    renderPlayer();
  }

  function getCurrentDurationMs() {
    if (Number.isFinite(audio.duration) && audio.duration > 0) {
      return Math.round(audio.duration * 1000);
    }
    return state.currentSong ? state.currentSong.durationMs || 0 : 0;
  }

  // Audio Element Listeners
  audio.addEventListener("playing", () => {
    state.isPlaying = true;
    state.isBuffering = false;
    state.playbackError = null;
    if ("mediaSession" in navigator) navigator.mediaSession.playbackState = "playing";
    renderPlayer();
    renderActiveView();
  });

  audio.addEventListener("pause", () => {
    state.isPlaying = false;
    state.isBuffering = false;
    if ("mediaSession" in navigator) navigator.mediaSession.playbackState = "paused";
    if (state.currentSong) {
      persistPosition(state.currentSong.id, (audio.currentTime || 0) * 1000, getCurrentDurationMs());
    }
    renderPlayer();
    renderActiveView();
  });

  audio.addEventListener("waiting", () => {
    if (state.isPlaying) {
      state.isBuffering = true;
      renderPlayer();
    }
  });

  audio.addEventListener("timeupdate", () => {
    if (!state.isSeeking) renderTimeUI();
    if (state.currentSong && Date.now() - state.lastPersistAt >= 2000) {
      state.lastPersistAt = Date.now();
      persistPosition(state.currentSong.id, (audio.currentTime || 0) * 1000, getCurrentDurationMs());
    }
  });

  audio.addEventListener("loadedmetadata", () => {
    if (state.currentSong && Number.isFinite(audio.duration) && audio.duration > 0) {
      const durMs = Math.round(audio.duration * 1000);
      if (!state.currentSong.durationMs) {
        state.currentSong.durationMs = durMs;
      }
      renderTimeUI();
    }
  });

  audio.addEventListener("ended", () => {
    if (state.currentSong) {
      delete state.savedPositions[state.currentSong.id];
      writeJsonStorage(STORAGE.POSITIONS, state.savedPositions);
    }
    if (state.sleepTimer.active && state.sleepTimer.endOfTrack) {
      stopSleepTimer();
      state.isPlaying = false;
      renderPlayer();
      return;
    }
    skipNext(true);
  });

  audio.addEventListener("error", () => {
    state.isPlaying = false;
    state.isBuffering = false;
    state.playbackError = state.currentSong && state.currentSong.isBookChapter
      ? "Network error while streaming audio. Check your connection or download chapters offline."
      : state.currentSong && state.currentSong.isRemoteStream
        ? "Unable to stream this track right now. Check your connection or try another song."
        : "Could not play this audio file.";
    renderPlayer();
  });

  // --- Sleep Timer ---
  function startSleepTimer(minutes) {
    stopSleepTimer();
    state.sleepTimer.active = true;
    state.sleepTimer.endOfTrack = false;
    state.sleepTimer.remainingSec = minutes * 60;
    state.sleepTimer.intervalId = setInterval(() => {
      state.sleepTimer.remainingSec -= 1;
      if (state.sleepTimer.remainingSec <= 0) {
        audio.pause();
        stopSleepTimer();
      }
      renderTimerPill();
      if ($("timerStatValue")) updateTimerModal();
    }, 1000);
    renderTimerPill();
  }

  function startEndOfTrackTimer() {
    stopSleepTimer();
    state.sleepTimer.active = true;
    state.sleepTimer.endOfTrack = true;
    state.sleepTimer.remainingSec = 0;
    renderTimerPill();
  }

  function addSleepTimerMinutes(mins) {
    if (!state.sleepTimer.active || state.sleepTimer.endOfTrack) return;
    state.sleepTimer.remainingSec += mins * 60;
    renderTimerPill();
  }

  function stopSleepTimer() {
    if (state.sleepTimer.intervalId) clearInterval(state.sleepTimer.intervalId);
    state.sleepTimer = { active: false, remainingSec: 0, endOfTrack: false, intervalId: null };
    renderTimerPill();
  }

  function renderTimerPill() {
    if (state.sleepTimer.active) {
      els.timerBtn.classList.add("active");
      els.timerLabel.textContent = state.sleepTimer.endOfTrack
        ? "End Track"
        : formatTimer(state.sleepTimer.remainingSec);
    } else {
      els.timerBtn.classList.remove("active");
      els.timerLabel.textContent = "Timer";
    }
  }

  // --- Local File Import (IndexedDB) ---
  async function loadLocalTracks() {
    const records = await idbGetAll("localTracks");
    state.tracks = records
      .map((r) => ({
        id: r.id,
        title: r.title,
        artist: r.artist,
        album: r.album,
        durationMs: r.durationMs || 0,
        coverUrl: null,
        isBookChapter: false
      }))
      .sort((a, b) => a.title.localeCompare(b.title));

    const lastPlayed = readJsonStorage(STORAGE.LAST_PLAYED, null);
    if (!state.currentSong && lastPlayed) {
      const found = state.tracks.find((t) => t.id === lastPlayed.id);
      if (found) {
        state.currentSong = found;
        state.queue = state.tracks.slice();
        state.currentIndex = state.queue.findIndex((s) => s.id === found.id);
      }
    }
    renderHeaderCount();
    renderPlayer();
    renderActiveView();
  }

  function probeAudioDuration(blob) {
    return new Promise((resolve) => {
      const temp = new Audio();
      const url = URL.createObjectURL(blob);
      const done = (ms) => {
        URL.revokeObjectURL(url);
        resolve(ms);
      };
      temp.addEventListener("loadedmetadata", () => {
        done(Number.isFinite(temp.duration) ? Math.round(temp.duration * 1000) : 0);
      }, { once: true });
      temp.addEventListener("error", () => done(0), { once: true });
      temp.src = url;
    });
  }

  async function importAudioFiles(fileList) {
    const files = Array.from(fileList || []).filter((f) =>
      f.type.startsWith("audio/") || /\.(mp3|m4a|m4b|wav|ogg|flac|aac|opus)$/i.test(f.name)
    );
    if (!files.length) return;

    for (const file of files) {
      const cleanName = file.name.replace(/\.[^.]+$/, "");
      const id = `local_${file.name}_${file.size}_${file.lastModified}`;
      const durationMs = await probeAudioDuration(file);
      await idbPut("localTracks", {
        id,
        title: cleanName,
        artist: "Local Audio",
        album: "Imported Files",
        durationMs,
        blob: file
      });
    }
    await loadLocalTracks();
  }

  async function removeLocalTrack(trackId) {
    await idbDelete("localTracks", trackId);
    delete state.savedPositions[trackId];
    writeJsonStorage(STORAGE.POSITIONS, state.savedPositions);
    state.playlists = state.playlists.map((pl) => ({
      ...pl,
      songIds: pl.songIds.filter((id) => id !== trackId)
    }));
    writeJsonStorage(STORAGE.PLAYLISTS, state.playlists);
    await loadLocalTracks();
  }

  // --- Live Music Feed (Audius & Indian Radio Browser) ---
  async function fetchLiveMusic(options = {}) {
    const append = Boolean(options && options.append);
    const category = state.music.category;
    const query = state.music.searchQuery.trim();
    const feedKey = `${category}::${query}`;

    if (append) {
      if (state.music.isLoading || state.music.isLoadingMore || !state.music.hasMore) {
        return false;
      }
      state.music.isLoadingMore = true;
    } else {
      state.music.fetchSeq += 1;
      state.music.isLoading = true;
      state.music.isLoadingMore = false;
      state.music.offset = 0;
      state.music.hasMore = false;
      if (state.music.feedKey !== feedKey) {
        state.music.tracks = [];
        els.musicList.scrollTop = 0;
      }
      state.music.feedKey = feedKey;
    }

    const seq = state.music.fetchSeq;
    const offset = append ? state.music.offset : 0;
    state.music.error = null;
    renderMusicView();

    let addedCount = 0;

    try {
      let rawCount = 0;
      let pageSize = 25;
      let mapped = [];

      if (category === "Indian Radio") {
        pageSize = 30;
        let url =
          `https://de1.api.radio-browser.info/json/stations/search?countrycode=IN&hidebroken=true&order=votes&reverse=true&limit=${pageSize}&offset=${offset}`;
        if (query) {
          url += `&name=${encodeURIComponent(query)}`;
        }
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const stations = (await res.json()) || [];
        if (seq !== state.music.fetchSeq) return false;

        rawCount = stations.length;
        const playableCodecs = new Set(["MP3", "AAC", "AAC+", "OGG"]);

        mapped = stations
          .filter((s) => {
            const stream = String(s.url_resolved || "");
            const codec = String(s.codec || "").toUpperCase();
            return stream.startsWith("https://") && playableCodecs.has(codec);
          })
          .map((s) => ({
            id: `radio_${s.stationuuid}`,
            title: (s.name || "Indian Radio").trim(),
            artist: s.tags ? s.tags.split(",").slice(0, 3).join(" • ") : "Indian Live Radio",
            album: `${String(s.codec || "MP3").toUpperCase()} • Live`,
            durationMs: 0,
            coverUrl: s.favicon && String(s.favicon).startsWith("https://") ? s.favicon : null,
            streamUrl: s.url_resolved,
            isRemoteStream: true,
            isLiveStream: true,
            musicFeedKey: feedKey,
            playCount: Number(s.clickcount || 0),
            genre: "Indian Radio"
          }));
      } else {
        pageSize = 25;
        const searchMap = {
          Bollywood: "bollywood",
          Hindi: "hindi",
          Punjabi: "punjabi",
          "Lo-Fi": "lofi"
        };
        const genreMap = {
          Pop: "Pop",
          Electronic: "Electronic",
          "Hip-Hop": "Hip-Hop/Rap",
          Chill: "Chill"
        };

        let url;
        if (query) {
          const combined = searchMap[category] && !query.toLowerCase().includes(searchMap[category])
            ? `${searchMap[category]} ${query}`
            : query;
          url = `https://api.audius.co/v1/tracks/search?query=${encodeURIComponent(combined)}&app_name=Musix&limit=${pageSize}&offset=${offset}`;
        } else if (searchMap[category]) {
          url = `https://api.audius.co/v1/tracks/search?query=${encodeURIComponent(searchMap[category])}&app_name=Musix&limit=${pageSize}&offset=${offset}`;
        } else if (genreMap[category]) {
          url = `https://api.audius.co/v1/tracks/trending?genre=${encodeURIComponent(genreMap[category])}&app_name=Musix&limit=${pageSize}&offset=${offset}`;
        } else {
          url = `https://api.audius.co/v1/tracks/trending?app_name=Musix&limit=${pageSize}&offset=${offset}`;
        }

        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const body = await res.json();
        if (seq !== state.music.fetchSeq) return false;

        const items = body.data || [];
        rawCount = items.length;

        mapped = items
          .filter((t) => t && t.id && t.is_streamable !== false)
          .map((t) => {
            const art = t.artwork || {};
            return {
              id: `audius_${t.id}`,
              title: t.title || "Untitled Track",
              artist: (t.user && t.user.name) || "Independent Artist",
              album: t.genre || "Live Music",
              durationMs: Number(t.duration || 0) * 1000,
              coverUrl: art["480x480"] || art["150x150"] || null,
              streamUrl: `https://api.audius.co/v1/tracks/${encodeURIComponent(t.id)}/stream?app_name=Musix`,
              isRemoteStream: true,
              isLiveStream: false,
              musicFeedKey: feedKey,
              playCount: Number(t.play_count || 0),
              genre: t.genre || category
            };
          });
      }

      if (append) {
        const seen = new Set(state.music.tracks.map((t) => t.id));
        const fresh = mapped.filter((t) => !seen.has(t.id));
        state.music.tracks = [...state.music.tracks, ...fresh];
        addedCount = fresh.length;

        if (
          fresh.length &&
          state.currentSong &&
          state.currentSong.musicFeedKey === feedKey
        ) {
          const queueIds = new Set(state.queue.map((t) => t.id));
          const freshForQueue = fresh.filter((t) => !queueIds.has(t.id));
          if (freshForQueue.length) {
            state.queue = [...state.queue, ...freshForQueue];
            renderPlayer();
          }
        }
      } else {
        state.music.tracks = mapped;
        addedCount = mapped.length;
      }

      state.music.offset = offset + rawCount;
      state.music.hasMore = rawCount >= pageSize;
      state.music.isLoading = false;
      state.music.isLoadingMore = false;
      state.music.error = null;
    } catch {
      if (seq !== state.music.fetchSeq) return false;
      state.music.isLoading = false;
      state.music.isLoadingMore = false;
      state.music.error = navigator.onLine
        ? "Unable to load live songs right now. Please try again."
        : "You appear to be offline. Connect to the internet to stream live music.";
    }
    renderMusicView();
    return addedCount > 0;
  }

  // --- LibriVox / Internet Archive Books ---
  async function refreshDownloadedBooks() {
    const books = await idbGetAll("downloadedBooks");
    const chapters = await idbGetAll("downloadedChapters");
    state.explore.downloadedChapterIds = new Set(chapters.map((c) => c.id));
    state.explore.downloadedBooks = books
      .map((b) => ({
        ...b,
        chapters: (b.chapters || []).filter((ch) => state.explore.downloadedChapterIds.has(ch.id))
      }))
      .filter((b) => b.chapters.length > 0)
      .sort((a, b) => a.title.localeCompare(b.title));
  }

  async function fetchExploreBooks() {
    if (state.explore.category === "Downloaded") {
      state.explore.isLoading = false;
      state.explore.error = null;
      await refreshDownloadedBooks();
      renderBooksView();
      return;
    }

    state.explore.isLoading = true;
    state.explore.error = null;
    renderBooksView();

    try {
      const clauses = ["collection:(librivoxaudio)", "mediatype:(audio)"];
      const q = state.explore.searchQuery.replace(/["()]/g, " ").trim();
      if (q) {
        const terms = q.split(/\s+/).filter(Boolean);
        if (terms.length) {
          const joined = terms.join(" AND ");
          clauses.push(`(title:(${joined}) OR creator:(${joined}) OR subject:(${joined}))`);
        }
      }
      if (state.explore.category !== "Popular") {
        clauses.push(`subject:("${state.explore.category}")`);
      }

      const url =
        `https://archive.org/advancedsearch.php?q=${encodeURIComponent(clauses.join(" AND "))}` +
        `&fl[]=identifier,title,creator,description,downloads&sort[]=downloads+desc&rows=25&output=json`;
      const res = await fetch(url);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      const docs = (data.response && data.response.docs) || [];

      state.explore.books = docs
        .filter((d) => d.identifier)
        .map((d) => ({
          id: d.identifier,
          title: Array.isArray(d.title) ? d.title[0] : (d.title || "Untitled Audiobook"),
          author: Array.isArray(d.creator) ? d.creator.join(", ") : (d.creator || "LibriVox Community"),
          description: cleanDescription(Array.isArray(d.description) ? d.description.join(" ") : d.description),
          coverUrl: `https://archive.org/services/img/${encodeURIComponent(d.identifier)}`,
          downloads: Number(d.downloads || 0),
          chapters: []
        }));
      state.explore.isLoading = false;
      state.explore.error = null;
    } catch {
      state.explore.isLoading = false;
      state.explore.error = navigator.onLine
        ? "Unable to load free audiobooks. Please try again."
        : "You appear to be offline. Check your connection or view Downloaded books.";
    }
    renderBooksView();
  }

  async function openBookModal(book) {
    state.explore.selectedBook = book;
    state.explore.isLoadingChapters = !(book.chapters && book.chapters.length);
    state.explore.chaptersError = null;
    state.explore.downloadError = null;
    renderBookDetailModal();

    if (book.chapters && book.chapters.length) return;

    try {
      const res = await fetch(`https://archive.org/metadata/${encodeURIComponent(book.id)}`);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      const files = (data.files || []).filter((f) => f.name && f.name.toLowerCase().endsWith(".mp3"));
      const primary = files.filter((f) => {
        const fmt = (f.format || "").toLowerCase();
        const name = f.name.toLowerCase();
        const src = (f.source || "").toLowerCase();
        return !name.endsWith("_64kb.mp3") && fmt !== "64kbps mp3" &&
          (src === "original" || fmt === "vbr mp3" || fmt === "128kbps mp3" || !fmt);
      });
      const chosen = primary.length ? primary : files;
      const chapters = chosen
        .map((f, idx) => {
          const encodedPath = f.name.split("/").map(encodeURIComponent).join("/");
          const rawTitle = (f.title || "").trim();
          const title = rawTitle || f.name.split("/").pop().replace(/\.[^.]+$/, "").replace(/_/g, " ");
          return {
            id: stableChapterId(book.id, f.name),
            bookId: book.id,
            chapterNumber: parseTrackNum(f.track, idx + 1),
            title,
            artist: book.author,
            album: book.title,
            durationMs: parseDurationMs(f.length),
            streamUrl: `https://archive.org/download/${encodeURIComponent(book.id)}/${encodedPath}`,
            coverUrl: book.coverUrl,
            fileName: f.name,
            isBookChapter: true
          };
        })
        .sort((a, b) => a.chapterNumber - b.chapterNumber || a.fileName.localeCompare(b.fileName));

      state.explore.selectedBook = { ...book, chapters };
      state.explore.isLoadingChapters = false;
    } catch {
      const offline = state.explore.downloadedBooks.find((b) => b.id === book.id);
      if (offline && offline.chapters.length) {
        state.explore.selectedBook = offline;
        state.explore.isLoadingChapters = false;
      } else {
        state.explore.isLoadingChapters = false;
        state.explore.chaptersError = "Unable to load chapters. Check your internet connection.";
      }
    }
    if (state.explore.selectedBook && state.explore.selectedBook.id === book.id) {
      renderBookDetailModal();
    }
  }

  async function downloadChapter(book, chapter) {
    if (state.explore.downloadingIds.has(chapter.id)) return;
    state.explore.downloadError = null;
    state.explore.downloadingIds.set(chapter.id, 0);
    renderBookDetailModal();

    try {
      const res = await fetch(chapter.streamUrl);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const total = Number(res.headers.get("Content-Length") || 0);
      let blob;

      if (res.body && total > 0) {
        const reader = res.body.getReader();
        const chunks = [];
        let received = 0;
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          chunks.push(value);
          received += value.byteLength;
          state.explore.downloadingIds.set(chapter.id, Math.min(1, received / total));
          const progEl = document.querySelector(`[data-dl-progress="${chapter.id}"]`);
          if (progEl) progEl.textContent = `${Math.round((received / total) * 100)}%`;
        }
        blob = new Blob(chunks, { type: "audio/mpeg" });
      } else {
        blob = await res.blob();
      }

      await idbPut("downloadedChapters", { id: chapter.id, bookId: book.id, blob });
      const existingBook = await idbGet("downloadedBooks", book.id);
      const mergedChapters = new Map();
      ((existingBook && existingBook.chapters) || []).forEach((c) => mergedChapters.set(c.id, c));
      mergedChapters.set(chapter.id, chapter);

      await idbPut("downloadedBooks", {
        ...book,
        chapters: Array.from(mergedChapters.values()).sort((a, b) => a.chapterNumber - b.chapterNumber)
      });

      state.explore.downloadingIds.delete(chapter.id);
      await refreshDownloadedBooks();
      renderBooksView();
      if (state.explore.selectedBook && state.explore.selectedBook.id === book.id) {
        renderBookDetailModal();
      }
    } catch {
      state.explore.downloadingIds.delete(chapter.id);
      state.explore.downloadError = `Failed to download "${chapter.title}". Check your connection and retry.`;
      if (state.explore.selectedBook && state.explore.selectedBook.id === book.id) {
        renderBookDetailModal();
      }
    }
  }

  async function deleteDownloadedChapter(book, chapter) {
    await idbDelete("downloadedChapters", chapter.id);
    await refreshDownloadedBooks();
    renderBooksView();
    if (state.explore.selectedBook && state.explore.selectedBook.id === book.id) {
      if (state.explore.category === "Downloaded") {
        const updated = state.explore.downloadedBooks.find((b) => b.id === book.id);
        if (!updated) {
          closeModal();
          return;
        }
        state.explore.selectedBook = updated;
      }
      renderBookDetailModal();
    }
  }

  // --- Rendering ---
  function renderHeaderCount() {
    const n = state.tracks.length;
    els.songCountLabel.textContent = n === 1 ? "1 song" : `${n} songs`;
    els.tabTracks.textContent = n > 0 ? `Tracks (${n})` : "Tracks";
    els.modeLocalBtn.textContent = n > 0 ? `Local (${n})` : "Local";
    els.tabPlaylists.textContent = state.playlists.length > 0 ? `Playlists (${state.playlists.length})` : "Playlists";
  }

  function renderTimeUI() {
    const isLive = Boolean(state.currentSong && state.currentSong.isLiveStream);
    els.seekSlider.disabled = isLive;

    if (isLive) {
      const posMs = audio.currentTime ? Math.round(audio.currentTime * 1000) : 0;
      els.seekSlider.max = "100";
      els.seekSlider.value = "100";
      els.elapsedLabel.textContent = formatDuration(posMs);
      els.remainingLabel.className = "speed-active";
      els.remainingLabel.textContent = "LIVE";
      return;
    }

    const posMs = state.isSeeking
      ? Number(els.seekSlider.value)
      : (audio.currentTime ? Math.round(audio.currentTime * 1000) : (state.currentSong ? state.savedPositions[state.currentSong.id] || 0 : 0));
    const durMs = getCurrentDurationMs();
    const speed = Math.max(0.1, state.playbackSpeed);
    const remMs = Math.round(Math.max(0, durMs - posMs) / speed);
    const adaptedDurMs = Math.round(durMs / speed);

    els.seekSlider.max = String(Math.max(1, durMs));
    els.seekSlider.value = String(Math.min(posMs, Math.max(1, durMs)));
    els.elapsedLabel.textContent = formatDuration(posMs);

    const isCustomSpeed = Math.abs(speed - 1.0) >= 0.01;
    els.remainingLabel.className = isCustomSpeed ? "speed-active" : "";
    els.remainingLabel.textContent = isCustomSpeed
      ? `-${formatDuration(remMs)} (${formatDuration(adaptedDurMs)})`
      : `-${formatDuration(remMs)}`;
  }

  function renderPlayer() {
    const song = state.currentSong;
    const expanded = state.isLibraryExpanded;

    els.heroCard.classList.toggle("hidden", expanded);
    els.compactBar.classList.toggle("hidden", !expanded || !song);

    if (state.playbackError) {
      els.playbackErrorBanner.classList.remove("hidden");
      els.playbackErrorText.textContent = state.playbackError;
    } else {
      els.playbackErrorBanner.classList.add("hidden");
    }

    setCoverImage(els.heroCover, song && song.coverUrl);
    els.heroTitle.textContent = song ? song.title : "No Song Selected";
    els.heroSubtitle.textContent = song
      ? `${song.artist || "Unknown Artist"} • ${song.album || "Musix"}`
      : "Add local audio or switch Tracks to Live";

    const saved = song ? state.savedPositions[song.id] || 0 : 0;
    if (song && !state.isPlaying && saved > 3000) {
      els.heroResume.classList.remove("hidden");
      els.heroResume.textContent = `Resume: ${formatDuration(saved)}`;
    } else {
      els.heroResume.classList.add("hidden");
    }

    els.queueLabel.textContent = state.queue.length ? `Queue (${state.queue.length})` : "Queue";
    els.speedLabel.textContent = formatSpeedLabel(state.playbackSpeed);
    els.speedBtn.classList.toggle("active", Math.abs(state.playbackSpeed - 1.0) >= 0.01);
    renderTimerPill();

    els.shuffleBtn.classList.toggle("active", state.shuffle);
    els.repeatBtn.classList.toggle("active", state.repeatMode !== "off");
    els.repeatBtn.innerHTML = repeatIconSvg();

    els.playPauseBtn.innerHTML = playIconSvg(26, state.isPlaying, state.isBuffering);
    els.compactPlayBtn.innerHTML = playIconSvg(18, state.isPlaying, state.isBuffering);

    if (song) {
      setCoverImage(els.compactCover, song.coverUrl);
      els.compactTitle.textContent = song.title;
      els.compactSubtitle.textContent = song.artist || song.album || "Musix";
    }

    renderTimeUI();
  }

  function renderActiveView() {
    els.tabTracks.classList.toggle("active", state.activeTab === "tracks");
    els.tabPlaylists.classList.toggle("active", state.activeTab === "playlists");
    els.tabBooks.classList.toggle("active", state.activeTab === "books");

    els.tracksView.classList.toggle("hidden", state.activeTab !== "tracks");
    els.playlistsView.classList.toggle("hidden", state.activeTab !== "playlists");
    els.booksView.classList.toggle("hidden", state.activeTab !== "books");

    const isLiveTracks = state.activeTab === "tracks" && state.tracksMode === "live";
    if (state.activeTab === "tracks") {
      els.modeLocalBtn.classList.toggle("active", state.tracksMode === "local");
      els.modeLocalBtn.setAttribute("aria-selected", String(state.tracksMode === "local"));
      els.modeLiveBtn.classList.toggle("active", state.tracksMode === "live");
      els.modeLiveBtn.setAttribute("aria-selected", String(state.tracksMode === "live"));
      els.localTracksPane.classList.toggle("hidden", state.tracksMode !== "local");
      els.liveMusicPane.classList.toggle("hidden", state.tracksMode !== "live");
      els.tracksSourceActionBtn.textContent = state.tracksMode === "live" ? "↻ Refresh" : "+ Add Files";
    }

    if (state.activeTab === "books") {
      els.searchInput.placeholder = "Search free audiobooks, authors…";
    } else if (isLiveTracks) {
      els.searchInput.placeholder = "Search live songs, artists, Hindi, Punjabi…";
    } else {
      els.searchInput.placeholder = "Search tracks, artists, albums…";
    }

    if (state.activeTab === "tracks") {
      if (state.tracksMode === "live") renderMusicView();
      else renderTracksView();
    } else if (state.activeTab === "playlists") {
      renderPlaylistsView();
    } else {
      renderBooksView();
    }
  }

  function renderMusicView() {
    els.musicCategories.innerHTML = "";
    MUSIC_CATEGORIES.forEach((cat) => {
      const btn = document.createElement("button");
      btn.className = `chip${state.music.category === cat ? " active" : ""}`;
      btn.textContent = cat;
      btn.addEventListener("click", () => {
        state.music.category = cat;
        fetchLiveMusic();
      });
      els.musicCategories.appendChild(btn);
    });

    const tracks = state.music.tracks;
    els.musicBanner.classList.toggle("hidden", !(state.music.error && tracks.length > 0));
    if (state.music.error && tracks.length > 0) {
      els.musicBannerText.textContent = state.music.error;
    }

    els.musicLoading.classList.toggle("hidden", !(state.music.isLoading && tracks.length === 0));
    els.musicErrorBox.classList.toggle("hidden", !(state.music.error && tracks.length === 0 && !state.music.isLoading));
    if (state.music.error && tracks.length === 0) {
      els.musicErrorMsg.textContent = state.music.error;
    }

    const isEmpty = !state.music.isLoading && !state.music.error && tracks.length === 0;
    els.musicEmptyBox.classList.toggle("hidden", !isEmpty);

    els.musicList.classList.toggle("hidden", tracks.length === 0);
    if (!tracks.length) return;

    const prevScrollTop = els.musicList.scrollTop;
    els.musicList.innerHTML = "";
    tracks.forEach((song) => {
      const isCurrent = state.currentSong && state.currentSong.id === song.id;
      const card = document.createElement("div");
      card.className = `list-card${isCurrent ? " active" : ""}`;
      card.innerHTML = `
        <img class="cover-art small" alt="" />
        <div class="list-card-meta">
          <div class="list-card-title">${escapeHtml(song.title)}</div>
          <div class="list-card-sub">
            ${song.isLiveStream ? `<span class="pill-tag">LIVE</span>` : ""}
            ${escapeHtml(song.artist)}${song.genre && !song.isLiveStream ? ` • ${escapeHtml(song.genre)}` : ""}
          </div>
        </div>
        <span class="duration-label">${isCurrent && state.isPlaying ? "Playing" : (song.isLiveStream ? "Radio" : formatDuration(song.durationMs))}</span>
      `;
      setCoverImage(card.querySelector("img"), song.coverUrl);
      card.addEventListener("click", () => playSong(song, tracks));
      els.musicList.appendChild(card);
    });

    const footer = document.createElement("div");
    footer.className = "list-footer";
    if (state.music.isLoadingMore) {
      footer.innerHTML = `<div class="load-more-status"><div class="spinner small"></div><span>Loading more songs…</span></div>`;
    } else if (state.music.hasMore) {
      const moreBtn = document.createElement("button");
      moreBtn.className = "btn-secondary";
      moreBtn.textContent = "Load More Songs";
      moreBtn.addEventListener("click", () => fetchLiveMusic({ append: true }));
      footer.appendChild(moreBtn);
    }

    const attr = document.createElement("div");
    attr.className = "attribution";
    attr.textContent =
      state.music.category === "Indian Radio"
        ? `Showing ${tracks.length} Indian radio streams via Radio Browser`
        : `Showing ${tracks.length} tracks • Powered by Audius`;
    footer.appendChild(attr);
    els.musicList.appendChild(footer);

    els.musicList.scrollTop = prevScrollTop;
  }

  function renderTracksView() {
    const q = state.searchQuery.trim().toLowerCase();
    const list = q
      ? state.tracks.filter(
          (t) =>
            t.title.toLowerCase().includes(q) ||
            t.artist.toLowerCase().includes(q) ||
            t.album.toLowerCase().includes(q)
        )
      : state.tracks;

    if (!list.length) {
      els.tracksEmpty.classList.remove("hidden");
      els.tracksList.classList.add("hidden");
      return;
    }

    els.tracksEmpty.classList.add("hidden");
    els.tracksList.classList.remove("hidden");
    els.tracksList.innerHTML = "";

    list.forEach((song) => {
      const isCurrent = state.currentSong && state.currentSong.id === song.id;
      const saved = state.savedPositions[song.id] || 0;
      const card = document.createElement("div");
      card.className = `list-card${isCurrent ? " active" : ""}`;
      card.innerHTML = `
        <img class="cover-art small" alt="" />
        <div class="list-card-meta">
          <div class="list-card-title">${escapeHtml(song.title)}</div>
          <div class="list-card-sub">
            ${escapeHtml(song.artist)} • ${escapeHtml(song.album)}
            ${saved > 3000 && (!song.durationMs || saved < song.durationMs - 3000)
              ? `<span style="color:var(--secondary);font-weight:700;"> • Resume ${formatDuration(saved)}</span>`
              : ""}
          </div>
        </div>
        <span class="duration-label">${isCurrent && state.isPlaying ? "Playing" : formatDuration(song.durationMs)}</span>
        <button class="icon-btn muted add-pl-btn" title="Add to playlist" aria-label="Add to playlist">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M11 12H3M16 6H3M16 18H3M18 9v6M21 12h-6"/></svg>
        </button>
        <button class="icon-btn muted rm-track-btn" title="Remove track" aria-label="Remove track">
          <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
        </button>
      `;
      setCoverImage(card.querySelector("img"), song.coverUrl);
      card.addEventListener("click", () => playSong(song, list));
      card.querySelector(".add-pl-btn").addEventListener("click", (e) => {
        e.stopPropagation();
        openAddToPlaylistModal(song);
      });
      card.querySelector(".rm-track-btn").addEventListener("click", (e) => {
        e.stopPropagation();
        removeLocalTrack(song.id);
      });
      els.tracksList.appendChild(card);
    });
  }

  function renderPlaylistsView() {
    if (!state.playlists.length) {
      els.playlistsEmpty.classList.remove("hidden");
      els.playlistsList.classList.add("hidden");
      return;
    }

    els.playlistsEmpty.classList.add("hidden");
    els.playlistsList.classList.remove("hidden");
    els.playlistsList.innerHTML = "";

    const trackMap = new Map(state.tracks.map((t) => [t.id, t]));
    state.playlists.forEach((pl) => {
      const plTracks = pl.songIds.map((id) => trackMap.get(id)).filter(Boolean);
      const totalMs = plTracks.reduce((acc, s) => acc + (s.durationMs || 0), 0);
      const card = document.createElement("div");
      card.className = "list-card";
      card.innerHTML = `
        <div style="width:44px;height:44px;border-radius:10px;background:var(--secondary-bg);color:var(--secondary);display:flex;align-items:center;justify-content:center;flex-shrink:0;">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15V6M18.5 18a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5ZM12 12H3M16 6H3M12 18H3"/></svg>
        </div>
        <div class="list-card-meta">
          <div class="list-card-title">${escapeHtml(pl.name)}</div>
          <div class="list-card-sub">${plTracks.length} tracks • ${formatDuration(totalMs)}</div>
        </div>
        <button class="icon-btn play-pl-btn" title="Play playlist" style="color:var(--accent);">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
        </button>
        <button class="icon-btn del-pl-btn" title="Delete playlist" style="color:var(--accent);">
          <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
        </button>
      `;
      card.addEventListener("click", () => openPlaylistDetailModal(pl));
      card.querySelector(".play-pl-btn").addEventListener("click", (e) => {
        e.stopPropagation();
        if (plTracks.length) playSong(plTracks[0], plTracks);
      });
      card.querySelector(".del-pl-btn").addEventListener("click", (e) => {
        e.stopPropagation();
        state.playlists = state.playlists.filter((p) => p.id !== pl.id);
        writeJsonStorage(STORAGE.PLAYLISTS, state.playlists);
        renderHeaderCount();
        renderPlaylistsView();
      });
      els.playlistsList.appendChild(card);
    });
  }

  function renderBooksView() {
    els.booksCategories.innerHTML = "";
    CATEGORIES.forEach((cat) => {
      const btn = document.createElement("button");
      btn.className = `chip${state.explore.category === cat ? " active" : ""}`;
      const dlCount = state.explore.downloadedBooks.length;
      btn.textContent = cat === "Downloaded" && dlCount > 0 ? `Downloaded (${dlCount})` : cat;
      btn.addEventListener("click", () => {
        state.explore.category = cat;
        fetchExploreBooks();
      });
      els.booksCategories.appendChild(btn);
    });

    let displayed = state.explore.books;
    if (state.explore.category === "Downloaded") {
      const q = state.explore.searchQuery.trim().toLowerCase();
      displayed = q
        ? state.explore.downloadedBooks.filter(
            (b) => b.title.toLowerCase().includes(q) || b.author.toLowerCase().includes(q)
          )
        : state.explore.downloadedBooks;
    }

    const offlineMap = new Map(state.explore.downloadedBooks.map((b) => [b.id, b]));

    els.booksBanner.classList.toggle("hidden", !(state.explore.error && displayed.length > 0));
    if (state.explore.error && displayed.length > 0) {
      els.booksBannerText.textContent = state.explore.error;
    }

    els.booksLoading.classList.toggle("hidden", !(state.explore.isLoading && displayed.length === 0));
    els.booksErrorBox.classList.toggle("hidden", !(state.explore.error && displayed.length === 0 && !state.explore.isLoading));
    if (state.explore.error && displayed.length === 0) {
      els.booksErrorMsg.textContent = state.explore.error;
      els.booksViewDownloadedBtn.classList.toggle("hidden", state.explore.downloadedBooks.length === 0);
    }

    const isEmpty = !state.explore.isLoading && !state.explore.error && displayed.length === 0;
    els.booksEmptyBox.classList.toggle("hidden", !isEmpty);
    if (isEmpty) {
      els.booksEmptyMsg.textContent =
        state.explore.category === "Downloaded"
          ? "Open any free book in Popular and download chapters for offline listening."
          : "Try another title, author, or category.";
    }

    els.booksList.classList.toggle("hidden", displayed.length === 0);
    if (!displayed.length) return;

    els.booksList.innerHTML = "";
    displayed.forEach((book) => {
      const offlineBook = offlineMap.get(book.id);
      const offlineCount = offlineBook ? offlineBook.chapters.length : 0;
      const card = document.createElement("div");
      card.className = "list-card";
      card.innerHTML = `
        <img class="cover-art book" alt="" />
        <div class="list-card-meta">
          <div class="list-card-title">${escapeHtml(book.title)}</div>
          <div class="list-card-sub">${escapeHtml(book.author)}</div>
          <div style="margin-top:4px;font-size:0.75rem;color:var(--text-secondary);">
            ${offlineCount > 0 ? `<span class="pill-tag">Offline • ${offlineCount} ch</span>` : ""}
            ${book.downloads > 0 ? `${formatPlays(book.downloads)} plays` : ""}
          </div>
        </div>
        <div style="width:34px;height:34px;border-radius:9px;background:var(--secondary-bg);color:var(--secondary);display:flex;align-items:center;justify-content:center;flex-shrink:0;">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
        </div>
      `;
      setCoverImage(card.querySelector("img"), book.coverUrl);
      card.addEventListener("click", () => openBookModal(book));
      els.booksList.appendChild(card);
    });

    const attr = document.createElement("div");
    attr.className = "attribution";
    attr.textContent = "Free public-domain audiobooks powered by LibriVox & Internet Archive";
    els.booksList.appendChild(attr);
  }

  // --- Modals ---
  function openModal(html) {
    els.modalCard.innerHTML = html;
    els.modalBackdrop.classList.remove("hidden");
  }

  function closeModal() {
    els.modalBackdrop.classList.add("hidden");
    els.modalCard.innerHTML = "";
    state.explore.selectedBook = null;
  }

  els.modalBackdrop.addEventListener("click", (e) => {
    if (e.target === els.modalBackdrop) closeModal();
  });

  function openSpeedModal() {
    openModal(`
      <div class="modal-header">
        <h3 class="modal-title">Playback Speed</h3>
      </div>
      <div class="modal-body">
        <div class="stat-box">
          <div id="speedStatValue" class="stat-value">${formatSpeedLabel(state.playbackSpeed)}</div>
        </div>
        <div class="preset-wrap">
          ${SPEED_STEPS.map(
            (s) =>
              `<button class="preset-btn${Math.abs(s - state.playbackSpeed) < 0.01 ? " active" : ""}" data-speed="${s}">${formatSpeedLabel(s)}</button>`
          ).join("")}
        </div>
        <div style="display:flex;justify-content:space-between;font-size:0.8rem;color:var(--text-secondary);margin-top:6px;">
          <span>Step (0.5x)</span><span>0.5x – 3x</span>
        </div>
        <input id="speedSliderInput" type="range" class="range-slider" min="0.5" max="3" step="0.5" value="${state.playbackSpeed}" />
      </div>
      <div class="modal-footer">
        <button id="speedResetBtn" class="btn-text">Reset (1x)</button>
        <button id="speedDoneBtn" class="btn-primary">Done</button>
      </div>
    `);

    const syncModal = () => {
      $("speedStatValue").textContent = formatSpeedLabel(state.playbackSpeed);
      $("speedSliderInput").value = String(state.playbackSpeed);
      els.modalCard.querySelectorAll("[data-speed]").forEach((btn) => {
        btn.classList.toggle("active", Math.abs(Number(btn.dataset.speed) - state.playbackSpeed) < 0.01);
      });
    };

    els.modalCard.querySelectorAll("[data-speed]").forEach((btn) => {
      btn.addEventListener("click", () => {
        setSpeed(Number(btn.dataset.speed));
        syncModal();
      });
    });
    $("speedSliderInput").addEventListener("input", (e) => {
      setSpeed(Number(e.target.value));
      syncModal();
    });
    $("speedResetBtn").addEventListener("click", () => {
      setSpeed(1.0);
      syncModal();
    });
    $("speedDoneBtn").addEventListener("click", closeModal);
  }

  function updateTimerModal() {
    const valEl = $("timerStatValue");
    if (valEl && state.sleepTimer.active) {
      valEl.textContent = state.sleepTimer.endOfTrack
        ? "Stops at end of track"
        : formatTimer(state.sleepTimer.remainingSec);
    }
  }

  function openTimerModal() {
    if (state.sleepTimer.active) {
      openModal(`
        <div class="modal-header"><h3 class="modal-title">Sleep Timer</h3></div>
        <div class="modal-body">
          <div class="stat-box">
            <div id="timerStatValue" class="stat-value">${state.sleepTimer.endOfTrack ? "Stops at end of track" : formatTimer(state.sleepTimer.remainingSec)}</div>
            <div style="font-size:0.8rem;color:var(--text-secondary);margin-top:4px;">Audio will pause automatically</div>
          </div>
          ${
            state.sleepTimer.endOfTrack
              ? ""
              : `<div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
                  <button id="add5Btn" class="btn-secondary">+5 min</button>
                  <button id="add15Btn" class="btn-secondary">+15 min</button>
                </div>`
          }
        </div>
        <div class="modal-footer">
          <button id="turnOffTimerBtn" class="btn-text">Turn Off Timer</button>
          <button id="closeTimerBtn" class="btn-secondary">Close</button>
        </div>
      `);
      if ($("add5Btn")) $("add5Btn").addEventListener("click", () => { addSleepTimerMinutes(5); updateTimerModal(); });
      if ($("add15Btn")) $("add15Btn").addEventListener("click", () => { addSleepTimerMinutes(15); updateTimerModal(); });
      $("turnOffTimerBtn").addEventListener("click", () => { stopSleepTimer(); closeModal(); });
      $("closeTimerBtn").addEventListener("click", closeModal);
      return;
    }

    let selectedMins = 30;
    openModal(`
      <div class="modal-header"><h3 class="modal-title">Sleep Timer</h3></div>
      <div class="modal-body">
        <div class="preset-wrap">
          ${[15, 30, 45, 60].map((m) => `<button class="preset-btn${m === 30 ? " active" : ""}" data-mins="${m}">${m}m</button>`).join("")}
        </div>
        <button id="endTrackBtn" class="btn-secondary" style="justify-content:flex-start;">End of current track</button>
        <div style="display:flex;justify-content:space-between;font-size:0.82rem;margin-top:6px;">
          <span style="color:var(--text-secondary);">Custom Duration</span>
          <strong id="customMinsLabel" style="color:var(--accent);">30 minutes</strong>
        </div>
        <input id="timerSlider" type="range" class="range-slider" min="5" max="120" step="5" value="30" />
      </div>
      <div class="modal-footer">
        <button id="cancelTimerBtn" class="btn-text" style="color:var(--text-secondary);">Cancel</button>
        <button id="startTimerBtn" class="btn-primary">Start Timer</button>
      </div>
    `);

    const sync = () => {
      $("customMinsLabel").textContent = `${selectedMins} minutes`;
      $("timerSlider").value = String(selectedMins);
      els.modalCard.querySelectorAll("[data-mins]").forEach((b) => {
        b.classList.toggle("active", Number(b.dataset.mins) === selectedMins);
      });
    };
    els.modalCard.querySelectorAll("[data-mins]").forEach((b) => {
      b.addEventListener("click", () => { selectedMins = Number(b.dataset.mins); sync(); });
    });
    $("timerSlider").addEventListener("input", (e) => { selectedMins = Number(e.target.value); sync(); });
    $("endTrackBtn").addEventListener("click", () => { startEndOfTrackTimer(); closeModal(); });
    $("cancelTimerBtn").addEventListener("click", closeModal);
    $("startTimerBtn").addEventListener("click", () => { startSleepTimer(selectedMins); closeModal(); });
  }

  function openQueueModal() {
    openModal(`
      <div class="modal-header">
        <div>
          <h3 class="modal-title">Current Queue</h3>
          <div class="modal-subtitle">${state.queue.length} tracks in queue</div>
        </div>
      </div>
      <div id="queueModalBody" class="modal-body" style="max-height:340px;"></div>
      <div class="modal-footer"><button id="closeQueueBtn" class="btn-primary">Close</button></div>
    `);
    const body = $("queueModalBody");
    if (!state.queue.length) {
      body.innerHTML = `<p style="text-align:center;color:var(--text-secondary);">Queue is empty</p>`;
    } else {
      state.queue.forEach((song) => {
        const isCurrent = state.currentSong && state.currentSong.id === song.id;
        const row = document.createElement("div");
        row.className = `list-card${isCurrent ? " active" : ""}`;
        row.innerHTML = `
          <div class="list-card-meta">
            <div class="list-card-title">${escapeHtml(song.title)}</div>
            <div class="list-card-sub">${escapeHtml(song.artist)}</div>
          </div>
          <span class="duration-label">${formatDuration(song.durationMs)}</span>
        `;
        row.addEventListener("click", () => { playSong(song, state.queue); closeModal(); });
        body.appendChild(row);
      });
    }
    $("closeQueueBtn").addEventListener("click", closeModal);
  }

  function openCreatePlaylistModal(onCreated) {
    openModal(`
      <div class="modal-header"><h3 class="modal-title">New Playlist</h3></div>
      <div class="modal-body">
        <input id="plNameInput" type="text" class="text-input" placeholder="Playlist name (e.g. Chill, Study, Audiobook)" />
      </div>
      <div class="modal-footer">
        <button id="cancelPlBtn" class="btn-text" style="color:var(--text-secondary);">Cancel</button>
        <button id="createPlBtn" class="btn-primary">Create</button>
      </div>
    `);
    const input = $("plNameInput");
    input.focus();
    const submit = () => {
      const name = input.value.trim();
      if (!name) return;
      const created = { id: `pl_${Date.now()}`, name, songIds: [] };
      state.playlists.push(created);
      writeJsonStorage(STORAGE.PLAYLISTS, state.playlists);
      renderHeaderCount();
      renderActiveView();
      if (onCreated) onCreated(created);
      else closeModal();
    };
    $("cancelPlBtn").addEventListener("click", closeModal);
    $("createPlBtn").addEventListener("click", submit);
    input.addEventListener("keydown", (e) => { if (e.key === "Enter") submit(); });
  }

  function openAddToPlaylistModal(song) {
    openModal(`
      <div class="modal-header">
        <div>
          <h3 class="modal-title">Add to Playlist</h3>
          <div class="modal-subtitle">${escapeHtml(song.title)}</div>
        </div>
      </div>
      <div class="modal-body">
        <button id="createAndAddBtn" class="btn-secondary">+ Create New Playlist</button>
        <div id="addPlList" style="display:flex;flex-direction:column;gap:6px;max-height:240px;overflow-y:auto;"></div>
      </div>
      <div class="modal-footer"><button id="doneAddPlBtn" class="btn-secondary">Done</button></div>
    `);
    const listEl = $("addPlList");
    if (!state.playlists.length) {
      listEl.innerHTML = `<p style="text-align:center;color:var(--text-secondary);font-size:0.85rem;">No playlists found</p>`;
    } else {
      state.playlists.forEach((pl) => {
        const added = pl.songIds.includes(song.id);
        const row = document.createElement("div");
        row.className = "list-card";
        row.innerHTML = `
          <div class="list-card-meta">
            <div class="list-card-title">${escapeHtml(pl.name)}</div>
            <div class="list-card-sub">${pl.songIds.length} tracks</div>
          </div>
          ${added ? `<span class="pill-tag">Added</span>` : ""}
        `;
        row.addEventListener("click", () => {
          if (!added) {
            pl.songIds.push(song.id);
            writeJsonStorage(STORAGE.PLAYLISTS, state.playlists);
            openAddToPlaylistModal(song);
          }
        });
        listEl.appendChild(row);
      });
    }
    $("createAndAddBtn").addEventListener("click", () => {
      openCreatePlaylistModal((created) => {
        created.songIds.push(song.id);
        writeJsonStorage(STORAGE.PLAYLISTS, state.playlists);
        closeModal();
      });
    });
    $("doneAddPlBtn").addEventListener("click", closeModal);
  }

  function openPlaylistDetailModal(pl) {
    const trackMap = new Map(state.tracks.map((t) => [t.id, t]));
    const plSongs = pl.songIds.map((id) => trackMap.get(id)).filter(Boolean);
    const totalMs = plSongs.reduce((acc, s) => acc + (s.durationMs || 0), 0);

    openModal(`
      <div class="modal-header">
        <div>
          <h3 class="modal-title">${escapeHtml(pl.name)}</h3>
          <div class="modal-subtitle">${plSongs.length} tracks • ${formatDuration(totalMs)}</div>
        </div>
      </div>
      <div class="modal-body">
        ${plSongs.length ? `<button id="playAllPlBtn" class="btn-primary">Play All</button>` : ""}
        <div id="plDetailList" style="display:flex;flex-direction:column;gap:6px;max-height:280px;overflow-y:auto;"></div>
      </div>
      <div class="modal-footer"><button id="closePlDetailBtn" class="btn-secondary">Close</button></div>
    `);

    const listEl = $("plDetailList");
    if (!plSongs.length) {
      listEl.innerHTML = `<p style="text-align:center;color:var(--text-secondary);font-size:0.85rem;">This playlist is empty. Add tracks from the Tracks tab.</p>`;
    } else {
      $("playAllPlBtn").addEventListener("click", () => playSong(plSongs[0], plSongs));
      plSongs.forEach((song) => {
        const row = document.createElement("div");
        row.className = "list-card";
        row.innerHTML = `
          <div class="list-card-meta">
            <div class="list-card-title">${escapeHtml(song.title)}</div>
            <div class="list-card-sub">${escapeHtml(song.artist)} • ${formatDuration(song.durationMs)}</div>
          </div>
          <button class="icon-btn muted rm-from-pl" title="Remove">&times;</button>
        `;
        row.addEventListener("click", () => playSong(song, plSongs));
        row.querySelector(".rm-from-pl").addEventListener("click", (e) => {
          e.stopPropagation();
          pl.songIds = pl.songIds.filter((id) => id !== song.id);
          writeJsonStorage(STORAGE.PLAYLISTS, state.playlists);
          openPlaylistDetailModal(pl);
          renderPlaylistsView();
        });
        listEl.appendChild(row);
      });
    }
    $("closePlDetailBtn").addEventListener("click", closeModal);
  }

  function renderBookDetailModal() {
    const book = state.explore.selectedBook;
    if (!book) return;
    const chapters = book.chapters || [];

    openModal(`
      <div class="modal-header">
        <div class="modal-title-wrap">
          <img id="modalBookCover" class="cover-art book" alt="" />
          <div style="min-width:0;">
            <h3 class="modal-title" style="font-size:1rem;">${escapeHtml(book.title)}</h3>
            <div class="modal-subtitle">${escapeHtml(book.author)}</div>
          </div>
        </div>
      </div>
      <div class="modal-body">
        ${book.description ? `<p style="margin:0;font-size:0.82rem;color:var(--text-secondary);display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden;">${escapeHtml(book.description)}</p>` : ""}
        ${chapters.length ? `<button id="playBookFirstBtn" class="btn-primary">Play Book (${chapters.length} chapters)</button>` : ""}
        ${state.explore.downloadError ? `<div class="banner"><span>${escapeHtml(state.explore.downloadError)}</span><button id="dismissDlErrBtn" class="btn-text">&times;</button></div>` : ""}
        <div id="bookChaptersBody" style="display:flex;flex-direction:column;gap:6px;max-height:290px;overflow-y:auto;"></div>
      </div>
      <div class="modal-footer"><button id="closeBookModalBtn" class="btn-secondary">Close</button></div>
    `);

    setCoverImage($("modalBookCover"), book.coverUrl);
    if ($("dismissDlErrBtn")) {
      $("dismissDlErrBtn").addEventListener("click", () => {
        state.explore.downloadError = null;
        renderBookDetailModal();
      });
    }
    if ($("playBookFirstBtn")) {
      $("playBookFirstBtn").addEventListener("click", () => playSong(chapters[0], chapters));
    }

    const body = $("bookChaptersBody");
    if (state.explore.isLoadingChapters) {
      body.innerHTML = `<div class="empty-box" style="padding:24px 0;"><div class="spinner"></div><p>Loading chapters…</p></div>`;
    } else if (state.explore.chaptersError) {
      body.innerHTML = `<div class="empty-box" style="padding:16px 0;"><p>${escapeHtml(state.explore.chaptersError)}</p><button id="retryChaptersBtn" class="btn-text">Retry</button></div>`;
      $("retryChaptersBtn").addEventListener("click", () => openBookModal(book));
    } else if (!chapters.length) {
      body.innerHTML = `<p style="text-align:center;color:var(--text-secondary);font-size:0.84rem;">No playable MP3 chapters found.</p>`;
    } else {
      chapters.forEach((ch) => {
        const isCurrent = state.currentSong && state.currentSong.id === ch.id;
        const saved = state.savedPositions[ch.id] || 0;
        const isDownloaded = state.explore.downloadedChapterIds.has(ch.id);
        const dlProgress = state.explore.downloadingIds.get(ch.id);
        const isDownloading = dlProgress !== undefined;

        const row = document.createElement("div");
        row.className = `list-card${isCurrent ? " active" : ""}`;
        row.innerHTML = `
          <div class="list-card-meta">
            <div class="list-card-title" style="font-size:0.86rem;">${escapeHtml(ch.title)}</div>
            <div class="list-card-sub" style="font-size:0.74rem;">
              ${ch.durationMs ? formatDuration(ch.durationMs) : ""}
              ${saved > 3000 ? `<span style="color:var(--secondary);font-weight:700;"> • Resume ${formatDuration(saved)}</span>` : ""}
              ${isDownloaded ? `<span style="color:var(--secondary);font-weight:700;"> • Offline</span>` : ""}
            </div>
          </div>
          <div class="dl-action-slot"></div>
        `;
        row.addEventListener("click", () => playSong(ch, chapters));

        const slot = row.querySelector(".dl-action-slot");
        if (isDownloading) {
          slot.innerHTML = `<span data-dl-progress="${ch.id}" style="font-size:0.75rem;font-weight:700;color:var(--accent);">${Math.round(dlProgress * 100)}%</span>`;
        } else if (isDownloaded) {
          const delBtn = document.createElement("button");
          delBtn.className = "icon-btn muted";
          delBtn.title = "Remove offline download";
          delBtn.innerHTML = `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>`;
          delBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            deleteDownloadedChapter(book, ch);
          });
          slot.appendChild(delBtn);
        } else {
          const dlBtn = document.createElement("button");
          dlBtn.className = "icon-btn";
          dlBtn.style.color = "var(--accent)";
          dlBtn.title = "Download chapter for offline listening";
          dlBtn.innerHTML = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>`;
          dlBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            downloadChapter(book, ch);
          });
          slot.appendChild(dlBtn);
        }
        body.appendChild(row);
      });
    }

    $("closeBookModalBtn").addEventListener("click", closeModal);
  }

  function openAboutModal() {
    openModal(`
      <div class="modal-header">
        <div>
          <h3 class="modal-title">About &amp; Privacy</h3>
          <div class="modal-subtitle">Musix Web (v1.0.1)</div>
        </div>
      </div>
      <div class="modal-body" style="font-size:0.85rem;color:var(--text-secondary);">
        <strong style="color:var(--text);">Local-First &amp; Private</strong>
        <p style="margin:0;">Musix has no ads, no analytics, and no user accounts. Imported audio files, bookmarks, playlists, and downloaded audiobook chapters stay locally in your browser.</p>
        <strong style="color:var(--text);margin-top:6px;">iPhone / Android Install Tip</strong>
        <p style="margin:0;">On iPhone Safari, tap <strong>Share → Add to Home Screen</strong> to use Musix like a full-screen app. Or download the native Android APK below.</p>
      </div>
      <div class="modal-footer" style="flex-wrap:wrap;">
        <a href="./privacy-policy.html" class="btn-text" style="text-decoration:none;">Privacy Policy</a>
        <a href="https://github.com/jsohan07/musix/releases/latest/download/app-release.apk" class="btn-secondary" style="text-decoration:none;">Android APK</a>
        <button id="closeAboutBtn" class="btn-primary">Close</button>
      </div>
    `);
    $("closeAboutBtn").addEventListener("click", closeModal);
  }

  // --- Event Wiring ---
  els.themeBtn.addEventListener("click", toggleTheme);
  els.aboutBtn.addEventListener("click", openAboutModal);
  els.addFilesBtn.addEventListener("click", () => els.fileInput.click());
  els.emptyAddBtn.addEventListener("click", () => els.fileInput.click());
  els.fileInput.addEventListener("change", (e) => {
    importAudioFiles(e.target.files);
    e.target.value = "";
  });

  // Drag-and-drop local audio files onto the app
  document.addEventListener("dragover", (e) => e.preventDefault());
  document.addEventListener("drop", (e) => {
    e.preventDefault();
    if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length) {
      importAudioFiles(e.dataTransfer.files);
    }
  });

  let booksDebounceId = null;
  let musicDebounceId = null;
  els.searchInput.addEventListener("input", (e) => {
    const val = e.target.value;
    els.clearSearchBtn.classList.toggle("hidden", !val);
    if (state.activeTab === "books") {
      state.explore.searchQuery = val;
      clearTimeout(booksDebounceId);
      if (state.explore.category !== "Downloaded") {
        booksDebounceId = setTimeout(fetchExploreBooks, 400);
      } else {
        renderBooksView();
      }
    } else if (state.activeTab === "tracks" && state.tracksMode === "live") {
      state.music.searchQuery = val;
      clearTimeout(musicDebounceId);
      musicDebounceId = setTimeout(fetchLiveMusic, 400);
    } else {
      state.searchQuery = val;
      renderActiveView();
    }
  });

  els.clearSearchBtn.addEventListener("click", () => {
    els.searchInput.value = "";
    els.clearSearchBtn.classList.add("hidden");
    els.searchInput.blur();
    if (state.activeTab === "books") {
      state.explore.searchQuery = "";
      fetchExploreBooks();
    } else if (state.activeTab === "tracks" && state.tracksMode === "live") {
      state.music.searchQuery = "";
      fetchLiveMusic();
    } else {
      state.searchQuery = "";
      renderActiveView();
    }
  });

  els.searchInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") els.searchInput.blur();
  });

  els.seekSlider.addEventListener("input", () => {
    state.isSeeking = true;
    renderTimeUI();
  });
  els.seekSlider.addEventListener("change", () => {
    state.isSeeking = false;
    seekToMs(Number(els.seekSlider.value));
  });

  els.playPauseBtn.addEventListener("click", togglePlayPause);
  els.compactPlayBtn.addEventListener("click", togglePlayPause);
  els.prevBtn.addEventListener("click", skipPrev);
  els.nextBtn.addEventListener("click", () => skipNext(false));
  els.compactNextBtn.addEventListener("click", () => skipNext(false));
  els.rew30Btn.addEventListener("click", () => seekBy(-30_000));
  els.fwd30Btn.addEventListener("click", () => seekBy(30_000));

  els.shuffleBtn.addEventListener("click", () => {
    state.shuffle = !state.shuffle;
    renderPlayer();
  });
  els.repeatBtn.addEventListener("click", () => {
    const modes = ["off", "all", "one"];
    state.repeatMode = modes[(modes.indexOf(state.repeatMode) + 1) % modes.length];
    renderPlayer();
  });

  els.queueBtn.addEventListener("click", openQueueModal);
  els.speedBtn.addEventListener("click", openSpeedModal);
  els.timerBtn.addEventListener("click", openTimerModal);
  els.expandPlayerBtn.addEventListener("click", (e) => {
    e.stopPropagation();
    state.isLibraryExpanded = false;
    renderPlayer();
  });
  els.compactBar.addEventListener("click", () => {
    state.isLibraryExpanded = false;
    renderPlayer();
  });

  els.playbackRetryBtn.addEventListener("click", togglePlayPause);
  els.playbackDismissBtn.addEventListener("click", () => {
    state.playbackError = null;
    renderPlayer();
  });

  // Draggable grip / tap toggle
  els.dragGrip.addEventListener("click", () => {
    state.isLibraryExpanded = !state.isLibraryExpanded;
    renderPlayer();
  });
  let touchStartY = null;
  els.gripHeader.addEventListener("touchstart", (e) => {
    touchStartY = e.touches[0].clientY;
  }, { passive: true });
  els.gripHeader.addEventListener("touchmove", (e) => {
    if (touchStartY === null) return;
    const dy = e.touches[0].clientY - touchStartY;
    if (dy < -28) {
      state.isLibraryExpanded = true;
      renderPlayer();
      touchStartY = null;
    } else if (dy > 28) {
      state.isLibraryExpanded = false;
      renderPlayer();
      touchStartY = null;
    }
  }, { passive: true });

  function syncSearchForView() {
    if (state.activeTab === "books") {
      els.searchInput.value = state.explore.searchQuery;
    } else if (state.activeTab === "tracks" && state.tracksMode === "live") {
      els.searchInput.value = state.music.searchQuery;
    } else {
      els.searchInput.value = state.searchQuery;
    }
    els.clearSearchBtn.classList.toggle("hidden", !els.searchInput.value);
  }

  function switchTab(tab) {
    state.activeTab = tab;
    state.isLibraryExpanded = tab === "books" || (tab === "tracks" && state.tracksMode === "live");
    syncSearchForView();
    renderPlayer();
    renderActiveView();
    if (tab === "books" && !state.explore.books.length && !state.explore.isLoading) {
      fetchExploreBooks();
    } else if (tab === "tracks" && state.tracksMode === "live" && !state.music.tracks.length && !state.music.isLoading) {
      fetchLiveMusic();
    }
  }

  function switchTracksMode(mode) {
    if (state.tracksMode === mode && state.activeTab === "tracks") return;
    state.activeTab = "tracks";
    state.tracksMode = mode;
    state.isLibraryExpanded = mode === "live";
    syncSearchForView();
    renderPlayer();
    renderActiveView();
    if (mode === "live" && !state.music.tracks.length && !state.music.isLoading) {
      fetchLiveMusic();
    }
  }

  els.tabTracks.addEventListener("click", () => switchTab("tracks"));
  els.tabPlaylists.addEventListener("click", () => switchTab("playlists"));
  els.tabBooks.addEventListener("click", () => switchTab("books"));

  els.modeLocalBtn.addEventListener("click", () => switchTracksMode("local"));
  els.modeLiveBtn.addEventListener("click", () => switchTracksMode("live"));
  els.tracksSourceActionBtn.addEventListener("click", () => {
    if (state.tracksMode === "live") {
      fetchLiveMusic();
    } else {
      els.fileInput.click();
    }
  });

  els.newPlaylistBtn.addEventListener("click", () => openCreatePlaylistModal());
  els.emptyNewPlaylistBtn.addEventListener("click", () => openCreatePlaylistModal());

  els.musicRetryBtn.addEventListener("click", () => fetchLiveMusic({ append: Boolean(state.music.tracks.length && state.music.hasMore) }));
  els.musicErrorRetryBtn.addEventListener("click", () => fetchLiveMusic({ append: false }));
  els.musicDismissBtn.addEventListener("click", () => {
    state.music.error = null;
    renderMusicView();
  });
  els.musicList.addEventListener("scroll", () => {
    if (state.activeTab !== "tracks" || state.tracksMode !== "live") return;
    if (state.music.isLoading || state.music.isLoadingMore || !state.music.hasMore || state.music.error) return;
    const { scrollTop, clientHeight, scrollHeight } = els.musicList;
    if (scrollTop + clientHeight >= scrollHeight - 160) {
      fetchLiveMusic({ append: true });
    }
  }, { passive: true });

  els.booksRetryBtn.addEventListener("click", fetchExploreBooks);
  els.booksErrorRetryBtn.addEventListener("click", fetchExploreBooks);
  els.booksDismissBtn.addEventListener("click", () => {
    state.explore.error = null;
    renderBooksView();
  });
  els.booksViewDownloadedBtn.addEventListener("click", () => {
    state.explore.category = "Downloaded";
    fetchExploreBooks();
  });

  // Register PWA Service Worker
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    });
  }

  // Boot
  applyTheme();
  renderHeaderCount();
  renderPlayer();
  renderActiveView();
  refreshDownloadedBooks().then(loadLocalTracks);
})();
