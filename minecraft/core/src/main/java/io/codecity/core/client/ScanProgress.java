package io.codecity.core.client;

/** What the server is doing. The number is null while it isn't known. */
public sealed interface ScanProgress {
  record Cloning(Integer percent) implements ScanProgress {}

  record Scanning(Integer files) implements ScanProgress {}
}
