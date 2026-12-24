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

package de.markusbordihn.easymodelentities.data.model.bake;

import de.markusbordihn.easymodelentities.data.model.CubeFaceVisibility;
import de.markusbordihn.easymodelentities.data.model.FaceUv;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFace;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFaceUvs;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import java.util.Arrays;

public record BakedCubeFaces(float[] normalsAndVertices) {

  public static final int VERTICES_PER_FACE = 4;
  private static final int VALUES_PER_NORMAL = 3;
  private static final int VALUES_PER_VERTEX = 5;
  static final int VALUES_PER_FACE = VALUES_PER_NORMAL + VERTICES_PER_FACE * VALUES_PER_VERTEX;
  private static final float PIXEL = 1.0f / 16.0f;

  static BakedCubeFaces of(
      Vec3f position, Vec3f dimensions, ModelCubeFaceUvs faceUvs, CubeFaceVisibility visibility) {
    float x1 = position.x() * PIXEL;
    float y1 = position.y() * PIXEL;
    float z1 = position.z() * PIXEL;
    float x2 = x1 + dimensions.x() * PIXEL;
    float y2 = y1 + dimensions.y() * PIXEL;
    float z2 = z1 + dimensions.z() * PIXEL;
    float zNormalSign = normalSign(dimensions.x(), dimensions.y());
    float xNormalSign = normalSign(dimensions.y(), dimensions.z());
    float yNormalSign = normalSign(dimensions.x(), dimensions.z());

    Builder builder = new Builder(faceUvs, visibility);
    if (hasArea(dimensions.x(), dimensions.y())) {
      builder.face(
          ModelCubeFace.SOUTH,
          new float[] {0, 0, zNormalSign},
          new float[] {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2});
      builder.face(
          ModelCubeFace.NORTH,
          new float[] {0, 0, -zNormalSign},
          new float[] {x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1});
    }
    if (hasArea(dimensions.y(), dimensions.z())) {
      builder.face(
          ModelCubeFace.EAST,
          new float[] {-xNormalSign, 0, 0},
          new float[] {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1});
      builder.face(
          ModelCubeFace.WEST,
          new float[] {xNormalSign, 0, 0},
          new float[] {x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2});
    }
    if (hasArea(dimensions.x(), dimensions.z())) {
      builder.face(
          ModelCubeFace.UP,
          new float[] {0, -yNormalSign, 0},
          new float[] {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2});
      builder.face(
          ModelCubeFace.DOWN,
          new float[] {0, yNormalSign, 0},
          new float[] {x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1});
    }
    return builder.build();
  }

  private static boolean hasArea(float firstDimension, float secondDimension) {
    return firstDimension != 0.0f && secondDimension != 0.0f;
  }

  static float normalSign(float firstOtherDimension, float secondOtherDimension) {
    return (firstOtherDimension < 0.0f) == (secondOtherDimension < 0.0f) ? 1.0f : -1.0f;
  }

  static float cornerU(FaceUv uv, int vertexIndex) {
    return switch ((vertexIndex + uv.clockwiseQuarterTurns()) & 3) {
      case 0, 3 -> uv.maxU();
      default -> uv.minU();
    };
  }

  static float cornerV(FaceUv uv, int vertexIndex) {
    return switch ((vertexIndex + uv.clockwiseQuarterTurns()) & 3) {
      case 0, 1 -> uv.minV();
      default -> uv.maxV();
    };
  }

  private static final class Builder {

    private final ModelCubeFaceUvs faceUvs;
    private final CubeFaceVisibility visibility;
    private final float[] values = new float[ModelCubeFace.values().length * VALUES_PER_FACE];
    private int size;

    private Builder(ModelCubeFaceUvs faceUvs, CubeFaceVisibility visibility) {
      this.faceUvs = faceUvs;
      this.visibility = visibility;
    }

    private void face(ModelCubeFace face, float[] normal, float[] corners) {
      if (!this.visibility.isVisible(face)) {
        return;
      }

      this.append(normal, 0, VALUES_PER_NORMAL);
      FaceUv uv = this.faceUvs.uv(face);
      for (int vertexIndex = 0; vertexIndex < VERTICES_PER_FACE; vertexIndex++) {
        this.append(corners, vertexIndex * 3, 3);
        this.values[this.size++] = cornerU(uv, vertexIndex);
        this.values[this.size++] = cornerV(uv, vertexIndex);
      }
    }

    private void append(float[] source, int start, int length) {
      System.arraycopy(source, start, this.values, this.size, length);
      this.size += length;
    }

    private BakedCubeFaces build() {
      return new BakedCubeFaces(Arrays.copyOf(this.values, this.size));
    }
  }
}
