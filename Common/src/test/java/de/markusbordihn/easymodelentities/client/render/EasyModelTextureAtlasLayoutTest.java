/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.easymodelentities.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.easymodelentities.client.render.EasyModelTextureAtlasLayout.Placement;
import de.markusbordihn.easymodelentities.client.render.EasyModelTextureAtlasLayout.Size;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelTextureAtlasLayoutTest {

  @Test
  @DisplayName("Textures of different sizes never share pixels, gutters included")
  void texturesDoNotOverlap() {
    List<Size> sizes =
        List.of(
            new Size(64, 64),
            new Size(128, 32),
            new Size(16, 16),
            new Size(64, 128),
            new Size(48, 80));
    EasyModelTextureAtlasLayout layout =
        EasyModelTextureAtlasLayout.pack(sizes, 4096).orElseThrow();
    boolean[][] used = new boolean[layout.width()][layout.height()];

    for (int i = 0; i < sizes.size(); i++) {
      Placement placement = layout.placements().get(i);
      for (int x = placement.x() - 1; x <= placement.x() + sizes.get(i).width(); x++) {
        for (int y = placement.y() - 1; y <= placement.y() + sizes.get(i).height(); y++) {
          assertFalse(used[x][y]);
          used[x][y] = true;
        }
      }
    }
  }

  @Test
  void regionPointsAtThePlacedTexture() {
    Size size = new Size(64, 32);
    EasyModelTextureAtlasLayout layout =
        EasyModelTextureAtlasLayout.pack(List.of(size, size), 4096).orElseThrow();
    EasyModelTextureRegion region = layout.region(1, size);
    Placement placement = layout.placements().get(1);

    assertEquals(placement.x(), region.uOffset() * layout.width());
    assertEquals(placement.y(), region.vOffset() * layout.height());
    assertEquals(64.0f, region.uScale() * layout.width());
    assertEquals(32.0f, region.vScale() * layout.height());
  }

  @Test
  void oversizedTexturesAreNotPacked() {
    assertTrue(EasyModelTextureAtlasLayout.pack(List.of(new Size(2048, 2048)), 2048).isEmpty());
  }
}
