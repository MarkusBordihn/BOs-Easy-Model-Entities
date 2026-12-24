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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.markusbordihn.easymodelentities.data.model.CubeFaceVisibility;
import de.markusbordihn.easymodelentities.data.model.FaceUv;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFace;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFaceUvs;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BakedCubeFacesTest {

  private static final FaceUv FULL_UV = new FaceUv(0.0f, 0.0f, 1.0f, 1.0f);
  private static final ModelCubeFaceUvs FULL_UVS =
      new ModelCubeFaceUvs(FULL_UV, FULL_UV, FULL_UV, FULL_UV, FULL_UV, FULL_UV);

  private static int faceCount(Vec3f dimensions, CubeFaceVisibility visibility) {
    return BakedCubeFaces.of(Vec3f.ZERO, dimensions, FULL_UVS, visibility)
            .normalsAndVertices()
            .length
        / BakedCubeFaces.VALUES_PER_FACE;
  }

  @Test
  @DisplayName("A flat cube keeps its two visible sides and drops the four without area")
  void flatCubeDropsFacesWithoutArea() {
    assertEquals(6, faceCount(new Vec3f(4.0f, 4.0f, 4.0f), CubeFaceVisibility.ALL));
    assertEquals(2, faceCount(new Vec3f(4.0f, 4.0f, 0.0f), CubeFaceVisibility.ALL));
    assertEquals(0, faceCount(new Vec3f(4.0f, 0.0f, 0.0f), CubeFaceVisibility.ALL));
  }

  @Test
  void hiddenFacesAreLeftOut() {
    assertEquals(
        5,
        faceCount(
            new Vec3f(4.0f, 4.0f, 4.0f), CubeFaceVisibility.ALL.without(ModelCubeFace.NORTH)));
  }

  @Test
  void southFaceStoresNormalPositionAndUv() {
    float[] values =
        BakedCubeFaces.of(
                new Vec3f(16.0f, 32.0f, 48.0f),
                new Vec3f(16.0f, 16.0f, 16.0f),
                FULL_UVS,
                CubeFaceVisibility.ALL)
            .normalsAndVertices();

    assertArrayEquals(
        new float[] {
          0, 0, 1, 1, 2, 4, 1, 0, 2, 2, 4, 0, 0, 2, 3, 4, 0, 1, 1, 3, 4, 1, 1
        },
        Arrays.copyOf(values, BakedCubeFaces.VALUES_PER_FACE));
  }

  @Test
  @DisplayName("Only a cube inverted on one or two axes flips its face normals")
  void normalSignFollowsTheTwoOtherAxes() {
    assertEquals(1.0f, BakedCubeFaces.normalSign(2.0f, 3.0f));
    assertEquals(-1.0f, BakedCubeFaces.normalSign(-2.0f, 3.0f));
    assertEquals(-1.0f, BakedCubeFaces.normalSign(2.0f, -3.0f));
    assertEquals(1.0f, BakedCubeFaces.normalSign(-2.0f, -3.0f));
  }

  @Test
  @DisplayName("Face UV corners shift by one vertex per clockwise quarter turn")
  void faceUvCornersFollowClockwiseQuarterTurns() {
    FaceUv quarterTurn = FULL_UV.withClockwiseQuarterTurns(1);
    float[][] unrotatedCorners = {{1, 0}, {0, 0}, {0, 1}, {1, 1}};
    float[][] quarterTurnCorners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};

    for (int vertexIndex = 0; vertexIndex < 4; vertexIndex++) {
      assertEquals(
          unrotatedCorners[vertexIndex][0], BakedCubeFaces.cornerU(FULL_UV, vertexIndex));
      assertEquals(
          unrotatedCorners[vertexIndex][1], BakedCubeFaces.cornerV(FULL_UV, vertexIndex));
      assertEquals(
          quarterTurnCorners[vertexIndex][0], BakedCubeFaces.cornerU(quarterTurn, vertexIndex));
      assertEquals(
          quarterTurnCorners[vertexIndex][1], BakedCubeFaces.cornerV(quarterTurn, vertexIndex));
    }
  }
}
