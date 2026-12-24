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

import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModel;
import de.markusbordihn.easymodelentities.data.model.bake.ModelBounds;
import de.markusbordihn.easymodelentities.data.profile.ModelBodyType;
import de.markusbordihn.easymodelentities.data.render.EasyModelRenderState;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAnimationMode;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAnimationSettings;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelCullingBoundsTest {

  private static void assertBounds(
      AABB bounds, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    assertEquals(minX, bounds.minX, 1.0e-6);
    assertEquals(minY, bounds.minY, 1.0e-6);
    assertEquals(minZ, bounds.minZ, 1.0e-6);
    assertEquals(maxX, bounds.maxX, 1.0e-6);
    assertEquals(maxY, bounds.maxY, 1.0e-6);
    assertEquals(maxZ, bounds.maxZ, 1.0e-6);
  }

  private static EasyModelRenderState blockModel(float height, ModelBodyType bodyType) {
    BakedModel bakedModel =
        new BakedModel(
            ResourceLocation.fromNamespaceAndPath("example", "block_model"),
            16,
            16,
            List.of(),
            Map.of(),
            false,
            new ModelBounds(
                new Vec3f(-0.5f, 1.5f - height, -0.5f), new Vec3f(0.5f, 1.5f, 0.5f)));
    return new EasyModelRenderState(
        bakedModel,
        ResourceLocation.fromNamespaceAndPath("example", "textures/entity/block_model.png"),
        1.0f,
        0.0f,
        bodyType,
        new ModelAnimationSettings(ModelAnimationMode.AUTOMATIC, 1.0f, 1.0f),
        false,
        false,
        List.of());
  }

  @Test
  @DisplayName("Only an unanimated block model inside its section skips the off screen list")
  void detectsModelsLeavingTheirSection() {
    EasyModelRenderState fullBlock = blockModel(1.0f, ModelBodyType.STATIC);
    EasyModelRenderState twoBlocksHigh = blockModel(2.0f, ModelBodyType.STATIC);
    EasyModelRenderState movingBlock = blockModel(1.0f, ModelBodyType.CUBOID);

    assertTrue(EasyModelCullingBounds.staysInsideSection(new BlockPos(0, 15, 15), fullBlock));
    assertTrue(EasyModelCullingBounds.staysInsideSection(new BlockPos(-1, -1, -16), fullBlock));
    assertTrue(EasyModelCullingBounds.staysInsideSection(new BlockPos(0, 14, 0), twoBlocksHigh));
    assertFalse(EasyModelCullingBounds.staysInsideSection(new BlockPos(0, 15, 0), twoBlocksHigh));
    assertFalse(EasyModelCullingBounds.staysInsideSection(new BlockPos(8, 8, 8), movingBlock));
  }

  @Test
  @DisplayName("The box of a block model covers its full height and leaves room for moving parts")
  void coversTheWholeBlockModel() {
    BlockPos blockPos = new BlockPos(10, 20, -30);
    AABB still =
        EasyModelCullingBounds.blockEntityBounds(blockPos, blockModel(2.0f, ModelBodyType.STATIC));
    AABB moving =
        EasyModelCullingBounds.blockEntityBounds(blockPos, blockModel(2.0f, ModelBodyType.CUBOID));

    assertBounds(still, 10.0, 20.0, -30.0, 11.0, 22.0, -29.0);
    assertBounds(moving, 8.0, 18.0, -32.0, 13.0, 24.0, -27.0);
  }

  @Test
  void rotatesVisibleBoundsOffsetWithEntityYaw() {
    Vec3f offset = new Vec3f(2.0f, 1.0f, 3.0f);
    AABB unrotated =
        EasyModelCullingBounds.visibleBounds(10.0, 20.0, 30.0, 4.0f, 5.0f, offset, 0.0f);
    AABB quarterTurn =
        EasyModelCullingBounds.visibleBounds(10.0, 20.0, 30.0, 4.0f, 5.0f, offset, 90.0f);

    assertBounds(unrotated, 10.0, 21.0, 31.0, 14.0, 26.0, 35.0);
    assertBounds(quarterTurn, 5.0, 21.0, 30.0, 9.0, 26.0, 34.0);
  }
}
