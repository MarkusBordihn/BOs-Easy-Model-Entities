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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.markusbordihn.easymodelentities.client.render.RecordingVertexConsumer.Vertex;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelVertexSinkTest {

  private static Vertex write(PoseStack poseStack, int alpha) {
    return write(poseStack, alpha, EasyModelTextureRegion.FULL);
  }

  private static Vertex write(
      PoseStack poseStack, int alpha, EasyModelTextureRegion textureRegion) {
    RecordingVertexConsumer vertexConsumer = new RecordingVertexConsumer();
    EasyModelVertexSink sink =
        new EasyModelVertexSink(
            vertexConsumer, poseStack, 0x00120034, 0x00560078, alpha, textureRegion);
    sink.beginCube();
    sink.beginFace(0.0f, 1.0f, 0.0f);
    sink.vertex(1.0f, 2.0f, 3.0f, 0.25f, 0.75f);
    return vertexConsumer.vertices().get(0);
  }

  @Test
  void mapsTextureCoordinatesIntoTheRegion() {
    Vertex vertex =
        write(new PoseStack(), 255, new EasyModelTextureRegion(0.5f, 0.25f, 0.25f, 0.5f));

    assertEquals(0.5625f, vertex.u());
    assertEquals(0.625f, vertex.v());
  }

  @Test
  void forwardsPackedLightAndOverlay() {
    Vertex vertex = write(new PoseStack(), 255);

    assertEquals(0x00120034, vertex.packedLight());
    assertEquals(0x00560078, vertex.packedOverlay());
    assertEquals(0.25f, vertex.u());
    assertEquals(0.75f, vertex.v());
  }

  @Test
  @DisplayName("Every alpha value is kept and the color stays white")
  void keepsEveryAlphaValue() {
    for (int alpha = 0; alpha <= 255; alpha++) {
      Vertex vertex = write(new PoseStack(), alpha);

      assertEquals(alpha, vertex.alpha());
      assertEquals(0xFFFFFF, vertex.packedColor() & 0xFFFFFF);
    }
  }

  @Test
  @DisplayName("Position and normal follow the pose, the normal keeps unit length when scaled")
  void transformsPositionAndNormalWithThePose() {
    PoseStack poseStack = new PoseStack();
    poseStack.translate(4.0f, 5.0f, 6.0f);
    poseStack.mulPose(Axis.ZP.rotation(0.4f));
    poseStack.mulPose(Axis.YP.rotation(0.7f));
    poseStack.mulPose(Axis.XP.rotation(1.1f));
    poseStack.scale(1.0f, 2.0f, 3.0f);
    Vector4f position = poseStack.last().pose().transform(new Vector4f(1.0f, 2.0f, 3.0f, 1.0f));
    Vector3f normal =
        poseStack.last().normal().transform(new Vector3f(0.0f, 1.0f, 0.0f)).normalize();

    Vertex vertex = write(poseStack, 255);

    assertEquals(position.x(), vertex.x(), 0.0001f);
    assertEquals(position.y(), vertex.y(), 0.0001f);
    assertEquals(position.z(), vertex.z(), 0.0001f);
    assertEquals(normal.x(), vertex.normalX(), 0.0001f);
    assertEquals(normal.y(), vertex.normalY(), 0.0001f);
    assertEquals(normal.z(), vertex.normalZ(), 0.0001f);
  }
}
