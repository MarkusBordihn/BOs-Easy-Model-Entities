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

package de.markusbordihn.easymodelentities.client.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelBlockEntityWorldPassTest {

  private final BlockEntity blockEntity = mock(BlockEntity.class);

  @AfterEach
  void endPass() {
    EasyModelBlockEntityWorldPass.end();
  }

  @Test
  @DisplayName("Each block entity is drawn once per pass and again in the next one")
  void drawsOncePerPass() {
    EasyModelBlockEntityWorldPass.begin();
    assertFalse(EasyModelBlockEntityWorldPass.isAlreadyDrawn(this.blockEntity));
    assertTrue(EasyModelBlockEntityWorldPass.isAlreadyDrawn(this.blockEntity));
    assertFalse(EasyModelBlockEntityWorldPass.isAlreadyDrawn(mock(BlockEntity.class)));

    EasyModelBlockEntityWorldPass.begin();
    assertFalse(EasyModelBlockEntityWorldPass.isAlreadyDrawn(this.blockEntity));
  }

  @Test
  @DisplayName("Outside of the pass every draw is kept, like on Forge or in a menu")
  void keepsEveryDrawOutsideOfThePass() {
    assertFalse(EasyModelBlockEntityWorldPass.isAlreadyDrawn(this.blockEntity));
    assertFalse(EasyModelBlockEntityWorldPass.isAlreadyDrawn(this.blockEntity));
  }
}
