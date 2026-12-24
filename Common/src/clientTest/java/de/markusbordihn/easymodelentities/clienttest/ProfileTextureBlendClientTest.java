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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.GameClient.TemporaryChange;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProfileTextureBlendClientTest extends ClientTestBase {

  private static final String LAMP_SLOT = "patchwork_traveller_lamp";
  private static final long GLOWING_LAMP_PIXELS = 100;

  @Test
  @DisplayName("A lamp set to emissive in the profile glows at night without a command")
  void profileLetsTheLampGlow() {
    selectTestModels();
    buildPlatform();
    try (TemporaryChange midnight = client.setDayTime(MIDNIGHT_DAY_TIME)) {
      summonFrozenModel(LITTLE_EXPLORER, MODEL_X, MODEL_Y, MODEL_Z);
      showWalkingPose(PATCHWORK_TRAVELLER);
      String darkLampFrame = client.retainFrame();
      client.saveScreenshot("lamp_dark_night");

      showWalkingPose(PATCHWORK_TRAVELLER_GLOWING_LAMP);
      long glowingPixels = changedPixelsSince(darkLampFrame);
      String glowingLampFrame = client.retainFrame();
      client.saveScreenshot("lamp_glowing_night");

      client.runCommand(
          COMMAND + "texture blend entity " + MODELS + " slot " + LAMP_SLOT + " emissive");
      showWalkingPose(PATCHWORK_TRAVELLER);
      long commandPixels = changedPixelsSince(glowingLampFrame);

      assertTrue(glowingPixels > GLOWING_LAMP_PIXELS, "lamp did not glow: " + glowingPixels);
      assertTrue(
          commandPixels <= UNCHANGED_PIXELS,
          "profile and command glow differently: " + commandPixels);
    }
  }
}
