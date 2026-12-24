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

import de.markusbordihn.easymodelentities.data.model.CubeFaceVisibility;
import de.markusbordihn.easymodelentities.data.model.FaceUv;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFaceUvs;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModel;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModelCube;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModelPart;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelTextureAtlasCacheTest {

  private static BakedModelCube cube(
      int textureIndex, float maxU, CubeFaceVisibility faceVisibility) {
    FaceUv uv = new FaceUv(0.0f, 0.0f, maxU, 1.0f);
    return new BakedModelCube(
        new int[] {0, 0},
        new ModelCubeFaceUvs(uv, uv, uv, uv, uv, uv),
        Vec3f.ZERO,
        new Vec3f(1.0f, 1.0f, 1.0f),
        false,
        textureIndex,
        faceVisibility);
  }

  @Test
  @DisplayName("A texture that repeats on any visible face stays out of the atlas")
  void repeatingTexturesAreExcluded() {
    BakedModelPart child =
        new BakedModelPart(
            "child",
            Vec3f.ZERO,
            Vec3f.ZERO,
            List.of(
                cube(1, 2.0f, CubeFaceVisibility.ALL), cube(2, 2.0f, CubeFaceVisibility.NONE)),
            List.of());
    BakedModel bakedModel =
        new BakedModel(
            ResourceLocation.fromNamespaceAndPath("example", "repeating"),
            64,
            64,
            List.of(
                new BakedModelPart(
                    "root",
                    Vec3f.ZERO,
                    Vec3f.ZERO,
                    List.of(
                        cube(0, 1.0f, CubeFaceVisibility.ALL),
                        cube(1, 1.0f, CubeFaceVisibility.ALL)),
                    List.of(child))));

    assertEquals(Set.of(0, 2), EasyModelTextureAtlasCache.textureIndicesWithinBounds(bakedModel));
  }
}
