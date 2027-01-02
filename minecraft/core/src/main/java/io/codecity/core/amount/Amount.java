package io.codecity.core.amount;

/**
 * How much of something there is, which is all that what you see, hear and where it goes may know.
 *
 * @param share from 0 for the least to 1 for the most
 */
public record Amount(double share) {
  /** What nobody knows, and where everything is if nothing differs. */
  public static final Amount MIDDLE = new Amount(0.5);

  public Amount {
    share = Math.clamp(share, 0, 1);
  }

  /** What slides between two ends. */
  public double between(double from, double to) {
    return from + (to - from) * share;
  }

  /** Which of so many parts, each as long as the others, counted from 0. */
  public int step(int many) {
    return (int) Math.min(many - 1, many * share);
  }

  /** What is left, from all of it down to this much. */
  public double kept(double least) {
    return between(1, least);
  }

  /**
   * Whole things out of a share, such as 2 bats in most places and 3 in some for 2.3.
   *
   * @param luck of this one place, from 0 up to 1, so it always gets the same
   */
  public int whole(double most, double luck) {
    return (int) (most * share + luck);
  }
}
