/**
 * Offline procedural artwork generator for sample Moments albums.
 * Produces rich data-URL landscapes & botanical compositions on an HTML5 canvas
 * so the prototype runs 100% offline with zero broken external image links.
 */
(function (global) {
  function generateSceneDataUrl(opts) {
    const width = opts.width || 640;
    const height = opts.height || 480;
    const canvas = document.createElement("canvas");
    canvas.width = width;
    canvas.height = height;
    const ctx = canvas.getContext("2d");

    // Sky / background gradient
    const sky = ctx.createLinearGradient(0, 0, 0, height);
    sky.addColorStop(0, opts.skyTop || "#264653");
    sky.addColorStop(0.58, opts.skyMid || "#e9c46a");
    sky.addColorStop(1, opts.skyBottom || "#e76f51");
    ctx.fillStyle = sky;
    ctx.fillRect(0, 0, width, height);

    // Sun / moon glow
    if (opts.orb) {
      const { x, y, r, color } = opts.orb;
      const glow = ctx.createRadialGradient(x * width, y * height, r * 0.15, x * width, y * height, r * 2.6);
      glow.addColorStop(0, color);
      glow.addColorStop(0.35, color + "99");
      glow.addColorStop(1, "transparent");
      ctx.fillStyle = glow;
      ctx.beginPath();
      ctx.arc(x * width, y * height, r * 2.6, 0, Math.PI * 2);
      ctx.fill();

      ctx.fillStyle = color;
      ctx.beginPath();
      ctx.arc(x * width, y * height, r, 0, Math.PI * 2);
      ctx.fill();
    }

    // Optional stars / bokeh dots
    if (opts.particles) {
      const seedBase = opts.seed || 17;
      for (let i = 0; i < opts.particles.count; i++) {
        const px = ((Math.sin(seedBase * (i + 1) * 12.9898) * 43758.5453) % 1 + 1) % 1;
        const py = ((Math.sin(seedBase * (i + 3) * 78.233) * 19341.123) % 1 + 1) % 1;
        const pr = opts.particles.minR + ((i * 7) % 10) * 0.1 * (opts.particles.maxR - opts.particles.minR);
        ctx.fillStyle = opts.particles.color;
        ctx.globalAlpha = 0.25 + ((i % 5) * 0.14);
        ctx.beginPath();
        ctx.arc(px * width, py * height * (opts.particles.maxY || 0.7), pr, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.globalAlpha = 1;
    }

    // Layered hills / mountains / waves
    (opts.layers || []).forEach((layer, idx) => {
      ctx.fillStyle = layer.color;
      ctx.beginPath();
      const baseY = layer.y * height;
      ctx.moveTo(0, height);
      ctx.lineTo(0, baseY);
      const steps = 8;
      for (let s = 0; s <= steps; s++) {
        const sx = (s / steps) * width;
        const wave = Math.sin(s * (layer.freq || 1.1) + idx * 1.9 + (opts.seed || 1)) * (layer.amp || 22);
        const sy = baseY + wave;
        if (s === 0) {
          ctx.lineTo(sx, sy);
        } else {
          const prevX = ((s - 1) / steps) * width;
          const prevWave = Math.sin((s - 1) * (layer.freq || 1.1) + idx * 1.9 + (opts.seed || 1)) * (layer.amp || 22);
          const cpX = (prevX + sx) / 2;
          ctx.quadraticCurveTo(prevX, baseY + prevWave, cpX, (baseY + prevWave + sy) / 2);
          if (s === steps) ctx.lineTo(sx, sy);
        }
      }
      ctx.lineTo(width, height);
      ctx.closePath();
      ctx.fill();
    });

    // Optional botanical creeper silhouette framing corner
    if (opts.foliage) {
      ctx.strokeStyle = opts.foliage;
      ctx.fillStyle = opts.foliage;
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.moveTo(width * 0.04, 0);
      ctx.bezierCurveTo(width * 0.12, height * 0.25, width * 0.04, height * 0.45, width * 0.18, height * 0.68);
      ctx.stroke();

      const leafAnchors = [
        [0.08, 0.16, -0.5],
        [0.09, 0.34, 0.6],
        [0.11, 0.51, -0.45],
        [0.16, 0.64, 0.5],
      ];
      leafAnchors.forEach(([lx, ly, angle]) => {
        ctx.save();
        ctx.translate(lx * width, ly * height);
        ctx.rotate(angle);
        ctx.beginPath();
        ctx.moveTo(0, 0);
        ctx.quadraticCurveTo(18, -12, 34, 0);
        ctx.quadraticCurveTo(18, 12, 0, 0);
        ctx.fill();
        ctx.restore();
      });
    }

    // Subtle film grain vignette
    const vignette = ctx.createRadialGradient(
      width / 2,
      height / 2,
      width * 0.25,
      width / 2,
      height / 2,
      width * 0.72
    );
    vignette.addColorStop(0, "transparent");
    vignette.addColorStop(1, "rgba(10, 12, 10, 0.24)");
    ctx.fillStyle = vignette;
    ctx.fillRect(0, 0, width, height);

    return canvas.toDataURL("image/jpeg", 0.86);
  }

  global.MomentsArt = {
    generateSceneDataUrl,
  };
})(window);
