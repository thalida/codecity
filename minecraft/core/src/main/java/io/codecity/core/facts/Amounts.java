package io.codecity.core.facts;

import io.codecity.core.amount.Amount;
import io.codecity.core.amount.Scale;

/**
 * How much of everything there is next to the rest of its repo, all with the one formula. Each goes
 * from the smallest through the usual to the biggest there is.
 *
 * @param bytes of files with anything in them
 * @param lines of those whose lines mean anything
 * @param inside how many files are in folders at any depth
 * @param beside how many files are right in them, but for the repo itself
 * @param changed how many files commits changed
 * @param commits how many people made
 */
public record Amounts(
    Scale bytes, Scale lines, Scale inside, Scale beside, Scale changed, Scale commits) {
  /** How wide a file's building is. */
  public Amount width(FileFacts f) {
    return bytes.at(f.bytes());
  }

  /** How many floors it has. */
  public Amount height(FileFacts f) {
    return lines.at(f.lines());
  }

  /** How wide a folder's street is, and from how far it shows on the bar. */
  public Amount street(FolderFacts f) {
    return inside.at(f.inside());
  }

  /** How high its gate is. */
  public Amount gate(FolderFacts f) {
    return beside.at(f.beside());
  }

  /** How wide a commit's tree is. */
  public Amount canopy(CommitFacts c) {
    return changed.at(c.files());
  }

  /** How big someone's allay is, and how many sparkles it has. */
  public Amount person(Integer made) {
    return commits.at(made);
  }
}
