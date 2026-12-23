package io.codecity.core.layout;

/** A building's width, depth and height in CodeCity units. An empty file has 0 floors. */
public record BuildingSize(double w, double d, double h, int floors) {}
