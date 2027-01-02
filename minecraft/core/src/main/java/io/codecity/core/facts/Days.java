package io.codecity.core.facts;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

/** The one reader of dates. All days are UTC, so everyone on every server sees the same city. */
final class Days {
  static final int SECONDS = 86400;

  private Days() {}

  /** The day of a moment, both counted from 1970. */
  static long of(long second) {
    return Math.floorDiv(second, SECONDS);
  }

  static Long of(Long second) {
    return second == null ? null : of(second.longValue());
  }

  /** The moment a scan means, in seconds from 1970, or null if it says none anyone can read. */
  static Long second(String iso) {
    if (iso == null) return null;
    try {
      return iso.length() == 10
          ? LocalDate.parse(iso).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
          : OffsetDateTime.parse(iso).toEpochSecond();
    } catch (DateTimeParseException e) {
      return null;
    }
  }
}
