package io.codecity.core.tree;

/**
 * How something speeds up toward the lowest part of its way around and slows down on the way up,
 * like a planet around its sun, so once around takes as long as at one speed. Both ways to count
 * how far along it is start at the lowest part, in radians.
 *
 * @param much from 0, always the same speed, to under 1, almost still at the top
 */
public record Swoop(double much) {
  private static final double MOST = 0.95;
  private static final int TRIES = 12;

  public Swoop {
    much = Math.clamp(much, 0, MOST);
  }

  /** How far along it would be at one speed, for where it is. */
  public double even(double turn) {
    return turn - much * Math.sin(turn);
  }

  /** Where it is, for how far along it would be at one speed. */
  public double turn(double even) {
    double whole = 2 * Math.PI * Math.rint(even / (2 * Math.PI));
    double part = even - whole;
    // Kepler's equation has no direct answer, but this gets to it from here every time.
    double turn = part == 0 ? 0 : Math.copySign(Math.PI, part);
    for (int i = 0; i < TRIES; i++) turn -= (even(turn) - part) / (1 - much * Math.cos(turn));
    return whole + turn;
  }

  /** How many times its usual speed it goes there. */
  public double pace(double turn) {
    return 1 / (1 - much * Math.cos(turn));
  }
}
