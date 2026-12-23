// Production settings defaults, so the sizes match the cities people see.

import { describe, it, expect } from 'vitest';
import { layoutCity } from '@/city/layout/algorithm';
import type { StartArea } from '@/city/layout/algorithm';
import { rectOfBuilding, rectOfStreet } from '@/city/layout/rect';
import {
  assertNoOverlap,
  assertTreeRespecting,
  assertTJunctionsValid,
} from '../../_helpers/layoutAsserts';
import {
  flatTree,
  genWeightedTree,
  makeRng,
  statsFromTree,
} from '../../_helpers/layoutTreeFixtures';

// The Minecraft plaza: 48 × 56 blocks at 4 world units a block.
const PLAZA: StartArea = { width: 192, depth: 224 };

const SIZES = [1, 3, 10, 40, 200, 1000, 4000];
const SEEDS = [1, 2, 3, 4, 5];
const CASES = SIZES.flatMap((size) => SEEDS.map((seed) => [size, seed] as const));

function repo(size: number, seed: number) {
  const tree = genWeightedTree('root', 'root', size, 0, makeRng(seed));
  return { tree, stats: statsFromTree(tree) };
}

/** Everything but the main street that covers some of the start area. */
function intruders(layout: ReturnType<typeof layoutCity>, area: StartArea): number {
  const rects = [
    ...layout.streets.filter((s) => !s.isRoot).map(rectOfStreet),
    ...layout.buildings.map(rectOfBuilding),
  ];
  const EPS = 1e-6;
  return rects.filter(
    (r) =>
      r.x - r.w / 2 < -EPS &&
      r.x + r.w / 2 > -area.depth + EPS &&
      r.y - r.d / 2 < area.width / 2 - EPS &&
      r.y + r.d / 2 > -area.width / 2 + EPS
  ).length;
}

describe('layoutCity start area', () => {
  // Without this the test below could pass on cities that never needed the space.
  it('has cities that would otherwise build over it', () => {
    const covered = CASES.filter(([size, seed]) => intruders(layoutCity(repo(size, seed)), PLAZA));
    expect(covered.length).toBeGreaterThan(0);
  });

  it.each(CASES)('keeps it clear for %i files, seed %i', (size, seed) => {
    const layout = layoutCity(repo(size, seed), undefined, PLAZA);
    expect(intruders(layout, PLAZA)).toBe(0);
    assertNoOverlap(layout);
    assertTreeRespecting(layout);
    assertTJunctionsValid(layout);
  });

  it('places every file and folder it would without one', () => {
    const plain = layoutCity(repo(1000, 1));
    const reserved = layoutCity(repo(1000, 1), undefined, PLAZA);
    const paths = (l: typeof plain) => l.buildings.map((b) => b.file.path).sort();
    expect(paths(reserved)).toEqual(paths(plain));
    expect(reserved.streets).toHaveLength(plain.streets.length);
  });

  it('leaves the main street starting in the same place', () => {
    const root = layoutCity(repo(1000, 1), undefined, PLAZA).streets.find((s) => s.isRoot)!;
    expect(root.x - root.length / 2).toBeCloseTo(0);
    expect(root.y).toBe(0);
  });

  it('changes nothing for a city that never reaches it', () => {
    const tree = flatTree(20, makeRng(1));
    const manifest = { tree, stats: statsFromTree(tree) };
    expect(layoutCity(manifest, undefined, PLAZA)).toEqual(layoutCity(manifest));
  });
});
