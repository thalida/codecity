package io.codecity.core.scan;

/**
 * Someone who worked on a repo.
 *
 * @param commits how many they worked on
 * @param hue their own color, the same in every repo, from 0 to 359
 */
public record Author(String name, int commits, int hue) {}
