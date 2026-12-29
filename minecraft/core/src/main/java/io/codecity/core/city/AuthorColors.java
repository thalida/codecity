package io.codecity.core.city;

/** The color of each author, as bright and as strong as the web app's. A port of authorColor.ts. */
public final class AuthorColors {
  private static final double LIGHT = 0.78;
  private static final double STRONG = 0.18;

  private AuthorColors() {}

  /** As red, green and blue. */
  public static int of(int hue) {
    double a = STRONG * Math.cos(Math.toRadians(hue));
    double b = STRONG * Math.sin(Math.toRadians(hue));
    double l = Math.pow(LIGHT + 0.3963377774 * a + 0.2158037573 * b, 3);
    double m = Math.pow(LIGHT - 0.1055613458 * a - 0.0638541728 * b, 3);
    double s = Math.pow(LIGHT - 0.0894841775 * a - 1.291485548 * b, 3);
    return part(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s) << 16
        | part(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s) << 8
        | part(-0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s);
  }

  private static int part(double linear) {
    double x = Math.clamp(linear, 0, 1);
    return (int) Math.round(255 * (x <= 0.0031308 ? 12.92 * x : 1.055 * Math.pow(x, 1 / 2.4) - 0.055));
  }
}
