package io.codecity.core.scan;

import java.util.List;

/**
 * One commit of a repo.
 *
 * @param date ISO text
 * @param files how many files it changed
 * @param authors everyone who worked on it, by name
 * @param subject the first line of its message
 */
public record Commit(String sha, String date, int files, List<String> authors, String subject) {}
