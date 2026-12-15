(function () {
  "use strict";

  const DB_NAME = "moments_creeper_db";
  const DB_VERSION = 1;
  const STORE_NAME = "albums";

  const state = {
    albums: [],
    activeTag: "All",
    searchQuery: "",
    sortOrder: "desc", // 'desc' newest first, 'asc' oldest first
    theme: localStorage.getItem("moments_theme") || "light",
    activeAlbumId: null,
    lightboxIndex: 0,
    pendingFiles: [],
  };

  // DOM References
  const el = {
    appShell: document.getElementById("appShell"),
    albumStats: document.getElementById("albumStats"),
    searchToggleBtn: document.getElementById("searchToggleBtn"),
    searchBarWrap: document.getElementById("searchBarWrap"),
    searchInput: document.getElementById("searchInput"),
    clearSearchBtn: document.getElementById("clearSearchBtn"),
    sortToggleBtn: document.getElementById("sortToggleBtn"),
    themeToggleBtn: document.getElementById("themeToggleBtn"),
    filterChips: document.getElementById("filterChips"),
    mainScroll: document.getElementById("mainScroll"),
    timelineContainer: document.getElementById("timelineContainer"),
    timelineList: document.getElementById("timelineList"),
    vineSvg: document.getElementById("vineSvg"),
    vineBottomCap: document.getElementById("vineBottomCap"),
    emptyState: document.getElementById("emptyState"),
    resetFiltersBtn: document.getElementById("resetFiltersBtn"),
    addMomentBtn: document.getElementById("addMomentBtn"),

    // Album Detail Sheet
    albumModal: document.getElementById("albumModal"),
    closeAlbumBtn: document.getElementById("closeAlbumBtn"),
    addPhotosInput: document.getElementById("addPhotosInput"),
    albumFavoriteBtn: document.getElementById("albumFavoriteBtn"),
    deleteAlbumBtn: document.getElementById("deleteAlbumBtn"),
    albumDetailDate: document.getElementById("albumDetailDate"),
    albumDetailLocation: document.getElementById("albumDetailLocation"),
    albumDetailTag: document.getElementById("albumDetailTag"),
    albumDetailTitle: document.getElementById("albumDetailTitle"),
    albumDetailStory: document.getElementById("albumDetailStory"),
    albumPhotoCount: document.getElementById("albumPhotoCount"),
    albumPhotoGrid: document.getElementById("albumPhotoGrid"),

    // Create Moment Modal
    createModal: document.getElementById("createModal"),
    closeCreateBtn: document.getElementById("closeCreateBtn"),
    cancelCreateBtn: document.getElementById("cancelCreateBtn"),
    createMomentForm: document.getElementById("createMomentForm"),
    momentTitleInput: document.getElementById("momentTitleInput"),
    momentDateInput: document.getElementById("momentDateInput"),
    momentTagInput: document.getElementById("momentTagInput"),
    momentLocationInput: document.getElementById("momentLocationInput"),
    momentStoryInput: document.getElementById("momentStoryInput"),
    momentPhotosInput: document.getElementById("momentPhotosInput"),
    uploadPreviewStrip: document.getElementById("uploadPreviewStrip"),

    // Lightbox
    lightbox: document.getElementById("lightbox"),
    lightboxCounter: document.getElementById("lightboxCounter"),
    lightboxZoomBtn: document.getElementById("lightboxZoomBtn"),
    closeLightboxBtn: document.getElementById("closeLightboxBtn"),
    lightboxStage: document.getElementById("lightboxStage"),
    lightboxImg: document.getElementById("lightboxImg"),
    lightboxPrevBtn: document.getElementById("lightboxPrevBtn"),
    lightboxNextBtn: document.getElementById("lightboxNextBtn"),
    lightboxCaption: document.getElementById("lightboxCaption"),
    lightboxSub: document.getElementById("lightboxSub"),
  };

  // ---------------- IndexedDB Persistence ----------------
  function openDb() {
    return new Promise((resolve, reject) => {
      if (!("indexedDB" in window)) {
        reject(new Error("IndexedDB unavailable"));
        return;
      }
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME, { keyPath: "id" });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function loadStoredAlbums() {
    try {
      const db = await openDb();
      return await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, "readonly");
        const store = tx.objectStore(STORE_NAME);
        const req = store.getAll();
        req.onsuccess = () => resolve(req.result || []);
        req.onerror = () => reject(req.error);
      });
    } catch {
      return [];
    }
  }

  async function saveAlbum(album) {
    try {
      const db = await openDb();
      return await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, "readwrite");
        tx.objectStore(STORE_NAME).put(album);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
    } catch {
      // Fallback to in-memory only
    }
  }

  async function removeStoredAlbum(id) {
    try {
      const db = await openDb();
      return await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, "readwrite");
        tx.objectStore(STORE_NAME).delete(id);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
    } catch {
      // Fallback
    }
  }

  // ---------------- Sample Offline Albums ----------------
  function buildSampleAlbums() {
    const gen = window.MomentsArt.generateSceneDataUrl;
    return [
      {
        id: "sample-kyoto",
        title: "Autumn Maple Walk",
        date: "2026-10-18",
        location: "Arashiyama, Kyoto",
        tag: "Travel",
        favorite: true,
        story: "Crisp morning air, temple eaves framed by crimson maples, and quiet stone steps along the hillside.",
        photos: [
          {
            src: gen({
              seed: 11,
              skyTop: "#3d2c2e",
              skyMid: "#d97742",
              skyBottom: "#f4b976",
              orb: { x: 0.72, y: 0.34, r: 34, color: "#ffd89c" },
              layers: [
                { y: 0.56, amp: 26, freq: 1.2, color: "#7f332c" },
                { y: 0.68, amp: 18, freq: 1.6, color: "#4d1f1d" },
                { y: 0.82, amp: 12, freq: 2.1, color: "#271314" },
              ],
              foliage: "rgba(39, 19, 20, 0.72)",
            }),
            caption: "Morning haze over the maple ridge",
            meta: "24mm · f/2.8 · Oct 18",
          },
          {
            src: gen({
              seed: 22,
              skyTop: "#24303c",
              skyMid: "#b55d4c",
              skyBottom: "#e8a87c",
              orb: { x: 0.3, y: 0.38, r: 26, color: "#ffe5b4" },
              layers: [
                { y: 0.62, amp: 20, freq: 1.4, color: "#5e2c2b" },
                { y: 0.76, amp: 14, freq: 1.8, color: "#2b191b" },
              ],
            }),
            caption: "Lantern glow at dusk",
            meta: "35mm · f/2.0 · Oct 18",
          },
          {
            src: gen({
              seed: 33,
              skyTop: "#4b2e2b",
              skyMid: "#c96846",
              skyBottom: "#f2c57c",
              layers: [
                { y: 0.58, amp: 24, freq: 1.1, color: "#68352f" },
                { y: 0.78, amp: 15, freq: 2.0, color: "#321a1a" },
              ],
              foliage: "rgba(50, 26, 26, 0.8)",
            }),
            caption: "Creeper leaves along the wooden gate",
            meta: "50mm · f/1.8 · Oct 19",
          },
        ],
      },
      {
        id: "sample-pine",
        title: "Misty Pine Ridge",
        date: "2026-08-29",
        location: "Olympic Trail, WA",
        tag: "Nature",
        favorite: true,
        story: "Low clouds drifting through cedar and moss-draped pines after an early summer rain.",
        photos: [
          {
            src: gen({
              seed: 44,
              skyTop: "#1f3a33",
              skyMid: "#7ea897",
              skyBottom: "#d7e7dd",
              orb: { x: 0.52, y: 0.28, r: 30, color: "#f6fbf7" },
              layers: [
                { y: 0.5, amp: 28, freq: 1.0, color: "#4e7464" },
                { y: 0.64, amp: 20, freq: 1.5, color: "#2f5345" },
                { y: 0.8, amp: 14, freq: 2.2, color: "#193329" },
              ],
              foliage: "rgba(25, 51, 41, 0.75)",
            }),
            caption: "First sunbreak through the valley fog",
            meta: "28mm · f/4.0 · Aug 29",
          },
          {
            src: gen({
              seed: 55,
              skyTop: "#27473e",
              skyMid: "#628b7c",
              skyBottom: "#b6cfc2",
              layers: [
                { y: 0.56, amp: 22, freq: 1.3, color: "#355e4f" },
                { y: 0.74, amp: 16, freq: 1.9, color: "#1d3b30" },
              ],
            }),
            caption: "Ferns beside the wet switchback",
            meta: "35mm · f/2.8 · Aug 29",
          },
          {
            src: gen({
              seed: 66,
              skyTop: "#1a2f2a",
              skyMid: "#4d7466",
              skyBottom: "#9dbbae",
              layers: [
                { y: 0.54, amp: 30, freq: 0.9, color: "#2d4f43" },
                { y: 0.76, amp: 12, freq: 2.3, color: "#142720" },
              ],
            }),
            caption: "High ridge overlook before noon",
            meta: "24mm · f/5.6 · Aug 29",
          },
          {
            src: gen({
              seed: 77,
              skyTop: "#2b423b",
              skyMid: "#82a898",
              skyBottom: "#cfe0d7",
              orb: { x: 0.25, y: 0.3, r: 24, color: "#ffffff" },
              layers: [
                { y: 0.62, amp: 18, freq: 1.5, color: "#365c4e" },
                { y: 0.82, amp: 10, freq: 2.1, color: "#1a332a" },
              ],
            }),
            caption: "Quiet stream at the trailhead",
            meta: "50mm · f/2.2 · Aug 29",
          },
        ],
      },
      {
        id: "sample-coast",
        title: "Golden Hour Cove",
        date: "2026-06-12",
        location: "Big Sur Coast",
        tag: "Travel",
        favorite: false,
        story: "Salt breeze, warm cliffs glowing amber, and long waves rolling in until the stars appeared.",
        photos: [
          {
            src: gen({
              seed: 88,
              skyTop: "#2b3a67",
              skyMid: "#e07a5f",
              skyBottom: "#f2cc8f",
              orb: { x: 0.5, y: 0.48, r: 38, color: "#fff1c1" },
              layers: [
                { y: 0.63, amp: 10, freq: 2.4, color: "#3d5a80" },
                { y: 0.74, amp: 14, freq: 1.9, color: "#293241" },
                { y: 0.84, amp: 20, freq: 1.2, color: "#1d212b" },
              ],
            }),
            caption: "Sun dipping behind the sea stack",
            meta: "40mm · f/3.2 · Jun 12",
          },
          {
            src: gen({
              seed: 99,
              skyTop: "#334766",
              skyMid: "#d9826c",
              skyBottom: "#f5d1a3",
              orb: { x: 0.68, y: 0.42, r: 28, color: "#ffe9be" },
              layers: [
                { y: 0.66, amp: 12, freq: 2.1, color: "#2b425c" },
                { y: 0.82, amp: 18, freq: 1.4, color: "#1c2530" },
              ],
            }),
            caption: "Tidepool reflections on low tide",
            meta: "24mm · f/4.0 · Jun 12",
          },
        ],
      },
      {
        id: "sample-conservatory",
        title: "Glasshouse Creepers",
        date: "2026-03-04",
        location: "Botanical Conservatory",
        tag: "Nature",
        favorite: true,
        story: "Warm humid air inside iron-and-glass arches wrapped in climbing ivy and trailing ferns.",
        photos: [
          {
            src: gen({
              seed: 101,
              skyTop: "#284b36",
              skyMid: "#74a57f",
              skyBottom: "#dcead9",
              orb: { x: 0.78, y: 0.24, r: 28, color: "#f8fff2" },
              layers: [
                { y: 0.58, amp: 24, freq: 1.3, color: "#437552" },
                { y: 0.74, amp: 16, freq: 1.9, color: "#275136" },
              ],
              foliage: "rgba(21, 51, 32, 0.85)",
            }),
            caption: "Sunlight filtering through climbing vines",
            meta: "35mm · f/2.0 · Mar 04",
          },
          {
            src: gen({
              seed: 112,
              skyTop: "#1f3c2d",
              skyMid: "#5b8e69",
              skyBottom: "#c5decb",
              layers: [
                { y: 0.62, amp: 20, freq: 1.5, color: "#366747" },
                { y: 0.8, amp: 12, freq: 2.2, color: "#1e402b" },
              ],
              foliage: "rgba(18, 42, 27, 0.9)",
            }),
            caption: "Spiral staircase wrapped in ivy",
            meta: "50mm · f/1.8 · Mar 04",
          },
        ],
      },
      {
        id: "sample-rainy-cafe",
        title: "Rainy Window Notes",
        date: "2025-11-21",
        location: "Corner Roastery",
        tag: "Cozy",
        favorite: false,
        story: "Sketching UI ideas in a lined notebook while warm amber streetlamps blurred through rain.",
        photos: [
          {
            src: gen({
              seed: 130,
              skyTop: "#1b1d28",
              skyMid: "#4d3834",
              skyBottom: "#c7834c",
              particles: { count: 28, minR: 4, maxR: 16, color: "#ffd59a", maxY: 0.85 },
              layers: [
                { y: 0.74, amp: 10, freq: 1.4, color: "#282124" },
                { y: 0.86, amp: 8, freq: 2.0, color: "#151215" },
              ],
            }),
            caption: "Amber bokeh across wet pavement",
            meta: "50mm · f/1.4 · Nov 21",
          },
          {
            src: gen({
              seed: 141,
              skyTop: "#232530",
              skyMid: "#62433a",
              skyBottom: "#d6975c",
              particles: { count: 20, minR: 3, maxR: 12, color: "#ffe4b8", maxY: 0.8 },
              layers: [
                { y: 0.78, amp: 12, freq: 1.2, color: "#241d1f" },
              ],
            }),
            caption: "Late afternoon espresso & sketches",
            meta: "35mm · f/2.0 · Nov 21",
          },
        ],
      },
      {
        id: "sample-stars",
        title: "Starry Ridge Camp",
        date: "2025-07-09",
        location: "Alpine Meadow",
        tag: "Nature",
        favorite: true,
        story: "Midnight silence above the treeline with a glowing tent lantern and crisp Milky Way.",
        photos: [
          {
            src: gen({
              seed: 155,
              skyTop: "#0a1026",
              skyMid: "#1b2b4d",
              skyBottom: "#355070",
              orb: { x: 0.75, y: 0.22, r: 16, color: "#eef4ff" },
              particles: { count: 65, minR: 1, maxR: 2.6, color: "#ffffff", maxY: 0.65 },
              layers: [
                { y: 0.64, amp: 28, freq: 1.1, color: "#182238" },
                { y: 0.78, amp: 18, freq: 1.7, color: "#0f1626" },
              ],
            }),
            caption: "Clear midnight sky above camp",
            meta: "16mm · f/2.0 · 15s · Jul 09",
          },
        ],
      },
    ];
  }

  // ---------------- Utilities ----------------
  function formatDateDisplay(isoDate) {
    if (!isoDate) return "";
    const parts = isoDate.split("-").map(Number);
    if (parts.length !== 3) return isoDate;
    const d = new Date(parts[0], parts[1] - 1, parts[2]);
    return d.toLocaleDateString("en-US", {
      month: "short",
      day: "numeric",
      year: "numeric",
    });
  }

  function escapeHtml(str) {
    return String(str || "")
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;");
  }

  function readFileAsDataUrl(file) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result));
      reader.onerror = () => reject(reader.error);
      reader.readAsDataURL(file);
    });
  }

  // ---------------- Theme ----------------
  function applyTheme(theme) {
    state.theme = theme;
    document.documentElement.setAttribute("data-theme", theme);
    localStorage.setItem("moments_theme", theme);
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute("content", theme === "dark" ? "#111713" : "#FBF9F5");
    }
  }

  // ---------------- Filtering & Sorting ----------------
  function getFilteredAlbums() {
    const q = state.searchQuery.trim().toLowerCase();
    const list = state.albums.filter((album) => {
      if (state.activeTag === "Favorites" && !album.favorite) return false;
      if (
        state.activeTag !== "All" &&
        state.activeTag !== "Favorites" &&
        album.tag !== state.activeTag &&
        !album.date.startsWith(state.activeTag)
      ) {
        return false;
      }
      if (q) {
        const hay = `${album.title} ${album.location} ${album.tag} ${album.story} ${album.date}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    list.sort((a, b) => {
      return state.sortOrder === "desc"
        ? b.date.localeCompare(a.date)
        : a.date.localeCompare(b.date);
    });

    return list;
  }

  function renderFilterChips() {
    const tags = new Set(["All", "Favorites"]);
    state.albums.forEach((a) => {
      if (a.tag) tags.add(a.tag);
      if (a.date && a.date.length >= 4) tags.add(a.date.slice(0, 4));
    });

    el.filterChips.innerHTML = Array.from(tags)
      .map((tag) => {
        const active = state.activeTag === tag ? "is-active" : "";
        return `<button class="chip ${active}" type="button" data-tag="${escapeHtml(tag)}">${escapeHtml(tag)}</button>`;
      })
      .join("");
  }

  // ---------------- Creeper Timeline & Dynamic SVG Vine ----------------
  function renderTimeline() {
    const albums = getFilteredAlbums();
    const totalPhotos = state.albums.reduce((sum, a) => sum + (a.photos?.length || 0), 0);
    el.albumStats.textContent = `${state.albums.length} albums · ${totalPhotos} photos`;

    if (albums.length === 0) {
      el.timelineList.innerHTML = "";
      el.vineSvg.innerHTML = "";
      el.timelineContainer.hidden = true;
      el.emptyState.hidden = false;
      return;
    }

    el.timelineContainer.hidden = false;
    el.emptyState.hidden = true;

    el.timelineList.innerHTML = albums
      .map((album, index) => {
        // Match user's sketch: Row 0 on Right, Row 1 on Left, Row 2 on Right, ...
        const side = index % 2 === 0 ? "right" : "left";
        const cover = album.photos?.[0]?.src || "";
        const photoCount = album.photos?.length || 0;

        const cardHtml = `
          <button class="moment-card" type="button" data-album-id="${escapeHtml(album.id)}" aria-label="Open ${escapeHtml(album.title)}">
            <div class="moment-thumb-wrap">
              <img class="moment-thumb" src="${cover}" alt="${escapeHtml(album.title)}" loading="lazy" />
              ${album.favorite ? `<span class="moment-fav-dot" aria-label="Favorite">&#9829;</span>` : ""}
              <span class="moment-count-badge">${photoCount}</span>
            </div>
            <div class="moment-card-body">
              <h3 class="moment-card-title">${escapeHtml(album.title)}</h3>
            </div>
          </button>
        `;

        const metaHtml = `
          <div class="moment-meta">
            <span class="meta-line-date">${escapeHtml(formatDateDisplay(album.date))}</span>
            <span class="meta-line-sub">${escapeHtml(album.location || "Untitled place")}</span>
            ${album.tag ? `<span class="meta-tag-pill">${escapeHtml(album.tag)}</span>` : ""}
          </div>
        `;

        return `
          <article class="moment-row row--${side}" data-side="${side}" data-index="${index}">
            <div class="moment-slot-left">
              ${side === "left" ? cardHtml : metaHtml}
            </div>
            <div class="moment-slot-right">
              ${side === "right" ? cardHtml : metaHtml}
            </div>
          </article>
        `;
      })
      .join("");

    // Wait a frame so layout metrics settle, then draw the SVG creeper vine & reveal rows
    requestAnimationFrame(() => {
      drawCreeperVine();
      observeRows();
    });
  }

  function createSvgEl(tag, attrs) {
    const node = document.createElementNS("http://www.w3.org/2000/svg", tag);
    Object.entries(attrs).forEach(([k, v]) => node.setAttribute(k, String(v)));
    return node;
  }

  /**
   * Computes the organic wavy creeper vine path passing down the center,
   * bowing gently around alternating cards and sprouting curved branch tendrils + leaves.
   */
  function drawCreeperVine() {
    const svg = el.vineSvg;
    svg.innerHTML = "";

    const containerRect = el.timelineContainer.getBoundingClientRect();
    const width = containerRect.width;
    const height = containerRect.height;
    if (!width || !height) return;

    svg.setAttribute("viewBox", `0 0 ${width} ${height}`);
    const centerX = width / 2;

    const rows = Array.from(el.timelineList.querySelectorAll(".moment-row"));
    if (rows.length === 0) return;

    const topCap = el.timelineContainer.querySelector(".vine-cap--top .vine-cap-dot");
    const bottomCap = el.timelineContainer.querySelector(".vine-cap--bottom .vine-cap-dot");

    const startY = topCap
      ? topCap.getBoundingClientRect().top - containerRect.top + topCap.offsetHeight / 2
      : 10;
    const endY = bottomCap
      ? bottomCap.getBoundingClientRect().top - containerRect.top + bottomCap.offsetHeight / 2
      : height - 10;

    // Collect anchor nodes on the wavy vine for each row
    const waveAmplitude = 11; // Subtle S-wave matching the hand-drawn sketch
    const nodes = rows.map((row) => {
      const side = row.dataset.side;
      const card = row.querySelector(".moment-card");
      const cardRect = card.getBoundingClientRect();
      const rowCenterY = cardRect.top - containerRect.top + cardRect.height * 0.48;

      // In the sketch, when card is on right, vine bows slightly left (and vice-versa)
      const vineX = side === "right" ? centerX - waveAmplitude : centerX + waveAmplitude;
      const cardEdgeX =
        side === "right"
          ? cardRect.left - containerRect.left
          : cardRect.right - containerRect.left;

      return { side, vineX, y: rowCenterY, cardEdgeX };
    });

    // Build smooth cubic Bezier vine path from startY -> each node -> endY
    const points = [{ x: centerX, y: startY }, ...nodes.map((n) => ({ x: n.vineX, y: n.y })), { x: centerX, y: endY }];

    let d = `M ${points[0].x.toFixed(1)} ${points[0].y.toFixed(1)}`;
    for (let i = 0; i < points.length - 1; i++) {
      const p0 = points[i];
      const p1 = points[i + 1];
      const midY = (p0.y + p1.y) / 2;
      d += ` C ${p0.x.toFixed(1)} ${midY.toFixed(1)}, ${p1.x.toFixed(1)} ${midY.toFixed(1)}, ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}`;
    }

    svg.appendChild(createSvgEl("path", { d, class: "vine-main-shadow" }));
    svg.appendChild(createSvgEl("path", { d, class: "vine-main-path" }));

    // Draw organic branch stems, node buds, and small leaves
    nodes.forEach((node, idx) => {
      const dir = node.side === "right" ? 1 : -1;
      const stemMidX = (node.vineX + node.cardEdgeX) / 2;
      const stemCtrlY = node.y - 6;

      // Primary branch stem to the Moment card
      const branchD = `M ${node.vineX.toFixed(1)} ${node.y.toFixed(1)} Q ${stemMidX.toFixed(1)} ${stemCtrlY.toFixed(1)} ${node.cardEdgeX.toFixed(1)} ${node.y.toFixed(1)}`;
      svg.appendChild(createSvgEl("path", { d: branchD, class: "vine-branch-path" }));

      // Node bud dot on main vine
      svg.appendChild(
        createSvgEl("circle", {
          cx: node.vineX.toFixed(1),
          cy: node.y.toFixed(1),
          r: 4.2,
          class: "vine-node-dot",
        })
      );

      // Small botanical leaf sprouting on the opposite side of the branch
      const leafDir = -dir;
      const leafAngle = leafDir > 0 ? -24 : 204;
      const leafY = node.y + (idx % 2 === 0 ? -16 : 16);
      const leafX = node.vineX + leafDir * 2;
      const leafPath = "M 0 0 Q 9 -7 18 0 Q 9 7 0 0 Z";
      svg.appendChild(
        createSvgEl("path", {
          d: leafPath,
          class: "vine-leaf",
          transform: `translate(${leafX.toFixed(1)}, ${leafY.toFixed(1)}) rotate(${leafAngle})`,
        })
      );
    });
  }

  let rowObserver = null;
  function observeRows() {
    if (rowObserver) rowObserver.disconnect();
    const rows = el.timelineList.querySelectorAll(".moment-row");
    if (!("IntersectionObserver" in window)) {
      rows.forEach((r) => r.classList.add("is-visible"));
      return;
    }

    rowObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            rowObserver.unobserve(entry.target);
          }
        });
      },
      { root: el.mainScroll, threshold: 0.1 }
    );

    rows.forEach((row) => rowObserver.observe(row));
  }

  // ---------------- Album Detail Sheet ----------------
  let deleteConfirmTimer = null;

  function resetDeleteConfirm() {
    clearTimeout(deleteConfirmTimer);
    deleteConfirmTimer = null;
    el.deleteAlbumBtn.classList.remove("is-confirming");
    el.deleteAlbumBtn.innerHTML = `
      <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/>
      </svg>
    `;
  }

  function openAlbum(albumId) {
    const album = state.albums.find((a) => a.id === albumId);
    if (!album) return;
    state.activeAlbumId = albumId;
    resetDeleteConfirm();

    el.albumDetailDate.textContent = formatDateDisplay(album.date);
    el.albumDetailLocation.textContent = album.location || "Unknown location";
    el.albumDetailTag.textContent = album.tag || "Moment";
    el.albumDetailTitle.textContent = album.title;
    el.albumDetailStory.textContent = album.story || "No memory note added yet.";
    el.albumPhotoCount.textContent = `${album.photos.length} ${album.photos.length === 1 ? "photo" : "photos"}`;

    updateFavoriteButton(album.favorite);

    el.albumPhotoGrid.innerHTML = album.photos
      .map(
        (photo, i) => `
        <button class="photo-tile" type="button" data-photo-index="${i}" aria-label="View photo ${i + 1}">
          <img src="${photo.src}" alt="${escapeHtml(photo.caption || album.title)}" />
        </button>
      `
      )
      .join("");

    const sheetBody = el.albumModal.querySelector(".sheet-body");
    if (sheetBody) sheetBody.scrollTop = 0;
    el.albumModal.hidden = false;
  }

  function updateFavoriteButton(isFav) {
    el.albumFavoriteBtn.classList.toggle("is-active", Boolean(isFav));
    const svgPath = el.albumFavoriteBtn.querySelector("path");
    if (svgPath) {
      svgPath.setAttribute("fill", isFav ? "currentColor" : "none");
    }
  }

  function closeAlbum() {
    resetDeleteConfirm();
    el.albumModal.hidden = true;
    state.activeAlbumId = null;
  }

  // ---------------- Lightbox ----------------
  function openLightbox(index) {
    const album = state.albums.find((a) => a.id === state.activeAlbumId);
    if (!album || !album.photos.length) return;

    state.lightboxIndex = (index + album.photos.length) % album.photos.length;
    const photo = album.photos[state.lightboxIndex];

    el.lightboxImg.classList.remove("is-zoomed");
    el.lightboxImg.src = photo.src;
    el.lightboxImg.alt = photo.caption || album.title;
    el.lightboxCounter.textContent = `${state.lightboxIndex + 1} / ${album.photos.length}`;
    el.lightboxCaption.textContent = photo.caption || album.title;
    el.lightboxSub.textContent = photo.meta || formatDateDisplay(album.date);

    const single = album.photos.length <= 1;
    el.lightboxPrevBtn.hidden = single;
    el.lightboxNextBtn.hidden = single;

    el.lightbox.hidden = false;
  }

  function stepLightbox(delta) {
    openLightbox(state.lightboxIndex + delta);
  }

  function closeLightbox() {
    el.lightbox.hidden = true;
    el.lightboxImg.classList.remove("is-zoomed");
  }

  // ---------------- Create New Moment ----------------
  function openCreateModal() {
    state.pendingFiles = [];
    el.createMomentForm.reset();
    el.momentDateInput.value = new Date().toISOString().slice(0, 10);
    el.uploadPreviewStrip.innerHTML = "";
    el.uploadPreviewStrip.hidden = true;
    el.createModal.hidden = false;
    el.momentTitleInput.focus();
  }

  function closeCreateModal() {
    el.createModal.hidden = true;
    state.pendingFiles = [];
  }

  async function handlePendingFileSelect(files) {
    if (!files || !files.length) return;
    const urls = await Promise.all(Array.from(files).map(readFileAsDataUrl));
    state.pendingFiles = urls.map((src, i) => ({
      src,
      caption: files[i].name.replace(/\.[^/.]+$/, ""),
      meta: "Local photo",
    }));

    el.uploadPreviewStrip.innerHTML = state.pendingFiles
      .map((p) => `<img src="${p.src}" alt="${escapeHtml(p.caption)}" />`)
      .join("");
    el.uploadPreviewStrip.hidden = false;
  }

  async function handleCreateSubmit(event) {
    event.preventDefault();
    const title = el.momentTitleInput.value.trim();
    if (!title) return;

    const date = el.momentDateInput.value || new Date().toISOString().slice(0, 10);
    const tag = el.momentTagInput.value || "Travel";
    const location = el.momentLocationInput.value.trim() || "Somewhere green";
    const story = el.momentStoryInput.value.trim();

    let photos = state.pendingFiles;
    if (photos.length === 0) {
      const seed = Math.floor(Math.random() * 500) + 10;
      photos = [
        {
          src: window.MomentsArt.generateSceneDataUrl({
            seed,
            skyTop: "#264653",
            skyMid: "#7ea897",
            skyBottom: "#f4d58d",
            orb: { x: 0.64, y: 0.32, r: 28, color: "#fff5d6" },
            layers: [
              { y: 0.58, amp: 24, freq: 1.2, color: "#3b6b47" },
              { y: 0.76, amp: 14, freq: 1.9, color: "#1d3b29" },
            ],
            foliage: "rgba(25, 50, 34, 0.8)",
          }),
          caption: title,
          meta: formatDateDisplay(date),
        },
      ];
    }

    const newAlbum = {
      id: `moment-${Date.now()}`,
      title,
      date,
      location,
      tag,
      favorite: false,
      story,
      photos,
    };

    state.albums.unshift(newAlbum);
    await saveAlbum(newAlbum);

    closeCreateModal();
    renderFilterChips();
    renderTimeline();
    el.mainScroll.scrollTo({ top: 0, behavior: "smooth" });
  }

  // ---------------- Event Wiring ----------------
  function bindEvents() {
    el.themeToggleBtn.addEventListener("click", () => {
      applyTheme(state.theme === "light" ? "dark" : "light");
    });

    el.searchToggleBtn.addEventListener("click", () => {
      const isHidden = el.searchBarWrap.hidden;
      el.searchBarWrap.hidden = !isHidden;
      el.searchToggleBtn.classList.toggle("is-active", isHidden);
      if (isHidden) {
        el.searchInput.focus();
      } else {
        el.searchInput.value = "";
        state.searchQuery = "";
        el.clearSearchBtn.hidden = true;
        renderTimeline();
      }
    });

    el.searchInput.addEventListener("input", () => {
      state.searchQuery = el.searchInput.value;
      el.clearSearchBtn.hidden = !state.searchQuery;
      renderTimeline();
    });

    el.clearSearchBtn.addEventListener("click", () => {
      el.searchInput.value = "";
      state.searchQuery = "";
      el.clearSearchBtn.hidden = true;
      renderTimeline();
      el.searchInput.focus();
    });

    el.sortToggleBtn.addEventListener("click", () => {
      state.sortOrder = state.sortOrder === "desc" ? "asc" : "desc";
      el.sortToggleBtn.title = state.sortOrder === "desc" ? "Newest first" : "Oldest first";
      el.sortToggleBtn.style.transform = state.sortOrder === "asc" ? "rotate(180deg)" : "";
      renderTimeline();
    });

    el.filterChips.addEventListener("click", (e) => {
      const chip = e.target.closest("[data-tag]");
      if (!chip) return;
      state.activeTag = chip.dataset.tag;
      renderFilterChips();
      renderTimeline();
    });

    el.resetFiltersBtn.addEventListener("click", () => {
      state.activeTag = "All";
      state.searchQuery = "";
      el.searchInput.value = "";
      el.clearSearchBtn.hidden = true;
      renderFilterChips();
      renderTimeline();
    });

    el.timelineList.addEventListener("click", (e) => {
      const card = e.target.closest("[data-album-id]");
      if (card) {
        openAlbum(card.dataset.albumId);
      }
    });

    // Album sheet actions
    el.closeAlbumBtn.addEventListener("click", closeAlbum);
    el.albumModal.addEventListener("click", (e) => {
      if (e.target === el.albumModal) closeAlbum();
    });

    el.albumFavoriteBtn.addEventListener("click", async () => {
      const album = state.albums.find((a) => a.id === state.activeAlbumId);
      if (!album) return;
      album.favorite = !album.favorite;
      updateFavoriteButton(album.favorite);
      await saveAlbum(album);
      renderTimeline();
    });

    el.addPhotosInput.addEventListener("change", async (e) => {
      const album = state.albums.find((a) => a.id === state.activeAlbumId);
      const files = e.target.files;
      if (!album || !files || !files.length) return;
      const urls = await Promise.all(Array.from(files).map(readFileAsDataUrl));
      urls.forEach((src, i) => {
        album.photos.push({
          src,
          caption: files[i].name.replace(/\.[^/.]+$/, ""),
          meta: "Added photo",
        });
      });
      e.target.value = "";
      await saveAlbum(album);
      openAlbum(album.id);
      renderTimeline();
    });

    el.deleteAlbumBtn.addEventListener("click", async () => {
      const album = state.albums.find((a) => a.id === state.activeAlbumId);
      if (!album) return;
      if (!el.deleteAlbumBtn.classList.contains("is-confirming")) {
        el.deleteAlbumBtn.classList.add("is-confirming");
        el.deleteAlbumBtn.textContent = "Delete?";
        deleteConfirmTimer = setTimeout(resetDeleteConfirm, 3000);
        return;
      }
      resetDeleteConfirm();
      state.albums = state.albums.filter((a) => a.id !== album.id);
      await removeStoredAlbum(album.id);
      closeAlbum();
      renderFilterChips();
      renderTimeline();
    });

    el.albumPhotoGrid.addEventListener("click", (e) => {
      const tile = e.target.closest("[data-photo-index]");
      if (tile) {
        openLightbox(Number(tile.dataset.photoIndex));
      }
    });

    // Create modal
    el.addMomentBtn.addEventListener("click", openCreateModal);
    el.closeCreateBtn.addEventListener("click", closeCreateModal);
    el.cancelCreateBtn.addEventListener("click", closeCreateModal);
    el.createModal.addEventListener("click", (e) => {
      if (e.target === el.createModal) closeCreateModal();
    });
    el.momentPhotosInput.addEventListener("change", (e) => {
      handlePendingFileSelect(e.target.files);
    });
    el.createMomentForm.addEventListener("submit", handleCreateSubmit);

    // Lightbox navigation & touch swipe
    el.closeLightboxBtn.addEventListener("click", closeLightbox);
    el.lightboxPrevBtn.addEventListener("click", () => stepLightbox(-1));
    el.lightboxNextBtn.addEventListener("click", () => stepLightbox(1));
    el.lightboxZoomBtn.addEventListener("click", () => {
      el.lightboxImg.classList.toggle("is-zoomed");
    });
    el.lightboxImg.addEventListener("dblclick", () => {
      el.lightboxImg.classList.toggle("is-zoomed");
    });

    let touchStartX = 0;
    el.lightboxStage.addEventListener(
      "touchstart",
      (e) => {
        touchStartX = e.changedTouches[0].clientX;
      },
      { passive: true }
    );
    el.lightboxStage.addEventListener(
      "touchend",
      (e) => {
        const dx = e.changedTouches[0].clientX - touchStartX;
        if (Math.abs(dx) > 45) {
          stepLightbox(dx < 0 ? 1 : -1);
        }
      },
      { passive: true }
    );

    // Keyboard shortcuts
    document.addEventListener("keydown", (e) => {
      if (!el.lightbox.hidden) {
        if (e.key === "Escape") closeLightbox();
        if (e.key === "ArrowLeft") stepLightbox(-1);
        if (e.key === "ArrowRight") stepLightbox(1);
      } else if (!el.createModal.hidden && e.key === "Escape") {
        closeCreateModal();
      } else if (!el.albumModal.hidden && e.key === "Escape") {
        closeAlbum();
      }
    });

    // Redraw vine accurately when window resizes
    let resizeTimer = null;
    window.addEventListener("resize", () => {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(drawCreeperVine, 80);
    });
  }

  // ---------------- Bootstrap ----------------
  async function init() {
    applyTheme(state.theme);
    bindEvents();

    const stored = await loadStoredAlbums();
    if (stored.length > 0) {
      state.albums = stored;
    } else {
      const samples = buildSampleAlbums();
      state.albums = samples;
      // Persist initial sample albums in IndexedDB so edits/favorites stick
      await Promise.all(samples.map(saveAlbum));
    }

    renderFilterChips();
    renderTimeline();
  }

  init();
})();
