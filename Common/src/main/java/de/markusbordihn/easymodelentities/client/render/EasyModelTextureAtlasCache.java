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

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import de.markusbordihn.easymodelentities.Constants;
import de.markusbordihn.easymodelentities.data.model.FaceUv;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFace;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModel;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModelCube;
import de.markusbordihn.easymodelentities.data.model.bake.BakedModelPart;
import de.markusbordihn.easymodelentities.data.render.EasyModelRenderState;
import de.markusbordihn.easymodelentities.event.EasyModelReloadDispatcher;
import de.markusbordihn.easymodelentities.registry.ModelResourcePaths;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class EasyModelTextureAtlasCache {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final int MAX_ATLAS_SIZE = 4096;
  private static final int MAX_ENTRIES_UNTIL_RELOAD = 512;
  private static final long MAX_TOTAL_PIXELS = 16L * 1024L * 1024L;
  private static final float UV_TOLERANCE = 1.0e-4f;
  private static final String PNG_SUFFIX = ".png";
  private static final List<String> SHADER_AND_EMISSIVE_PACK_SUFFIXES = List.of("_n", "_s", "_e");
  private static final Map<AtlasKey, EasyModelTextureAtlas> ATLASES = new HashMap<>();

  private static long totalPixels;

  static {
    EasyModelReloadDispatcher.addRenderProfileReloadListener(EasyModelTextureAtlasCache::clear);
  }

  private EasyModelTextureAtlasCache() {}

  static EasyModelTextureAtlas resolve(
      EasyModelRenderState renderState, EasyModelResolvedTextures resolvedTextures) {
    if (renderState.textures().size() < 2 || !RenderSystem.isOnRenderThread()) {
      return EasyModelTextureAtlas.NONE;
    }

    AtlasKey key =
        new AtlasKey(
            renderState.bakedModel().modelId(),
            renderState.texture(),
            renderState.textures(),
            resolvedTextures);
    EasyModelTextureAtlas cached = ATLASES.get(key);
    if (cached != null) {
      return cached;
    }
    if (ATLASES.size() >= MAX_ENTRIES_UNTIL_RELOAD) {
      return EasyModelTextureAtlas.NONE;
    }

    EasyModelTextureAtlas atlas = create(renderState, resolvedTextures);
    ATLASES.put(key, atlas);
    return atlas;
  }

  private static void clear() {
    for (EasyModelTextureAtlas atlas : ATLASES.values()) {
      if (atlas.texture() != null) {
        Minecraft.getInstance().getTextureManager().release(atlas.texture());
      }
    }
    ATLASES.clear();
    totalPixels = 0L;
  }

  static Set<Integer> textureIndicesWithinBounds(BakedModel bakedModel) {
    Map<Integer, Boolean> withinBounds = new TreeMap<>();
    collectTextureIndices(bakedModel.rootParts(), withinBounds);
    return withinBounds.entrySet().stream()
        .filter(Map.Entry::getValue)
        .map(Map.Entry::getKey)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static void collectTextureIndices(
      List<BakedModelPart> parts, Map<Integer, Boolean> withinBounds) {
    for (BakedModelPart part : parts) {
      for (BakedModelCube cube : part.cubes()) {
        withinBounds.merge(cube.textureIndex(), isWithinBounds(cube), Boolean::logicalAnd);
      }
      collectTextureIndices(part.children(), withinBounds);
    }
  }

  private static boolean isWithinBounds(BakedModelCube cube) {
    for (ModelCubeFace face : ModelCubeFace.values()) {
      if (!cube.faceVisibility().isVisible(face)) {
        continue;
      }

      FaceUv uv = cube.faceUvs().uv(face);
      if (!isWithinBounds(uv.minU())
          || !isWithinBounds(uv.minV())
          || !isWithinBounds(uv.maxU())
          || !isWithinBounds(uv.maxV())) {
        return false;
      }
    }
    return true;
  }

  private static boolean isWithinBounds(float coordinate) {
    return coordinate >= -UV_TOLERANCE && coordinate <= 1.0f + UV_TOLERANCE;
  }

  private static EasyModelTextureAtlas create(
      EasyModelRenderState renderState, EasyModelResolvedTextures resolvedTextures) {
    Minecraft minecraft = Minecraft.getInstance();
    Map<Integer, ResourceLocation> texturesByIndex = new TreeMap<>();
    for (int textureIndex : textureIndicesWithinBounds(renderState.bakedModel())) {
      ResourceLocation texture =
          EasyModelBakedModelRenderer.textureFor(resolvedTextures, renderState, textureIndex);
      if (canMerge(texture, minecraft.getTextureManager(), minecraft.getResourceManager())) {
        texturesByIndex.put(textureIndex, texture);
      }
    }
    if (Set.copyOf(texturesByIndex.values()).size() < 2) {
      return EasyModelTextureAtlas.NONE;
    }

    Map<ResourceLocation, NativeImage> images = new LinkedHashMap<>();
    try {
      for (ResourceLocation texture : texturesByIndex.values()) {
        if (!images.containsKey(texture)) {
          images.put(texture, readImage(texture, minecraft.getResourceManager()));
        }
      }
      return upload(texturesByIndex, images, minecraft.getTextureManager());
    } catch (IOException exception) {
      log.warn(
          "Could not merge the textures of model {}, drawing them separately:",
          renderState.bakedModel().modelId(),
          exception);
      return EasyModelTextureAtlas.NONE;
    } finally {
      images.values().forEach(NativeImage::close);
    }
  }

  private static boolean canMerge(
      ResourceLocation texture, TextureManager textureManager, ResourceManager resourceManager) {
    AbstractTexture registeredTexture = textureManager.getTexture(texture, null);
    if (registeredTexture != null && registeredTexture.getClass() != SimpleTexture.class) {
      return false;
    }

    Optional<Resource> resource = resourceManager.getResource(texture);
    return resource.isPresent()
        && !hasTextureMetadata(resource.get())
        && !hasShaderOrEmissivePackTexture(texture, resourceManager);
  }

  private static boolean hasTextureMetadata(Resource resource) {
    try {
      return resource.metadata().getSection(TextureMetadataSection.SERIALIZER).isPresent();
    } catch (IOException | RuntimeException exception) {
      return true;
    }
  }

  private static boolean hasShaderOrEmissivePackTexture(
      ResourceLocation texture, ResourceManager resourceManager) {
    String path = texture.getPath();
    if (!path.endsWith(PNG_SUFFIX)) {
      return false;
    }

    String basePath = path.substring(0, path.length() - PNG_SUFFIX.length());
    return SHADER_AND_EMISSIVE_PACK_SUFFIXES.stream()
        .map(suffix -> texture.withPath(basePath + suffix + PNG_SUFFIX))
        .anyMatch(packTexture -> resourceManager.getResource(packTexture).isPresent());
  }

  private static NativeImage readImage(ResourceLocation texture, ResourceManager resourceManager)
      throws IOException {
    try (InputStream inputStream = resourceManager.open(texture)) {
      return NativeImage.read(inputStream);
    }
  }

  private static EasyModelTextureAtlas upload(
      Map<Integer, ResourceLocation> texturesByIndex,
      Map<ResourceLocation, NativeImage> images,
      TextureManager textureManager) {
    List<ResourceLocation> textures = new ArrayList<>(images.keySet());
    List<EasyModelTextureAtlasLayout.Size> sizes =
        images.values().stream()
            .map(
                image -> new EasyModelTextureAtlasLayout.Size(image.getWidth(), image.getHeight()))
            .toList();
    Optional<EasyModelTextureAtlasLayout> packedLayout =
        EasyModelTextureAtlasLayout.pack(
            sizes, Math.min(MAX_ATLAS_SIZE, RenderSystem.maxSupportedTextureSize()));
    if (packedLayout.isEmpty()
        || totalPixels + packedLayout.get().pixelCount() > MAX_TOTAL_PIXELS) {
      return EasyModelTextureAtlas.NONE;
    }

    EasyModelTextureAtlasLayout layout = packedLayout.get();
    NativeImage atlasImage = new NativeImage(layout.width(), layout.height(), true);
    for (int i = 0; i < textures.size(); i++) {
      copyWithGutter(images.get(textures.get(i)), atlasImage, layout.placements().get(i));
    }
    ResourceLocation atlasTexture =
        ModelResourcePaths.modResourceLocation("dynamic/model_atlas_" + ATLASES.size());
    textureManager.register(atlasTexture, new DynamicTexture(atlasImage));
    totalPixels += layout.pixelCount();

    Map<Integer, EasyModelTextureRegion> regions = new HashMap<>();
    texturesByIndex.forEach(
        (textureIndex, texture) -> {
          int position = textures.indexOf(texture);
          regions.put(textureIndex, layout.region(position, sizes.get(position)));
        });
    return new EasyModelTextureAtlas(atlasTexture, regions);
  }

  private static void copyWithGutter(
      NativeImage source, NativeImage target, EasyModelTextureAtlasLayout.Placement placement) {
    int gutter = EasyModelTextureAtlasLayout.GUTTER;
    for (int y = -gutter; y < source.getHeight() + gutter; y++) {
      for (int x = -gutter; x < source.getWidth() + gutter; x++) {
        target.setPixelRGBA(
            placement.x() + x,
            placement.y() + y,
            source.getPixelRGBA(
                Mth.clamp(x, 0, source.getWidth() - 1), Mth.clamp(y, 0, source.getHeight() - 1)));
      }
    }
  }

  private record AtlasKey(
      ResourceLocation modelId,
      ResourceLocation baseTexture,
      Map<Integer, ResourceLocation> textures,
      EasyModelResolvedTextures resolvedTextures) {}
}
