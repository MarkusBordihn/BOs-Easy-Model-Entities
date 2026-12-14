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

package de.markusbordihn.easymodelentities.runtime;

import de.markusbordihn.easymodelentities.api.data.EasyModelAnimationSetting;
import de.markusbordihn.easymodelentities.api.data.EasyModelDisplaySettings;
import de.markusbordihn.easymodelentities.api.data.EasyModelTextureSetting;
import de.markusbordihn.easymodelentities.data.profile.ModelBodyType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class EasyModelHostPersistence {

  public static final String PROFILE_ID_TAG = "ProfileId";
  public static final String RENDER_PROFILE_ID_TAG = "RenderProfileId";
  public static final String VERSION_TAG = "Version";
  public static final String BODY_TYPE_TAG = "BodyType";
  public static final String ANIMATION_TAG = "Animation";
  public static final String TEXTURE_TAG = "Texture";
  public static final String OPACITY_TAG = "Opacity";
  public static final String LIGHT_LEVEL_TAG = "LightLevel";
  public static final String SHOULDER_OFFSET_TAG = "ShoulderOffset";

  private EasyModelHostPersistence() {}

  public static Identifier parseResourceLocation(String idText) {
    return idText == null || idText.isBlank() ? null : Identifier.tryParse(idText);
  }

  public static Identifier parseResourceLocationOrMissing(String idText, Identifier missing) {
    Identifier parsedId = parseResourceLocation(idText);
    return parsedId == null ? missing : parsedId;
  }

  public static State read(ValueInput valueInput) {
    return new State(
        parseResourceLocation(valueInput.getStringOr(PROFILE_ID_TAG, null)),
        parseResourceLocation(valueInput.getStringOr(RENDER_PROFILE_ID_TAG, null)),
        valueInput.getStringOr(VERSION_TAG, ""),
        ModelBodyType.bySerializedName(valueInput.getStringOr(BODY_TYPE_TAG, "")),
        readAnimation(valueInput),
        readTexture(valueInput),
        readOpacity(valueInput),
        readLightLevel(valueInput),
        readShoulderOffset(valueInput));
  }

  public static void write(
      ValueOutput valueOutput,
      Identifier profileId,
      Identifier renderProfileId,
      String version,
      ModelBodyType bodyType,
      EasyModelAnimationSetting animation,
      EasyModelTextureSetting texture,
      float opacity,
      int lightLevel) {
    if (profileId != null) {
      valueOutput.putString(PROFILE_ID_TAG, profileId.toString());
    }
    if (renderProfileId != null) {
      valueOutput.putString(RENDER_PROFILE_ID_TAG, renderProfileId.toString());
    }
    valueOutput.putString(VERSION_TAG, version != null ? version : "");
    valueOutput.putString(BODY_TYPE_TAG, bodyType != null ? bodyType.getSerializedName() : "");
    writeAnimation(valueOutput, animation);
    writeTexture(valueOutput, texture);
    writeOpacity(valueOutput, opacity);
    writeLightLevel(valueOutput, lightLevel);
  }

  public static void writeAnimation(ValueOutput valueOutput, EasyModelAnimationSetting animation) {
    valueOutput.store(
        ANIMATION_TAG,
        EasyModelAnimationSetting.CODEC,
        animation != null ? animation : EasyModelAnimationSetting.AUTO);
  }

  public static void writeTexture(ValueOutput valueOutput, EasyModelTextureSetting texture) {
    if (texture == null || texture.isEmpty()) {
      valueOutput.discard(TEXTURE_TAG);
      return;
    }

    valueOutput.store(TEXTURE_TAG, EasyModelTextureSetting.CODEC, texture);
  }

  public static void writeOpacity(ValueOutput valueOutput, float opacity) {
    if (!EasyModelDisplaySettings.hasOpacityOverride(opacity)) {
      valueOutput.discard(OPACITY_TAG);
      return;
    }

    valueOutput.putFloat(OPACITY_TAG, EasyModelDisplaySettings.clampOpacityOverride(opacity));
  }

  public static void writeLightLevel(ValueOutput valueOutput, int lightLevel) {
    if (lightLevel <= EasyModelDisplaySettings.NO_LIGHT_LEVEL) {
      valueOutput.discard(LIGHT_LEVEL_TAG);
      return;
    }

    valueOutput.putInt(LIGHT_LEVEL_TAG, EasyModelDisplaySettings.clampLightLevel(lightLevel));
  }

  public static void writeShoulderOffset(ValueOutput valueOutput, Vec3 shoulderOffset) {
    if (shoulderOffset == null || Vec3.ZERO.equals(shoulderOffset)) {
      valueOutput.discard(SHOULDER_OFFSET_TAG);
      return;
    }

    valueOutput.store(SHOULDER_OFFSET_TAG, Vec3.CODEC, shoulderOffset);
  }

  public static Vec3 readShoulderOffset(ValueInput valueInput) {
    return valueInput
        .read(SHOULDER_OFFSET_TAG, Vec3.CODEC)
        .filter(EasyModelDisplaySettings::isValidShoulderOffset)
        .orElse(Vec3.ZERO);
  }

  private static float readOpacity(ValueInput valueInput) {
    return EasyModelDisplaySettings.clampOpacityOverride(
        valueInput.getFloatOr(OPACITY_TAG, EasyModelDisplaySettings.NO_OPACITY));
  }

  private static int readLightLevel(ValueInput valueInput) {
    return EasyModelDisplaySettings.clampLightLevel(
        valueInput.getIntOr(LIGHT_LEVEL_TAG, EasyModelDisplaySettings.NO_LIGHT_LEVEL));
  }

  private static EasyModelAnimationSetting readAnimation(ValueInput valueInput) {
    return valueInput
        .read(ANIMATION_TAG, EasyModelAnimationSetting.CODEC)
        .orElse(EasyModelAnimationSetting.AUTO);
  }

  private static EasyModelTextureSetting readTexture(ValueInput valueInput) {
    return valueInput
        .read(TEXTURE_TAG, EasyModelTextureSetting.CODEC)
        .orElse(EasyModelTextureSetting.EMPTY);
  }

  public record State(
      Identifier profileId,
      Identifier renderProfileId,
      String version,
      ModelBodyType bodyType,
      EasyModelAnimationSetting animation,
      EasyModelTextureSetting texture,
      float opacity,
      int lightLevel,
      Vec3 shoulderOffset) {}
}
