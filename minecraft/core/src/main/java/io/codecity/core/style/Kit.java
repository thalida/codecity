package io.codecity.core.style;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One style's parts and materials, from its file in codecity/kit. The README explains the files. */
public final class Kit {
  private static final Map<Style, Kit> KITS = new EnumMap<>(Style.class);

  static {
    for (Style style : Style.values()) KITS.put(style, load(style));
  }

  private final List<Section> sections = new ArrayList<>();
  private final List<Materials> materials = new ArrayList<>();
  private final List<String> roofs = new ArrayList<>();

  private Kit() {}

  public static Kit of(Style style) {
    return KITS.get(style);
  }

  public Section section(SectionKind kind, long seed) {
    List<Section> choices = sections.stream().filter(s -> s.kind() == kind).toList();
    return choices.get(Dice.pick(choices.size(), seed, kind.ordinal()));
  }

  public Materials materials(long seed) {
    return materials.get(Dice.pick(materials.size(), seed));
  }

  String roof(long seed) {
    return roofs.get(Dice.pick(roofs.size(), seed));
  }

  List<Section> sections() {
    return Collections.unmodifiableList(sections);
  }

  private static Kit load(Style style) {
    String name = style.name().toLowerCase(Locale.ROOT).replace('_', '-') + ".json";
    try (InputStream in = Kit.class.getResourceAsStream("/codecity/kit/" + name)) {
      if (in == null) throw new IllegalStateException(name + " is missing");
      return read(
          JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
              .getAsJsonObject());
    } catch (IOException e) {
      throw new IllegalStateException(name + " can't be read", e);
    }
  }

  private static Kit read(JsonObject json) {
    Kit kit = new Kit();
    Map<Character, String> keys = new HashMap<>();
    json.getAsJsonObject("keys")
        .entrySet()
        .forEach(e -> keys.put(e.getKey().charAt(0), e.getValue().getAsString()));
    for (JsonElement e : json.getAsJsonArray("sections")) {
      JsonObject s = e.getAsJsonObject();
      SectionKind kind = SectionKind.valueOf(s.get("kind").getAsString());
      List<String> blank =
          Collections.nCopies(Section.HEIGHT, kind == SectionKind.CORNER ? " " : "    ");
      List<String> outside = s.has("outside") ? strings(s.getAsJsonArray("outside")) : blank;
      kit.sections.add(new Section(kind, strings(s.getAsJsonArray("wall")), outside, keys));
    }
    for (JsonElement set : json.getAsJsonArray("trims")) {
      Map<String, List<List<String>>> roles = new HashMap<>();
      addRoles(json.getAsJsonObject("blocks"), roles);
      addRoles(set.getAsJsonObject(), roles);
      kit.materials.add(new Materials(roles));
    }
    kit.roofs.addAll(strings(json.getAsJsonArray("roofs")));
    return kit;
  }

  private static void addRoles(JsonObject from, Map<String, List<List<String>>> to) {
    for (Map.Entry<String, JsonElement> e : from.entrySet()) {
      JsonElement value = e.getValue();
      List<String> four =
          value.isJsonArray()
              ? strings(value.getAsJsonArray())
              : Collections.nCopies(Condition.values().length, value.getAsString());
      if (four.size() != Condition.values().length) {
        throw new IllegalStateException(e.getKey() + " needs a block for each condition");
      }
      to.put(e.getKey(), four.stream().map(Kit::mix).toList());
    }
  }

  private static List<String> mix(String blocks) {
    return Arrays.stream(blocks.split("\\|")).map(b -> "minecraft:" + b).toList();
  }

  private static List<String> strings(JsonArray array) {
    return array.asList().stream().map(JsonElement::getAsString).toList();
  }
}
