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

import java.util.Objects;

public record ModelAnimationKeyframe(
    float time, Vec3f value, Vec3f postValue, ModelAnimationInterpolation interpolation) {

  public ModelAnimationKeyframe {
    if (!Float.isFinite(time) || time < 0.0f) {
      throw new IllegalArgumentException("time must be a finite non-negative value.");
    }
    Objects.requireNonNull(value, "value");
    Objects.requireNonNull(postValue, "postValue");
    Objects.requireNonNull(interpolation, "interpolation");
  }

  public ModelAnimationKeyframe(float time, Vec3f value, boolean step) {
    this(
        time,
        value,
        value,
        step ? ModelAnimationInterpolation.STEP : ModelAnimationInterpolation.LINEAR);
  }

  public boolean step() {
    return this.interpolation == ModelAnimationInterpolation.STEP;
  }

  public boolean hasPostValue() {
    return !this.value.equals(this.postValue);
  }
}
