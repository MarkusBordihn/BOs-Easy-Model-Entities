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

package de.markusbordihn.easymodelentities.model.bake;

import de.markusbordihn.easymodelentities.data.model.ModelPartType;
import de.markusbordihn.easymodelentities.data.model.TextureRenderSides;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.bake.*;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModel;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModelCube;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModelPart;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedTexture;
import de.markusbordihn.easymodelentities.data.profile.ModelBodyType;
import de.markusbordihn.easymodelentities.data.renderprofile.EasyModelRenderProfile;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAddOn;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileStatus;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileValidationIssue;
import de.markusbordihn.easymodelentities.model.decoder.EasyModelDecodeException;
import de.markusbordihn.easymodelentities.model.decoder.EasyModelDecoder;
import de.markusbordihn.easymodelentities.model.decoder.EasyModelDecoderRegistry;
import de.markusbordihn.easymodelentities.model.decoder.ModelDecoderRegistry;
import de.markusbordihn.easymodelentities.registry.ModelResourcePaths;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ModelBakeService implements EasyModelBakeService {

  private static final Logger log =
      LogManager.getLogger(de.markusbordihn.easymodelentities.Constants.LOG_NAME);
  static final float GROUND_LEVEL_PIXELS = 24.0f;
  private static final String ADD_ONS_FIELD = "add_ons";

  private final EasyModelDecoderRegistry decoderRegistry;
  private final ModelCache cache = new ModelCache();

  public ModelBakeService(EasyModelDecoderRegistry decoderRegistry) {
    this.decoderRegistry = Objects.requireNonNull(decoderRegistry, "decoderRegistry");
  }

  public static ModelBakeService createDefault() {
    return new ModelBakeService(ModelDecoderRegistry.createDefault());
  }

  private static List<ModelRenderProfileValidationIssue> validateBodyType(
      ModelBodyType bodyType, DecodedModel decodedModel) {
    Set<String> partNames = new HashSet<>();
    collectPartNames(decodedModel.rootParts(), partNames);
    List<String> requiredParts = requiredParts(bodyType);
    List<ModelRenderProfileValidationIssue> issues = new ArrayList<>();
    for (String requiredPart : requiredParts) {
      if (!partNames.contains(requiredPart)) {
        issues.add(
            new ModelRenderProfileValidationIssue(
                ModelRenderProfileStatus.CLIENT_BODY_TYPE_MISMATCH,
                "body_type",
                "Missing required "
                    + bodyType.getSerializedName()
                    + " part "
                    + requiredPart
                    + "."));
      }
    }

    return issues;
  }

  private static List<String> requiredParts(ModelBodyType bodyType) {
    return switch (bodyType) {
      case BIPED ->
          List.of(
              ModelPartType.HEAD.getTagName(),
              ModelPartType.BODY.getTagName(),
              ModelPartType.LEFT_ARM.getTagName(),
              ModelPartType.RIGHT_ARM.getTagName(),
              ModelPartType.LEFT_LEG.getTagName(),
              ModelPartType.RIGHT_LEG.getTagName());
      case QUADRUPED ->
          List.of(
              ModelPartType.BODY.getTagName(),
              ModelPartType.HEAD.getTagName(),
              ModelPartType.FRONT_LEFT_LEG.getTagName(),
              ModelPartType.FRONT_RIGHT_LEG.getTagName(),
              ModelPartType.BACK_LEFT_LEG.getTagName(),
              ModelPartType.BACK_RIGHT_LEG.getTagName());
      case AQUATIC, AMPHIBIOUS, CUBOID, FLOATING -> List.of(ModelPartType.BODY.getTagName());
      case WINGED ->
          List.of(
              ModelPartType.BODY.getTagName(),
              ModelPartType.HEAD.getTagName(),
              ModelPartType.LEFT_WING.getTagName(),
              ModelPartType.RIGHT_WING.getTagName());
      case WINGED_HUMANOID ->
          List.of(
              ModelPartType.BODY.getTagName(),
              ModelPartType.HEAD.getTagName(),
              ModelPartType.LEFT_ARM.getTagName(),
              ModelPartType.RIGHT_ARM.getTagName(),
              ModelPartType.LEFT_WING.getTagName(),
              ModelPartType.RIGHT_WING.getTagName());
      case ARTHROPOD ->
          List.of(
              ModelPartType.BODY.getTagName(),
              ModelPartType.HEAD.getTagName(),
              ModelPartType.FRONT_LEFT_LEG.getTagName(),
              ModelPartType.FRONT_RIGHT_LEG.getTagName(),
              ModelPartType.MIDDLE_FRONT_LEFT_LEG.getTagName(),
              ModelPartType.MIDDLE_FRONT_RIGHT_LEG.getTagName(),
              ModelPartType.MIDDLE_BACK_LEFT_LEG.getTagName(),
              ModelPartType.MIDDLE_BACK_RIGHT_LEG.getTagName(),
              ModelPartType.BACK_LEFT_LEG.getTagName(),
              ModelPartType.BACK_RIGHT_LEG.getTagName());
      case STATIC -> List.of();
    };
  }

  private static void collectPartNames(Collection<DecodedModelPart> parts, Set<String> partNames) {
    for (DecodedModelPart part : parts) {
      partNames.add(part.name());
      collectPartNames(part.children(), partNames);
    }
  }

  private static boolean hasHardFailure(List<ModelRenderProfileValidationIssue> issues) {
    return issues.stream().anyMatch(ModelBakeService::isHardFailure);
  }

  static boolean isHardFailure(ModelRenderProfileValidationIssue issue) {
    return issue.status() != ModelRenderProfileStatus.ACTIVE
        && issue.status() != ModelRenderProfileStatus.MISSING_TEXTURE;
  }

  private static BakedModel bakeDecoded(
      ModelBodyType bodyType,
      DecodedModel decodedModel,
      Map<Integer, ResourceLocation> textures,
      Map<String, Integer> slotNames) {
    float textureWidth = decodedModel.textureWidth();
    float textureHeight = decodedModel.textureHeight();
    List<BakedModelPart> rootParts =
        decodedModel.rootParts().stream()
            .map(part -> bakePart(part, textureWidth, textureHeight))
            .toList();
    if (needsVirtualRoot(decodedModel.rootParts())) {
      rootParts = wrapInVirtualRoot(rootParts);
    }

    ModelEmptyCubePruner.Result pruned = ModelEmptyCubePruner.prune(rootParts);
    rootParts = pruned.rootParts();
    boolean cullBackfaces = bodyType == ModelBodyType.STATIC;
    if (pruned.droppedCubes() > 0) {
      log.warn(
          "Model {} (body type {}): {} cube(s) have no textured faces and are not rendered.",
          decodedModel.modelId(),
          bodyType.getSerializedName(),
          pruned.droppedCubes());
    }
    if (log.isDebugEnabled()) {
      log.debug(
          "Baked model {} (body type {}): dropped {} untextured cubes, backface culling {}.",
          decodedModel.modelId(),
          bodyType.getSerializedName(),
          pruned.droppedCubes(),
          cullBackfaces ? "enabled" : "disabled");
    }

    return new BakedModel(
        decodedModel.modelId(),
        decodedModel.textureWidth(),
        decodedModel.textureHeight(),
        rootParts,
        textures,
        cullBackfaces,
        decodedModel.animations(),
        ModelBoundsCalculator.compute(rootParts),
        null,
        slotNames,
        textureRenderSides(decodedModel));
  }

  private static Map<Integer, TextureRenderSides> textureRenderSides(DecodedModel decodedModel) {
    Map<Integer, TextureRenderSides> renderSides = new HashMap<>();
    for (DecodedTexture texture : decodedModel.textures()) {
      renderSides.putIfAbsent(texture.index(), texture.renderSides());
    }

    return renderSides;
  }

  static boolean needsVirtualRoot(List<DecodedModelPart> decodedRootParts) {
    Set<String> partNames = new HashSet<>();
    collectPartNames(decodedRootParts, partNames);
    return !partNames.contains(ModelPartType.ROOT.getTagName());
  }

  private static List<BakedModelPart> wrapInVirtualRoot(List<BakedModelPart> topLevelParts) {
    Vec3f groundOffset = new Vec3f(0.0f, GROUND_LEVEL_PIXELS, 0.0f);
    Vec3f relativeToGround = new Vec3f(0.0f, -GROUND_LEVEL_PIXELS, 0.0f);
    List<BakedModelPart> children =
        topLevelParts.stream()
            .map(
                part ->
                    new BakedModelPart(
                        part.name(),
                        part.offset().add(relativeToGround),
                        part.rotation(),
                        part.cubes(),
                        part.children()))
            .toList();
    return List.of(
        new BakedModelPart(
            ModelPartType.ROOT.getTagName(), groundOffset, Vec3f.ZERO, List.of(), children));
  }

  private static BakedModelPart bakePart(
      DecodedModelPart decodedPart, float textureWidth, float textureHeight) {
    Map<String, List<DecodedModelCube>> rotatedCubeGroups = new LinkedHashMap<>();
    List<DecodedModelCube> directCubes = new ArrayList<>();
    for (DecodedModelCube decodedCube : decodedPart.cubes()) {
      if (decodedCube.hasRotation()) {
        rotatedCubeGroups
            .computeIfAbsent(rotationKey(decodedCube), key -> new ArrayList<>())
            .add(decodedCube);
      } else {
        directCubes.add(decodedCube);
      }
    }

    List<BakedModelPart> children = new ArrayList<>();
    Map<String, Integer> rotatedPartIndices = new HashMap<>();
    rotatedCubeGroups.values().stream()
        .sorted(
            (left, right) ->
                Float.compare(left.get(0).rotationOrigin().y(), right.get(0).rotationOrigin().y()))
        .forEach(
            rotatedCubes -> {
              BakedModelPart rotatedPart =
                  bakeRotatedPart(rotatedCubes, rotatedPartIndices, textureWidth, textureHeight);
              children.add(rotatedPart);
            });
    children.addAll(
        decodedPart.children().stream()
            .map(part -> bakePart(part, textureWidth, textureHeight))
            .toList());

    return new BakedModelPart(
        decodedPart.name(),
        decodedPart.offset(),
        decodedPart.rotation(),
        directCubes.stream().map(cube -> bakeCube(cube, textureWidth, textureHeight)).toList(),
        children);
  }

  private static String rotationKey(DecodedModelCube decodedCube) {
    Vec3f rotationOrigin = decodedCube.rotationOrigin();
    Vec3f rotation = decodedCube.rotation();
    return decodedCube.name()
        + "_"
        + rotation.x()
        + "_"
        + rotation.y()
        + "_"
        + rotation.z()
        + "_"
        + rotationOrigin.x()
        + "_"
        + rotationOrigin.y()
        + "_"
        + rotationOrigin.z();
  }

  private static BakedModelPart bakeRotatedPart(
      List<DecodedModelCube> rotatedCubes,
      Map<String, Integer> rotatedPartIndices,
      float textureWidth,
      float textureHeight) {
    DecodedModelCube firstCube = rotatedCubes.get(0);
    String baseName = firstCube.name();
    int childIndex = rotatedPartIndices.getOrDefault(baseName, 0) + 1;
    rotatedPartIndices.put(baseName, childIndex);
    return new BakedModelPart(
        baseName + "_r" + childIndex,
        firstCube.rotationOrigin(),
        firstCube.rotation(),
        rotatedCubes.stream()
            .map(cube -> bakeRotatedCube(cube, textureWidth, textureHeight))
            .toList(),
        List.of());
  }

  private static BakedModelCube bakeCube(
      DecodedModelCube decodedCube, float textureWidth, float textureHeight) {
    return new BakedModelCube(
        decodedCube.uvOffset(),
        decodedCube.faceUvs().scale(textureWidth, textureHeight),
        decodedCube.position(),
        decodedCube.dimensions(),
        decodedCube.mirror(),
        decodedCube.textureIndex(),
        decodedCube.faceVisibility());
  }

  private static BakedModelCube bakeRotatedCube(
      DecodedModelCube decodedCube, float textureWidth, float textureHeight) {
    return new BakedModelCube(
        decodedCube.uvOffset(),
        decodedCube.faceUvs().scale(textureWidth, textureHeight),
        decodedCube.rotatedPosition(),
        decodedCube.dimensions(),
        decodedCube.mirror(),
        decodedCube.textureIndex(),
        decodedCube.faceVisibility());
  }

  private static ModelBakeResult failure(
      ModelCacheKey cacheKey, ModelRenderProfileStatus status, String field, String message) {
    return ModelBakeResult.failure(
        cacheKey,
        ModelFallbackFactory.createFallback(cacheKey.modelId()),
        List.of(new ModelRenderProfileValidationIssue(status, field, message)));
  }

  private static String decodeFailureMessage(EasyModelDecodeException exception) {
    Throwable cause = exception.getCause();
    if (cause == null || cause.getMessage() == null) {
      return exception.getMessage();
    }

    return exception.getMessage() + " (" + cause.getMessage() + ")";
  }

  private ModelResourceLookup findModelResource(
      ResourceLocation modelId, ResourceManager resourceManager) {
    boolean foundModelResource = false;
    for (String format : this.decoderRegistry.getDecoderFormats()) {
      Optional<EasyModelDecoder> decoder = this.decoderRegistry.getDecoder(format);
      if (decoder.isEmpty()) {
        continue;
      }

      ResourceLocation modelResourceLocation =
          ModelResourcePaths.modelResourceLocation(modelId, format);
      Optional<Resource> modelResource = resourceManager.getResource(modelResourceLocation);
      if (modelResource.isEmpty()) {
        continue;
      }

      foundModelResource = true;
      if (decoder.get().supports(modelId, modelResource.get())) {
        return new ModelResourceLookup(
            Optional.of(
                new ModelResourceCandidate(
                    modelResourceLocation, decoder.get(), modelResource.get())),
            true);
      }
    }

    return new ModelResourceLookup(Optional.empty(), foundModelResource);
  }

  @Override
  public ModelBakeResult bake(
      EasyModelRenderProfile renderProfile, ResourceManager resourceManager) {
    Objects.requireNonNull(renderProfile, "renderProfile");
    Objects.requireNonNull(resourceManager, "resourceManager");
    ModelCacheKey cacheKey = cacheKey(renderProfile.model(), cacheDiscriminator(renderProfile));
    ModelBakeVariantKey variantKey =
        new ModelBakeVariantKey(
            cacheKey,
            renderProfile.bodyType(),
            renderProfile.texture(),
            renderProfile.textures(),
            renderProfile.addOns());
    Optional<ModelBakeResult> cachedResult = this.cache.get(variantKey);
    if (cachedResult.isPresent()) {
      return cachedResult.get();
    }

    ModelBakeResult result = bakeUncached(renderProfile, resourceManager, cacheKey);
    this.cache.put(variantKey, result);
    return result;
  }

  @Override
  public Optional<ModelBakeResult> getCached(ResourceLocation modelId, String assetFingerprint) {
    return this.cache.get(cacheKey(modelId, assetFingerprint));
  }

  @Override
  public void clearCache() {
    this.cache.clear();
  }

  int cachedResultCount() {
    return this.cache.size();
  }

  private ModelBakeResult bakeUncached(
      EasyModelRenderProfile renderProfile,
      ResourceManager resourceManager,
      ModelCacheKey cacheKey) {
    ModelResourceLookup modelResourceLookup =
        findModelResource(renderProfile.model(), resourceManager);
    if (modelResourceLookup.candidate().isEmpty() && !modelResourceLookup.foundModelResource()) {
      return failure(
          cacheKey,
          ModelRenderProfileStatus.MISSING_MODEL,
          "model",
          "Missing model asset for " + renderProfile.model() + ".");
    }

    if (modelResourceLookup.candidate().isEmpty()) {
      return failure(
          cacheKey,
          ModelRenderProfileStatus.MODEL_DECODE_FAILED,
          "model",
          "No decoder found for model " + renderProfile.model() + ".");
    }

    ModelResourceCandidate modelResource = modelResourceLookup.candidate().get();
    try {
      DecodedModel decodedModel =
          modelResource.decoder().decode(renderProfile.model(), modelResource.resource());
      List<ModelRenderProfileValidationIssue> issues =
          new ArrayList<>(decodedModel.validationIssues());
      ModelWithTextures model =
          this.withAddOns(
              new ModelWithTextures(
                  decodedModel,
                  ModelTextureResolver.resolve(renderProfile, decodedModel, resourceManager)),
              renderProfile.addOns(),
              resourceManager);
      issues.addAll(model.textures().issues());
      issues.addAll(validateBodyType(renderProfile.bodyType(), model.model()));
      if (hasHardFailure(issues)) {
        return ModelBakeResult.failure(
            cacheKey, ModelFallbackFactory.createFallback(cacheKey.modelId()), issues);
      }

      return ModelBakeResult.success(
          cacheKey,
          bakeDecoded(
              renderProfile.bodyType(),
              model.model(),
              model.textures().textures(),
              model.textures().slotNames()),
          issues);
    } catch (EasyModelDecodeException exception) {
      return failure(
          cacheKey,
          ModelRenderProfileStatus.MODEL_DECODE_FAILED,
          "model",
          "Could not decode model "
              + modelResource.resourceLocation()
              + ": "
              + decodeFailureMessage(exception));
    }
  }

  private ModelWithTextures withAddOns(
      ModelWithTextures base, List<ModelAddOn> addOns, ResourceManager resourceManager) {
    if (addOns.isEmpty()) {
      return base;
    }

    ModelWithTextures combined = base;
    for (int i = 0; i < addOns.size(); i++) {
      combined = this.withAddOn(combined, addOns.get(i), ADD_ONS_FIELD + "." + i, resourceManager);
    }
    return combined.withModelId(combinedModelId(base.model().modelId(), addOns));
  }

  private ModelWithTextures withAddOn(
      ModelWithTextures base, ModelAddOn addOn, String field, ResourceManager resourceManager) {
    Optional<ModelResourceCandidate> modelResource =
        this.findModelResource(addOn.model(), resourceManager).candidate();
    if (modelResource.isEmpty()) {
      return base.withWarning(
          field, "Missing add-on model " + addOn.model() + ", the model is shown without it.");
    }

    try {
      DecodedModel addOnModel =
          modelResource.get().decoder().decode(addOn.model(), modelResource.get().resource());
      return ModelAddOnMerger.merge(base, addOn, addOnModel, field, resourceManager);
    } catch (EasyModelDecodeException exception) {
      return base.withWarning(
          field,
          "Could not decode add-on model "
              + addOn.model()
              + ", the model is shown without it: "
              + decodeFailureMessage(exception));
    }
  }

  private static ResourceLocation combinedModelId(
      ResourceLocation baseModelId, List<ModelAddOn> addOns) {
    UUID addOnsId = UUID.nameUUIDFromBytes(addOns.toString().getBytes(StandardCharsets.UTF_8));
    return baseModelId.withSuffix("/" + addOnsId);
  }

  private record ModelResourceCandidate(
      ResourceLocation resourceLocation, EasyModelDecoder decoder, Resource resource) {}

  private record ModelResourceLookup(
      Optional<ModelResourceCandidate> candidate, boolean foundModelResource) {}
}
