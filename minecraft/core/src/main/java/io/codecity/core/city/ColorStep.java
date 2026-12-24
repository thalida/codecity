package io.codecity.core.city;

/** How bright a building is painted, from how recently its burst of work was. */
public enum ColorStep {
  VIVID("concrete"),
  MUTED("wool"),
  FADED("terracotta");

  private final String material;

  ColorStep(String material) {
    this.material = material;
  }

  String material() {
    return material;
  }

  static ColorStep of(double recency) {
    if (recency >= 0.6) return VIVID;
    return recency >= 0.25 ? MUTED : FADED;
  }
}
