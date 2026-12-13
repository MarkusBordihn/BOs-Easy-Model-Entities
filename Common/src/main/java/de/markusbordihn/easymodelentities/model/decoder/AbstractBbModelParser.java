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

package de.markusbordihn.easymodelentities.model.decoder;

import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.MAX_ANIMATION_COUNT;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.MAX_BONE_COUNT;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.MAX_CUBE_COUNT;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.MAX_HIERARCHY_DEPTH;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.MAX_MODEL_FILE_SIZE_BYTES;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.MAX_TEXTURE_SIZE;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.SOFT_ANIMATION_COUNT;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.SOFT_BONE_COUNT;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.SOFT_CUBE_COUNT;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.SOFT_HIERARCHY_DEPTH;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.SOFT_MODEL_FILE_SIZE_BYTES;
import static de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets.SOFT_TEXTURE_SIZE;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.easymodelentities.Constants;
import de.markusbordihn.easymodelentities.data.model.CubeFaceVisibility;
import de.markusbordihn.easymodelentities.data.model.FaceUv;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationBoneTrack;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationClip;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationClips;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationInterpolation;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationKeyframe;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationVariants;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFace;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFaceUvs;
import de.markusbordihn.easymodelentities.data.model.TextureRenderSides;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.decoder.*;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileStatus;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileValidationIssue;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class AbstractBbModelParser {

  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final float MAX_ABSOLUTE_MODEL_VALUE = 100_000.0f;
  private static final int BUFFER_SIZE = 8192;
  private static final String ROTATION_CHANNEL = "rotation";
  private static final String POSITION_CHANNEL = "position";
  private static final String SCALE_CHANNEL = "scale";

  protected static byte[] readModelBytes(Resource resource) throws EasyModelDecodeException {
    try (InputStream inputStream = resource.open();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
      byte[] buffer = new byte[BUFFER_SIZE];
      int bytesRead;
      int totalBytes = 0;
      while ((bytesRead = inputStream.read(buffer)) >= 0) {
        totalBytes += bytesRead;
        if (totalBytes > MAX_MODEL_FILE_SIZE_BYTES) {
          throw new EasyModelDecodeException("Model file exceeds the 2 MB asset budget.");
        }
        outputStream.write(buffer, 0, bytesRead);
      }

      return outputStream.toByteArray();
    } catch (IOException exception) {
      throw new EasyModelDecodeException("Could not read model resource.", exception);
    }
  }

  protected static JsonObject parseRoot(ResourceLocation modelId, byte[] modelBytes)
      throws EasyModelDecodeException {
    try {
      JsonElement jsonElement =
          JsonParser.parseString(new String(modelBytes, StandardCharsets.UTF_8));
      if (!jsonElement.isJsonObject()) {
        throw new EasyModelDecodeException("Model " + modelId + " must be a JSON object.");
      }

      return jsonElement.getAsJsonObject();
    } catch (JsonParseException exception) {
      throw new EasyModelDecodeException("Malformed bbmodel JSON.", exception);
    }
  }

  protected static String modelFormat(JsonObject root) throws EasyModelDecodeException {
    JsonObject meta = requiredObject(root, "meta");
    String formatVersion = requiredString(meta, "format_version");
    if (!formatVersion.startsWith("5.")) {
      throw new EasyModelDecodeException(
          "Unsupported Blockbench format_version " + formatVersion + ".");
    }

    return requiredString(meta, "model_format");
  }

  private static int[] parseResolution(JsonObject root) throws EasyModelDecodeException {
    JsonObject resolution = requiredObject(root, "resolution");
    int width = requiredPositiveInt(resolution, "width");
    int height = requiredPositiveInt(resolution, "height");
    return new int[] {width, height};
  }

  private static void validateAnimationBudget(
      JsonObject root, List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    JsonElement animationsElement = root.get("animations");
    if (animationsElement == null || animationsElement.isJsonNull()) {
      return;
    }
    if (!animationsElement.isJsonArray()) {
      throw new EasyModelDecodeException("Field animations must be an array.");
    }

    int animationCount = animationsElement.getAsJsonArray().size();
    if (animationCount > MAX_ANIMATION_COUNT) {
      throw new EasyModelDecodeException(
          "Animation count exceeds the reserved limit of " + MAX_ANIMATION_COUNT + ".");
    }
    if (animationCount > SOFT_ANIMATION_COUNT) {
      issues.add(
          warning(
              "animations",
              "Animation count "
                  + animationCount
                  + " is larger than the recommended "
                  + SOFT_ANIMATION_COUNT
                  + " clips."));
    }
  }

  private static Map<String, ModelAnimationClip> parseAnimations(
      JsonObject root,
      Map<String, RawGroup> groupsByUuid,
      List<ModelRenderProfileValidationIssue> issues) {
    JsonElement animationsElement = root.get("animations");
    if (animationsElement == null || !animationsElement.isJsonArray()) {
      return Map.of();
    }

    Map<String, ModelAnimationClip> clips = new LinkedHashMap<>();
    List<String> customNames = new ArrayList<>();
    for (JsonElement animationElement : animationsElement.getAsJsonArray()) {
      if (!animationElement.isJsonObject()) {
        continue;
      }
      JsonObject animationObject = animationElement.getAsJsonObject();
      String clipName;
      try {
        clipName = ModelAnimationClips.normalize(optionalString(animationObject, "name", ""));
      } catch (EasyModelDecodeException exception) {
        continue;
      }
      if (clipName.isEmpty()) {
        continue;
      }
      boolean customName = !ModelAnimationClips.playsAutomatically(clipName);
      try {
        ModelAnimationClip clip =
            parseAnimationClip(clipName, animationObject, groupsByUuid, issues);
        if (clip != null) {
          clips.put(clipName, clip);
          if (customName) {
            customNames.add(clipName);
          }
        }
      } catch (EasyModelDecodeException exception) {
        issues.add(
            warning(
                "animations",
                "Ignoring animation clip " + clipName + ": " + exception.getMessage()));
      }
    }

    if (!customNames.isEmpty()) {
      issues.add(
          warning(
              "animations",
              "Kept custom keyframe animation(s) "
                  + String.join(", ", customNames)
                  + ": only the standard clips "
                  + String.join(", ", ModelAnimationClips.STANDARD)
                  + " and "
                  + ModelAnimationClips.SHOULDER
                  + " are played automatically; custom clips are played by name via the API."));
    }
    logAnimationVariants(clips);

    return clips;
  }

  private static ModelAnimationClip parseAnimationClip(
      String clipName,
      JsonObject animationObject,
      Map<String, RawGroup> groupsByUuid,
      List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    boolean loop = "loop".equals(optionalString(animationObject, "loop", "once"));
    float length = optionalNonNegativeFloat(animationObject, "length", 0.0f);
    float framesPerSecond = optionalNonNegativeFloat(animationObject, "snapping", 0.0f);
    JsonElement animatorsElement = animationObject.get("animators");
    if (animatorsElement == null || !animatorsElement.isJsonObject()) {
      return null;
    }

    Map<String, ModelAnimationBoneTrack> boneTracks = new LinkedHashMap<>();
    List<String> skippedKeyframes = new ArrayList<>();
    Set<String> bezierBoneNames = new LinkedHashSet<>();
    for (Map.Entry<String, JsonElement> animatorEntry :
        animatorsElement.getAsJsonObject().entrySet()) {
      if (!animatorEntry.getValue().isJsonObject()) {
        continue;
      }
      JsonObject animatorObject = animatorEntry.getValue().getAsJsonObject();
      if (!"bone".equals(optionalString(animatorObject, "type", "bone"))) {
        continue;
      }
      RawGroup group = groupsByUuid.get(animatorEntry.getKey());
      String boneName =
          ModelAnimationClips.normalize(
              group != null ? group.name() : optionalString(animatorObject, "name", ""));
      if (boneName.isEmpty()) {
        continue;
      }
      ModelAnimationBoneTrack boneTrack =
          parseBoneTrack(animatorObject, boneName, skippedKeyframes, bezierBoneNames);
      if (boneTrack != null && !boneTrack.isEmpty()) {
        boneTracks.put(boneName, boneTrack);
      }
    }

    if (!bezierBoneNames.isEmpty()) {
      issues.add(
          warning(
              "animations",
              "Animation clip "
                  + clipName
                  + " uses bezier keyframes on "
                  + String.join(", ", bezierBoneNames)
                  + ", they play as linear; use smooth (catmullrom) for curves."));
    }
    if (!skippedKeyframes.isEmpty()) {
      issues.add(
          warning(
              "animations",
              "Skipped "
                  + skippedKeyframes.size()
                  + " keyframe(s) of animation clip "
                  + clipName
                  + ", the rest of the clip still plays: "
                  + skippedKeyframes.get(0)
                  + (skippedKeyframes.size() > 1 ? " (and more)" : "")));
    }
    if (boneTracks.isEmpty()) {
      return null;
    }
    if (length <= 0.0f) {
      length =
          boneTracks.values().stream()
              .map(ModelAnimationBoneTrack::lastKeyframeTime)
              .reduce(0.0f, Math::max);
    }
    return new ModelAnimationClip(clipName, length, loop, framesPerSecond, boneTracks);
  }

  private static ModelAnimationBoneTrack parseBoneTrack(
      JsonObject animatorObject,
      String boneName,
      List<String> skippedKeyframes,
      Set<String> bezierBoneNames) {
    JsonElement keyframesElement = animatorObject.get("keyframes");
    if (keyframesElement == null || !keyframesElement.isJsonArray()) {
      return null;
    }

    List<ModelAnimationKeyframe> rotationKeyframes = new ArrayList<>();
    List<ModelAnimationKeyframe> positionKeyframes = new ArrayList<>();
    List<ModelAnimationKeyframe> scaleKeyframes = new ArrayList<>();
    for (JsonElement keyframeElement : keyframesElement.getAsJsonArray()) {
      try {
        JsonObject keyframeObject = requireObjectElement(keyframeElement, "keyframes");
        String channel = optionalString(keyframeObject, "channel", "");
        List<ModelAnimationKeyframe> channelKeyframes =
            switch (channel) {
              case ROTATION_CHANNEL -> rotationKeyframes;
              case POSITION_CHANNEL -> positionKeyframes;
              case SCALE_CHANNEL -> scaleKeyframes;
              default -> null;
            };
        if (channelKeyframes == null) {
          continue;
        }
        float time = optionalNonNegativeFloat(keyframeObject, "time", 0.0f);
        String interpolationName = optionalString(keyframeObject, "interpolation", "linear");
        if ("bezier".equals(interpolationName)) {
          bezierBoneNames.add(boneName);
        }
        JsonArray dataPoints = keyframeDataPoints(keyframeObject);
        boolean uniformScale = optionalBoolean(keyframeObject, "uniform", false);
        Vec3f value = keyframeValue(dataPoints.get(0), channel, uniformScale);
        Vec3f postValue =
            dataPoints.size() > 1 ? keyframeValue(dataPoints.get(1), channel, uniformScale) : value;
        channelKeyframes.add(
            new ModelAnimationKeyframe(
                time, value, postValue, keyframeInterpolation(interpolationName)));
      } catch (EasyModelDecodeException exception) {
        skippedKeyframes.add("bone " + boneName + ": " + exception.getMessage());
      }
    }

    return new ModelAnimationBoneTrack(
        sortedKeyframes(rotationKeyframes),
        sortedKeyframes(positionKeyframes),
        sortedKeyframes(scaleKeyframes));
  }

  private static ModelAnimationInterpolation keyframeInterpolation(String interpolationName) {
    return switch (interpolationName) {
      case "step" -> ModelAnimationInterpolation.STEP;
      case "catmullrom" -> ModelAnimationInterpolation.CATMULLROM;
      default -> ModelAnimationInterpolation.LINEAR;
    };
  }

  private static List<ModelAnimationKeyframe> sortedKeyframes(
      List<ModelAnimationKeyframe> keyframes) {
    keyframes.sort((left, right) -> Float.compare(left.time(), right.time()));
    return keyframes;
  }

  private static JsonArray keyframeDataPoints(JsonObject keyframeObject)
      throws EasyModelDecodeException {
    JsonElement dataPointsElement = keyframeObject.get("data_points");
    if (dataPointsElement == null
        || !dataPointsElement.isJsonArray()
        || dataPointsElement.getAsJsonArray().isEmpty()) {
      throw new EasyModelDecodeException("Keyframe is missing data_points.");
    }
    return dataPointsElement.getAsJsonArray();
  }

  private static Vec3f keyframeValue(
      JsonElement dataPointElement, String channel, boolean uniformScale)
      throws EasyModelDecodeException {
    if (!dataPointElement.isJsonObject()) {
      throw new EasyModelDecodeException("Keyframe data_points must contain objects.");
    }
    JsonObject dataPoint = dataPointElement.getAsJsonObject();
    if (SCALE_CHANNEL.equals(channel)) {
      float x = keyframeAxisValue(dataPoint, "x", 1.0f);
      if (uniformScale) {
        return new Vec3f(x, x, x);
      }

      return new Vec3f(
          x, keyframeAxisValue(dataPoint, "y", 1.0f), keyframeAxisValue(dataPoint, "z", 1.0f));
    }
    float x = keyframeAxisValue(dataPoint, "x", 0.0f);
    float y = keyframeAxisValue(dataPoint, "y", 0.0f);
    float z = keyframeAxisValue(dataPoint, "z", 0.0f);
    if (ROTATION_CHANNEL.equals(channel)) {
      return new Vec3f(
          -(float) Math.toRadians(x), -(float) Math.toRadians(y), (float) Math.toRadians(z));
    }
    return new Vec3f(-x, -y, z);
  }

  private static float keyframeAxisValue(JsonObject dataPoint, String axis, float defaultValue)
      throws EasyModelDecodeException {
    JsonElement value = dataPoint.get(axis);
    if (value == null || value.isJsonNull()) {
      return defaultValue;
    }
    if (value.isJsonPrimitive()) {
      JsonPrimitive primitive = value.getAsJsonPrimitive();
      if (primitive.isNumber()) {
        float floatValue = primitive.getAsFloat();
        validateModelNumber(floatValue, "data_points." + axis);
        return floatValue;
      }
      if (primitive.isString()) {
        String stringValue = primitive.getAsString().trim();
        if (stringValue.isEmpty()) {
          return defaultValue;
        }
        try {
          float floatValue = Float.parseFloat(stringValue);
          validateModelNumber(floatValue, "data_points." + axis);
          return floatValue;
        } catch (NumberFormatException exception) {
          throw new EasyModelDecodeException(
              "Keyframe expression \""
                  + stringValue
                  + "\" is not supported, Molang expressions cannot be played; use plain numbers.");
        }
      }
    }
    throw new EasyModelDecodeException("Keyframe axis " + axis + " must be a number.");
  }

  private static float optionalNonNegativeFloat(
      JsonObject jsonObject, String field, float defaultValue) throws EasyModelDecodeException {
    return Math.max(optionalFloat(jsonObject, field, defaultValue), 0.0f);
  }

  private static float optionalFloat(JsonObject jsonObject, String field, float defaultValue)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || value.isJsonNull()) {
      return defaultValue;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new EasyModelDecodeException("Field " + field + " must be a number.");
    }
    float floatValue = value.getAsFloat();
    validateModelNumber(floatValue, field);
    return floatValue;
  }

  private static void validateSourceBudgets(int boneCount, int cubeCount)
      throws EasyModelDecodeException {
    if (boneCount > MAX_BONE_COUNT) {
      throw new EasyModelDecodeException("Bone count exceeds " + MAX_BONE_COUNT + ".");
    }
    if (cubeCount > MAX_CUBE_COUNT) {
      throw new EasyModelDecodeException("Cube count exceeds " + MAX_CUBE_COUNT + ".");
    }
  }

  private static ModelCubeFaceUvs parseFaceUvs(
      JsonObject elementObject,
      int[] uvOffset,
      float[] dimensions,
      List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    ModelCubeFaceUvs boxUvs = ModelCubeFaceUvs.fromBoxUv(uvOffset, dimensions);
    JsonElement facesElement = elementObject.get("faces");
    if (facesElement == null || facesElement.isJsonNull()) {
      return boxUvs;
    }
    if (!facesElement.isJsonObject()) {
      throw new EasyModelDecodeException("Field faces must be an object.");
    }

    JsonObject faces = facesElement.getAsJsonObject();
    return new ModelCubeFaceUvs(
        faceUv(faces, ModelCubeFace.NORTH.getTagName(), boxUvs.north(), issues),
        faceUv(faces, ModelCubeFace.EAST.getTagName(), boxUvs.east(), issues),
        faceUv(faces, ModelCubeFace.SOUTH.getTagName(), boxUvs.south(), issues),
        faceUv(faces, ModelCubeFace.WEST.getTagName(), boxUvs.west(), issues),
        faceUv(faces, ModelCubeFace.UP.getTagName(), boxUvs.up(), issues),
        faceUv(faces, ModelCubeFace.DOWN.getTagName(), boxUvs.down(), issues));
  }

  private static CubeFaceVisibility parseFaceVisibility(JsonObject elementObject)
      throws EasyModelDecodeException {
    JsonElement facesElement = elementObject.get("faces");
    if (facesElement == null || !facesElement.isJsonObject()) {
      return CubeFaceVisibility.ALL;
    }

    boolean perFaceUv = !optionalBoolean(elementObject, "box_uv", false);
    JsonObject faces = facesElement.getAsJsonObject();
    CubeFaceVisibility visibility = CubeFaceVisibility.ALL;
    for (ModelCubeFace face : ModelCubeFace.values()) {
      JsonElement faceElement = faces.get(face.getTagName());
      if (faceElement == null || !faceElement.isJsonObject()) {
        continue;
      }
      JsonObject faceObject = faceElement.getAsJsonObject();
      boolean hasTextureKey = faceObject.has("texture");
      boolean nullTexture = hasTextureKey && faceObject.get("texture").isJsonNull();
      if (nullTexture || (perFaceUv && !hasTextureKey)) {
        visibility = visibility.without(face);
      }
    }

    return visibility;
  }

  private static boolean hasResolvedFaceUvs(JsonObject elementObject) {
    JsonElement facesElement = elementObject.get("faces");
    if (facesElement == null || !facesElement.isJsonObject()) {
      return false;
    }
    for (Map.Entry<String, JsonElement> face : facesElement.getAsJsonObject().entrySet()) {
      JsonElement faceElement = face.getValue();
      if (faceElement.isJsonObject()) {
        JsonElement uvElement = faceElement.getAsJsonObject().get("uv");
        if (uvElement != null && !uvElement.isJsonNull()) {
          return true;
        }
      }
    }

    return false;
  }

  private static FaceUv faceUv(
      JsonObject faces,
      String face,
      FaceUv fallback,
      List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    JsonElement faceElement = faces.get(face);
    if (faceElement == null || faceElement.isJsonNull()) {
      return fallback;
    }
    if (!faceElement.isJsonObject()) {
      throw new EasyModelDecodeException("Face " + face + " must be an object.");
    }

    JsonObject faceObject = faceElement.getAsJsonObject();
    JsonElement uvElement = faceObject.get("uv");
    FaceUv faceUv =
        uvElement == null || uvElement.isJsonNull()
            ? fallback
            : FaceUv.of(parseFloatArray(uvElement, "faces." + face + ".uv", 4));
    return faceUv.withClockwiseQuarterTurns(clockwiseQuarterTurns(faceObject, face, issues));
  }

  private static int clockwiseQuarterTurns(
      JsonObject faceObject, String face, List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    float degrees = optionalFloat(faceObject, "rotation", 0.0f);
    float normalizedDegrees = ((degrees % 360.0f) + 360.0f) % 360.0f;
    if (normalizedDegrees % 90.0f != 0.0f) {
      issues.add(
          warning(
              "faces." + face + ".rotation",
              "Ignoring face rotation "
                  + degrees
                  + ": only multiples of 90 degrees are supported."));
      return 0;
    }

    return (int) (normalizedDegrees / 90.0f);
  }

  private static Map<String, RawGroup> parseGroups(JsonArray groupsArray)
      throws EasyModelDecodeException {
    Map<String, RawGroup> groupsByUuid = new HashMap<>();
    for (JsonElement group : groupsArray) {
      JsonObject groupObject = requireObjectElement(group, "groups");
      RawGroup rawGroup =
          new RawGroup(
              requiredString(groupObject, "uuid"),
              requiredString(groupObject, "name"),
              optionalFloatArray(groupObject, "origin", new float[] {0.0f, 0.0f, 0.0f}),
              optionalFloatArray(groupObject, "rotation", new float[] {0.0f, 0.0f, 0.0f}),
              optionalBoolean(groupObject, "export", true));
      if (groupsByUuid.put(rawGroup.uuid(), rawGroup) != null) {
        throw new EasyModelDecodeException("Duplicate group uuid " + rawGroup.uuid() + ".");
      }
    }

    return groupsByUuid;
  }

  private static String outlinerEntryName(
      JsonElement outlinerElement, Map<String, RawElement> elementsByUuid) {
    if (!outlinerElement.isJsonPrimitive() || !outlinerElement.getAsJsonPrimitive().isString()) {
      return String.valueOf(outlinerElement);
    }

    RawElement element = elementsByUuid.get(outlinerElement.getAsString());
    return element != null ? element.name() : outlinerElement.getAsString();
  }

  private static void warnAboutUnusedElements(
      Map<String, RawElement> elementsByUuid,
      Set<String> referencedElements,
      List<ModelRenderProfileValidationIssue> issues) {
    List<String> unusedNames = new ArrayList<>();
    for (RawElement element : elementsByUuid.values()) {
      if (!referencedElements.contains(element.uuid())) {
        unusedNames.add(element.name());
      }
    }
    if (unusedNames.isEmpty()) {
      return;
    }

    issues.add(
        warning(
            "model",
            "Ignoring "
                + unusedNames.size()
                + " cube(s) that are not part of any group in the outliner: "
                + String.join(", ", unusedNames)
                + "."));
  }

  private static void warnAboutDuplicatePartNames(
      List<DecodedModelPart> rootParts, List<ModelRenderProfileValidationIssue> issues) {
    Set<String> duplicateNames = new LinkedHashSet<>();
    collectDuplicatePartNames(rootParts, new HashSet<>(), duplicateNames);
    if (duplicateNames.isEmpty()) {
      return;
    }

    issues.add(
        warning(
            "model",
            "Several groups share the name "
                + String.join(", ", duplicateNames)
                + " (ignoring case and spaces): animations, poses and held items cannot tell"
                + " them apart."));
  }

  private static void collectDuplicatePartNames(
      List<DecodedModelPart> parts, Set<String> partNames, Set<String> duplicateNames) {
    for (DecodedModelPart part : parts) {
      if (!partNames.add(part.name())) {
        duplicateNames.add(part.name());
      }
      collectDuplicatePartNames(part.children(), partNames, duplicateNames);
    }
  }

  private static boolean isUnsupportedElementReference(
      JsonElement outlinerElement, Set<String> unsupportedElementUuids) {
    return outlinerElement.isJsonPrimitive()
        && outlinerElement.getAsJsonPrimitive().isString()
        && unsupportedElementUuids.contains(outlinerElement.getAsString());
  }

  private static DecodedModelPart convertNode(
      JsonObject node,
      Map<String, RawElement> elementsByUuid,
      Set<String> unsupportedElementUuids,
      Map<String, RawGroup> groupsByUuid,
      RawGroup parentGroup,
      int depth,
      Set<String> groupPath,
      Set<String> referencedElements)
      throws EasyModelDecodeException {
    if (depth > MAX_HIERARCHY_DEPTH) {
      throw new EasyModelDecodeException("Hierarchy depth exceeds " + MAX_HIERARCHY_DEPTH + ".");
    }

    String groupUuid = requiredString(node, "uuid");
    RawGroup group = groupsByUuid.get(groupUuid);
    if (group == null) {
      throw new EasyModelDecodeException(
          "Outliner references unknown group uuid " + groupUuid + ".");
    }
    if (!groupPath.add(groupUuid)) {
      throw new EasyModelDecodeException(
          "Cyclic bone hierarchy detected at group " + group.name() + ".");
    }

    List<DecodedModelCube> cubes = new ArrayList<>();
    List<DecodedModelPart> children = new ArrayList<>();
    JsonElement childrenElement = node.get("children");
    if (childrenElement != null && !childrenElement.isJsonNull()) {
      if (!childrenElement.isJsonArray()) {
        throw new EasyModelDecodeException("Outliner children must be an array.");
      }
      for (JsonElement childElement : childrenElement.getAsJsonArray()) {
        if (isUnsupportedElementReference(childElement, unsupportedElementUuids)) {
          continue;
        }
        if (childElement.isJsonPrimitive() && childElement.getAsJsonPrimitive().isString()) {
          RawElement rawElement = elementsByUuid.get(childElement.getAsString());
          if (rawElement == null) {
            throw new EasyModelDecodeException(
                "Outliner references unknown element uuid " + childElement.getAsString() + ".");
          }
          referencedElements.add(rawElement.uuid());
          if (rawElement.exported()) {
            cubes.add(convertCube(rawElement, group));
          }
        } else if (childElement.isJsonObject()) {
          JsonObject childNode = childElement.getAsJsonObject();
          if (isExportedGroup(childNode, groupsByUuid)) {
            children.add(
                convertNode(
                    childNode,
                    elementsByUuid,
                    unsupportedElementUuids,
                    groupsByUuid,
                    group,
                    depth + 1,
                    groupPath,
                    referencedElements));
          } else {
            markElementsReferenced(childNode, referencedElements);
          }
        } else {
          throw new EasyModelDecodeException(
              "Outliner children must be group objects or element ids.");
        }
      }
    }
    groupPath.remove(groupUuid);

    return new DecodedModelPart(
        group.name(),
        groupOffset(group, parentGroup),
        rotationRadians(group.rotation()),
        cubes,
        children);
  }

  private static boolean isExportedGroup(JsonObject node, Map<String, RawGroup> groupsByUuid)
      throws EasyModelDecodeException {
    RawGroup group = groupsByUuid.get(requiredString(node, "uuid"));
    return group == null || group.exported();
  }

  private static void markElementsReferenced(JsonObject node, Set<String> referencedElements) {
    JsonElement childrenElement = node.get("children");
    if (childrenElement == null || !childrenElement.isJsonArray()) {
      return;
    }

    for (JsonElement childElement : childrenElement.getAsJsonArray()) {
      if (childElement.isJsonPrimitive() && childElement.getAsJsonPrimitive().isString()) {
        referencedElements.add(childElement.getAsString());
      } else if (childElement.isJsonObject()) {
        markElementsReferenced(childElement.getAsJsonObject(), referencedElements);
      }
    }
  }

  private static DecodedModelCube convertCube(RawElement element, RawGroup group) {
    float[] from = element.from();
    float[] to = element.to();
    float[] groupOrigin = group.origin();
    float[] elementOrigin = element.origin();
    return new DecodedModelCube(
        element.uvOffset(),
        element.faceUvs(),
        new Vec3f(-(to[0] - groupOrigin[0]), -(to[1] - groupOrigin[1]), from[2] - groupOrigin[2]),
        new Vec3f(to[0] - from[0], to[1] - from[1], to[2] - from[2]),
        element.mirrorUv(),
        element.name(),
        new Vec3f(
            -(elementOrigin[0] - groupOrigin[0]),
            -(elementOrigin[1] - groupOrigin[1]),
            elementOrigin[2] - groupOrigin[2]),
        elementRotationRadians(element.rotation()),
        new Vec3f(
            -(to[0] - elementOrigin[0]), -(to[1] - elementOrigin[1]), from[2] - elementOrigin[2]),
        element.textureIndex(),
        element.faceVisibility());
  }

  private static Vec3f groupOffset(RawGroup group, RawGroup parentGroup) {
    float[] groupOrigin = group.origin();
    if (parentGroup == null) {
      return new Vec3f(-groupOrigin[0], 24.0f - groupOrigin[1], groupOrigin[2]);
    }

    float[] parentOrigin = parentGroup.origin();
    return new Vec3f(
        parentOrigin[0] - groupOrigin[0],
        parentOrigin[1] - groupOrigin[1],
        groupOrigin[2] - parentOrigin[2]);
  }

  private static Vec3f rotationRadians(float[] rotation) {
    float yRotation = -(float) Math.toRadians(rotation[1]);
    if (Math.abs(yRotation + Math.PI) < 0.01f) {
      yRotation = (float) Math.PI;
    }

    return new Vec3f(
        -(float) Math.toRadians(rotation[0]), yRotation, (float) Math.toRadians(rotation[2]));
  }

  private static Vec3f elementRotationRadians(float[] rotation) {
    return rotationRadians(rotation);
  }

  private static void addSoftBudgetWarnings(
      List<DecodedModelPart> rootParts, List<ModelRenderProfileValidationIssue> issues) {
    int boneCount = rootParts.stream().mapToInt(DecodedModelPart::partCount).sum();
    if (boneCount > SOFT_BONE_COUNT) {
      issues.add(
          warning(
              "model",
              "Bone count "
                  + boneCount
                  + " is above the recommended limit of "
                  + SOFT_BONE_COUNT
                  + "."));
    }
    int cubeCount = rootParts.stream().mapToInt(DecodedModelPart::cubeCount).sum();
    if (cubeCount > SOFT_CUBE_COUNT) {
      issues.add(
          warning(
              "model",
              "Cube count "
                  + cubeCount
                  + " is above the recommended limit of "
                  + SOFT_CUBE_COUNT
                  + "."));
    }
    int hierarchyDepth =
        rootParts.stream().mapToInt(DecodedModelPart::hierarchyDepth).max().orElse(0);
    if (hierarchyDepth > SOFT_HIERARCHY_DEPTH) {
      issues.add(
          warning(
              "model",
              "Hierarchy depth "
                  + hierarchyDepth
                  + " is above the recommended limit of "
                  + SOFT_HIERARCHY_DEPTH
                  + "."));
    }
  }

  private static void logAnimationVariants(Map<String, ModelAnimationClip> clips) {
    if (!log.isDebugEnabled()) {
      return;
    }

    List<String> groups =
        ModelAnimationVariants.of(clips).groups().entrySet().stream()
            .filter(entry -> entry.getValue().size() > 1)
            .map(entry -> entry.getKey() + " (" + String.join(", ", entry.getValue()) + ")")
            .toList();
    if (groups.isEmpty()) {
      return;
    }

    log.debug("Detected animation variants {}.", String.join(", ", groups));
  }

  protected static ModelRenderProfileValidationIssue warning(String field, String message) {
    return new ModelRenderProfileValidationIssue(ModelRenderProfileStatus.ACTIVE, field, message);
  }

  protected static JsonObject requiredObject(JsonObject jsonObject, String field)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || !value.isJsonObject()) {
      throw new EasyModelDecodeException("Field " + field + " must be an object.");
    }

    return value.getAsJsonObject();
  }

  protected static JsonArray requiredArray(JsonObject jsonObject, String field)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || !value.isJsonArray()) {
      throw new EasyModelDecodeException("Field " + field + " must be an array.");
    }

    return value.getAsJsonArray();
  }

  protected static JsonObject requireObjectElement(JsonElement element, String field)
      throws EasyModelDecodeException {
    if (!element.isJsonObject()) {
      throw new EasyModelDecodeException("Elements of " + field + " must be objects.");
    }

    return element.getAsJsonObject();
  }

  protected static String requiredString(JsonObject jsonObject, String field)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new EasyModelDecodeException("Field " + field + " must be a string.");
    }
    String stringValue = value.getAsString();
    if (stringValue.isBlank()) {
      throw new EasyModelDecodeException("Field " + field + " must not be blank.");
    }

    return stringValue;
  }

  protected static String optionalString(JsonObject jsonObject, String field, String defaultValue)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || value.isJsonNull()) {
      return defaultValue;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new EasyModelDecodeException("Field " + field + " must be a string.");
    }

    return value.getAsString();
  }

  protected static int requiredPositiveInt(JsonObject jsonObject, String field)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new EasyModelDecodeException("Field " + field + " must be a number.");
    }
    int intValue = value.getAsInt();
    if (intValue <= 0) {
      throw new EasyModelDecodeException("Field " + field + " must be positive.");
    }

    return intValue;
  }

  protected static int optionalNonNegativeInt(JsonObject jsonObject, String field, int defaultValue)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || value.isJsonNull()) {
      return defaultValue;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new EasyModelDecodeException("Field " + field + " must be a number.");
    }
    int intValue = value.getAsInt();
    if (intValue < 0) {
      throw new EasyModelDecodeException("Field " + field + " must not be negative.");
    }

    return intValue;
  }

  protected static float[] requiredFloatArray(JsonObject jsonObject, String field)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null) {
      throw new EasyModelDecodeException("Missing required field " + field + ".");
    }

    return parseFloatArray(value, field);
  }

  protected static float[] optionalFloatArray(
      JsonObject jsonObject, String field, float[] defaultValue) throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    return value == null || value.isJsonNull() ? defaultValue : parseFloatArray(value, field);
  }

  protected static float[] parseFloatArray(JsonElement value, String field)
      throws EasyModelDecodeException {
    return parseFloatArray(value, field, 3);
  }

  protected static float[] parseFloatArray(JsonElement value, String field, int expectedSize)
      throws EasyModelDecodeException {
    if (!value.isJsonArray() || value.getAsJsonArray().size() != expectedSize) {
      throw new EasyModelDecodeException(
          "Field " + field + " must be an array with " + expectedSize + " numbers.");
    }
    float[] values = new float[expectedSize];
    for (int index = 0; index < values.length; index++) {
      JsonElement element = value.getAsJsonArray().get(index);
      if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
        throw new EasyModelDecodeException("Field " + field + " must contain only numbers.");
      }
      values[index] = element.getAsFloat();
      validateModelNumber(values[index], field);
    }

    return values;
  }

  protected static int[] optionalIntArray(JsonObject jsonObject, String field, int[] defaultValue)
      throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || value.isJsonNull()) {
      return defaultValue;
    }
    if (!value.isJsonArray() || value.getAsJsonArray().size() != 2) {
      throw new EasyModelDecodeException("Field " + field + " must be an array with 2 numbers.");
    }
    int[] values = new int[2];
    for (int index = 0; index < values.length; index++) {
      JsonElement element = value.getAsJsonArray().get(index);
      if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
        throw new EasyModelDecodeException("Field " + field + " must contain only numbers.");
      }
      values[index] = element.getAsInt();
    }

    return values;
  }

  protected static boolean optionalBoolean(
      JsonObject jsonObject, String field, boolean defaultValue) throws EasyModelDecodeException {
    JsonElement value = jsonObject.get(field);
    if (value == null || value.isJsonNull()) {
      return defaultValue;
    }
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new EasyModelDecodeException("Field " + field + " must be a boolean.");
    }

    return value.getAsBoolean();
  }

  private static void validateModelNumber(float value, String field)
      throws EasyModelDecodeException {
    if (!Float.isFinite(value)) {
      throw new EasyModelDecodeException("Field " + field + " must contain finite values.");
    }
    if (Math.abs(value) > MAX_ABSOLUTE_MODEL_VALUE) {
      throw new EasyModelDecodeException("Field " + field + " contains an absurdly large value.");
    }
  }

  protected abstract int textureIndex(
      JsonObject elementObject, List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException;

  protected List<DecodedTexture> parseTextures(
      JsonObject root, List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    JsonElement texturesElement = root.get("textures");
    if (texturesElement == null || texturesElement.isJsonNull()) {
      return List.of();
    }
    if (!texturesElement.isJsonArray()) {
      throw new EasyModelDecodeException("Field textures must be an array.");
    }

    List<DecodedTexture> textures = new ArrayList<>();
    int positionalIndex = 0;
    for (JsonElement textureElement : texturesElement.getAsJsonArray()) {
      JsonObject textureObject = requireObjectElement(textureElement, "textures");
      textures.add(
          new DecodedTexture(
              positionalIndex,
              optionalString(textureObject, "namespace", ""),
              optionalString(textureObject, "folder", ""),
              optionalString(textureObject, "relative_path", ""),
              optionalString(textureObject, "name", ""),
              optionalNonNegativeInt(textureObject, "uv_width", 0),
              optionalNonNegativeInt(textureObject, "uv_height", 0),
              renderSides(textureObject, issues)));
      positionalIndex++;
    }

    return textures;
  }

  private static TextureRenderSides renderSides(
      JsonObject textureObject, List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    String renderSides = optionalString(textureObject, "render_sides", "");
    if (renderSides.isEmpty()) {
      return TextureRenderSides.AUTO;
    }

    Optional<TextureRenderSides> parsedRenderSides = TextureRenderSides.fromTagName(renderSides);
    if (parsedRenderSides.isEmpty()) {
      issues.add(
          warning(
              "textures.render_sides",
              "Unknown render_sides value \""
                  + renderSides
                  + "\" on texture "
                  + optionalString(textureObject, "name", "")
                  + ", using auto."));
    }
    return parsedRenderSides.orElse(TextureRenderSides.AUTO);
  }

  public final DecodedModel parse(ResourceLocation modelId, JsonObject root, int modelByteLength)
      throws EasyModelDecodeException {
    List<ModelRenderProfileValidationIssue> issues = new ArrayList<>();
    if (modelByteLength > SOFT_MODEL_FILE_SIZE_BYTES) {
      issues.add(
          warning(
              "model",
              "Model file "
                  + modelId
                  + " is larger than 1 MB and should be optimized for runtime use."));
    }

    int[] resolution = parseResolution(root);
    if (resolution[0] > MAX_TEXTURE_SIZE || resolution[1] > MAX_TEXTURE_SIZE) {
      throw new EasyModelDecodeException(
          "Model texture resolution "
              + resolution[0]
              + "x"
              + resolution[1]
              + " exceeds "
              + MAX_TEXTURE_SIZE
              + "x"
              + MAX_TEXTURE_SIZE
              + ".");
    }
    if (resolution[0] > SOFT_TEXTURE_SIZE || resolution[1] > SOFT_TEXTURE_SIZE) {
      issues.add(
          warning(
              "texture",
              "Model texture resolution "
                  + resolution[0]
                  + "x"
                  + resolution[1]
                  + " is larger than the recommended 64x64 or 128x128 size."));
    }

    JsonArray elementsArray = requiredArray(root, "elements");
    JsonArray groupsArray = requiredArray(root, "groups");
    JsonArray outlinerArray = requiredArray(root, "outliner");
    validateAnimationBudget(root, issues);
    validateSourceBudgets(groupsArray.size(), elementsArray.size());

    Set<String> unsupportedElementUuids = new HashSet<>();
    Map<String, RawElement> elementsByUuid =
        parseElements(elementsArray, unsupportedElementUuids, issues);
    Map<String, RawGroup> groupsByUuid = parseGroups(groupsArray);
    Map<String, ModelAnimationClip> animations = parseAnimations(root, groupsByUuid, issues);
    List<DecodedModelPart> rootParts = new ArrayList<>();
    Set<String> referencedElements = new HashSet<>();
    for (JsonElement outlinerElement : outlinerArray) {
      if (isUnsupportedElementReference(outlinerElement, unsupportedElementUuids)) {
        continue;
      }
      if (!outlinerElement.isJsonObject()) {
        throw new EasyModelDecodeException(
            "Outliner entry "
                + outlinerEntryName(outlinerElement, elementsByUuid)
                + " is not a group: every cube must be placed inside a group (bone).");
      }
      if (!isExportedGroup(outlinerElement.getAsJsonObject(), groupsByUuid)) {
        markElementsReferenced(outlinerElement.getAsJsonObject(), referencedElements);
        continue;
      }
      rootParts.add(
          convertNode(
              outlinerElement.getAsJsonObject(),
              elementsByUuid,
              unsupportedElementUuids,
              groupsByUuid,
              null,
              1,
              new HashSet<>(),
              referencedElements));
    }
    warnAboutUnusedElements(elementsByUuid, referencedElements, issues);
    warnAboutDuplicatePartNames(rootParts, issues);

    List<DecodedTexture> textures = parseTextures(root, issues);
    addSoftBudgetWarnings(rootParts, issues);
    return new DecodedModel(
        modelId, resolution[0], resolution[1], rootParts, textures, animations, issues);
  }

  private Map<String, RawElement> parseElements(
      JsonArray elementsArray,
      Set<String> unsupportedElementUuids,
      List<ModelRenderProfileValidationIssue> issues)
      throws EasyModelDecodeException {
    Map<String, RawElement> elementsByUuid = new LinkedHashMap<>();
    List<String> unsupportedElementNames = new ArrayList<>();
    for (JsonElement element : elementsArray) {
      JsonObject elementObject = requireObjectElement(element, "elements");
      String type = optionalString(elementObject, "type", "cube");
      if (!"cube".equals(type)) {
        String uuid = requiredString(elementObject, "uuid");
        unsupportedElementUuids.add(uuid);
        unsupportedElementNames.add(
            optionalString(elementObject, "name", uuid) + " (" + type + ")");
        continue;
      }
      float[] from = requiredFloatArray(elementObject, "from");
      float[] to = requiredFloatArray(elementObject, "to");
      float[] dimensions = new float[] {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
      float inflate = optionalFloat(elementObject, "inflate", 0.0f);
      int[] uvOffset = optionalIntArray(elementObject, "uv_offset", new int[] {0, 0});
      boolean mirror =
          optionalBoolean(elementObject, "mirror_uv", false) && !hasResolvedFaceUvs(elementObject);
      RawElement rawElement =
          new RawElement(
              requiredString(elementObject, "uuid"),
              requiredString(elementObject, "name"),
              new float[] {from[0] - inflate, from[1] - inflate, from[2] - inflate},
              new float[] {to[0] + inflate, to[1] + inflate, to[2] + inflate},
              uvOffset,
              parseFaceUvs(elementObject, uvOffset, dimensions, issues),
              textureIndex(elementObject, issues),
              optionalFloatArray(elementObject, "origin", new float[] {0.0f, 0.0f, 0.0f}),
              optionalFloatArray(elementObject, "rotation", new float[] {0.0f, 0.0f, 0.0f}),
              mirror,
              parseFaceVisibility(elementObject),
              optionalBoolean(elementObject, "export", true));
      if (elementsByUuid.put(rawElement.uuid(), rawElement) != null) {
        throw new EasyModelDecodeException("Duplicate element uuid " + rawElement.uuid() + ".");
      }
    }

    if (!unsupportedElementNames.isEmpty()) {
      issues.add(
          warning(
              "model",
              "Ignoring "
                  + unsupportedElementNames.size()
                  + " element(s) that are not cubes, only cubes are rendered: "
                  + String.join(", ", unsupportedElementNames)
                  + "."));
    }
    return elementsByUuid;
  }

  private record RawElement(
      String uuid,
      String name,
      float[] from,
      float[] to,
      int[] uvOffset,
      ModelCubeFaceUvs faceUvs,
      int textureIndex,
      float[] origin,
      float[] rotation,
      boolean mirrorUv,
      CubeFaceVisibility faceVisibility,
      boolean exported) {}

  private record RawGroup(
      String uuid, String name, float[] origin, float[] rotation, boolean exported) {}
}
