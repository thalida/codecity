package io.codecity.core.scan;

import java.util.List;

/**
 * One commit of a repo.
 *
 * @param date ISO text
 * @param files how many files it changed, or null if nobody knows
 * @param folder where most of those are now, or empty for the top one or all over the repo
 * @param authors everyone who worked on it, by name
 * @param subject the first line of its message
 */
public record Commit(
    String sha, String date, Integer files, String folder, List<String> authors, String subject) {}
