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

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.util.Mth;

record EasyModelTextureAtlasLayout(int width, int height, List<Placement> placements) {

  static final int GUTTER = 1;

  EasyModelTextureAtlasLayout {
    placements = List.copyOf(placements);
  }

  static Optional<EasyModelTextureAtlasLayout> pack(List<Size> sizes, int maxAtlasSize) {
    int widestTexture = sizes.stream().mapToInt(Size::width).max().orElse(0) + 2 * GUTTER;
    EasyModelTextureAtlasLayout smallest = null;
    for (int width = Mth.smallestEncompassingPowerOfTwo(widestTexture);
        width <= maxAtlasSize;
        width *= 2) {
      EasyModelTextureAtlasLayout layout = packRows(sizes, width);
      if (layout.height() <= maxAtlasSize
          && (smallest == null || layout.pixelCount() < smallest.pixelCount())) {
        smallest = layout;
      }
    }
    return Optional.ofNullable(smallest);
  }

  private static EasyModelTextureAtlasLayout packRows(List<Size> sizes, int width) {
    List<Integer> tallestFirst =
        IntStream.range(0, sizes.size())
            .boxed()
            .sorted(Comparator.comparingInt(index -> -sizes.get(index).height()))
            .toList();
    Placement[] placements = new Placement[sizes.size()];
    int rowX = 0;
    int rowY = 0;
    int rowHeight = 0;
    for (int index : tallestFirst) {
      int paddedWidth = sizes.get(index).width() + 2 * GUTTER;
      int paddedHeight = sizes.get(index).height() + 2 * GUTTER;
      if (rowX + paddedWidth > width) {
        rowX = 0;
        rowY += rowHeight;
        rowHeight = 0;
      }
      placements[index] = new Placement(rowX + GUTTER, rowY + GUTTER);
      rowX += paddedWidth;
      rowHeight = Math.max(rowHeight, paddedHeight);
    }
    return new EasyModelTextureAtlasLayout(
        width,
        Mth.smallestEncompassingPowerOfTwo(rowY + rowHeight),
        Arrays.asList(placements));
  }

  long pixelCount() {
    return (long) this.width * this.height;
  }

  EasyModelTextureRegion region(int index, Size size) {
    Placement placement = this.placements.get(index);
    return new EasyModelTextureRegion(
        (float) placement.x() / this.width,
        (float) placement.y() / this.height,
        (float) size.width() / this.width,
        (float) size.height() / this.height);
  }

  record Size(int width, int height) {}

  record Placement(int x, int y) {}
}
