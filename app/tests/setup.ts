import { afterAll } from 'vitest';

// jsdom has no ResizeObserver, and modules construct one at init. The stub never
// calls back, so layout-dependent behaviour can't be tested here.
if (typeof globalThis.ResizeObserver === 'undefined') {
  globalThis.ResizeObserver = class ResizeObserver {
    observe() {}
    unobserve() {}
    disconnect() {}
  };
}

// Preact runs effects a frame after render, with a slower timer as backup. Left
// pending, that timer fires once jsdom is gone and fails whichever run it hits.
const nextFrame = globalThis.requestAnimationFrame;
const nextTask = globalThis.setTimeout;
afterAll(() => new Promise<void>((resolve) => nextFrame(() => nextTask(resolve, 0))));
