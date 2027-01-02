package io.codecity.core.facts;

/**
 * Someone who worked on a repo.
 *
 * @param commits how many they worked on, or null if nobody knows
 * @param hue their own color, the same in every repo, from 0 to 359
 */
public record Person(String name, Integer commits, int hue) {}
