// Leaving a view: what its canvas published has to be gone before the next view
// mounts, or that view starts work on a city that is being torn down.
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render } from 'preact';

const dispose = vi.hoisted(() => vi.fn());
// jsdom has no WebGL, and none of this is about what the city draws.
vi.mock('@/city', () => ({
  createCity: vi.fn(async () => ({ dispose, invalidateLayoutCache: vi.fn() })),
}));
vi.mock('@/state/settings/reactions', () => ({ attachSettingsReactions: () => () => {} }));

import { City, CityVariant } from '@/city/City';
import { BACKDROP_HANDLE, SCENE_HANDLE } from '@/city/sceneHandle';
import { useHomeBackdrop } from '@/hooks/useHomeBackdrop';
import { BACKDROP_CITY, BackdropKind } from '@/state/stores/source';
import { drainAsync } from '../_helpers/preact';

function Landing() {
  useHomeBackdrop();
  return null;
}

describe('leaving a view', () => {
  let container: HTMLDivElement;

  beforeEach(() => {
    container = document.createElement('div');
    document.body.appendChild(container);
    dispose.mockClear();
  });

  afterEach(() => {
    render(null, container);
    container.remove();
  });

  it.each([
    [CityVariant.Scene, SCENE_HANDLE],
    [CityVariant.Backdrop, BACKDROP_HANDLE],
  ])('withdraws and disposes the %s city at once', async (variant, slot) => {
    render(<City variant={variant} />, container);
    // An effect waits for a frame, which jsdom ticks at ~16ms.
    await drainAsync(25, 5);
    expect(slot.value).not.toBeNull();

    render(null, container);
    expect(slot.value).toBeNull();
    expect(dispose).toHaveBeenCalledOnce();
  });

  it('forgets the backdrop at once, not after the next landing has painted one', async () => {
    render(<Landing />, container);
    await drainAsync(25, 5);
    render(null, container);

    const next = { src: 'https://github.com/o/r', label: 'o/r', kind: BackdropKind.Recent };
    BACKDROP_CITY.value = next;
    await drainAsync(25, 5);
    expect(BACKDROP_CITY.value).toEqual(next);
  });
});
