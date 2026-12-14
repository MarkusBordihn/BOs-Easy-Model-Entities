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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.mojang.serialization.Lifecycle;
import de.markusbordihn.easymodelentities.registry.ModelBlockEntityTypeIds;
import de.markusbordihn.easymodelentities.registry.ModelEntityTypeIds;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelHostRendererProvidersTest {

  @Test
  @DisplayName("Every host entity type registers its own renderer in one client registry")
  void entityRenderersRegisterSideBySide() {
    MappedRegistry<EntityRendererProvider<?>> registry =
        new MappedRegistry<>(ClientRegistries.ENTITY_RENDERER, Lifecycle.stable());

    assertDoesNotThrow(
        () -> {
          for (Identifier entityTypeId : ModelEntityTypeIds.SUPPORTED_HOST_ENTITY_TYPES) {
            Registry.register(
                registry, entityTypeId, EasyModelHostRendererProviders.entityRenderer(entityTypeId));
          }
        });
  }

  @Test
  @DisplayName("Every host block entity type registers its own renderer in one client registry")
  void blockEntityRenderersRegisterSideBySide() {
    MappedRegistry<BlockEntityRendererProvider<?, ?>> registry =
        new MappedRegistry<>(ClientRegistries.BLOCK_ENTITY_RENDERER, Lifecycle.stable());

    assertDoesNotThrow(
        () -> {
          for (Identifier blockEntityTypeId :
              ModelBlockEntityTypeIds.SUPPORTED_HOST_BLOCK_ENTITY_TYPES) {
            Registry.register(
                registry,
                blockEntityTypeId,
                EasyModelHostRendererProviders.blockEntityRenderer(blockEntityTypeId));
          }
        });
  }
}
