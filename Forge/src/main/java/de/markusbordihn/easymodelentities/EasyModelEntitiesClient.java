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

package de.markusbordihn.easymodelentities;

import com.mojang.serialization.MapCodec;
import de.markusbordihn.easymodelentities.client.render.EasyModelHostRendererProviders;
import de.markusbordihn.easymodelentities.client.render.EasyModelShoulderLayer;
import de.markusbordihn.easymodelentities.client.render.EasyModelSpawnItemSpecialRendererUnbaked;
import de.markusbordihn.easymodelentities.registry.ModelBlockEntityTypeIds;
import de.markusbordihn.easymodelentities.registry.ModelEntityTypeIds;
import de.markusbordihn.easymodelentities.renderprofile.ModelRenderProfileReloadListener;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class EasyModelEntitiesClient {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);

  private static final DeferredRegister<EntityRendererProvider<?>> ENTITY_RENDERERS =
      DeferredRegister.create(ClientRegistries.ENTITY_RENDERER, Constants.MOD_ID);
  private static final DeferredRegister<BlockEntityRendererProvider<?, ?>>
      BLOCK_ENTITY_RENDERERS =
          DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, Constants.MOD_ID);
  private static final DeferredRegister<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>>
      SPECIAL_MODEL_RENDERERS =
          DeferredRegister.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Constants.MOD_ID);

  public EasyModelEntitiesClient(BusGroup modBusGroup) {
    log.info("Initializing {} (Forge Client) ...", Constants.MOD_NAME);
    for (Identifier entityTypeId : ModelEntityTypeIds.SUPPORTED_HOST_ENTITY_TYPES) {
      ENTITY_RENDERERS.register(
          entityTypeId.getPath(), () -> EasyModelHostRendererProviders.entityRenderer(entityTypeId));
    }
    for (Identifier blockEntityTypeId : ModelBlockEntityTypeIds.SUPPORTED_HOST_BLOCK_ENTITY_TYPES) {
      BLOCK_ENTITY_RENDERERS.register(
          blockEntityTypeId.getPath(),
          () -> EasyModelHostRendererProviders.blockEntityRenderer(blockEntityTypeId));
    }
    SPECIAL_MODEL_RENDERERS.register(
        EasyModelSpawnItemSpecialRendererUnbaked.ID.getPath(),
        () -> EasyModelSpawnItemSpecialRendererUnbaked.MAP_CODEC);
    ENTITY_RENDERERS.register(modBusGroup);
    BLOCK_ENTITY_RENDERERS.register(modBusGroup);
    SPECIAL_MODEL_RENDERERS.register(modBusGroup);
    EntityRenderersEvent.AddLayers.BUS.addListener(this::addLayers);
    RegisterClientReloadListenersEvent.BUS.addListener(this::registerClientReloadListeners);
  }

  private void addLayers(EntityRenderersEvent.AddLayers event) {
    for (PlayerModelType modelType : event.getModelTypes()) {
      EntityRenderer<?, ?> playerRenderer = event.getPlayerRenderer(modelType);
      if (playerRenderer instanceof AvatarRenderer<?> avatarRenderer) {
        avatarRenderer.addLayer(new EasyModelShoulderLayer(avatarRenderer));
      }
    }
  }

  public void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
    event.registerReloadListener(new ModelRenderProfileReloadListener());
  }
}
