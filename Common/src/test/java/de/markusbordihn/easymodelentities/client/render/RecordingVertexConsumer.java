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

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;

final class RecordingVertexConsumer implements VertexConsumer {

  private final List<Vertex> vertices = new ArrayList<>();

  List<Vertex> vertices() {
    return this.vertices;
  }

  @Override
  public void vertex(
      float x,
      float y,
      float z,
      float red,
      float green,
      float blue,
      float alpha,
      float u,
      float v,
      int packedOverlay,
      int packedLight,
      float normalX,
      float normalY,
      float normalZ) {
    this.vertices.add(
        new Vertex(
            x,
            y,
            z,
            red,
            green,
            blue,
            alpha,
            u,
            v,
            packedOverlay,
            packedLight,
            normalX,
            normalY,
            normalZ));
  }

  @Override
  public VertexConsumer vertex(double x, double y, double z) {
    throw slowPath();
  }

  @Override
  public VertexConsumer color(int red, int green, int blue, int alpha) {
    throw slowPath();
  }

  @Override
  public VertexConsumer uv(float u, float v) {
    throw slowPath();
  }

  @Override
  public VertexConsumer overlayCoords(int u, int v) {
    throw slowPath();
  }

  @Override
  public VertexConsumer uv2(int u, int v) {
    throw slowPath();
  }

  @Override
  public VertexConsumer normal(float x, float y, float z) {
    throw slowPath();
  }

  @Override
  public void endVertex() {
    throw slowPath();
  }

  @Override
  public void defaultColor(int red, int green, int blue, int alpha) {
    throw slowPath();
  }

  @Override
  public void unsetDefaultColor() {
    throw slowPath();
  }

  private static UnsupportedOperationException slowPath() {
    return new UnsupportedOperationException("Vertices must be written with a single call");
  }

  record Vertex(
      float x,
      float y,
      float z,
      float red,
      float green,
      float blue,
      float alpha,
      float u,
      float v,
      int packedOverlay,
      int packedLight,
      float normalX,
      float normalY,
      float normalZ) {}
}
