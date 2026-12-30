package io.codecity.core.scan;

import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/** Reads a scan as a stream, because one can be over 100 MB and nested very deeply. */
public final class ManifestParser {
  // Gson stops at 255 levels by default, and each folder takes two.
  private static final int MAX_NESTING = 100_000;
  private static final RangeStat SAFE_RANGE = new RangeStat(1, 1);

  private final JsonReader in;

  private ManifestParser(JsonReader in) {
    this.in = in;
  }

  public static Manifest parse(Reader json) throws ManifestFormatException {
    return parse(json, false);
  }

  /** Reads the server's final event, which holds the scan as its "manifest". */
  public static Manifest parseReply(Reader json) throws ManifestFormatException {
    return parse(json, true);
  }

  private static Manifest parse(Reader json, boolean reply) throws ManifestFormatException {
    JsonReader in = new JsonReader(json);
    in.setNestingLimit(MAX_NESTING);
    try {
      if (reply) {
        in.beginObject();
        while (!in.nextName().equals("manifest")) in.skipValue();
      }
      return new ManifestParser(in).manifest();
    } catch (IOException | IllegalStateException | NumberFormatException | JsonParseException e) {
      throw new ManifestFormatException("Not a CodeCity scan", e);
    }
  }

  private Manifest manifest() throws IOException, ManifestFormatException {
    DirNode tree = null;
    RangeStat lines = SAFE_RANGE;
    RangeStat bytes = SAFE_RANGE;
    String scannedAt = null;
    String signature = null;
    List<Commit> commits = List.of();
    List<Author> authors = List.of();
    in.beginObject();
    while (in.hasNext()) {
      String key = in.nextName();
      if (skippedNull()) continue;
      switch (key) {
        case "tree" -> tree = tree();
        case "scanned_at" -> scannedAt = in.nextString();
        case "content_signature" -> signature = in.nextString();
        case "commits" -> commits = commits();
        case "stats" -> {
          in.beginObject();
          while (in.hasNext()) {
            String stat = in.nextName();
            if (skippedNull()) continue;
            switch (stat) {
              case "lineCountRange" -> lines = range();
              case "byteSizeRange" -> bytes = range();
              case "authors" -> authors = authors();
              default -> in.skipValue();
            }
          }
          in.endObject();
        }
        default -> in.skipValue();
      }
    }
    in.endObject();
    if (tree == null) throw new ManifestFormatException("The scan has no files in it");
    return new Manifest(tree, lines, bytes, scannedAt, signature, commits, authors);
  }

  private boolean skippedNull() throws IOException {
    if (in.peek() != JsonToken.NULL) return false;
    in.nextNull();
    return true;
  }

  private List<Commit> commits() throws IOException {
    List<Commit> out = new ArrayList<>();
    in.beginArray();
    while (in.hasNext()) {
      String sha = "";
      String date = null;
      int files = 0;
      String folder = "";
      List<String> authors = List.of();
      String subject = "";
      in.beginObject();
      while (in.hasNext()) {
        String key = in.nextName();
        if (skippedNull()) continue;
        switch (key) {
          case "sha" -> sha = in.nextString();
          case "date" -> date = in.nextString();
          case "files" -> files = in.nextInt();
          case "folder" -> folder = in.nextString();
          case "authors" -> authors = names();
          case "subject" -> subject = in.nextString();
          default -> in.skipValue();
        }
      }
      in.endObject();
      out.add(new Commit(sha, date, files, folder, authors, subject));
    }
    in.endArray();
    return List.copyOf(out);
  }

  private List<Author> authors() throws IOException {
    List<Author> out = new ArrayList<>();
    in.beginArray();
    while (in.hasNext()) {
      String name = "";
      int commits = 0;
      int hue = 0;
      in.beginObject();
      while (in.hasNext()) {
        String key = in.nextName();
        if (skippedNull()) continue;
        switch (key) {
          case "name" -> name = in.nextString();
          case "commits" -> commits = in.nextInt();
          case "hue" -> hue = in.nextInt();
          default -> in.skipValue();
        }
      }
      in.endObject();
      out.add(new Author(name, commits, hue));
    }
    in.endArray();
    return List.copyOf(out);
  }

  private List<String> names() throws IOException {
    List<String> names = new ArrayList<>();
    in.beginArray();
    while (in.hasNext()) names.add(in.nextString());
    in.endArray();
    return List.copyOf(names);
  }

