package io.codecity.core.scan;

/** The reply isn't a CodeCity scan. */
public class ManifestFormatException extends Exception {
  public ManifestFormatException(String message) {
    super(message);
  }

  public ManifestFormatException(String message, Throwable cause) {
    super(message, cause);
  }
}
