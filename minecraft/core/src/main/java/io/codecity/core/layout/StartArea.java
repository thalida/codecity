package io.codecity.core.layout;

/** Ground kept empty behind the start of the main street, in CodeCity units. */
public record StartArea(double width, double depth) {
  /** Room for the plaza: 48 by 56 blocks. */
  public static final StartArea PLAZA = new StartArea(192, 224);
}
