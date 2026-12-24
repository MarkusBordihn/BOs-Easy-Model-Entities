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

package de.markusbordihn.easymodelentities.clienttest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TextureAtlasClientTest extends ClientTestBase {

  private static final String COAT_SLOT = "patchwork_traveller_coat";
  private static final String OTHER_COAT =
      TEST_NAMESPACE + "textures/entity/patchwork_traveller_coat_alt.png";
  private static final long VISIBLE_CHANGE_PIXELS = 500;

  private static void wearOtherCoat() {
    client.runCommand(
        COMMAND + "texture set entity " + MODELS + " slot " + COAT_SLOT + " " + OTHER_COAT);
  }

  @AfterEach
  void mergeTexturesAgain() {
    keepTexturesSeparate(false);
  }

  @Test
  @DisplayName("Merged textures look the same as separate textures, also with a replaced one")
  void mergedTexturesLookLikeSeparateTextures() {
    selectTestModels();
    buildPlatform();
    summonFrozenModel(LITTLE_EXPLORER, MODEL_X, MODEL_Y, MODEL_Z);

    keepTexturesSeparate(true);
    showWalkingPose(PATCHWORK_TRAVELLER);
    String separateFrame = client.retainFrame();
    client.saveScreenshot("textures_separate");
    keepTexturesSeparate(false);
    showWalkingPose(PATCHWORK_TRAVELLER);
    long mergedPixels = changedPixelsSince(separateFrame);
    client.saveScreenshot("textures_merged");

    wearOtherCoat();
    showWalkingPose(PATCHWORK_TRAVELLER);
    long otherCoatPixels = changedPixelsSince(separateFrame);
    String mergedOtherCoatFrame = client.retainFrame();
    client.saveScreenshot("textures_merged_other_coat");
    keepTexturesSeparate(true);
    showWalkingPose(PATCHWORK_TRAVELLER);
    long separateOtherCoatPixels = changedPixelsSince(mergedOtherCoatFrame);
    client.saveScreenshot("textures_separate_other_coat");

    assertTrue(mergedPixels <= UNCHANGED_PIXELS, "merging changed the model: " + mergedPixels);
    assertTrue(otherCoatPixels > VISIBLE_CHANGE_PIXELS, "coat not replaced: " + otherCoatPixels);
    assertTrue(
        separateOtherCoatPixels <= UNCHANGED_PIXELS,
        "merging changed the replaced coat: " + separateOtherCoatPixels);
  }
}
