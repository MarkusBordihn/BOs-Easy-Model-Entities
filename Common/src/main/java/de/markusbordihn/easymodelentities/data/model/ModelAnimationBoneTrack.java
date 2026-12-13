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

import java.util.List;
import java.util.Objects;
import net.minecraft.util.Mth;

public record ModelAnimationBoneTrack(
    List<ModelAnimationKeyframe> rotationKeyframes,
    List<ModelAnimationKeyframe> positionKeyframes,
    List<ModelAnimationKeyframe> scaleKeyframes) {

  public static final int SAMPLE_SIZE = 9;

  private static final float KEYFRAME_TIME_EPSILON = 1.0f / 1200.0f;
  private static final int CATMULLROM_LOOP_MINIMUM_KEYFRAMES = 3;

  public ModelAnimationBoneTrack {
    rotationKeyframes = List.copyOf(Objects.requireNonNull(rotationKeyframes, "rotationKeyframes"));
    positionKeyframes = List.copyOf(Objects.requireNonNull(positionKeyframes, "positionKeyframes"));
    scaleKeyframes = List.copyOf(Objects.requireNonNull(scaleKeyframes, "scaleKeyframes"));
    requireSorted(rotationKeyframes, "rotationKeyframes");
    requireSorted(positionKeyframes, "positionKeyframes");
    requireSorted(scaleKeyframes, "scaleKeyframes");
  }

  public ModelAnimationBoneTrack(
      List<ModelAnimationKeyframe> rotationKeyframes,
      List<ModelAnimationKeyframe> positionKeyframes) {
    this(rotationKeyframes, positionKeyframes, List.of());
  }

  private static void requireSorted(List<ModelAnimationKeyframe> keyframes, String name) {
    for (int index = 1; index < keyframes.size(); index++) {
      if (keyframes.get(index).time() < keyframes.get(index - 1).time()) {
        throw new IllegalArgumentException(name + " must be sorted by time.");
      }
    }
  }

  private static float lastTime(List<ModelAnimationKeyframe> keyframes) {
    return keyframes.isEmpty() ? 0.0f : keyframes.get(keyframes.size() - 1).time();
  }

  private static int firstKeyframeAtOrAfter(List<ModelAnimationKeyframe> keyframes, float time) {
    int low = 0;
    int high = keyframes.size();
    while (low < high) {
      int middle = (low + high) >>> 1;
      if (keyframes.get(middle).time() < time) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }

  private static float componentAt(
      List<ModelAnimationKeyframe> keyframes,
      int afterIndex,
      float time,
      boolean loop,
      int component) {
    if (afterIndex == keyframes.size()) {
      return component(keyframes.get(afterIndex - 1).postValue(), component);
    }
    ModelAnimationKeyframe after = keyframes.get(afterIndex);
    if (afterIndex == 0 || after.time() - time <= KEYFRAME_TIME_EPSILON) {
      return component(after.value(), component);
    }
    ModelAnimationKeyframe before = keyframes.get(afterIndex - 1);
    float from = component(before.postValue(), component);
    if (before.step()) {
      return from;
    }

    float to = component(after.value(), component);
    float progress = (time - before.time()) / (after.time() - before.time());
    if (before.interpolation() != ModelAnimationInterpolation.CATMULLROM
        && after.interpolation() != ModelAnimationInterpolation.CATMULLROM) {
      return Mth.lerp(progress, from, to);
    }
    return catmullRom(
        progress,
        catmullRomPrevious(keyframes, afterIndex - 1, loop, component, from),
        from,
        to,
        catmullRomNext(keyframes, afterIndex, loop, component, to));
  }

  private static float catmullRomPrevious(
      List<ModelAnimationKeyframe> keyframes,
      int beforeIndex,
      boolean loop,
      int component,
      float fallback) {
    if (keyframes.get(beforeIndex).hasPostValue()) {
      return fallback;
    }
    if (beforeIndex > 0) {
      return component(keyframes.get(beforeIndex - 1).postValue(), component);
    }
    if (loop && keyframes.size() >= CATMULLROM_LOOP_MINIMUM_KEYFRAMES) {
      return component(keyframes.get(keyframes.size() - 2).postValue(), component);
    }
    return fallback;
  }

  private static float catmullRomNext(
      List<ModelAnimationKeyframe> keyframes,
      int afterIndex,
      boolean loop,
      int component,
      float fallback) {
    if (keyframes.get(afterIndex).hasPostValue()) {
      return fallback;
    }
    if (afterIndex + 1 < keyframes.size()) {
      return component(keyframes.get(afterIndex + 1).value(), component);
    }
    if (loop && keyframes.size() >= CATMULLROM_LOOP_MINIMUM_KEYFRAMES) {
      return component(keyframes.get(1).value(), component);
    }
    return fallback;
  }

  static float catmullRom(float progress, float previous, float from, float to, float next) {
    float fromTangent = (to - previous) * 0.5f;
    float toTangent = (next - from) * 0.5f;
    float progressSquared = progress * progress;
    float progressCubed = progress * progressSquared;
    return (2.0f * from - 2.0f * to + fromTangent + toTangent) * progressCubed
        + (-3.0f * from + 3.0f * to - 2.0f * fromTangent - toTangent) * progressSquared
        + fromTangent * progress
        + from;
  }

  private static float component(Vec3f vector, int component) {
    return switch (component) {
      case 0 -> vector.x();
      case 1 -> vector.y();
      default -> vector.z();
    };
  }

  private static void sample(
      List<ModelAnimationKeyframe> keyframes,
      float time,
      boolean loop,
      float defaultValue,
      float[] destination,
      int offset) {
    if (keyframes.isEmpty()) {
      destination[offset] = defaultValue;
      destination[offset + 1] = defaultValue;
      destination[offset + 2] = defaultValue;
      return;
    }

    int afterIndex = firstKeyframeAtOrAfter(keyframes, time);
    destination[offset] = componentAt(keyframes, afterIndex, time, loop, 0);
    destination[offset + 1] = componentAt(keyframes, afterIndex, time, loop, 1);
    destination[offset + 2] = componentAt(keyframes, afterIndex, time, loop, 2);
  }

  private static Vec3f sample(
      List<ModelAnimationKeyframe> keyframes, float time, float defaultValue) {
    requireFiniteTime(time);
    float[] values = new float[3];
    sample(keyframes, time, false, defaultValue, values, 0);
    return new Vec3f(values[0], values[1], values[2]);
  }

  private static void requireFiniteTime(float time) {
    if (!Float.isFinite(time)) {
      throw new IllegalArgumentException("time must be finite.");
    }
  }

  public boolean isEmpty() {
    return this.rotationKeyframes.isEmpty()
        && this.positionKeyframes.isEmpty()
        && this.scaleKeyframes.isEmpty();
  }

  public float lastKeyframeTime() {
    return Math.max(
        lastTime(this.rotationKeyframes),
        Math.max(lastTime(this.positionKeyframes), lastTime(this.scaleKeyframes)));
  }

  public Vec3f rotationAt(float time) {
    return sample(this.rotationKeyframes, time, 0.0f);
  }

  public Vec3f positionAt(float time) {
    return sample(this.positionKeyframes, time, 0.0f);
  }

  public Vec3f scaleAt(float time) {
    return sample(this.scaleKeyframes, time, 1.0f);
  }

  public void sample(float time, boolean loop, float[] destination, int offset) {
    requireFiniteTime(time);
    Objects.requireNonNull(destination, "destination");
    if (offset < 0 || destination.length - offset < SAMPLE_SIZE) {
      throw new IllegalArgumentException(
          "Destination must have space for " + SAMPLE_SIZE + " values.");
    }

    sample(this.rotationKeyframes, time, loop, 0.0f, destination, offset);
    sample(this.positionKeyframes, time, loop, 0.0f, destination, offset + 3);
    sample(this.scaleKeyframes, time, loop, 1.0f, destination, offset + 6);
  }
}
