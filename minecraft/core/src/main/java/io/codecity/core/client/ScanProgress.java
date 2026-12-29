package io.codecity.core.client;

/** What the server is doing. What isn't known yet is null. */
public sealed interface ScanProgress {
  /**
   * @param stage git's own word for the part it is at, which each go from 0 to 100 percent
   * @param megabytes how much has come in
   */
  record Cloning(String stage, Integer percent, Integer megabytes) implements ScanProgress {}

  record Scanning(Integer files) implements ScanProgress {}
}
