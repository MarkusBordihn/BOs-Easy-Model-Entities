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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.FastColor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class EasyModelVertexSink {

  private static final int WHITE = 0xFFFFFF;

  private final VertexConsumer vertexConsumer;
  private final PoseStack poseStack;
  private final int packedLight;
  private final int packedOverlay;
  private final int packedColor;
  private final EasyModelTextureRegion textureRegion;
  private final Vector3f normal = new Vector3f();
  private Matrix4f pose;

  EasyModelVertexSink(
      VertexConsumer vertexConsumer,
      PoseStack poseStack,
      int packedLight,
      int packedOverlay,
      int alpha,
      EasyModelTextureRegion textureRegion) {
    this.vertexConsumer = vertexConsumer;
    this.poseStack = poseStack;
    this.packedLight = packedLight;
    this.packedOverlay = packedOverlay;
    this.packedColor = FastColor.ARGB32.color(alpha, WHITE);
    this.textureRegion = textureRegion;
  }

  void beginCube() {
    this.pose = this.poseStack.last().pose();
  }

  void beginFace(float x, float y, float z) {
    this.poseStack.last().transformNormal(x, y, z, this.normal);
  }

  void vertex(float x, float y, float z, float u, float v) {
    this.vertexConsumer.addVertex(
        this.pose.m00() * x + this.pose.m10() * y + this.pose.m20() * z + this.pose.m30(),
        this.pose.m01() * x + this.pose.m11() * y + this.pose.m21() * z + this.pose.m31(),
        this.pose.m02() * x + this.pose.m12() * y + this.pose.m22() * z + this.pose.m32(),
        this.packedColor,
        this.textureRegion.uOffset() + u * this.textureRegion.uScale(),
        this.textureRegion.vOffset() + v * this.textureRegion.vScale(),
        this.packedOverlay,
        this.packedLight,
        this.normal.x(),
        this.normal.y(),
        this.normal.z());
  }
}
