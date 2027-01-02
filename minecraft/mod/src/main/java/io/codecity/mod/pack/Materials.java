package io.codecity.mod.pack;

/**
 * What a building or a street is made of.
 *
 * @param palette one of its pack's own
 * @param part how far it is to the next style, from 0, just got to its own, to 1. That many of its
 *     parts are made as in the next one
 */
public record Materials(String palette, double part) {}
