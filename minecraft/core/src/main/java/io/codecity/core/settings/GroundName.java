package io.codecity.core.settings;

/**
 * The name of the street someone is on, lying on its road.
 *
 * @param size how tall it is at most for someone on the ground, in blocks; 0 is none
 * @param room how much of the street's width it takes at most, from 0 to 1
 * @param screen how much of the screen's width it takes at most, from 0 to 1
 * @param ahead how many blocks in front of them it lies
 * @param below how many degrees under where they look it lies
 * @param stays for how many seconds it shows on someone's way onto a street
 * @param down how many degrees someone has to look down to see it after that
 * @param off how many blocks from a street they can be
 * @param opacity from 0 to 1
 * @param growsFrom from this many blocks up it grows, so it stays as big to the eye
 * @param fade how many seconds it takes to come and go
 * @param slides how fast it gets to a new place, in shares of the way a second
 * @param givesWay it goes once the name over the entrance is this share of its size to the eye
 */
public record GroundName(
    double size, double room, double screen, double ahead, double below, double stays,
    double down, double off, double opacity, double growsFrom, double fade, double slides,
    double givesWay) {
  /** Someone who picks this many seconds always sees it. */
  private static final double ALWAYS = 60;

  /** Whether it shows, this many seconds after someone came onto the street. */
  public boolean isShown(double since, double pitch, boolean above) {
    return above || stays >= ALWAYS || since < stays || isLookedAt(pitch);
  }

  /** Whether someone looks down for it, and not just walks onto the street. */
  public boolean isLookedAt(double pitch) {
    return pitch >= down;
  }

  /** How far in front of someone it lies, or behind them if they look down past their feet. */
  public double ahead(double up, double pitch, boolean above) {
    double most = ahead + (above ? up : 0);
    double down = pitch + below;
    return down <= 0 ? most : Math.min(most, up / Math.tan(Math.toRadians(down)));
  }

  /** How tall it is at most for someone this far above the road. */
  public double seenFrom(double up) {
    return size * Math.max(1, up / growsFrom);
  }
}
