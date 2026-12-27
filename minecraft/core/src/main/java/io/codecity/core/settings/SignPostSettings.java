package io.codecity.core.settings;

/** What the sign posts at crossings are made of, or a height of 0 for none. */
public record SignPostSettings(int height, String post, String sign, String light) {}
