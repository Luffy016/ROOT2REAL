// Renders the approved SWIGO renderer (widget/swigo-character.js, unchanged) to one transparent PNG per widget pose.
// Usage: node tools/render-swigo.mjs <outDir>   (then convert to WebP; see tools/README-swigo.md)
import fs from "node:fs"; import path from "node:path"; import vm from "node:vm"; import { execFileSync } from "node:child_process";
const root = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/(\w:)/, "$1")), "..");
const out = path.resolve(process.argv[2] || "build/swigo"); fs.mkdirSync(out, { recursive: true });
const ctx = {}; vm.createContext(ctx);
vm.runInContext(fs.readFileSync(path.join(root, "widget/swigo-character.js"), "utf8") + ";this.E=E;this.svg=svg;this.opt=opt;", ctx);
ctx.opt.motion = false;                                  // widgets are static
ctx.E.pat = { ...ctx.E.happy, n: "Head pat", blush: 1, x: "sparks" }; // as in widget/app.js
const SHADES = (e) => `<g transform="translate(0 ${e.dy}) translate(95 100) scale(${e.sc}) translate(-95 -100)"><path d="M48 97 L37 91" stroke="#171B32" stroke-width="2.5" stroke-linecap="round"/><ellipse cx="60" cy="98" rx="12" ry="10.5" fill="#171B32" stroke="#73D9DC" stroke-width="1.5"/><ellipse cx="94" cy="108" rx="16" ry="13.5" fill="#171B32" stroke="#73D9DC" stroke-width="1.5"/><path d="M71 99 Q76 101 79 105" stroke="#171B32" stroke-width="2.6" fill="none" stroke-linecap="round"/><path d="M52 94 L58 91 M85 102 L92 98" stroke="#fff" stroke-width="2" opacity=".7" stroke-linecap="round"/></g>`;
const GLOW = (e, c, o) => `<g transform="translate(0 ${e.dy}) translate(95 100) scale(${e.sc}) translate(-95 -100)"><circle cx="92" cy="152" r="10" fill="${c}" opacity="${o}"/></g>`;
const star = (x, y, s) => `<path transform="translate(${x} ${y}) scale(${s})" d="M7 0 Q8 6 14 7 Q8 8 7 14 Q6 8 0 7 Q6 6 7 0Z" fill="#F4B85B" stroke="#3a3370" stroke-width=".8" stroke-linejoin="round"/>`;
const PARTS = star(22, 150, 1) + star(40, 40, .8) + star(170, 130, 1.1) + star(196, 64, .7) + star(150, 30, .9) + star(28, 98, .6);
// mood: [expression, accent, extras]. extras: shades, parts, po (pendant glow), blink (eyes shut), rot (degrees), squish.
const BASE = {
  happy: ["happy", "#F4B85B", { shades: 1 }], angry: ["angry", "#ff8a5b", {}], frustrated: ["furious", "#ff4455", {}],
  sleepy: ["sleepy", "#6376C9", { po: .15 }], focused: ["focused", "#73D9DC", {}], proud: ["proud", "#F4B85B", { parts: 1, shades: 1 }],
  celebrating: ["celebrate", "#F4B85B", { parts: 1, po: .55, shades: 1 }], comeback: ["happy", "#73D9DC", { parts: 1, shades: 1 }],
  curious: ["curious", "#6376C9", {}], pat: ["pat", "#8ff0e4", { po: .55 }],
  // reaction-only poses
  shocked: ["shocked", "#73D9DC", {}], disappointed: ["disappointed", "#6376C9", {}], idle: ["idle", "#73D9DC", {}],
};
const POSES = { ...BASE };
// Blink frames (eyes shut) for every pose whose eyes are visible and open.
// (Poses in sunglasses have no blink: the eyes are hidden.)
for (const k of ["angry", "curious", "pat", "shocked", "disappointed"])
  POSES[k + "_b"] = [BASE[k][0], BASE[k][1], { ...BASE[k][2], blink: 1 }];
POSES.pat_squish = ["pat", "#8ff0e4", { po: .55, squish: 1 }];
// Celebration sway (a full spin would clip the tail at the frame edge).
[-16, -8, 8, 16].forEach((r, i) => { POSES["celebrating_r" + (i + 1)] = ["celebrate", "#F4B85B", { parts: 1, po: .55, rot: r, shades: 1 }]; });

const edge = "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe";
for (const [name, [expr0, accent, x]] of Object.entries(POSES)) {
  let expr = expr0;
  if (x.blink) { expr = expr0 + "_blink"; ctx.E[expr] = { ...ctx.E[expr0], closed: "U", x: ctx.E[expr0].x === "zzz" ? "zzz" : ctx.E[expr0].x }; }
  const e = ctx.E[expr];
  const inner = ctx.svg(expr).replace(/<\/svg>$/, "");
  const open = inner.match(/<svg[^>]*>/)[0];
  // Whole-character transforms for spin and squish frames (around the body centre, squish anchored at the bottom).
  const tf = x.rot ? `rotate(${x.rot} 100 105)` : x.squish ? "translate(0 150) scale(1.07 0.9) translate(0 -150)" : "";
  const halo = `<defs><radialGradient id="halo"><stop offset="0" stop-color="${accent}" stop-opacity=".38"/><stop offset="1" stop-color="${accent}" stop-opacity="0"/></radialGradient></defs><circle cx="100" cy="102" r="88" fill="url(#halo)"/>`;
  // Halo behind and unrotated; body, glow, shades and sparkles move together.
  const svgDoc = open + halo + `<g transform="${tf}">` + inner.slice(open.length) + GLOW(e, accent, x.po ?? .3) + (x.shades ? SHADES(e) : "") + (x.parts ? PARTS : "") + "</g></svg>";
  const html = path.join(out, `${name}.html`);
  fs.writeFileSync(html, `<!doctype html><html><body style="margin:0;background:transparent">${svgDoc.replace('width="100%" height="100%"', 'width="600" height="498"')}</body></html>`);
  execFileSync(edge, ["--headless=new", "--disable-gpu", "--hide-scrollbars", `--screenshot=${path.join(out, name + ".png")}`, "--window-size=600,498",
    "--default-background-color=00000000", "file:///" + html.split(path.sep).join("/")], { stdio: "ignore" });
  console.log(name);
}
