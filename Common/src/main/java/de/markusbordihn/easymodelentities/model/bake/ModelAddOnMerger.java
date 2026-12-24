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

import de.markusbordihn.easymodelentities.api.data.EasyModelTextureSetting;
import de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationBoneTrack;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationClip;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFaceUvs;
import de.markusbordihn.easymodelentities.data.model.ModelPartType;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModel;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModelCube;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModelPart;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedTexture;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAddOn;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileStatus;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileValidationIssue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class ModelAddOnMerger {

  private static final String ROOT_BONE = ModelPartType.ROOT.getTagName();
  private static final float ROTATION_TOLERANCE = 1.0e-3f;

  private final DecodedModel base;
  private final DecodedModel addOn;
  private final Map<Integer, Integer> mergedTextureIndices;
  private final Map<String, DecodedModelPart> baseBones = new HashMap<>();
  private final Map<String, List<DecodedModelCube>> cubesByBaseBone = new HashMap<>();
  private final Map<String, List<DecodedModelPart>> newBonesByBaseBone = new HashMap<>();
  private final Set<String> bonesAddedToRoot = new LinkedHashSet<>();
  private final Set<String> bonesWithOtherRotation = new LinkedHashSet<>();

  private ModelAddOnMerger(
      DecodedModel base, DecodedModel addOn, Map<Integer, Integer> mergedTextureIndices) {
    this.base = base;
    this.addOn = addOn;
    this.mergedTextureIndices = mergedTextureIndices;
  }

  static ModelWithTextures merge(
      ModelWithTextures base,
      ModelAddOn addOn,
      DecodedModel addOnModel,
      String field,
      ResourceManager resourceManager) {
    Map<Integer, Integer> textureIndices = sharedTextureIndices(base, addOn, addOnModel);
    ModelTextureResolver.ResolvedTextures addOnTextures =
        ModelTextureResolver.resolveAddOn(
            addOn, addOnModel, textureIndices.keySet(), field, resourceManager);
    List<ModelRenderProfileValidationIssue> addOnIssues =
        new ArrayList<>(addOnModel.validationIssues());
    addOnIssues.addAll(addOnTextures.issues());
    Optional<ModelRenderProfileValidationIssue> hardFailure =
        addOnIssues.stream().filter(ModelBakeService::isHardFailure).findFirst();
    if (hardFailure.isPresent()) {
      return base.withWarning(field, notShown(addOn, hardFailure.get().message()));
    }

    int nextTextureIndex = nextTextureIndex(base);
    for (int addOnIndex : new TreeSet<>(addOnTextures.textures().keySet())) {
      textureIndices.put(addOnIndex, nextTextureIndex++);
    }

    ModelAddOnMerger merger = new ModelAddOnMerger(base.model(), addOnModel, textureIndices);
    DecodedModel mergedModel = merger.mergeModels();
    Optional<String> exceededBudget = exceededBudget(mergedModel);
    if (exceededBudget.isPresent()) {
      return base.withWarning(field, notShown(addOn, exceededBudget.get()));
    }

    List<ModelRenderProfileValidationIssue> issues = new ArrayList<>(base.textures().issues());
    addOnIssues.forEach(issue -> issues.add(warning(issue.field(), issue.message())));
    issues.addAll(merger.warnings(addOn, field));
    return new ModelWithTextures(
        mergedModel, mergeTextures(base.textures(), addOnTextures, textureIndices, issues));
  }

  private static String notShown(ModelAddOn addOn, String reason) {
    return "Add-on " + addOn.model() + " is not shown: " + reason;
  }

  private static ModelRenderProfileValidationIssue warning(String field, String message) {
    return new ModelRenderProfileValidationIssue(ModelRenderProfileStatus.ACTIVE, field, message);
  }

  private static Map<Integer, Integer> sharedTextureIndices(
      ModelWithTextures base, ModelAddOn addOn, DecodedModel addOnModel) {
    Map<Integer, Integer> sharedIndices = new HashMap<>();
    for (DecodedTexture addOnTexture : addOnModel.textures()) {
      if (addOn.textures().containsKey(addOnTexture.index())) {
        continue;
      }

      base.model().textures().stream()
          .filter(texture -> base.textures().textures().containsKey(texture.index()))
          .filter(
              texture ->
                  ModelTextureResolver.isSharedTexture(
                      base.model().modelId(),
                      texture,
                      base.textures().textures().get(texture.index()),
                      addOnModel.modelId(),
                      addOnTexture))
          .findFirst()
          .ifPresent(
              texture -> sharedIndices.putIfAbsent(addOnTexture.index(), texture.index()));
    }
    return sharedIndices;
  }

  private static int nextTextureIndex(ModelWithTextures base) {
    int highestIndex = Collections.max(base.textures().textures().keySet());
    for (DecodedTexture texture : base.model().textures()) {
      highestIndex = Math.max(highestIndex, texture.index());
    }
    return highestIndex + 1;
  }

  private static ModelTextureResolver.ResolvedTextures mergeTextures(
      ModelTextureResolver.ResolvedTextures base,
      ModelTextureResolver.ResolvedTextures addOn,
      Map<Integer, Integer> mergedTextureIndices,
      List<ModelRenderProfileValidationIssue> issues) {
    Map<Integer, ResourceLocation> textures = new LinkedHashMap<>(base.textures());
    addOn
        .textures()
        .forEach((index, texture) -> textures.put(mergedTextureIndices.get(index), texture));
    Map<String, Integer> slotNames = new LinkedHashMap<>(base.slotNames());
    addOn
        .slotNames()
        .forEach(
            (slotName, index) -> {
              if (!EasyModelTextureSetting.DEFAULT_SLOT.equals(slotName)) {
                slotNames.putIfAbsent(slotName, mergedTextureIndices.get(index));
              }
            });
    return new ModelTextureResolver.ResolvedTextures(textures, slotNames, issues);
  }

  private static Optional<String> exceededBudget(DecodedModel model) {
    if (model.boneCount() > ModelAssetBudgets.MAX_BONE_COUNT) {
      return Optional.of(
          exceeds("Bone count", model.boneCount(), ModelAssetBudgets.MAX_BONE_COUNT));
    }
    if (model.cubeCount() > ModelAssetBudgets.MAX_CUBE_COUNT) {
      return Optional.of(
          exceeds("Cube count", model.cubeCount(), ModelAssetBudgets.MAX_CUBE_COUNT));
    }
    if (model.hierarchyDepth() > ModelAssetBudgets.MAX_HIERARCHY_DEPTH) {
      return Optional.of(
          exceeds(
              "Hierarchy depth", model.hierarchyDepth(), ModelAssetBudgets.MAX_HIERARCHY_DEPTH));
    }
    if (model.animations().size() > ModelAssetBudgets.MAX_ANIMATION_COUNT) {
      return Optional.of(
          exceeds(
              "Animation count",
              model.animations().size(),
              ModelAssetBudgets.MAX_ANIMATION_COUNT));
    }

    return Optional.empty();
  }

  private static String exceeds(String budget, int value, int limit) {
    return budget + " " + value + " of the combined model exceeds " + limit + ".";
  }

  private static List<DecodedModelPart> withRootBone(List<DecodedModelPart> topLevelParts) {
    if (!ModelBakeService.needsVirtualRoot(topLevelParts)) {
      return topLevelParts;
    }

    Vec3f groundOffset = new Vec3f(0.0f, ModelBakeService.GROUND_LEVEL_PIXELS, 0.0f);
    return List.of(
        new DecodedModelPart(
            ROOT_BONE,
            groundOffset,
            Vec3f.ZERO,
            List.of(),
            topLevelParts.stream().map(part -> relativeTo(part, groundOffset)).toList()));
  }

  private static DecodedModelPart relativeTo(DecodedModelPart part, Vec3f parentOffset) {
    return new DecodedModelPart(
        part.name(),
        part.offset().add(parentOffset.scale(-1.0f)),
        part.rotation(),
        part.cubes(),
        part.children());
  }

  private static boolean isSameRotation(Vec3f first, Vec3f second) {
    return Math.abs(first.x() - second.x()) < ROTATION_TOLERANCE
        && Math.abs(first.y() - second.y()) < ROTATION_TOLERANCE
        && Math.abs(first.z() - second.z()) < ROTATION_TOLERANCE;
  }

  private DecodedModel mergeModels() {
    List<DecodedModelPart> baseParts = withRootBone(this.base.rootParts());
    this.collectBaseBones(baseParts);
    Vec3f rootOffset = this.baseBones.get(ROOT_BONE).offset();
    for (DecodedModelPart addOnPart : withRootBone(this.addOn.rootParts())) {
      this.mergePart(
          this.baseBones.containsKey(addOnPart.name())
              ? addOnPart
              : relativeTo(addOnPart, rootOffset),
          ROOT_BONE);
    }

    return new DecodedModel(
        this.base.modelId(),
        this.base.textureWidth(),
        this.base.textureHeight(),
        baseParts.stream().map(this::withAddedParts).toList(),
        this.mergedTextureDefinitions(),
        this.mergedAnimations(),
        this.base.validationIssues());
  }

  private void collectBaseBones(List<DecodedModelPart> parts) {
    for (DecodedModelPart part : parts) {
      this.baseBones.putIfAbsent(part.name(), part);
      this.collectBaseBones(part.children());
    }
  }

  private void mergePart(DecodedModelPart addOnPart, String parentBone) {
    DecodedModelPart baseBone = this.baseBones.get(addOnPart.name());
    if (baseBone == null) {
      if (ROOT_BONE.equals(parentBone)) {
        this.bonesAddedToRoot.add(addOnPart.name());
      }
      this.newBonesByBaseBone
          .computeIfAbsent(parentBone, bone -> new ArrayList<>())
          .add(this.newBone(addOnPart));
      return;
    }

    if (!isSameRotation(baseBone.rotation(), addOnPart.rotation())) {
      this.bonesWithOtherRotation.add(addOnPart.name());
    }
    this.cubesByBaseBone
        .computeIfAbsent(addOnPart.name(), bone -> new ArrayList<>())
        .addAll(addOnPart.cubes().stream().map(this::mergedCube).toList());
    for (DecodedModelPart child : addOnPart.children()) {
      this.mergePart(child, addOnPart.name());
    }
  }

  private DecodedModelPart newBone(DecodedModelPart addOnPart) {
    List<DecodedModelPart> children = new ArrayList<>();
    for (DecodedModelPart child : addOnPart.children()) {
      if (this.baseBones.containsKey(child.name())) {
        this.mergePart(child, child.name());
      } else {
        children.add(this.newBone(child));
      }
    }
    return new DecodedModelPart(
        addOnPart.name(),
        addOnPart.offset(),
        addOnPart.rotation(),
        addOnPart.cubes().stream().map(this::mergedCube).toList(),
        children);
  }

  private DecodedModelCube mergedCube(DecodedModelCube cube) {
    ModelCubeFaceUvs faceUvs =
        cube.faceUvs()
            .scale(
                this.addOn.textureWidth() / (float) this.base.textureWidth(),
                this.addOn.textureHeight() / (float) this.base.textureHeight());
    return new DecodedModelCube(
        cube.uvOffset(),
        faceUvs,
        cube.position(),
        cube.dimensions(),
        cube.mirror(),
        cube.name(),
        cube.rotationOrigin(),
        cube.rotation(),
        cube.rotatedPosition(),
        this.mergedTextureIndices.get(cube.textureIndex()),
        cube.faceVisibility());
  }

  private DecodedModelPart withAddedParts(DecodedModelPart part) {
    List<DecodedModelCube> cubes = new ArrayList<>(part.cubes());
    List<DecodedModelPart> newBones = List.of();
    if (this.baseBones.get(part.name()) == part) {
      cubes.addAll(this.cubesByBaseBone.getOrDefault(part.name(), List.of()));
      newBones = this.newBonesByBaseBone.getOrDefault(part.name(), List.of());
    }
    List<DecodedModelPart> children = new ArrayList<>();
    part.children().forEach(child -> children.add(this.withAddedParts(child)));
    children.addAll(newBones);
    return new DecodedModelPart(part.name(), part.offset(), part.rotation(), cubes, children);
  }

  private List<DecodedTexture> mergedTextureDefinitions() {
    List<DecodedTexture> textures = new ArrayList<>(this.base.textures());
    Set<Integer> knownIndices = new LinkedHashSet<>();
    textures.forEach(texture -> knownIndices.add(texture.index()));
    for (DecodedTexture texture : this.addOn.textures()) {
      Integer mergedIndex = this.mergedTextureIndices.get(texture.index());
      if (mergedIndex != null && knownIndices.add(mergedIndex)) {
        textures.add(
            new DecodedTexture(
                mergedIndex,
                texture.namespace(),
                texture.folder(),
                ModelTextureResolver.relativePathFromAssets(this.addOn.modelId(), texture),
                texture.name(),
                texture.uvWidth(),
                texture.uvHeight(),
                texture.renderSides()));
      }
    }
    return textures;
  }

  private Map<String, ModelAnimationClip> mergedAnimations() {
    Map<String, ModelAnimationClip> animations = new LinkedHashMap<>(this.base.animations());
    this.addOn
        .animations()
        .forEach((name, clip) -> animations.merge(name, clip, ModelAddOnMerger::mergeClips));
    return animations;
  }

  private static ModelAnimationClip mergeClips(ModelAnimationClip base, ModelAnimationClip addOn) {
    Map<String, ModelAnimationBoneTrack> boneTracks = new HashMap<>(base.boneTracks());
    boneTracks.putAll(addOn.boneTracks());
    return new ModelAnimationClip(
        base.name(), base.length(), base.loop(), base.framesPerSecond(), boneTracks);
  }

  private List<ModelRenderProfileValidationIssue> warnings(ModelAddOn addOn, String field) {
    List<ModelRenderProfileValidationIssue> warnings = new ArrayList<>();
    if (!this.bonesAddedToRoot.isEmpty()) {
      warnings.add(
          warning(
              field,
              "Add-on "
                  + addOn.model()
                  + " adds "
                  + String.join(", ", this.bonesAddedToRoot)
                  + " to root, the base model has no such bone."));
    }
    if (!this.bonesWithOtherRotation.isEmpty()) {
      warnings.add(
          warning(
              field,
              "Add-on "
                  + addOn.model()
                  + " rotates "
                  + String.join(", ", this.bonesWithOtherRotation)
                  + " differently, the rotation of the base model is used."));
    }
    List<String> clipsWithOtherLength =
        this.addOn.animations().entrySet().stream()
            .filter(
                entry -> {
                  ModelAnimationClip baseClip = this.base.animations().get(entry.getKey());
                  return baseClip != null && baseClip.length() != entry.getValue().length();
                })
            .map(Map.Entry::getKey)
            .sorted()
            .toList();
    if (!clipsWithOtherLength.isEmpty()) {
      warnings.add(
          warning(
              field,
              "Add-on "
                  + addOn.model()
                  + " has another length for "
                  + String.join(", ", clipsWithOtherLength)
                  + ", the length of the base model is used."));
    }
    List<String> texturesSharedByName = this.texturesSharedByName(addOn);
    if (!texturesSharedByName.isEmpty()) {
      warnings.add(
          warning(
              field,
              "Add-on "
                  + addOn.model()
                  + " has no location for texture "
                  + String.join(", ", texturesSharedByName)
                  + ", the texture of the same name in the base model is used."
                  + " Set textures for the add-on to use another one."));
    }

    return warnings;
  }

  private List<String> texturesSharedByName(ModelAddOn addOn) {
    Set<Integer> baseTexturesWithLocation = new HashSet<>();
    for (DecodedTexture texture : this.base.textures()) {
      if (ModelTextureResolver.hasLocation(this.base.modelId(), texture)) {
        baseTexturesWithLocation.add(texture.index());
      }
    }
    return this.addOn.textures().stream()
        .filter(texture -> !addOn.textures().containsKey(texture.index()))
        .filter(texture -> !ModelTextureResolver.hasLocation(this.addOn.modelId(), texture))
        .filter(
            texture ->
                baseTexturesWithLocation.contains(this.mergedTextureIndices.get(texture.index())))
        .map(DecodedTexture::name)
        .toList();
  }
}
