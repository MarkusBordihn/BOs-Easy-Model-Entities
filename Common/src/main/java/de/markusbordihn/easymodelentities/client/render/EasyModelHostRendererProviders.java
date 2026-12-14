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

import de.markusbordihn.easymodelentities.blockentity.EasyModelHostBlockEntity;
import de.markusbordihn.easymodelentities.entity.EasyModelEntityHost;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public final class EasyModelHostRendererProviders {

  private EasyModelHostRendererProviders() {}

  public static EntityRendererProvider<?> entityRenderer(Identifier entityTypeId) {
    return new HostEntityRendererProvider<>(entityTypeId);
  }

  public static BlockEntityRendererProvider<?, ?> blockEntityRenderer(
      Identifier blockEntityTypeId) {
    return new HostBlockEntityRendererProvider<>(blockEntityTypeId);
  }

  private record HostEntityRendererProvider<T extends Entity & EasyModelEntityHost>(
      Identifier entityTypeId) implements EntityRendererProvider<T> {

    @Override
    public EntityRenderer<T, ?> create(EntityRendererProvider.Context context) {
      return new EasyModelHostEntityRenderer<>(context);
    }
  }

  private record HostBlockEntityRendererProvider<T extends EasyModelHostBlockEntity>(
      Identifier blockEntityTypeId)
      implements BlockEntityRendererProvider<T, EasyModelBlockEntityRenderState> {

    @Override
    public BlockEntityRenderer<T, EasyModelBlockEntityRenderState> create(
        BlockEntityRendererProvider.Context context) {
      return new EasyModelHostBlockEntityRenderer<>(context);
    }
  }
}
