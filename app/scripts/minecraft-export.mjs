// Writes CodeCity's settings, file icons and expected layouts for the Minecraft
// mod, whose Java code must reproduce them. Run through `just mc-export`.
//   --check  compare with what is committed; --large  only the big cases
import { mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, relative, resolve } from 'node:path';
import { createCanvas, loadImage } from 'canvas';
import { JSDOM } from 'jsdom';
import { createServer } from 'vite';

const repo = resolve(import.meta.dirname, '../..');
const check = process.argv.includes('--check');
const large = process.argv.includes('--large');
const mainRes = resolve(repo, 'minecraft/core/src/main/resources/codecity');
const textures = resolve(repo, 'minecraft/mod/src/main/resources/assets/codecity/textures');
const iconPackage = resolve(repo, 'app/node_modules/material-icon-theme');
const parityDir = resolve(repo, 'minecraft/core/src/test/resources/parity');
const largeDir = resolve(repo, '.local/minecraft-parity');
const coveragePath = resolve(repo, 'minecraft/settings-coverage.json');

// The mod's plaza, 48 x 56 blocks at 4 units a block.
const PLAZA = { width: 192, depth: 224 };
// Every icon has a square of this many pixels in one sheet, with room around it.
// An icon takes its building's color, so a dark badge goes behind it. It's in the last slot.
const ICON = {
  slot: 128,
  margin: 6,
  padding: 14,
  corner: 24,
  badge: '#0d0b14',
  across: 16,
  darkest: 0.45,
  sameShade: 0.05,
};
// How far a color may be off, since each kind of computer smooths edges its own way.
const SAME_COLOR = 40;
// The repo itself has no file icon, so it gets the gem its city starts at.
const GEM = {
  name: 'codecity-gem',
  svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
    <path fill="#fff" d="M12 1 5 11h7z"/><path fill="#ccc" d="M12 1v10h7z"/>
    <path fill="#999" d="M5 12.5h7V23z"/><path fill="#666" d="M12 12.5h7L12 23z"/>
  </svg>`,
};
const COVERAGE = new Set(['same', 'adapted', 'built-in', 'left-out']);

// The settings barrel reads the current URL on import, so it needs a window.
globalThis.window = new JSDOM('', { url: 'http://localhost/' }).window;

const vite = await createServer({
  configFile: resolve(repo, 'app/vite.config.js'),
  server: { middlewareMode: true, hmr: false, watch: null },
  optimizeDeps: { noDiscovery: true },
  appType: 'custom',
  logLevel: 'error',
});
const load = (path) => vite.ssrLoadModule(resolve(repo, 'app', path));

const { layoutCity } = await load('src/city/layout/algorithm.ts');
const schema = await load('src/state/settings/schema.ts');
const { getHue } = await load('src/city/components/buildings/color.ts');
const iconMap = await load('src/constants/fileIconMap.ts');
const { getFileIconName } = await load('src/utils/fileIcons.ts');
const T = await load('tests/_helpers/layoutTreeFixtures.ts');

// Finite and defined, or the export would silently pin a hole.
function solid(row, what) {
  for (const v of row) {
    if (v === undefined || (typeof v === 'number' && !Number.isFinite(v))) {
      throw new Error(`${what}: unusable value in ${JSON.stringify(row)}`);
    }
  }
  return row;
}

async function settings() {
  const out = {};
  for (const file of readdirSync(resolve(repo, 'app/src/state/settings/fields')).sort()) {
    const mod = await load(`src/state/settings/fields/${file}`);
    for (const [name, store] of Object.entries(mod)) {
      if (store === null || typeof store !== 'object') continue;
      const keys = schema.getFieldKeys(store);
      if (keys.length === 0) continue;
      out[name] = {};
      for (const key of keys) {
        const {
          kind,
          default: value,
          label,
          tip,
          min,
          max,
          step,
          options,
        } = schema.getFieldDef(store, key);
        out[name][key] = { kind, default: value, label, tip, min, max, step, options };
      }
    }
  }
  return out;
}

function checkCoverage(all) {
  let coverage = {};
  try {
    coverage = JSON.parse(readFileSync(coveragePath, 'utf8'));
  } catch {
    // Reported below, one line per setting.
  }
  const problems = [];
  for (const [store, fields] of Object.entries(all)) {
    for (const key of Object.keys(fields)) {
      if (!COVERAGE.has(coverage[store]?.[key])) problems.push(`${store}.${key} is not covered`);
    }
  }
  for (const [store, fields] of Object.entries(coverage)) {
    for (const key of Object.keys(fields)) {
      if (!all[store]?.[key]) problems.push(`${store}.${key} no longer exists`);
    }
  }
  return problems;
}

function rows(list) {
  return list.length === 0 ? '[]' : `[\n${list.map((r) => JSON.stringify(r)).join(',\n')}\n]`;
}

function layoutText(manifest, startArea) {
  const layout = layoutCity(manifest, undefined, startArea);
  const buildings = layout.buildings.map((b) =>
    solid([b.file.path, b.x, b.y, b.w, b.d, b.h, b.floors, b.orient], 'building')
  );
  const streets = layout.streets.map((s) =>
    solid(
      [s.dir.path, s.x, s.y, s.length, s.width, s.orientation, !!s.isRoot, s.joinSide ?? null],
      'street'
    )
  );
  return `{"buildings": ${rows(buildings)},\n"streets": ${rows(streets)}}`;
}

function parityText(tree) {
  const manifest = { tree, stats: T.statsFromTree(tree) };
  return [
    `{"manifest": ${JSON.stringify(manifest)},`,
    `"plain": ${layoutText(manifest)},`,
    `"reserved": ${layoutText(manifest, PLAZA)}}\n`,
  ].join('\n');
}

function edgeFiles() {
  const unmeasured = {
    name: 'unmeasured.c',
    type: 'file',
    path: 'root/unmeasured.c',
    extension: '.c',
    size: null,
    lines: null,
  };
  // The shared fixtures predate mediaKind, so none of them takes the media path.
  const media = [
    ['photo.png', 'image', 1920, 1080],
    ['tall.mp4', 'video', 1, 9999],
    ['flat.gif', 'image', 9999, 1],
    ['unsized.webp', 'image', 0, 0],
  ].map(([name, mediaKind, media_width, media_height]) => ({
    ...{ name, type: 'file', path: `root/${name}`, extension: name.slice(name.indexOf('.')) },
    ...{ size: 51200, lines: 0, binary: true, mediaKind, media_width, media_height },
  }));
  return T.mkDir('root', [...T.edgeCaseFiles('root'), ...media, unmeasured], 'root');
}

// Every way a name can sort differently between JavaScript and Java.
function names() {
  const rng = T.makeRng(4);
  const files =
    'a.c B.c b.c Á.c é.c z.c ß.c file2.c file10.c _x.c -x.c .env foo-bar.c foobar.c 文.c я.c 😀.c'.split(
      ' '
    );
  files.push('foo bar.c');
  const dirs = ['src', 'Src2', 'src-old'].map((name) => {
    const path = `root/${name}`;
    const children = Array.from({ length: 5 }, (_, i) => T.mkFile(`f${i}.c`, path, rng));
    return T.mkDir(name, children, path);
  });
  return T.mkDir('root', [...files.map((n) => T.mkFile(n, 'root', rng)), ...dirs], 'root');
}

function iconTable() {
  const { NAME_ICON, EXT_ICON, GENERIC_FILE, GENERIC_BINARY, GENERIC_FOLDER } = iconMap;
  const used = [
    ...Object.values(NAME_ICON),
    ...Object.values(EXT_ICON),
    GENERIC_FILE,
    GENERIC_BINARY,
    GENERIC_FOLDER,
    GEM.name,
  ];
  const sheet = [...new Set(used)].sort();
  return {
    across: ICON.across,
    down: Math.ceil((sheet.length + 1) / ICON.across),
    sheet,
    names: NAME_ICON,
    extensions: EXT_ICON,
    file: GENERIC_FILE,
    data: GENERIC_BINARY,
    folder: GENERIC_FOLDER,
    repo: GEM.name,
  };
}

// Turns an icon gray, its lightest color white, so the mod can give it any color.
function shade(data) {
  const lights = [];
  for (let i = 0; i < data.length; i += 4) {
    lights.push((0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2]) / 255);
  }
  const solid = lights.filter((_, p) => data[p * 4 + 3] === 255).sort((a, b) => a - b);
  const [low, high] = [solid[0], solid.at(-1)];
  // An icon of one color still has tiny differences, which must not become shades.
  const several = high - low > ICON.sameShade;
  for (const [p, light] of lights.entries()) {
    const share = several ? Math.min(1, Math.max(0, (light - low) / (high - low))) : 1;
    data.fill(255 * (ICON.darkest + (1 - ICON.darkest) * share), p * 4, p * 4 + 3);
  }
}

async function iconSheet({ sheet: names, across, down }) {
  const { slot, margin, padding, corner, badge } = ICON;
  const badgeSize = slot - 2 * margin;
  const size = badgeSize - 2 * padding;
  const canvas = createCanvas(slot * across, slot * down);
  const ctx = canvas.getContext('2d');
  const place = (i) => [(i % across) * slot + margin, Math.floor(i / across) * slot + margin];
  for (const [i, name] of names.entries()) {
    const drawn =
      name === GEM.name ? GEM.svg : readFileSync(resolve(iconPackage, `icons/${name}.svg`), 'utf8');
    const svg = new JSDOM(drawn, { contentType: 'image/svg+xml' }).window.document.documentElement;
    svg.setAttribute('width', size);
    svg.setAttribute('height', size);
    const image = await loadImage(Buffer.from(svg.outerHTML));
    const [x, y] = place(i);
    ctx.drawImage(image, x + padding, y + padding, size, size);
    const area = ctx.getImageData(x + padding, y + padding, size, size);
    shade(area.data);
    ctx.putImageData(area, x + padding, y + padding);
  }
  ctx.fillStyle = badge;
  ctx.beginPath();
  ctx.roundRect(...place(names.length), badgeSize, badgeSize, corner);
  ctx.fill();
  return canvas;
}

async function samePicture(path, canvas) {
  const { width, height } = canvas;
  const pixels = (c) => c.getContext('2d').getImageData(0, 0, width, height).data;
  const current = createCanvas(width, height);
  try {
    const image = await loadImage(path);
    if (image.width !== width || image.height !== height) return false;
    current.getContext('2d').drawImage(image, 0, 0);
  } catch {
    return false;
  }
  const [a, b] = [pixels(current), pixels(canvas)];
  for (let i = 0; i < a.length; i += 4) {
    const [alphaA, alphaB] = [a[i + 3] / 255, b[i + 3] / 255];
    if (Math.abs(a[i + 3] - b[i + 3]) > SAME_COLOR) return false;
    for (let c = i; c < i + 3; c++) {
      if (Math.abs(a[c] * alphaA - b[c] * alphaB) > SAME_COLOR) return false;
    }
  }
  return true;
}

const outputs = new Map();
const pictures = new Map();
const failures = [];
if (large) {
  for (const [name, n] of [
    ['t-10k', 10_000],
    ['t-30k', 30_000],
  ]) {
    const tree = T.genWeightedTree('root', 'root', n, 0, T.makeRng(0xc0ffee));
    outputs.set(resolve(largeDir, `${name}.json`), parityText(tree));
  }
} else {
  const all = await settings();
  if (check) failures.push(...checkCoverage(all));
  outputs.set(resolve(mainRes, 'settings-defaults.json'), `${JSON.stringify(all, null, 2)}\n`);

  const cases = {
    'one-file': T.flatTree(1, T.makeRng(1)),
    'edge-files': edgeFiles(),
    names: names(),
    'weighted-200': T.genWeightedTree('root', 'root', 200, 0, T.makeRng(2)),
    'nested-600': T.genNestedTree('root', 'root', 600, 0, T.makeRng(3)),
    'weighted-2000': T.genWeightedTree('root', 'root', 2000, 0, T.makeRng(0xc0ffee)),
  };
  // Extensions with no colour of their own, which get one from a hash.
  const unknown = ['.zzz', '', '.文', '.😀', '.verylongextension'];
  const hues = Object.fromEntries(unknown.map((ext) => [ext, getHue(ext, {})]));
  const icons = iconTable();
  outputs.set(resolve(mainRes, 'file-icons.json'), `${JSON.stringify(icons, null, 2)}\n`);
  pictures.set(resolve(textures, 'file-icons.png'), await iconSheet(icons));
  outputs.set(
    resolve(textures, 'file-icons-license.txt'),
    readFileSync(resolve(iconPackage, 'LICENSE'), 'utf8')
  );
  const files = [
    ['package.json', '.json', false, null],
    ['PACKAGE.JSON', '.JSON', false, null],
    ['data.json', '.json', false, null],
    ['Dockerfile', '', false, null],
    ['main.py', '.py', false, null],
    ['song.mp3', '.mp3', true, null],
    ['blob.zzz', '.zzz', true, null],
    ['notes.zzz', '.zzz', false, null],
    ['photo.zzz', '.zzz', true, 'image'],
  ].map(([name, extension, binary, mediaKind]) => ({ name, extension, binary, mediaKind }));
  const chosen = files.map((f) => ({ ...f, icon: getFileIconName(f) }));
  outputs.set(resolve(parityDir, 'icons.json'), `${JSON.stringify(chosen, null, 2)}\n`);

  outputs.set(resolve(parityDir, 'hues.json'), `${JSON.stringify(hues, null, 2)}\n`);

  for (const [name, tree] of Object.entries(cases)) {
    outputs.set(resolve(parityDir, `${name}.json`), parityText(tree));
  }
}
await vite.close();

for (const [path, text] of outputs) {
  if (check) {
    let current = null;
    try {
      current = readFileSync(path, 'utf8');
    } catch {
      // A missing file is out of date like any other.
    }
    if (current !== text) failures.push(`${relative(repo, path)} is out of date`);
  } else {
    mkdirSync(dirname(path), { recursive: true });
    writeFileSync(path, text);
  }
}

for (const [path, canvas] of pictures) {
  if (check) {
    if (!(await samePicture(path, canvas))) failures.push(`${relative(repo, path)} is out of date`);
  } else {
    mkdirSync(dirname(path), { recursive: true });
    writeFileSync(path, canvas.toBuffer('image/png'));
  }
}

if (failures.length > 0) {
  console.error(failures.join('\n'));
  console.error('Run `just mc-export` and commit the result; see minecraft/README.md.');
  process.exit(1);
}
console.log(`${outputs.size + pictures.size} files ${check ? 'up to date' : 'written'}`);
process.exit(0);
