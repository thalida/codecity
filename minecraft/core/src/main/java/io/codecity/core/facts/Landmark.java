package io.codecity.core.facts;

import io.codecity.core.settings.SettingsLoader;

/** What the map marks, in the order its key has them. Only the portal isn't the most of anything. */
public enum Landmark {
  OLDEST("FILE", "Oldest file"),
  LATEST("FILE", "Newest edit"),
  MOST_EDITED("FILE", "Most edited"),
  LONGEST("FILE", "Longest file"),
  BIGGEST_FILE("FILE", "Biggest file"),
  FIRST_COMMIT("COMMIT", "Oldest commit"),
  LAST_COMMIT("COMMIT", "Newest commit"),
  BIGGEST_COMMIT("COMMIT", "Biggest commit"),
  BIGGEST_FOLDER("FOLDER", "Biggest folder"),
  FRESHEST("FOLDER", "Freshest folder"),
  STALEST("FOLDER", "Stalest folder"),
  PORTAL("PORTAL", "Lobby portal");

  private final String type;
  private final String says;

  Landmark(String type, String says) {
    this.type = type;
    this.says = says;
  }

  public String says() {
    return says;
  }

  /** What its pin and its name have. All places of one type share it. */
  public int color() {
    return SettingsLoader.mapPinColor(type);
  }
}
