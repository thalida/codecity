package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.MediaKind;
import io.codecity.core.settings.SettingsLoader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FileIconsTest {
  private static FileNode file(String name, String extension, boolean binary, MediaKind media) {
    return new FileNode(
        name, "root/" + name, extension, 1L, 1, binary, null, null, null, null, List.of(), media,
        null, null);
  }

  @Test
  void everyFileGetsTheWebAppsIcon() {
    var in = getClass().getResourceAsStream("/parity/icons.json");
    var rows =
        JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
    assertTrue(rows.size() > 5);
    for (var row : rows) {
      var o = row.getAsJsonObject();
      FileNode f =
          file(
              o.get("name").getAsString(),
              o.get("extension").getAsString(),
              o.get("binary").getAsBoolean(),
              o.get("mediaKind").isJsonNull() ? null : MediaKind.IMAGE);
      assertEquals(o.get("icon").getAsString(), FileIcons.of(f), f.name());
    }
  }

  @Test
  void everyIconHasItsOwnPlaceOnTheSheet() {
    Set<FileIcons.Spot> spots = new HashSet<>();
    for (String icon : FileIcons.all()) {
      FileIcons.Spot s = FileIcons.spot(icon);
      assertTrue(spots.add(s), icon);
      assertTrue(s.left() >= 0 && s.top() >= 0 && s.right() <= 1 && s.bottom() <= 1, icon);
    }
  }

  @Test
  void anIconFromANewerServerIsShownAsAPlainFile() {
    assertEquals(FileIcons.spot(FileIcons.of(file("x.zzz", ".zzz", false, null))),
        FileIcons.spot("made-up-tomorrow"));
  }

  @Test
  void eachColorHasFileTypesToTry() {
    var palette = SettingsLoader.worldPalette();
    for (String color : BuildingColors.families()) {
      String icon = FileIcons.example(color, palette, 0);
      assertTrue(FileIcons.all().contains(icon), color + ": " + icon);
    }
    assertNotEquals(
        FileIcons.example("blue", palette, 0), FileIcons.example("blue", palette, 1));
  }
}