  private RangeStat range() throws IOException {
    double min = 0;
    double max = 0;
    in.beginObject();
    while (in.hasNext()) {
      String key = in.nextName();
      if (skippedNull()) continue;
      switch (key) {
        case "min" -> min = in.nextDouble();
        case "max" -> max = in.nextDouble();
        default -> in.skipValue();
      }
    }
    in.endObject();
    return min == 0 && max == 0 ? SAFE_RANGE : new RangeStat(min, max);
  }

  private DirNode tree() throws IOException, ManifestFormatException {
    Deque<Draft> open = new ArrayDeque<>();
    in.beginObject();
    open.push(new Draft());
    while (true) {
      Draft draft = open.element();
      if (draft.readingChildren) {
        if (in.hasNext()) {
          in.beginObject();
          open.push(new Draft());
        } else {
          in.endArray();
          draft.readingChildren = false;
        }
      } else if (in.hasNext()) {
        property(draft);
      } else {
        in.endObject();
        TreeNode node = open.pop().build();
        if (open.isEmpty()) {
          if (node instanceof DirNode root) return root;
          throw new ManifestFormatException("The scan's root is not a folder");
        }
        open.element().children.add(node);
      }
    }
  }

  private void property(Draft d) throws IOException {
    String key = in.nextName();
    if (skippedNull()) return;
    switch (key) {
      case "children" -> {
        in.beginArray();
        d.readingChildren = true;
      }
      case "type" -> d.type = in.nextString();
      case "name" -> d.name = in.nextString();
      case "path" -> d.path = in.nextString();
      case "extension" -> d.extension = in.nextString();
      case "size" -> d.size = in.nextLong();
      case "lines" -> d.lines = in.nextInt();
      case "binary" -> d.binary = in.nextBoolean();
      case "created" -> d.created = in.nextString();
      case "modified" -> d.modified = in.nextString();
      case "edits" -> d.edits = in.nextInt();
      case "worked_on" -> d.workedOn = days(in);
      case "mediaKind" ->
          d.mediaKind =
              switch (in.nextString()) {
                case "image" -> MediaKind.IMAGE;
                case "video" -> MediaKind.VIDEO;
                default -> null;
              };
      case "media_width" -> d.mediaWidth = in.nextInt();
      case "media_height" -> d.mediaHeight = in.nextInt();
      case "descendants_count" -> d.descendantsCount = in.nextInt();
      case "children_count" -> d.childrenCount = in.nextInt();
      default -> in.skipValue();
    }
  }

  private static List<Integer> days(JsonReader in) throws IOException {
    List<Integer> days = new ArrayList<>();
    in.beginArray();
    while (in.hasNext()) days.add(in.nextInt());
    in.endArray();
    return List.copyOf(days);
  }

  /** A node whose properties are still being read; they can come in any order. */
  private static final class Draft {
    /** How many days one is. */
    private static final int WEEK = 7;

    final List<TreeNode> children = new ArrayList<>();
    boolean readingChildren;
    String type;
    String name;
    String path;
    String extension = "";
    Long size;
    Integer lines;
    boolean binary;
    String created;
    String modified;
    Integer edits;
    List<Integer> workedOn = List.of();
    MediaKind mediaKind;
    Integer mediaWidth;
    Integer mediaHeight;
    int descendantsCount;
    int childrenCount;

    /**
     * Commits soon after each other are one piece of work, so what counts is the weeks. The one it
     * was added in is the first.
     */
    private Integer changes(List<Integer> weeks) {
      return edits == null ? null : weeks.isEmpty() ? Integer.valueOf(edits + 1) : weeks.size();
    }

    /**
     * The last day of work in each week, latest first. A week starts with the first work after the
     * one before it is over, so a weekend can't make two out of one piece of work.
     */
    private static List<Integer> weeks(List<Integer> days) {
      List<Integer> out = new ArrayList<>();
      int start = 0;
      for (int day : days.reversed()) {
        if (!out.isEmpty() && day < start + WEEK) out.set(out.size() - 1, day);
        else {
          out.add(day);
          start = day;
        }
      }
      return List.copyOf(out.reversed());
    }

    TreeNode build() throws ManifestFormatException {
      if (name == null || path == null) {
        throw new ManifestFormatException("The scan has a file without a name");
      }
      return switch (type) {
        case "file" -> {
          List<Integer> weeks = weeks(workedOn);
          yield new FileNode(
              name, path, extension, size, lines, binary, created, modified, changes(weeks), weeks,
              mediaKind, mediaWidth, mediaHeight);
        }
        case "directory" ->
            new DirNode(
                name, path, Collections.unmodifiableList(children), descendantsCount,
                childrenCount);
        case null, default -> throw new ManifestFormatException("Unknown item in the scan");
      };
    }
  }
}
