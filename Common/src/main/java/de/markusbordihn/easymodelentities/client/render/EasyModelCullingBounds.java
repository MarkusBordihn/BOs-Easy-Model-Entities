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

import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.bake.ModelBounds;
import de.markusbordihn.easymodelentities.data.profile.ModelBodyType;
import de.markusbordihn.easymodelentities.data.render.EasyModelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.AABB;

final class EasyModelCullingBounds {

  private static final float MODEL_ORIGIN_HEIGHT = 1.5f;
  private static final float ROUNDING_TOLERANCE = 1.0e-3f;

  private EasyModelCullingBounds() {}

  static boolean staysInsideSection(BlockPos blockPos, EasyModelRenderState renderState) {
    if (canMove(renderState)) {
      return false;
    }

    AABB bounds = modelBounds(renderState);
    return isInsideSection(blockPos.getX(), bounds.minX, bounds.maxX)
        && isInsideSection(blockPos.getY(), bounds.minY, bounds.maxY)
        && isInsideSection(blockPos.getZ(), bounds.minZ, bounds.maxZ);
  }

  static AABB blockEntityBounds(BlockPos blockPos, EasyModelRenderState renderState) {
    AABB bounds = modelBounds(renderState).move(blockPos);
    if (canMove(renderState)) {
      return bounds.inflate(Math.max(bounds.getXsize(), bounds.getYsize()));
    }

    return bounds;
  }

  private static AABB modelBounds(EasyModelRenderState renderState) {
    ModelBounds bounds = renderState.bakedModel().bounds().scaled(renderState.scale());
    float horizontalReach =
        Math.max(
            Math.max(Math.abs(bounds.min().x()), Math.abs(bounds.max().x())),
            Math.max(Math.abs(bounds.min().z()), Math.abs(bounds.max().z())));
    float bottom = MODEL_ORIGIN_HEIGHT - bounds.max().y();
    float top = MODEL_ORIGIN_HEIGHT - bounds.min().y();
    if (renderState.hasVisibleBounds()) {
      Vec3f offset = renderState.visibleBoundsOffset();
      horizontalReach =
          Math.max(
              horizontalReach,
              renderState.visibleBoundsWidth() / 2.0f
                  + Math.max(Math.abs(offset.x()), Math.abs(offset.z())));
      bottom = Math.min(bottom, offset.y());
      top = Math.max(top, offset.y() + renderState.visibleBoundsHeight());
    }

    return new AABB(
        0.5f - horizontalReach,
        bottom,
        0.5f - horizontalReach,
        0.5f + horizontalReach,
        top,
        0.5f + horizontalReach);
  }

  private static boolean canMove(EasyModelRenderState renderState) {
    return renderState.bodyType() != ModelBodyType.STATIC
        || !renderState.bakedModel().animations().isEmpty();
  }

  private static boolean isInsideSection(int blockCoordinate, double from, double to) {
    int positionInSection = SectionPos.sectionRelative(blockCoordinate);
    return positionInSection + from >= -ROUNDING_TOLERANCE
        && positionInSection + to <= SectionPos.SECTION_SIZE + ROUNDING_TOLERANCE;
  }

  static AABB visibleBounds(
      double entityX,
      double entityY,
      double entityZ,
      float width,
      float height,
      Vec3f offset,
      float yawDegrees) {
    double yaw = Math.toRadians(yawDegrees);
    double sin = Math.sin(yaw);
    double cos = Math.cos(yaw);
    double rotatedX = offset.x() * cos - offset.z() * sin;
    double rotatedZ = offset.x() * sin + offset.z() * cos;
    double halfWidth = width / 2.0;
    double centerX = entityX + rotatedX;
    double centerZ = entityZ + rotatedZ;
    double baseY = entityY + offset.y();
    return new AABB(
        centerX - halfWidth,
        baseY,
        centerZ - halfWidth,
        centerX + halfWidth,
        baseY + height,
        centerZ + halfWidth);
  }
}
