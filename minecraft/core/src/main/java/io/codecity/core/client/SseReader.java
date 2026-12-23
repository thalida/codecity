package io.codecity.core.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.Predicate;

/** Splits a server-sent event stream into events, keeping only the data that is wanted. */
final class SseReader {
  record Event(String name, byte[] data) {}

  private final InputStream in;
  private final Predicate<String> wanted;
  private final byte[] buffer = new byte[64 * 1024];
  private int at;
  private int end;
  private boolean skipNewline;

  SseReader(InputStream in, Predicate<String> wanted) {
    this.in = in;
    this.wanted = wanted;
  }

  /** The next event, or null when the stream ends. A half-received event is dropped. */
  Event next() throws IOException {
    String name = "";
    ByteArrayOutputStream data = null;
    Bytes line = new Bytes();
    while (readLine(line)) {
      if (line.size() == 0) {
        if (data != null && wanted.test(name)) return new Event(name, data.toByteArray());
        name = "";
        data = null;
        continue;
      }
      int colon = line.indexOfColon();
      String field = line.text(0, colon < 0 ? line.size() : colon);
      int from = colon < 0 ? line.size() : colon + 1;
      if (from < line.size() && line.at(from) == ' ') from++;
      if (field.equals("event")) {
        name = line.text(from, line.size());
      } else if (field.equals("data")) {
        if (data == null) data = new ByteArrayOutputStream();
        else data.write('\n');
        if (wanted.test(name)) line.copyTo(data, from);
      }
    }
    return null;
  }

  /** Reads up to \n, \r or \r\n. False when the stream ends first. */
  private boolean readLine(Bytes line) throws IOException {
    line.reset();
    while (true) {
      if (at == end) {
        end = in.read(buffer);
        at = 0;
        if (end < 0) {
          end = 0;
          return false;
        }
        continue;
      }
      if (skipNewline) {
        skipNewline = false;
        if (buffer[at] == '\n') {
          at++;
          continue;
        }
      }
      int start = at;
      while (at < end && buffer[at] != '\n' && buffer[at] != '\r') at++;
      line.write(buffer, start, at - start);
      if (at < end) {
        skipNewline = buffer[at++] == '\r';
        return true;
      }
    }
  }

  /** A line's bytes, readable without copying, since one can hold a whole scan. */
  private static final class Bytes extends ByteArrayOutputStream {
    byte at(int i) {
      return buf[i];
    }

    int indexOfColon() {
      for (int i = 0; i < count; i++) if (buf[i] == ':') return i;
      return -1;
    }

    String text(int from, int to) {
      return new String(buf, from, to - from, java.nio.charset.StandardCharsets.UTF_8);
    }

    void copyTo(ByteArrayOutputStream out, int from) {
      out.write(buf, from, count - from);
    }
  }
}
