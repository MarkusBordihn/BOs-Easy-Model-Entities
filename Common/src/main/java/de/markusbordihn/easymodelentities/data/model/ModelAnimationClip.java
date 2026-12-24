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

package de.markusbordihn.easymodelentities.data.model;

import java.util.Map;
import java.util.Objects;
import net.minecraft.util.Mth;

public record ModelAnimationClip(
    String name,
    float length,
    boolean loop,
    float framesPerSecond,
    Map<String, ModelAnimationBoneTrack> boneTracks,
    ModelAnimationFamily family) {

  private static final float TICKS_PER_SECOND = 20.0f;

  public ModelAnimationClip {
    name = Objects.requireNonNull(name, "name").trim();
    if (name.isEmpty()) {
      throw new IllegalArgumentException("name must not be blank.");
    }
    if (!Float.isFinite(length) || length < 0.0f) {
      throw new IllegalArgumentException("Length must be a finite non-negative value.");
    }
    if (!Float.isFinite(framesPerSecond) || framesPerSecond < 0.0f) {
      throw new IllegalArgumentException("Frames per second must be a finite non-negative value.");
    }
    boneTracks = Map.copyOf(Objects.requireNonNull(boneTracks, "boneTracks"));
    family = ModelAnimationClips.familyOf(ModelAnimationClips.baseName(name));
  }

  public ModelAnimationClip(
      String name,
      float length,
      boolean loop,
      float framesPerSecond,
      Map<String, ModelAnimationBoneTrack> boneTracks) {
    this(name, length, loop, framesPerSecond, boneTracks, null);
  }

  public ModelAnimationClip(
      String name, float length, boolean loop, Map<String, ModelAnimationBoneTrack> boneTracks) {
    this(name, length, loop, 0.0f, boneTracks);
  }

  public ModelAnimationBoneTrack track(String partName) {
    return partName == null ? null : boneTracks.get(partName);
  }

  public float clipTime(float ageInTicks) {
    if (!Float.isFinite(ageInTicks)) {
      throw new IllegalArgumentException("ageInTicks must be finite.");
    }
    if (length <= 0.0f) {
      return 0.0f;
    }
    float seconds = ageInTicks / TICKS_PER_SECOND;
    return loop ? Mth.positiveModulo(seconds, length) : Math.min(seconds, length);
  }
}
