(() => {
  "use strict";

  const STORAGE_KEY = "mirror_split_pwa_v1";

  const WORLD_THEMES = [
    {
      name: "Daylight Minimal",
      leftBgTop: "#F8FAFC",
      leftBgBottom: "#E0F2FE",
      rightBgTop: "#1E293B",
      rightBgBottom: "#0F172A",
      divider: "#38BDF8",
      leftOrb: "#0284C7",
      leftGlow: "#38BDF8",
      rightOrb: "#F8FAFC",
      rightGlow: "#7DD3FC",
      leftHazard: "#0F172A",
      leftHazardEdge: "#334155",
      rightHazard: "#E2E8F0",
      rightHazardEdge: "#94A3B8",
      gridLeft: "rgba(2, 132, 199, 0.08)",
      gridRight: "rgba(56, 189, 248, 0.08)",
      hudTint: "#38BDF8"
    },
    {
      name: "Golden Sunset",
      leftBgTop: "#FFF7ED",
      leftBgBottom: "#FED7AA",
      rightBgTop: "#3B0764",
      rightBgBottom: "#1E1B4B",
      divider: "#F97316",
      leftOrb: "#EA580C",
      leftGlow: "#FBBF24",
      rightOrb: "#FB7185",
      rightGlow: "#FDA4AF",
      leftHazard: "#4C1D95",
      leftHazardEdge: "#7C3AED",
      rightHazard: "#FDE68A",
      rightHazardEdge: "#F59E0B",
      gridLeft: "rgba(234, 88, 12, 0.10)",
      gridRight: "rgba(251, 191, 36, 0.10)",
      hudTint: "#FB923C"
    },
    {
      name: "Cyber Glass",
      leftBgTop: "#111827",
      leftBgBottom: "#082F49",
      rightBgTop: "#1E1B4B",
      rightBgBottom: "#4A044E",
      divider: "#22D3EE",
      leftOrb: "#22D3EE",
      leftGlow: "#67E8F9",
      rightOrb: "#F472B6",
      rightGlow: "#EC4899",
      leftHazard: "#EC4899",
      leftHazardEdge: "#F9A8D4",
      rightHazard: "#06B6D4",
      rightHazardEdge: "#A5F3FC",
      gridLeft: "rgba(34, 211, 238, 0.09)",
      gridRight: "rgba(236, 72, 153, 0.09)",
      hudTint: "#22D3EE"
    }
  ];

  const ORB_SHAPES = [
    { id: "circle", name: "Nova Orb", cost: 0 },
    { id: "diamond", name: "Prism Cut", cost: 120 },
    { id: "star", name: "Starburst", cost: 260 },
    { id: "hex", name: "Hex Core", cost: 420 }
  ];

  const TRAIL_STYLES = [
    { id: "glow", name: "Mist Trail", cost: 0, color: "#22D3EE" },
    { id: "sparks", name: "Ember Sparks", cost: 150, color: "#FBBF24" },
    { id: "prism", name: "Neon Prism", cost: 300, color: "#EC4899" },
    { id: "ribbon", name: "Twin Ribbon", cost: 480, color: "#10B981" }
  ];

  const POWER_UPS = {
    SHIELD: { label: "SHIELD", duration: 0, color: "#3B82F6" },
    SLOW_MO: { label: "SLOW-MO", duration: 4.0, color: "#06B6D4" },
    MAGNET: { label: "MAGNET", duration: 5.0, color: "#FBBF24" }
  };

  function getTodayDaily() {
    const now = new Date();
    const start = new Date(now.getFullYear(), 0, 0);
    const dayOfYear = Math.floor((now - start) / 86400000);
    const id = `${now.getFullYear()}-${dayOfYear}`;
    const idx = dayOfYear % 4;
    const pool = [
      { id, title: "Level Climber", desc: "Reach Level 5 today", type: "REACH_LEVEL", target: 5, reward: 90 },
      { id, title: "Edge Dancer", desc: "Trigger 5 Near-Misses", type: "NEAR_MISSES", target: 5, reward: 100 },
      { id, title: "Gold Rush", desc: "Collect 40 coins in one run", type: "COINS_IN_RUN", target: 40, reward: 120 },
      { id, title: "Close Calls", desc: "Trigger 8 Near-Misses", type: "NEAR_MISSES", target: 8, reward: 140 }
    ];
    return pool[idx];
  }

  function defaultProgress() {
    const daily = getTodayDaily();
    return {
      unlockedLevel: 1,
      highScore: 0,
      coins: 0,
      ownedShapes: ["circle"],
      equippedShape: "circle",
      ownedTrails: ["glow"],
      equippedTrail: "glow",
      soundEnabled: true,
      vibrationEnabled: true,
      completedRuns: 0,
      dailyId: daily.id,
      dailyProgress: 0,
      dailyClaimed: false
    };
  }

  function loadProgress() {
    const daily = getTodayDaily();
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultProgress();
      const parsed = JSON.parse(raw);
      const base = defaultProgress();
      const sameDay = parsed.dailyId === daily.id;
      return {
        ...base,
        ...parsed,
        unlockedLevel: Math.max(1, Number(parsed.unlockedLevel) || 1),
        highScore: Math.max(0, Number(parsed.highScore) || 0),
        coins: Math.max(0, Number(parsed.coins) || 0),
        ownedShapes: Array.isArray(parsed.ownedShapes) && parsed.ownedShapes.length ? parsed.ownedShapes : ["circle"],
        ownedTrails: Array.isArray(parsed.ownedTrails) && parsed.ownedTrails.length ? parsed.ownedTrails : ["glow"],
        completedRuns: Math.max(0, Number(parsed.completedRuns) || 0),
        dailyId: daily.id,
        dailyProgress: sameDay ? Math.max(0, Number(parsed.dailyProgress) || 0) : 0,
        dailyClaimed: sameDay ? Boolean(parsed.dailyClaimed) : false
      };
    } catch {
      return defaultProgress();
    }
  }

  function saveProgress(p) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(p));
    } catch {
      // Ignore quota errors gracefully
    }
  }

  // Synthesized Web Audio API SFX (zero external MP3s)
  const SoundFX = {
    ctx: null,
    enabled: true,
    pitchScale: 1.0,
    unlock() {
      if (!this.ctx && (window.AudioContext || window.webkitAudioContext)) {
        const AC = window.AudioContext || window.webkitAudioContext;
        this.ctx = new AC();
      }
      if (this.ctx && this.ctx.state === "suspended") {
        this.ctx.resume().catch(() => {});
      }
    },
    tone(startFreq, endFreq, duration, gain = 0.14, type = "sine", delay = 0) {
      if (!this.enabled) return;
      try {
        this.unlock();
        if (!this.ctx) return;
        const now = this.ctx.currentTime + delay;
        const osc = this.ctx.createOscillator();
        const amp = this.ctx.createGain();
        osc.type = type;
        osc.frequency.setValueAtTime(Math.max(40, startFreq * this.pitchScale), now);
        osc.frequency.exponentialRampToValueAtTime(Math.max(40, endFreq * this.pitchScale), now + duration);
        amp.gain.setValueAtTime(0.0001, now);
        amp.gain.linearRampToValueAtTime(gain, now + 0.008);
        amp.gain.exponentialRampToValueAtTime(0.0001, now + duration);
        osc.connect(amp);
        amp.connect(this.ctx.destination);
        osc.start(now);
        osc.stop(now + duration + 0.015);
      } catch {
        // Ignore audio errors
      }
    },
    button() { this.tone(520, 660, 0.05, 0.09, "triangle"); },
    swap() {
      this.tone(320, 760, 0.07, 0.12, "triangle");
      this.tone(520, 920, 0.06, 0.08, "sine", 0.04);
    },
    coin() {
      this.tone(880, 960, 0.045, 0.09, "sine");
      this.tone(1320, 1400, 0.08, 0.09, "sine", 0.04);
    },
    nearMiss(combo) {
      const b = Math.min(4, Math.max(0, combo - 1)) * 90;
      this.tone(620 + b, 840 + b, 0.06, 0.12, "triangle");
      this.tone(940 + b, 1180 + b, 0.09, 0.11, "sine", 0.05);
    },
    gatePass() { this.tone(740, 1110, 0.07, 0.09, "sine"); },
    powerUp(kind) {
      if (kind === "SHIELD") {
        this.tone(440, 660, 0.07, 0.12, "sine");
        this.tone(660, 880, 0.11, 0.13, "triangle", 0.06);
      } else if (kind === "SLOW_MO") {
        this.tone(760, 340, 0.18, 0.13, "sine");
        this.tone(340, 220, 0.12, 0.10, "triangle", 0.12);
      } else {
        this.tone(520, 780, 0.06, 0.12, "triangle");
        this.tone(780, 1040, 0.10, 0.12, "sine", 0.05);
      }
    },
    shieldBreak() {
      this.tone(540, 160, 0.16, 0.16, "sawtooth");
      this.tone(240, 110, 0.12, 0.12, "triangle", 0.05);
    },
    shatter() {
      this.tone(260, 55, 0.24, 0.2, "sawtooth");
      this.tone(130, 42, 0.2, 0.16, "square", 0.06);
    },
    levelClear() {
      this.tone(523.25, 523.25, 0.09, 0.12, "triangle", 0);
      this.tone(659.25, 659.25, 0.09, 0.12, "triangle", 0.08);
      this.tone(783.99, 783.99, 0.10, 0.13, "triangle", 0.16);
      this.tone(1046.5, 1080, 0.26, 0.15, "sine", 0.24);
    }
  };

  function vibrate(pattern) {
    if (!progress.vibrationEnabled || !navigator.vibrate) return;
    try { navigator.vibrate(pattern); } catch { /* noop */ }
  }

  // Balanced AdMob hooks exposed cleanly on window.AdManager
  window.AdManager = {
    shouldShowInterstitial(completedRuns) {
      return completedRuns > 0 && completedRuns % 5 === 0;
    },
    showPrompt({ title, subtitle, seconds = 2, onComplete }) {
      const modal = document.getElementById("adModal");
      const titleEl = document.getElementById("adModalTitle");
      const subEl = document.getElementById("adModalSub");
      const btn = document.getElementById("btnAdContinue");
      titleEl.textContent = title;
      subEl.textContent = subtitle;
      modal.classList.remove("hidden");
      let left = seconds;
      btn.disabled = true;
      btn.textContent = `Continue in ${left}s`;
      const timer = setInterval(() => {
        left -= 1;
        if (left <= 0) {
          clearInterval(timer);
          btn.disabled = false;
          btn.textContent = "Continue";
        } else {
          btn.textContent = `Continue in ${left}s`;
        }
      }, 1000);
      btn.onclick = () => {
        clearInterval(timer);
        modal.classList.add("hidden");
        if (typeof onComplete === "function") onComplete();
      };
    },
    showInterstitialIfDue(completedRuns, onDone) {
      if (this.shouldShowInterstitial(completedRuns)) {
        this.showPrompt({
          title: "Sponsor Break",
          subtitle: "AdMob interstitial hook (runs % 5 === 0)",
          seconds: 2,
          onComplete: onDone
        });
      } else if (typeof onDone === "function") {
        onDone();
      }
    },
    showRewardedRevive(onReward) {
      this.showPrompt({
        title: "Rewarded Revive",
        subtitle: "AdMob rewarded hook · Shield granted on finish",
        seconds: 2,
        onComplete: onReward
      });
    }
  };

  // Level generation (50+ escalating levels + Endless Rush)
  function specForLevel(level) {
    const lvl = Math.max(1, level);
    let themeIdx = 0;
    if (lvl <= 5) themeIdx = 0;
    else if (lvl <= 10) themeIdx = 1;
    else if (lvl <= 15) themeIdx = 2;
    else if (lvl <= 22) themeIdx = 0;
    else if (lvl <= 30) themeIdx = 1;
    else if (lvl <= 40) themeIdx = 2;
    else themeIdx = Math.floor(lvl / 4) % 3;

    const label = lvl <= 5 ? "Warm-Up" : lvl <= 15 ? "Rising Pace" : lvl <= 30 ? "Action Twist" : "Master Rush";
    const baseSpeed = lvl <= 5
      ? 0.27 + (lvl - 1) * 0.014
      : lvl <= 15
        ? 0.33 + (lvl - 5) * 0.011
        : lvl <= 30
          ? 0.44 + (lvl - 15) * 0.008
          : Math.min(0.72, 0.56 + (lvl - 30) * 0.0045);

    const gapWidth = lvl <= 5
      ? 0.34 - (lvl - 1) * 0.008
      : lvl <= 15
        ? 0.30 - (lvl - 5) * 0.004
        : lvl <= 30
          ? 0.26 - (lvl - 15) * 0.002
          : Math.max(0.20, 0.23 - (lvl - 30) * 0.0007);

    const rowSpacing = lvl <= 5 ? 0.36 : lvl <= 15 ? 0.32 : lvl <= 30 ? 0.29 : 0.26;
    const targetDistance = lvl <= 5
      ? 3.6 + (lvl - 1) * 0.45
      : lvl <= 15
        ? 5.6 + (lvl - 5) * 0.35
        : lvl <= 30
          ? 9.0 + (lvl - 15) * 0.32
          : Math.min(21, 13.8 + (lvl - 30) * 0.25);

    return {
      level: lvl,
      theme: WORLD_THEMES[themeIdx],
      label,
      baseSpeed,
      gapWidth,
      rowSpacing,
      targetDistance,
      hasMoving: lvl >= 6,
      hasGates: lvl >= 7,
      hasSpinners: lvl >= 16,
      hasLasers: lvl >= 18,
      hasAsymmetry: lvl >= 19,
      hasSurges: lvl >= 31
    };
  }

  function specForEndless(meters) {
    const tier = Math.max(0, Math.floor(meters / 250));
    return {
      level: tier + 1,
      theme: WORLD_THEMES[tier % WORLD_THEMES.length],
      label: `Tier ${tier + 1}`,
      baseSpeed: Math.min(0.74, 0.31 + tier * 0.045),
      gapWidth: Math.max(0.20, 0.32 - tier * 0.015),
      rowSpacing: Math.max(0.25, 0.34 - tier * 0.012),
      targetDistance: Infinity,
      hasMoving: tier >= 1 || meters >= 110,
      hasGates: tier >= 1 || meters >= 80,
      hasSpinners: tier >= 2,
      hasLasers: tier >= 2,
      hasAsymmetry: tier >= 3,
      hasSurges: tier >= 4
    };
  }

  // DOM refs
  const canvas = document.getElementById("gameCanvas");
  const ctx = canvas.getContext("2d");

  const homeScreen = document.getElementById("homeScreen");
  const hudOverlay = document.getElementById("hudOverlay");
  const pauseModal = document.getElementById("pauseModal");
  const levelCompleteModal = document.getElementById("levelCompleteModal");
  const gameOverModal = document.getElementById("gameOverModal");
  const levelsModal = document.getElementById("levelsModal");
  const skinsModal = document.getElementById("skinsModal");
  const dailyModal = document.getElementById("dailyModal");
  const settingsModal = document.getElementById("settingsModal");

  let progress = loadProgress();
  let daily = getTodayDaily();
  SoundFX.enabled = progress.soundEnabled;

  // Game state
  let screen = "HOME"; // HOME | PLAYING | PAUSED | LEVEL_COMPLETE | GAME_OVER
  let mode = "LEVELS";
  let currentLevel = 1;
  let spec = specForLevel(1);
  let theme = WORLD_THEMES[2];
  let running = false;
  let ambientDemo = true;
  let usedRevive = false;
  let runStartHigh = 0;

  let idSeq = 1;
  let leftOrbX = 0.5;
  let targetLeftOrbX = 0.5;
  const orbY = 0.74;
  const orbRadiusNorm = 0.056;
  let isSwapped = false;

  let worldTime = 0;
  let scrollOffset = 0;
  let distanceTraveled = 0;
  let distanceMeters = 0;
  let score = 0;
  let runCoins = 0;
  let runNearMisses = 0;
  let combo = 1;
  let comboTimer = 0;
  let lastEndlessTier = 0;
  let speedSurgePhase = 0;

  let hasShield = false;
  let slowMoTimer = 0;
  let magnetTimer = 0;
  let invulnTimer = 0;
  let tutorialTimer = 0;
  let screenShake = 0;
  let hitFlash = 0;
  let spawnAccum = 0;
  let nextRowDist = 0.22;
  let rowIndex = 0;
  let trailTimer = 0;

  let obstacles = [];
  let coins = [];
  let powerUps = [];
  let particles = [];
  let callouts = [];
  let trails = [];
  let flipWaves = [];

  const keysHeld = { left: false, right: false };

  function resizeCanvas() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = canvas.clientWidth || window.innerWidth;
    const h = canvas.clientHeight || window.innerHeight;
    canvas.width = Math.max(1, Math.floor(w * dpr));
    canvas.height = Math.max(1, Math.floor(h * dpr));
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }
  window.addEventListener("resize", resizeCanvas);
  resizeCanvas();

  function refreshHomeUi() {
    daily = getTodayDaily();
    document.getElementById("homeCoins").textContent = String(progress.coins);
    document.getElementById("playLevelsLabel").textContent = `PLAY LEVELS \u00B7 LVL ${progress.unlockedLevel}`;
    const bestPill = document.getElementById("homeBestPill");
    if (progress.highScore > 0) {
      bestPill.classList.remove("hidden");
      document.getElementById("homeBest").textContent = String(progress.highScore);
    } else {
      bestPill.classList.add("hidden");
    }
    const dot = document.getElementById("dailyDot");
    const ready = !progress.dailyClaimed && progress.dailyProgress >= daily.target;
    dot.classList.toggle("hidden", !ready);
  }

  function currentOrbColor(side) {
    if (side === 0) return isSwapped ? theme.rightOrb : theme.leftOrb;
    return isSwapped ? theme.leftOrb : theme.rightOrb;
  }

  function currentOrbGlow(side) {
    if (side === 0) return isSwapped ? theme.rightGlow : theme.leftGlow;
    return isSwapped ? theme.leftGlow : theme.rightGlow;
  }

  function currentOrbPolarity(side) {
    if (side === 0) return isSwapped ? 1 : 0;
    return isSwapped ? 0 : 1;
  }

  function spawnCallout(text, xNorm, yNorm, color) {
    callouts.push({ text, xNorm, yNorm, color, life: 0.85, maxLife: 0.85 });
  }

  function emitBurst(side, x, y, color, count) {
    for (let i = 0; i < count; i++) {
      const a = Math.random() * Math.PI * 2;
      const spd = 0.2 + Math.random() * 0.55;
      particles.push({
        side,
        x,
        y,
        vx: Math.cos(a) * spd,
        vy: Math.sin(a) * spd * 0.55,
        size: 0.012 + Math.random() * 0.016,
        color,
        life: 0.35 + Math.random() * 0.35,
        maxLife: 0.7,
        confetti: false,
        rot: 0,
        rotSpeed: 0
      });
    }
  }

  function emitConfetti(count) {
    const palette = ["#38BDF8", "#FBBF24", "#EC4899", "#10B981", "#F8FAFC"];
    for (let i = 0; i < count; i++) {
      particles.push({
        side: -1,
        x: 0.15 + Math.random() * 0.7,
        y: 0.18 + Math.random() * 0.2,
        vx: (Math.random() - 0.5) * 0.75,
        vy: -0.35 - Math.random() * 0.45,
        size: 0.014 + Math.random() * 0.014,
        color: palette[Math.floor(Math.random() * palette.length)],
        life: 1.6 + Math.random() * 1.1,
        maxLife: 2.7,
        confetti: true,
        rot: Math.random() * 360,
        rotSpeed: (Math.random() - 0.5) * 420
      });
    }
  }

  function addGapRow(out, side, y, gapCenter, gapWidth) {
    const leftEdge = Math.max(0, gapCenter - gapWidth * 0.5);
    const rightEdge = Math.min(1, gapCenter + gapWidth * 0.5);
    const blockH = 0.04;
    if (leftEdge > 0.04) {
      out.push({ id: idSeq++, side, type: "STATIC", x: leftEdge * 0.5, y, w: leftEdge, h: blockH, nearMissed: false });
    }
    const rightW = 1 - rightEdge;
    if (rightW > 0.04) {
      out.push({ id: idSeq++, side, type: "STATIC", x: rightEdge + rightW * 0.5, y, w: rightW, h: blockH, nearMissed: false });
    }
  }

  function generateRow(spawnY) {
    const margin = spec.gapWidth * 0.5 + 0.08;
    const safeLeftX = margin + Math.random() * (1 - margin * 2);
    const safeRightX = 1 - safeLeftX;
    const roll = mode === "LEVELS" && spec.level <= 2 && rowIndex < 2 ? 0.1 : Math.random();

    const doGate = spec.hasGates && ((spec.level >= 7 && spec.level <= 10 && rowIndex % 3 === 2) || (roll >= 0.58 && roll < 0.78));
    const doMove = spec.hasMoving && !doGate && roll >= 0.34 && roll < 0.58;
    const doSpin = spec.hasSpinners && !doGate && !doMove && roll >= 0.78 && roll < 0.9;
    const doLaser = spec.hasLasers && !doGate && !doMove && !doSpin && roll >= 0.9;

    if (doGate) {
      const leftReq = Math.random() < 0.5 ? 0 : 1;
      const rightReq = 1 - leftReq;
      obstacles.push({ id: idSeq++, side: 0, type: "GATE", x: 0.5, y: spawnY, w: 1, h: 0.026, req: leftReq, cleared: false });
      obstacles.push({ id: idSeq++, side: 1, type: "GATE", x: 0.5, y: spawnY, w: 1, h: 0.026, req: rightReq, cleared: false });
      coins.push({ id: idSeq++, side: 0, x: safeLeftX, y: spawnY + 0.09, collected: false, mag: false });
      coins.push({ id: idSeq++, side: 1, x: safeRightX, y: spawnY + 0.09, collected: false, mag: false });
    } else if (doMove) {
      const wallW = Math.min(0.46, 0.34 + (1 - spec.gapWidth) * 0.14);
      const speed = Math.min(2.8, 1.3 + Math.min(spec.level, 50) * 0.032);
      const phase = Math.random() * Math.PI * 2;
      obstacles.push({ id: idSeq++, side: 0, type: "MOVING", x: 0.5, baseX: 0.5, y: spawnY, w: wallW, h: 0.038, amp: 0.22, speed, phase, nearMissed: false });
      obstacles.push({ id: idSeq++, side: 1, type: "MOVING", x: 0.5, baseX: 0.5, y: spawnY, w: wallW, h: 0.038, amp: 0.22, speed, phase: phase + Math.PI, nearMissed: false });
      coins.push({ id: idSeq++, side: 0, x: 0.22, y: spawnY - 0.10, collected: false, mag: false });
      coins.push({ id: idSeq++, side: 1, x: 0.78, y: spawnY - 0.10, collected: false, mag: false });
    } else if (doSpin) {
      const dir = Math.random() < 0.5 ? 1 : -1;
      const rate = dir * Math.min(3.1, 1.8 + Math.min(spec.level, 50) * 0.025);
      const sx = safeLeftX < 0.5 ? 0.72 : 0.28;
      obstacles.push({ id: idSeq++, side: 0, type: "SPINNER", x: sx, y: spawnY, w: 0.34, h: 0.024, angle: Math.random() * Math.PI, spin: rate, nearMissed: false });
      obstacles.push({ id: idSeq++, side: 1, type: "SPINNER", x: 1 - sx, y: spawnY, w: 0.34, h: 0.024, angle: Math.random() * Math.PI, spin: -rate, nearMissed: false });
      coins.push({ id: idSeq++, side: 0, x: safeLeftX, y: spawnY, collected: false, mag: false });
      coins.push({ id: idSeq++, side: 1, x: safeRightX, y: spawnY, collected: false, mag: false });
    } else if (doLaser) {
      const period = Math.max(1.55, 2.35 - Math.min(spec.level, 50) * 0.015);
      const phase = worldTime * 0.3 + Math.random() * period;
      const blockLeft = safeLeftX > 0.5;
      obstacles.push({ id: idSeq++, side: 0, type: "LASER", x: blockLeft ? 0.28 : 0.72, y: spawnY, w: 0.52, h: 0.02, period, phase, nearMissed: false });
      obstacles.push({ id: idSeq++, side: 1, type: "LASER", x: blockLeft ? 0.72 : 0.28, y: spawnY, w: 0.52, h: 0.02, period, phase: phase + period * 0.15, nearMissed: false });
      coins.push({ id: idSeq++, side: 0, x: safeLeftX, y: spawnY, collected: false, mag: false });
      coins.push({ id: idSeq++, side: 1, x: safeRightX, y: spawnY, collected: false, mag: false });
    } else {
      addGapRow(obstacles, 0, spawnY, safeLeftX, spec.gapWidth);
      if (spec.hasAsymmetry && Math.random() < 0.48) {
        const rw = Math.min(0.39, spec.gapWidth + 0.05);
        const rc = Math.min(1 - rw * 0.5 - 0.04, Math.max(rw * 0.5 + 0.04, safeRightX + (Math.random() - 0.5) * 0.06));
        addGapRow(obstacles, 1, spawnY, rc, rw);
      } else {
        addGapRow(obstacles, 1, spawnY, safeRightX, spec.gapWidth);
      }
      coins.push({ id: idSeq++, side: 0, x: safeLeftX, y: spawnY, collected: false, mag: false });
      coins.push({ id: idSeq++, side: 1, x: safeRightX, y: spawnY, collected: false, mag: false });
      if (Math.random() < 0.55) {
        coins.push({ id: idSeq++, side: 0, x: safeLeftX, y: spawnY - 0.095, collected: false, mag: false });
        coins.push({ id: idSeq++, side: 1, x: safeRightX, y: spawnY - 0.095, collected: false, mag: false });
      }
    }

    const pChance = spec.level >= 16 ? 0.24 : 0.17;
    if ((rowIndex > 1 && rowIndex % 5 === 3 && Math.random() < 0.72) || Math.random() < pChance * 0.35) {
      const types = ["SHIELD", "SLOW_MO", "MAGNET"];
      const kind = types[Math.floor(Math.random() * types.length)];
      const side = Math.random() < 0.5 ? 0 : 1;
      powerUps.push({ id: idSeq++, side, kind, x: side === 0 ? safeLeftX : safeRightX, y: spawnY - 0.145, collected: false });
    }

    const jitter = (Math.random() - 0.5) * 0.045;
    nextRowDist = Math.max(0.22, spec.rowSpacing + jitter + (doGate ? 0.06 : 0));
    rowIndex++;
  }

  function laserActive(o) {
    const c = ((worldTime + o.phase) % o.period) / o.period;
    return c < 0.56;
  }

  function laserWarning(o) {
    const c = ((worldTime + o.phase) % o.period) / o.period;
    return c >= 0.80;
  }

  function checkHit(o, orbX, rX, rY, aspect) {
    const hr = rX * 0.84;
    if (o.type === "SPINNER") {
      const dx = orbX - o.x;
      const dy = (orbY - o.y) / aspect;
      const ca = Math.cos(-o.angle);
      const sa = Math.sin(-o.angle);
      const lx = dx * ca - dy * sa;
      const ly = dx * sa + dy * ca;
      const hw = o.w * 0.5;
      const hh = (o.h / aspect) * 0.5;
      const cx = Math.max(-hw, Math.min(hw, lx));
      const cy = Math.max(-hh, Math.min(hh, ly));
      return Math.hypot(lx - cx, ly - cy) < hr;
    }
    if (o.type === "GATE") {
      return Math.abs(orbY - o.y) <= o.h * 0.5 + rY * 0.84;
    }
    const hw = o.w * 0.5;
    const hh = o.h * 0.5;
    const cx = Math.max(o.x - hw, Math.min(o.x + hw, orbX));
    const cy = Math.max(o.y - hh, Math.min(o.y + hh, orbY));
    return Math.hypot(orbX - cx, (orbY - cy) / aspect) < hr;
  }

  function clearance(o, orbX, rX, aspect) {
    const hr = rX * 0.84;
    if (o.type === "SPINNER") {
      const dx = orbX - o.x;
      const dy = (orbY - o.y) / aspect;
      const ca = Math.cos(-o.angle);
      const sa = Math.sin(-o.angle);
      const lx = dx * ca - dy * sa;
      const ly = dx * sa + dy * ca;
      const hw = o.w * 0.5;
      const hh = (o.h / aspect) * 0.5;
      const cx = Math.max(-hw, Math.min(hw, lx));
      const cy = Math.max(-hh, Math.min(hh, ly));
      return Math.hypot(lx - cx, ly - cy) - hr;
    }
    const hw = o.w * 0.5;
    const hh = o.h * 0.5;
    const cx = Math.max(o.x - hw, Math.min(o.x + hw, orbX));
    const cy = Math.max(o.y - hh, Math.min(o.y + hh, orbY));
    return Math.hypot(orbX - cx, (orbY - cy) / aspect) - hr;
  }

  function updateDaily(reachedLvl, coinsEarned, nearMisses) {
    if (progress.dailyClaimed) return progress.dailyProgress;
    let v = progress.dailyProgress;
    if (daily.type === "REACH_LEVEL") v = Math.max(v, reachedLvl);
    else if (daily.type === "NEAR_MISSES") v = v + nearMisses;
    else if (daily.type === "COINS_IN_RUN") v = Math.max(v, coinsEarned);
    return Math.min(daily.target, v);
  }

  function handleImpact(side, orbX) {
    if (invulnTimer > 0) return false;
    if (hasShield) {
      hasShield = false;
      invulnTimer = 1.05;
      screenShake = 0.024;
      hitFlash = 0.45;
      emitBurst(side, orbX, orbY, "#3B82F6", 20);
      spawnCallout("SHIELD SAVED!", 0.5, orbY - 0.11, "#60A5FA");
      SoundFX.shieldBreak();
      vibrate([45, 30, 45]);
      return false;
    }
    running = false;
    screen = "GAME_OVER";
    SoundFX.pitchScale = 1.0;
    screenShake = 0.042;
    hitFlash = 0.85;
    emitBurst(0, leftOrbX, orbY, currentOrbGlow(0), 28);
    emitBurst(1, 1 - leftOrbX, orbY, currentOrbGlow(1), 28);
    SoundFX.shatter();
    vibrate(120);

    progress.coins += runCoins;
    progress.highScore = Math.max(progress.highScore, score);
    progress.completedRuns += 1;
    progress.dailyProgress = updateDaily(progress.unlockedLevel, runCoins, runNearMisses);
    saveProgress(progress);

    hudOverlay.classList.add("hidden");
    document.getElementById("overScore").textContent = String(score);
    document.getElementById("overBest").textContent = String(progress.highScore);
    document.getElementById("overCoins").textContent = `+${runCoins}`;
    document.getElementById("newHighBadge").classList.toggle("hidden", !(score > runStartHigh && score > 0));
    document.getElementById("btnReviveAd").classList.toggle("hidden", usedRevive);
    gameOverModal.classList.remove("hidden");

    if (usedRevive) {
      window.AdManager.showInterstitialIfDue(progress.completedRuns);
    }
    return true;
  }

  function finishLevel() {
    running = false;
    screen = "LEVEL_COMPLETE";
    SoundFX.pitchScale = 1.0;
    SoundFX.levelClear();
    vibrate([35, 50, 55]);

    const bonusCoins = 20 + currentLevel * 3;
    runCoins += bonusCoins;
    score += 150 + currentLevel * 25;
    emitConfetti(64);

    progress.unlockedLevel = Math.max(progress.unlockedLevel, currentLevel + 1);
    progress.coins += runCoins;
    progress.highScore = Math.max(progress.highScore, score);
    progress.completedRuns += 1;
    progress.dailyProgress = updateDaily(progress.unlockedLevel, runCoins, runNearMisses);
    saveProgress(progress);

    hudOverlay.classList.add("hidden");
    document.getElementById("clearTitle").textContent = `LEVEL ${currentLevel} CLEAR`;
    document.getElementById("clearTier").textContent = spec.label;
    document.getElementById("clearScore").textContent = String(score);
    document.getElementById("clearCoins").textContent = `+${runCoins}`;
    document.getElementById("clearClose").textContent = String(runNearMisses);
    levelCompleteModal.classList.remove("hidden");

    window.AdManager.showInterstitialIfDue(progress.completedRuns);
  }

  function startRun(newMode, level) {
    SoundFX.unlock();
    SoundFX.button();
    mode = newMode;
    currentLevel = Math.max(1, level);
    spec = mode === "LEVELS" ? specForLevel(currentLevel) : specForEndless(0);
    theme = spec.theme;
    ambientDemo = false;
    running = true;
    screen = "PLAYING";
    usedRevive = false;
    runStartHigh = progress.highScore;

    leftOrbX = 0.5;
    targetLeftOrbX = 0.5;
    isSwapped = false;
    worldTime = 0;
    scrollOffset = 0;
    distanceTraveled = 0;
    distanceMeters = 0;
    score = 0;
    runCoins = 0;
    runNearMisses = 0;
    combo = 1;
    comboTimer = 0;
    lastEndlessTier = 0;
    speedSurgePhase = 0;
    hasShield = false;
    slowMoTimer = 0;
    magnetTimer = 0;
    invulnTimer = 0;
    screenShake = 0;
    hitFlash = 0;
    spawnAccum = 0;
    nextRowDist = 0.22;
    rowIndex = 0;
    tutorialTimer = mode === "LEVELS" && currentLevel === 1 ? 4.4 : 0;

    obstacles = [];
    coins = [];
    powerUps = [];
    particles = [];
    callouts = [];
    trails = [];
    flipWaves = [];

    hideAllModals();
    homeScreen.classList.add("hidden");
    hudOverlay.classList.remove("hidden");
    syncHud();
  }

  function goHome() {
    SoundFX.button();
    SoundFX.pitchScale = 1.0;
    screen = "HOME";
    running = false;
    ambientDemo = true;
    theme = WORLD_THEMES[2];
    obstacles = [];
    coins = [];
    powerUps = [];
    particles = [];
    callouts = [];
    trails = [];
    flipWaves = [];
    hideAllModals();
    hudOverlay.classList.add("hidden");
    homeScreen.classList.remove("hidden");
    refreshHomeUi();
  }

  function swapPolarity() {
    if (!running || screen !== "PLAYING") return;
    isSwapped = !isSwapped;
    flipWaves.push({ life: 0.36, maxLife: 0.36 });
    emitBurst(0, leftOrbX, orbY, currentOrbColor(0), 6);
    emitBurst(1, 1 - leftOrbX, orbY, currentOrbColor(1), 6);
    SoundFX.swap();
    vibrate(16);
    syncHud();
  }

  function hideAllModals() {
    [pauseModal, levelCompleteModal, gameOverModal, levelsModal, skinsModal, dailyModal, settingsModal].forEach((m) =>
      m.classList.add("hidden")
    );
  }

  function syncHud() {
    document.getElementById("hudModeLabel").textContent = mode === "LEVELS" ? `LVL ${currentLevel}` : `${distanceMeters}m`;
    document.getElementById("hudScore").textContent = `${score} pts`;
    document.getElementById("hudCoins").textContent = String(runCoins);

    const pct = mode === "LEVELS"
      ? Math.min(100, Math.max(0, (distanceTraveled / spec.targetDistance) * 100))
      : ((distanceMeters % 250) / 250) * 100;
    const bar = document.getElementById("hudProgressBar");
    bar.style.width = `${pct}%`;
    bar.style.background = theme.hudTint;

    const comboEl = document.getElementById("hudComboPill");
    if (combo >= 2) {
      comboEl.textContent = `x${combo}`;
      comboEl.classList.remove("hidden");
    } else {
      comboEl.classList.add("hidden");
    }

    document.getElementById("ringShield").classList.toggle("hidden", !hasShield);

    const slowRing = document.getElementById("ringSlowMo");
    slowRing.classList.toggle("hidden", slowMoTimer <= 0);
    if (slowMoTimer > 0) {
      const ratio = slowMoTimer / POWER_UPS.SLOW_MO.duration;
      document.getElementById("ringSlowMoArc").setAttribute("stroke-dashoffset", String(94.25 * (1 - ratio)));
    }

    const magRing = document.getElementById("ringMagnet");
    magRing.classList.toggle("hidden", magnetTimer <= 0);
    if (magnetTimer > 0) {
      const ratio = magnetTimer / POWER_UPS.MAGNET.duration;
      document.getElementById("ringMagnetArc").setAttribute("stroke-dashoffset", String(94.25 * (1 - ratio)));
    }

    document.getElementById("tutorialHint").classList.toggle("hidden", tutorialTimer <= 0);
    document.getElementById("btnSwapFlip").classList.toggle("swapped", isSwapped);
  }

  // Controls: Touch/Mouse drag + Double-tap + Keyboard
  let dragging = false;
  let lastPointerX = 0;
  let lastTapTime = 0;

  canvas.addEventListener("pointerdown", (e) => {
    SoundFX.unlock();
    if (screen !== "PLAYING" || !running) return;
    const rect = canvas.getBoundingClientRect();
    const now = performance.now();
    if (now - lastTapTime < 260) {
      swapPolarity();
      lastTapTime = 0;
      return;
    }
    lastTapTime = now;
    dragging = true;
    lastPointerX = e.clientX;
    const normX = (e.clientX - rect.left) / Math.max(1, rect.width);
    if (normX < 0.52) {
      targetLeftOrbX = Math.max(0.09, Math.min(0.91, normX * 2));
    }
    try { canvas.setPointerCapture(e.pointerId); } catch { /* noop */ }
  });

  canvas.addEventListener("pointermove", (e) => {
    if (!dragging || screen !== "PLAYING" || !running) return;
    const rect = canvas.getBoundingClientRect();
    const dx = (e.clientX - lastPointerX) / Math.max(1, rect.width);
    lastPointerX = e.clientX;
    targetLeftOrbX = Math.max(0.09, Math.min(0.91, targetLeftOrbX + dx * 1.9));
  });

  function endDrag() { dragging = false; }
  canvas.addEventListener("pointerup", endDrag);
  canvas.addEventListener("pointercancel", endDrag);

  window.addEventListener("keydown", (e) => {
    if (e.code === "Space" && screen === "PLAYING") {
      e.preventDefault();
      swapPolarity();
    } else if (e.code === "ArrowLeft" || e.code === "KeyA") {
      keysHeld.left = true;
    } else if (e.code === "ArrowRight" || e.code === "KeyD") {
      keysHeld.right = true;
    } else if (e.code === "Escape") {
      if (screen === "PLAYING") {
        running = false;
        screen = "PAUSED";
        pauseModal.classList.remove("hidden");
      } else if (screen === "PAUSED") {
        pauseModal.classList.add("hidden");
        screen = "PLAYING";
        running = true;
      }
    }
  });

  window.addEventListener("keyup", (e) => {
    if (e.code === "ArrowLeft" || e.code === "KeyA") keysHeld.left = false;
    else if (e.code === "ArrowRight" || e.code === "KeyD") keysHeld.right = false;
  });

  // Simulation update
  function update(dt) {
    worldTime += dt;
    if (screenShake > 0) screenShake = Math.max(0, screenShake - dt * 0.14);
    if (hitFlash > 0) hitFlash = Math.max(0, hitFlash - dt * 2.2);

    for (const p of particles) {
      p.x += p.vx * dt;
      p.y += p.vy * dt;
      if (p.confetti) {
        p.vy += 0.58 * dt;
        p.rot += p.rotSpeed * dt;
      } else {
        p.vx *= 0.96;
        p.vy *= 0.96;
      }
      p.life -= dt;
    }
    particles = particles.filter((p) => p.life > 0);

    for (const c of callouts) {
      c.yNorm -= dt * 0.085;
      c.life -= dt;
    }
    callouts = callouts.filter((c) => c.life > 0);

    for (const t of trails) t.life -= dt;
    trails = trails.filter((t) => t.life > 0);

    for (const w of flipWaves) w.life -= dt;
    flipWaves = flipWaves.filter((w) => w.life > 0);

    if (ambientDemo) {
      leftOrbX = 0.5 + Math.sin(worldTime * 1.35) * 0.28;
      scrollOffset = (scrollOffset + dt * 0.16) % 1;
      trailTimer += dt;
      if (trailTimer >= 0.032) {
        trailTimer = 0;
        trails.push({ side: 0, x: leftOrbX, y: orbY, life: 0.48, maxLife: 0.48, color: theme.leftGlow });
        trails.push({ side: 1, x: 1 - leftOrbX, y: orbY, life: 0.48, maxLife: 0.48, color: theme.rightGlow });
      }
      return;
    }

    if (!running || screen !== "PLAYING") return;

    if (keysHeld.left) targetLeftOrbX = Math.max(0.09, targetLeftOrbX - 1.35 * dt);
    if (keysHeld.right) targetLeftOrbX = Math.min(0.91, targetLeftOrbX + 1.35 * dt);

    const alpha = 1 - Math.exp(-26 * dt);
    leftOrbX += (targetLeftOrbX - leftOrbX) * alpha;

    if (tutorialTimer > 0) tutorialTimer = Math.max(0, tutorialTimer - dt);
    if (slowMoTimer > 0) slowMoTimer = Math.max(0, slowMoTimer - dt);
    if (magnetTimer > 0) magnetTimer = Math.max(0, magnetTimer - dt);
    if (invulnTimer > 0) invulnTimer = Math.max(0, invulnTimer - dt);
    if (comboTimer > 0) {
      comboTimer -= dt;
      if (comboTimer <= 0) combo = 1;
    }

    SoundFX.pitchScale = slowMoTimer > 0 ? 0.78 : 1.0;

    speedSurgePhase += dt * 1.1;
    const slowFactor = slowMoTimer > 0 ? 0.52 : 1.0;
    const surgeFactor = spec.hasSurges ? 1 + 0.14 * Math.max(0, Math.sin(speedSurgePhase)) : 1;
    const dy = spec.baseSpeed * slowFactor * surgeFactor * dt;

    scrollOffset = (scrollOffset + dy) % 1;
    distanceTraveled += dy;
    const newMeters = Math.floor(distanceTraveled * 58);
    if (newMeters > distanceMeters) {
      score += newMeters - distanceMeters;
      distanceMeters = newMeters;
    }

    if (mode === "ENDLESS") {
      const tier = Math.floor(distanceMeters / 250);
      spec = specForEndless(distanceMeters);
      if (tier > lastEndlessTier) {
        lastEndlessTier = tier;
        theme = spec.theme;
        spawnCallout("WORLD SHIFT!", 0.5, 0.34, theme.divider);
        emitConfetti(26);
      }
    }

    if (mode === "LEVELS" && distanceTraveled >= spec.targetDistance) {
      finishLevel();
      return;
    }

    trailTimer += dt;
    if (trailTimer >= 0.025) {
      trailTimer = 0;
      trails.push({ side: 0, x: leftOrbX, y: orbY, life: 0.38, maxLife: 0.38, color: currentOrbGlow(0) });
      trails.push({ side: 1, x: 1 - leftOrbX, y: orbY, life: 0.38, maxLife: 0.38, color: currentOrbGlow(1) });
    }

    spawnAccum += dy;
    if (spawnAccum >= nextRowDist) {
      spawnAccum -= nextRowDist;
      generateRow(-0.1);
    }

    const w = canvas.clientWidth || window.innerWidth;
    const h = canvas.clientHeight || window.innerHeight;
    const aspect = Math.max(0.22, Math.min(0.85, (w * 0.5) / Math.max(1, h)));
    const orbRY = orbRadiusNorm * aspect;

    for (const o of obstacles) {
      o.y += dy;
      if (o.type === "MOVING") {
        o.x = Math.max(o.w * 0.5, Math.min(1 - o.w * 0.5, o.baseX + Math.sin(worldTime * o.speed + o.phase) * o.amp));
      } else if (o.type === "SPINNER") {
        o.angle += o.spin * dt * (slowMoTimer > 0 ? 0.55 : 1);
      }
      const ox = o.side === 0 ? leftOrbX : 1 - leftOrbX;
      if (o.y > orbY - 0.18 && o.y < orbY + 0.18) {
        const hit = checkHit(o, ox, orbRadiusNorm, orbRY, aspect);
        if (hit) {
          if (o.type === "GATE") {
            if (!o.cleared) {
              o.cleared = true;
              if (currentOrbPolarity(o.side) === o.req) {
                score += 12 * combo;
                emitBurst(o.side, ox, orbY, currentOrbGlow(o.side), 8);
                SoundFX.gatePass();
              } else if (handleImpact(o.side, ox)) {
                return;
              }
            }
          } else if (o.type === "LASER" && !laserActive(o)) {
            // Safe gap when laser is off
          } else if (handleImpact(o.side, ox)) {
            return;
          }
        } else if (!o.nearMissed && o.y >= orbY + 0.015 && o.type !== "GATE") {
          if (o.type !== "LASER" || laserActive(o)) {
            const c = clearance(o, ox, orbRadiusNorm, aspect);
            if (c >= 0 && c <= 0.095) {
              o.nearMissed = true;
              runNearMisses++;
              combo = Math.min(5, combo + 1);
              comboTimer = 4.2;
              score += 20 * combo;
              const fx = o.side === 0 ? ox * 0.5 : 0.5 + ox * 0.5;
              spawnCallout(`CLOSE! x${combo}`, Math.max(0.18, Math.min(0.82, fx)), orbY - 0.06, "#FBBF24");
              emitBurst(o.side, ox, orbY, "#FBBF24", 10);
              SoundFX.nearMiss(combo);
              vibrate(22);
            }
          }
        }
      }
    }

    for (const c of coins) {
      if (c.collected) continue;
      c.y += dy;
      const ox = c.side === 0 ? leftOrbX : 1 - leftOrbX;
      const dx = ox - c.x;
      const dyC = (orbY - c.y) / aspect;
      const dist = Math.hypot(dx, dyC);
      if (magnetTimer > 0 && dist < 0.9) {
        c.mag = true;
        if (dist > 0.001) {
          c.x += (dx / dist) * 2.6 * dt;
          c.y += (dyC / dist) * 2.6 * dt * aspect;
        }
      }
      if (dist <= orbRadiusNorm + 0.055) {
        c.collected = true;
        runCoins += combo >= 2 ? 2 : 1;
        score += 10 * combo;
        emitBurst(c.side, c.x, c.y, "#FBBF24", 7);
        SoundFX.coin();
      }
    }

    for (const p of powerUps) {
      if (p.collected) continue;
      p.y += dy;
      const ox = p.side === 0 ? leftOrbX : 1 - leftOrbX;
      const dist = Math.hypot(ox - p.x, (orbY - p.y) / aspect);
      if (dist <= orbRadiusNorm + 0.075) {
        p.collected = true;
        if (p.kind === "SHIELD") hasShield = true;
        else if (p.kind === "SLOW_MO") slowMoTimer = POWER_UPS.SLOW_MO.duration;
        else magnetTimer = POWER_UPS.MAGNET.duration;
        const fx = p.side === 0 ? p.x * 0.5 : 0.5 + p.x * 0.5;
        spawnCallout(POWER_UPS[p.kind].label, Math.max(0.2, Math.min(0.8, fx)), p.y - 0.04, POWER_UPS[p.kind].color);
        emitBurst(p.side, p.x, p.y, POWER_UPS[p.kind].color, 14);
        SoundFX.powerUp(p.kind);
        vibrate(34);
      }
    }

    obstacles = obstacles.filter((o) => o.y <= 1.18);
    coins = coins.filter((c) => !c.collected && c.y <= 1.15);
    powerUps = powerUps.filter((p) => !p.collected && p.y <= 1.15);
    syncHud();
  }

  // Rendering helpers
  function roundRectPath(c, x, y, w, h, r) {
    const rad = Math.min(r, w * 0.5, h * 0.5);
    c.beginPath();
    c.moveTo(x + rad, y);
    c.arcTo(x + w, y, x + w, y + h, rad);
    c.arcTo(x + w, y + h, x, y + h, rad);
    c.arcTo(x, y + h, x, y, rad);
    c.arcTo(x, y, x + w, y, rad);
    c.closePath();
  }

  function drawOrbShape(c, cx, cy, r, fill, glow, shape, shield, magnet) {
    const grad = c.createRadialGradient(cx, cy, r * 0.2, cx, cy, r * 2.1);
    grad.addColorStop(0, glow);
    grad.addColorStop(1, "rgba(0,0,0,0)");
    c.save();
    c.globalAlpha = 0.5;
    c.fillStyle = grad;
    c.beginPath();
    c.arc(cx, cy, r * 2.1, 0, Math.PI * 2);
    c.fill();
    c.restore();

    if (magnet) {
      const mr = r * (1.42 + 0.14 * Math.sin(worldTime * 10));
      c.strokeStyle = "rgba(251, 191, 36, 0.6)";
      c.lineWidth = 2.6;
      c.beginPath();
      c.arc(cx, cy, mr, 0, Math.PI * 2);
      c.stroke();
    }

    if (shield) {
      c.fillStyle = "rgba(59, 130, 246, 0.22)";
      c.strokeStyle = "#60A5FA";
      c.lineWidth = 3;
      c.beginPath();
      c.arc(cx, cy, r * 1.56, 0, Math.PI * 2);
      c.fill();
      c.stroke();
    }

    c.fillStyle = fill;
    if (shape === "diamond") {
      c.beginPath();
      c.moveTo(cx, cy - r * 1.15);
      c.lineTo(cx + r * 1.05, cy);
      c.lineTo(cx, cy + r * 1.15);
      c.lineTo(cx - r * 1.05, cy);
      c.closePath();
      c.fill();
      c.strokeStyle = "rgba(255,255,255,0.68)";
      c.lineWidth = 2.2;
      c.stroke();
    } else if (shape === "star") {
      c.save();
      c.translate(cx, cy);
      c.rotate((worldTime * 36 * Math.PI) / 180);
      c.beginPath();
      for (let i = 0; i < 8; i++) {
        const rr = i % 2 === 0 ? r * 1.18 : r * 0.48;
        const a = (Math.PI * i) / 4 - Math.PI / 2;
        if (i === 0) c.moveTo(Math.cos(a) * rr, Math.sin(a) * rr);
        else c.lineTo(Math.cos(a) * rr, Math.sin(a) * rr);
      }
      c.closePath();
      c.fill();
      c.strokeStyle = "rgba(255,255,255,0.72)";
      c.lineWidth = 2;
      c.stroke();
      c.restore();
    } else if (shape === "hex") {
      c.beginPath();
      for (let i = 0; i < 6; i++) {
        const a = (Math.PI * 2 * i) / 6 - Math.PI / 2;
        const px = cx + Math.cos(a) * r * 1.08;
        const py = cy + Math.sin(a) * r * 1.08;
        if (i === 0) c.moveTo(px, py);
        else c.lineTo(px, py);
      }
      c.closePath();
      c.fill();
      c.strokeStyle = "rgba(255,255,255,0.72)";
      c.lineWidth = 2.2;
      c.stroke();
    } else {
      c.beginPath();
      c.arc(cx, cy, r, 0, Math.PI * 2);
      c.fill();
    }

    c.fillStyle = "rgba(255,255,255,0.86)";
    c.beginPath();
    c.arc(cx - r * 0.2, cy - r * 0.2, r * 0.28, 0, Math.PI * 2);
    c.fill();
  }

  function render() {
    const w = canvas.clientWidth || window.innerWidth;
    const h = canvas.clientHeight || window.innerHeight;
    const halfW = w * 0.5;

    ctx.save();
    const shakeMag = screenShake * w;
    if (shakeMag > 0.2) {
      ctx.translate(Math.sin(worldTime * 92) * shakeMag, Math.cos(worldTime * 77) * shakeMag);
    }

    // Backgrounds
    const lg = ctx.createLinearGradient(0, 0, 0, h);
    lg.addColorStop(0, theme.leftBgTop);
    lg.addColorStop(1, theme.leftBgBottom);
    ctx.fillStyle = lg;
    ctx.fillRect(0, 0, halfW, h);

    const rg = ctx.createLinearGradient(halfW, 0, halfW, h);
    rg.addColorStop(0, theme.rightBgTop);
    rg.addColorStop(1, theme.rightBgBottom);
    ctx.fillStyle = rg;
    ctx.fillRect(halfW, 0, halfW, h);

    // Depth grid lines
    const rows = 10;
    const stepY = h / rows;
    const offset = (scrollOffset * stepY * 3) % stepY;
    ctx.lineWidth = 1.4;
    for (let i = -1; i <= rows; i++) {
      const y = i * stepY + offset;
      ctx.strokeStyle = theme.gridLeft;
      ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(halfW, y); ctx.stroke();
      ctx.strokeStyle = theme.gridRight;
      ctx.beginPath(); ctx.moveTo(halfW, y); ctx.lineTo(w, y); ctx.stroke();
    }

    // Divider glow
    const divGrad = ctx.createLinearGradient(halfW - 18, 0, halfW + 18, 0);
    divGrad.addColorStop(0, "rgba(0,0,0,0)");
    divGrad.addColorStop(0.5, theme.divider);
    divGrad.addColorStop(1, "rgba(0,0,0,0)");
    ctx.save();
    ctx.globalAlpha = 0.6;
    ctx.fillStyle = divGrad;
    ctx.fillRect(halfW - 18, 0, 36, h);
    ctx.restore();
    ctx.strokeStyle = "rgba(255,255,255,0.88)";
    ctx.lineWidth = 2.2;
    ctx.beginPath(); ctx.moveTo(halfW, 0); ctx.lineTo(halfW, h); ctx.stroke();

    // Flip waves
    for (const fw of flipWaves) {
      const p = 1 - fw.life / fw.maxLife;
      const rad = p * halfW * 1.15;
      ctx.save();
      ctx.globalAlpha = (1 - p) * 0.55;
      ctx.lineWidth = 5 * (1 - p) + 1.5;
      ctx.strokeStyle = currentOrbGlow(0);
      ctx.beginPath(); ctx.arc(leftOrbX * halfW, orbY * h, rad, 0, Math.PI * 2); ctx.stroke();
      ctx.strokeStyle = currentOrbGlow(1);
      ctx.beginPath(); ctx.arc(halfW + (1 - leftOrbX) * halfW, orbY * h, rad, 0, Math.PI * 2); ctx.stroke();
      ctx.restore();
    }

    // Obstacles
    for (const o of obstacles) {
      const sx = o.side === 0 ? 0 : halfW;
      const cx = sx + o.x * halfW;
      const cy = o.y * h;
      const bw = o.w * halfW;
      const bh = o.h * h;
      const fill = o.side === 0 ? theme.leftHazard : theme.rightHazard;
      const edge = o.side === 0 ? theme.leftHazardEdge : theme.rightHazardEdge;

      if (o.type === "STATIC" || o.type === "MOVING") {
        roundRectPath(ctx, cx - bw * 0.5, cy - bh * 0.5, bw, bh, 9);
        ctx.fillStyle = fill;
        ctx.fill();
        ctx.strokeStyle = edge;
        ctx.lineWidth = 2.2;
        ctx.stroke();
        if (o.type === "MOVING") {
          ctx.strokeStyle = theme.divider;
          ctx.lineWidth = 3;
          ctx.lineCap = "round";
          ctx.beginPath();
          ctx.moveTo(cx - bw * 0.25, cy);
          ctx.lineTo(cx + bw * 0.25, cy);
          ctx.stroke();
        }
      } else if (o.type === "GATE") {
        const gc = o.req === 0 ? theme.leftOrb : theme.rightOrb;
        const gg = o.req === 0 ? theme.leftGlow : theme.rightGlow;
        ctx.save();
        ctx.globalAlpha = 0.26;
        ctx.fillStyle = gc;
        ctx.fillRect(sx, cy - bh * 0.8, halfW, bh * 1.6);
        ctx.restore();
        ctx.strokeStyle = gg;
        ctx.lineWidth = 7;
        ctx.beginPath(); ctx.moveTo(sx + 4, cy); ctx.lineTo(sx + halfW - 4, cy); ctx.stroke();
        ctx.strokeStyle = "#FFFFFF";
        ctx.lineWidth = 2;
        ctx.beginPath(); ctx.moveTo(sx + 8, cy); ctx.lineTo(sx + halfW - 8, cy); ctx.stroke();
        ctx.fillStyle = gc;
        ctx.beginPath(); ctx.arc(cx, cy, 10, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = "#FFFFFF";
        ctx.beginPath(); ctx.arc(cx, cy, 4.5, 0, Math.PI * 2); ctx.fill();
      } else if (o.type === "SPINNER") {
        ctx.save();
        ctx.translate(cx, cy);
        ctx.rotate(o.angle);
        roundRectPath(ctx, -bw * 0.5, -bh * 0.5, bw, bh, 8);
        ctx.fillStyle = fill;
        ctx.fill();
        ctx.strokeStyle = edge;
        ctx.lineWidth = 2.2;
        ctx.stroke();
        ctx.fillStyle = theme.divider;
        ctx.beginPath(); ctx.arc(-bw * 0.4, 0, bh * 0.34, 0, Math.PI * 2); ctx.fill();
        ctx.beginPath(); ctx.arc(bw * 0.4, 0, bh * 0.34, 0, Math.PI * 2); ctx.fill();
        ctx.restore();
        ctx.fillStyle = edge;
        ctx.beginPath(); ctx.arc(cx, cy, bh * 0.55, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = "#FFFFFF";
        ctx.beginPath(); ctx.arc(cx, cy, bh * 0.22, 0, Math.PI * 2); ctx.fill();
      } else if (o.type === "LASER") {
        const active = laserActive(o);
        const warn = laserWarning(o);
        const x1 = cx - bw * 0.5;
        const x2 = cx + bw * 0.5;
        if (active) {
          ctx.strokeStyle = "rgba(251,113,133,0.4)"; ctx.lineWidth = 14;
          ctx.beginPath(); ctx.moveTo(x1, cy); ctx.lineTo(x2, cy); ctx.stroke();
          ctx.strokeStyle = "#FB7185"; ctx.lineWidth = 6;
          ctx.beginPath(); ctx.moveTo(x1, cy); ctx.lineTo(x2, cy); ctx.stroke();
          ctx.strokeStyle = "#FFFFFF"; ctx.lineWidth = 2;
          ctx.beginPath(); ctx.moveTo(x1, cy); ctx.lineTo(x2, cy); ctx.stroke();
        } else if (warn) {
          ctx.strokeStyle = "rgba(251,191,36,0.7)"; ctx.lineWidth = 3;
          ctx.beginPath(); ctx.moveTo(x1, cy); ctx.lineTo(x2, cy); ctx.stroke();
        } else {
          ctx.strokeStyle = "rgba(255,255,255,0.16)"; ctx.lineWidth = 1.5;
          ctx.beginPath(); ctx.moveTo(x1, cy); ctx.lineTo(x2, cy); ctx.stroke();
        }
        ctx.fillStyle = edge;
        ctx.beginPath(); ctx.arc(x1, cy, 7, 0, Math.PI * 2); ctx.fill();
        ctx.beginPath(); ctx.arc(x2, cy, 7, 0, Math.PI * 2); ctx.fill();
      }
    }

    // Coins
    const olx = leftOrbX * halfW;
    const oly = orbY * h;
    const orx = halfW + (1 - leftOrbX) * halfW;
    for (const c of coins) {
      if (c.collected) continue;
      const cx = (c.side === 0 ? 0 : halfW) + c.x * halfW;
      const cy = c.y * h;
      if (c.mag && magnetTimer > 0) {
        ctx.strokeStyle = "rgba(251,191,36,0.35)";
        ctx.lineWidth = 2;
        ctx.beginPath(); ctx.moveTo(cx, cy); ctx.lineTo(c.side === 0 ? olx : orx, oly); ctx.stroke();
      }
      const r = halfW * 0.036 * (1 + Math.sin(worldTime * 7 + c.id) * 0.08);
      ctx.fillStyle = "rgba(251,191,36,0.25)";
      ctx.beginPath(); ctx.arc(cx, cy, r * 1.6, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = "#FBBF24";
      ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = "#FFFBEB";
      ctx.beginPath(); ctx.arc(cx, cy, r * 0.45, 0, Math.PI * 2); ctx.fill();
    }

    // Power-ups
    for (const p of powerUps) {
      if (p.collected) continue;
      const px = (p.side === 0 ? 0 : halfW) + p.x * halfW;
      const py = p.y * h;
      const r = halfW * 0.052 * (1 + Math.sin(worldTime * 6) * 0.08);
      const col = POWER_UPS[p.kind].color;
      ctx.fillStyle = "rgba(15,23,42,0.8)";
      ctx.strokeStyle = col;
      ctx.lineWidth = 3.2;
      ctx.beginPath(); ctx.arc(px, py, r, 0, Math.PI * 2); ctx.fill(); ctx.stroke();
      ctx.fillStyle = "#FFFFFF";
      ctx.font = `900 ${Math.max(10, Math.round(r * 0.95))}px sans-serif`;
      ctx.textAlign = "center";
      ctx.textBaseline = "middle";
      ctx.fillText(p.kind === "SHIELD" ? "S" : p.kind === "SLOW_MO" ? "T" : "M", px, py + 0.5);
    }

    // Trails
    const orbR = orbRadiusNorm * halfW;
    for (const t of trails) {
      const ratio = t.life / t.maxLife;
      const cx = (t.side === 0 ? 0 : halfW) + t.x * halfW;
      const cy = t.y * h + (1 - ratio) * h * 0.085;
      ctx.save();
      if (progress.equippedTrail === "sparks") {
        ctx.globalAlpha = ratio * 0.65;
        ctx.fillStyle = "#FBBF24";
        const j = Math.sin(t.life * 45 + t.x * 12) * orbR * 0.45;
        ctx.beginPath(); ctx.arc(cx + j, cy, orbR * ratio * 0.34, 0, Math.PI * 2); ctx.fill();
      } else if (progress.equippedTrail === "prism") {
        ctx.globalAlpha = ratio * 0.5;
        ctx.translate(cx, cy);
        ctx.rotate((45 + (1 - ratio) * 90) * Math.PI / 180);
        const s = orbR * ratio * 0.72;
        ctx.strokeStyle = t.color;
        ctx.lineWidth = 2.4;
        ctx.strokeRect(-s * 0.5, -s * 0.5, s, s);
      } else if (progress.equippedTrail === "ribbon") {
        ctx.globalAlpha = ratio * 0.52;
        ctx.strokeStyle = t.color;
        ctx.lineWidth = 3.5 * ratio;
        ctx.beginPath(); ctx.moveTo(cx - orbR * 0.32, cy); ctx.lineTo(cx - orbR * 0.32, cy + 14); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(cx + orbR * 0.32, cy); ctx.lineTo(cx + orbR * 0.32, cy + 14); ctx.stroke();
      } else {
        ctx.globalAlpha = ratio * 0.34;
        ctx.fillStyle = t.color;
        ctx.beginPath(); ctx.arc(cx, cy, orbR * (0.28 + ratio * 0.62), 0, Math.PI * 2); ctx.fill();
      }
      ctx.restore();
    }

    // Orbs
    const blink = invulnTimer > 0 && Math.floor(worldTime * 16) % 2 === 0;
    if (!blink) {
      drawOrbShape(ctx, olx, oly, orbR, currentOrbColor(0), currentOrbGlow(0), progress.equippedShape, hasShield, magnetTimer > 0);
      drawOrbShape(ctx, orx, oly, orbR, currentOrbColor(1), currentOrbGlow(1), progress.equippedShape, hasShield, magnetTimer > 0);
    }

    // Particles / confetti
    for (const p of particles) {
      const a = p.life / p.maxLife;
      const px = p.side === -1 ? p.x * w : (p.side === 0 ? 0 : halfW) + p.x * halfW;
      const py = p.y * h;
      const sz = p.size * halfW;
      ctx.save();
      ctx.globalAlpha = Math.max(0, a);
      ctx.fillStyle = p.color;
      if (p.confetti) {
        ctx.translate(px, py);
        ctx.rotate(p.rot * Math.PI / 180);
        ctx.fillRect(-sz, -sz * 0.45, sz * 2, sz * 0.9);
      } else {
        ctx.beginPath(); ctx.arc(px, py, sz * (0.4 + a * 0.7), 0, Math.PI * 2); ctx.fill();
      }
      ctx.restore();
    }

    // Slow-Mo vignette
    if (slowMoTimer > 0) {
      const vg = ctx.createRadialGradient(halfW, h * 0.5, h * 0.15, halfW, h * 0.5, h * 0.72);
      vg.addColorStop(0, "rgba(0,0,0,0)");
      vg.addColorStop(1, "rgba(6, 182, 212, 0.24)");
      ctx.fillStyle = vg;
      ctx.fillRect(0, 0, w, h);
    }

    // Hit flash
    if (hitFlash > 0) {
      ctx.fillStyle = `rgba(255,255,255,${hitFlash * 0.34})`;
      ctx.fillRect(0, 0, w, h);
    }

    // Callouts
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    const fontSize = Math.max(18, Math.min(28, Math.round(w * 0.055)));
    ctx.font = `900 ${fontSize}px sans-serif`;
    for (const c of callouts) {
      ctx.save();
      ctx.globalAlpha = Math.max(0, c.life / c.maxLife);
      ctx.fillStyle = "rgba(0,0,0,0.45)";
      ctx.fillText(c.text, c.xNorm * w, c.yNorm * h + 2);
      ctx.fillStyle = c.color;
      ctx.fillText(c.text, c.xNorm * w, c.yNorm * h);
      ctx.restore();
    }

    ctx.restore();
  }

  let lastTs = 0;
  function loop(ts) {
    if (!lastTs) lastTs = ts;
    const dt = Math.min(0.045, Math.max(0, (ts - lastTs) / 1000));
    lastTs = ts;
    update(dt);
    render();
    requestAnimationFrame(loop);
  }
  requestAnimationFrame(loop);

  // Modal builders (safe DOM creation)
  function renderLevelsGrid() {
    const grid = document.getElementById("levelsGrid");
    grid.innerHTML = "";
    const maxLvl = Math.max(50, progress.unlockedLevel + 4);
    for (let lvl = 1; lvl <= maxLvl; lvl++) {
      const btn = document.createElement("button");
      btn.type = "button";
      const unlocked = lvl <= progress.unlockedLevel;
      btn.className = "level-cell" + (lvl === progress.unlockedLevel ? " current" : "") + (!unlocked ? " locked" : "");
      btn.textContent = unlocked ? String(lvl) : "\uD83D\uDD12";
      btn.disabled = !unlocked;
      if (unlocked) {
        btn.addEventListener("click", () => startRun("LEVELS", lvl));
      }
      grid.appendChild(btn);
    }
  }

  function renderShop() {
    document.getElementById("shopCoins").textContent = String(progress.coins);
    const shapesEl = document.getElementById("shapesList");
    shapesEl.innerHTML = "";
    ORB_SHAPES.forEach((s) => {
      const owned = progress.ownedShapes.includes(s.id);
      const eq = progress.equippedShape === s.id;
      const canBuy = progress.coins >= s.cost;
      const row = document.createElement("button");
      row.type = "button";
      row.className = "shop-row" + (eq ? " equipped" : "");
      row.disabled = !owned && !canBuy;

      const prev = document.createElement("span");
      prev.className = "shop-preview";
      prev.style.color = "#22D3EE";
      prev.textContent = s.id === "diamond" ? "\u25C6" : s.id === "star" ? "\u2726" : s.id === "hex" ? "\u2B22" : "\u25CF";

      const title = document.createElement("span");
      title.className = "shop-title";
      title.textContent = s.name;

      const act = document.createElement("span");
      act.className = "shop-action" + (eq ? " on" : "");
      act.textContent = eq ? "ON" : owned ? "EQUIP" : `${s.cost} \u25CF`;
      if (!owned && canBuy) act.style.color = "#FBBF24";

      row.append(prev, title, act);
      row.addEventListener("click", () => {
        if (owned) {
          progress.equippedShape = s.id;
          SoundFX.button();
        } else if (canBuy) {
          progress.coins -= s.cost;
          progress.ownedShapes.push(s.id);
          progress.equippedShape = s.id;
          SoundFX.powerUp("MAGNET");
        }
        saveProgress(progress);
        renderShop();
        refreshHomeUi();
      });
      shapesEl.appendChild(row);
    });

    const trailsEl = document.getElementById("trailsList");
    trailsEl.innerHTML = "";
    TRAIL_STYLES.forEach((t) => {
      const owned = progress.ownedTrails.includes(t.id);
      const eq = progress.equippedTrail === t.id;
      const canBuy = progress.coins >= t.cost;
      const row = document.createElement("button");
      row.type = "button";
      row.className = "shop-row" + (eq ? " equipped" : "");
      row.disabled = !owned && !canBuy;

      const prev = document.createElement("span");
      prev.className = "shop-preview";
      prev.style.color = t.color;
      prev.textContent = "\u2728";

      const title = document.createElement("span");
      title.className = "shop-title";
      title.textContent = t.name;

      const act = document.createElement("span");
      act.className = "shop-action" + (eq ? " on" : "");
      act.textContent = eq ? "ON" : owned ? "EQUIP" : `${t.cost} \u25CF`;
      if (!owned && canBuy) act.style.color = "#FBBF24";

      row.append(prev, title, act);
      row.addEventListener("click", () => {
        if (owned) {
          progress.equippedTrail = t.id;
          SoundFX.button();
        } else if (canBuy) {
          progress.coins -= t.cost;
          progress.ownedTrails.push(t.id);
          progress.equippedTrail = t.id;
          SoundFX.powerUp("MAGNET");
        }
        saveProgress(progress);
        renderShop();
        refreshHomeUi();
      });
      trailsEl.appendChild(row);
    });
  }

  function renderDaily() {
    daily = getTodayDaily();
    document.getElementById("dailyName").textContent = daily.title;
    document.getElementById("dailyDesc").textContent = daily.desc;
    document.getElementById("dailyCount").textContent = `${progress.dailyProgress} / ${daily.target}`;
    document.getElementById("dailyReward").textContent = `+${daily.reward} coins`;
    document.getElementById("dailyBar").style.width = `${Math.min(100, (progress.dailyProgress / daily.target) * 100)}%`;
    const btn = document.getElementById("btnClaimDaily");
    const ready = !progress.dailyClaimed && progress.dailyProgress >= daily.target;
    btn.disabled = !ready;
    btn.textContent = progress.dailyClaimed ? "Claimed" : "Claim";
  }

  // Bind UI events
  document.getElementById("btnPlayLevels").addEventListener("click", () => startRun("LEVELS", progress.unlockedLevel));
  document.getElementById("btnPlayEndless").addEventListener("click", () => startRun("ENDLESS", 1));
  document.getElementById("btnSwapFlip").addEventListener("click", swapPolarity);

  document.getElementById("btnPause").addEventListener("click", () => {
    if (screen === "PLAYING") {
      SoundFX.button();
      running = false;
      screen = "PAUSED";
      pauseModal.classList.remove("hidden");
    }
  });
  document.getElementById("btnResume").addEventListener("click", () => {
    SoundFX.button();
    pauseModal.classList.add("hidden");
    screen = "PLAYING";
    running = true;
  });
  document.getElementById("btnPauseRestart").addEventListener("click", () => startRun(mode, currentLevel));
  document.getElementById("btnPauseHome").addEventListener("click", goHome);

  document.getElementById("btnNextLevel").addEventListener("click", () => startRun("LEVELS", currentLevel + 1));
  document.getElementById("btnClearRestart").addEventListener("click", () => startRun("LEVELS", currentLevel));
  document.getElementById("btnClearHome").addEventListener("click", goHome);

  document.getElementById("btnPlayAgain").addEventListener("click", () => startRun(mode, currentLevel));
  document.getElementById("btnOverHome").addEventListener("click", goHome);
  document.getElementById("btnReviveAd").addEventListener("click", () => {
    if (usedRevive) return;
    SoundFX.button();
    gameOverModal.classList.add("hidden");
    window.AdManager.showRewardedRevive(() => {
      usedRevive = true;
      running = true;
      screen = "PLAYING";
      hasShield = true;
      invulnTimer = 2.2;
      obstacles = obstacles.filter((o) => o.y <= 0.45 || o.y >= 0.9);
      hudOverlay.classList.remove("hidden");
      spawnCallout("REVIVED!", 0.5, 0.52, "#38BDF8");
      SoundFX.powerUp("SHIELD");
      syncHud();
    });
  });

  document.getElementById("btnLevelsGrid").addEventListener("click", () => {
    SoundFX.button();
    renderLevelsGrid();
    levelsModal.classList.remove("hidden");
  });
  document.getElementById("btnSkins").addEventListener("click", () => {
    SoundFX.button();
    renderShop();
    skinsModal.classList.remove("hidden");
  });
  document.getElementById("btnDaily").addEventListener("click", () => {
    SoundFX.button();
    renderDaily();
    dailyModal.classList.remove("hidden");
  });
  document.getElementById("btnClaimDaily").addEventListener("click", () => {
    if (!progress.dailyClaimed && progress.dailyProgress >= daily.target) {
      progress.coins += daily.reward;
      progress.dailyClaimed = true;
      saveProgress(progress);
      SoundFX.levelClear();
      vibrate([30, 40, 50]);
      renderDaily();
      refreshHomeUi();
    }
  });

  document.getElementById("btnSettings").addEventListener("click", () => {
    SoundFX.button();
    document.getElementById("toggleSound").checked = progress.soundEnabled;
    document.getElementById("toggleVibration").checked = progress.vibrationEnabled;
    settingsModal.classList.remove("hidden");
  });
  document.getElementById("toggleSound").addEventListener("change", (e) => {
    progress.soundEnabled = e.target.checked;
    SoundFX.enabled = progress.soundEnabled;
    if (progress.soundEnabled) SoundFX.button();
    saveProgress(progress);
  });
  document.getElementById("toggleVibration").addEventListener("change", (e) => {
    progress.vibrationEnabled = e.target.checked;
    if (progress.vibrationEnabled) vibrate(16);
    saveProgress(progress);
  });
  document.getElementById("btnResetProgress").addEventListener("click", () => {
    progress = defaultProgress();
    SoundFX.enabled = progress.soundEnabled;
    saveProgress(progress);
    settingsModal.classList.add("hidden");
    refreshHomeUi();
  });

  document.querySelectorAll("[data-close]").forEach((btn) => {
    btn.addEventListener("click", () => {
      SoundFX.button();
      document.getElementById(btn.getAttribute("data-close")).classList.add("hidden");
    });
  });

  // Register offline service worker (relative path for GitHub Pages)
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    });
  }

  refreshHomeUi();
})();
