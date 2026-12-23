package io.codecity.core.client;

/** Why a city couldn't be loaded. The message is written for the player. */
public final class LoadException extends Exception {
  public enum Reason {
    BAD_ADDRESS,
    NOT_FOUND,
    UNREACHABLE,
    EMPTY,
    TOO_LARGE,
    BAD_RESPONSE,
    REFUSED
  }

  private final Reason reason;

  public LoadException(Reason reason, String message) {
    this(reason, message, null);
  }

  public LoadException(Reason reason, String message, Throwable cause) {
    super(message, cause);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
