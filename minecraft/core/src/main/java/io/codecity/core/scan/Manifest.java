package io.codecity.core.scan;

import java.util.List;

/** The parts of a CodeCity scan the mod uses. Times are ISO text, or null. */
public record Manifest(
    DirNode tree, RangeStat lines, RangeStat bytes, String scannedAt, String contentSignature,
    List<Commit> commits, List<Author> authors) {}
