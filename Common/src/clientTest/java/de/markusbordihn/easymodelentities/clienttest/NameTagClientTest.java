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

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.Until;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.CompareOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NameTagClientTest extends ClientTestBase {

  private static final long NAME_TAG_PIXELS = 100;
  private static final CompareOptions FULL_FRAME_COMPARE = CompareOptions.DEFAULT.withTolerance(8);

  @Test
  @DisplayName("A visible custom name shows a name tag above the model")
  void customNameShowsNameTag() {
    buildPlatform();
    summonFrozenModel(LITTLE_EXPLORER, MODEL_X, MODEL_Y, MODEL_Z);
    holdLastFrameOf("walk");
    String unnamedFrame = client.retainFrame();

    client.runCommand(
        "data merge entity "
            + NEAREST_MODEL
            + " {CustomName:'\"Name Tag Test\"',CustomNameVisible:1b}");
    client.await(Until.ticksElapsed(RENDER_TICKS));
    long nameTagPixels =
        client.compare(unnamedFrame, FULL_FRAME_COMPARE).comparison().changedPixels();
    client.saveScreenshot("name_tag");

    assertTrue(nameTagPixels > NAME_TAG_PIXELS, "no name tag rendered: " + nameTagPixels);
  }
}
