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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModelAddOnClientTest extends ClientTestBase {

  private static final String BUNDLED_EXAMPLE =
      "easy_model_entities_examples:entity/patchwork_traveller";

  @Test
  @DisplayName("A body with a gear add-on looks the same as the model in one piece")
  void addOnLooksLikeTheModelInOnePiece() {
    selectTestModels();
    buildPlatform();
    summonFrozenModel(LITTLE_EXPLORER, MODEL_X, MODEL_Y, MODEL_Z);

    showWalkingPose(PATCHWORK_TRAVELLER_GLOWING_LAMP);
    String onePieceFrame = client.retainFrame();
    client.saveScreenshot("model_in_one_piece");
    showWalkingPose(BUNDLED_EXAMPLE);
    long changedPixels = changedPixelsSince(onePieceFrame);
    client.saveScreenshot("model_with_add_on");

    assertTrue(changedPixels <= UNCHANGED_PIXELS, "add-on changed the model: " + changedPixels);
  }
}
