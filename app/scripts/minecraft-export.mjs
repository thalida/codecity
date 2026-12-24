// Writes CodeCity's settings and expected layouts for the Minecraft mod, whose
// Java code must reproduce them. Run through `just mc-export`.
//   --check  compare with what is committed; --large  only the big cases
import { mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, relative, resolve } from 'node:path';
import { JSDOM } from 'jsdom';
import { createServer } from 'vite';

const repo = resolve(import.meta.dirname, '../..');
const check = process.argv.includes('--check');
const large = process.argv.includes('--large');
const mainRes = resolve(repo, 'minecraft/core/src/main/resources/codecity');
const parityDir = resolve(repo, 'minecraft/core/src/test/resources/parity');
const largeDir = resolve(repo, '.local/minecraft-parity');
const coveragePath = resolve(repo, 'minecraft/settings-coverage.json');

// The mod's plaza, 48 x 56 blocks at 4 units a block.
const PLAZA = { width: 192, depth: 224 };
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

const outputs = new Map();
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

if (failures.length > 0) {
  console.error(failures.join('\n'));
  console.error('Run `just mc-export` and commit the result; see minecraft/README.md.');
  process.exit(1);
}
console.log(`${outputs.size} files ${check ? 'up to date' : 'written'}`);
process.exit(0);
