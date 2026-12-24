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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class EasyModelBlockEntityWorldPass {

  private static final Set<BlockEntity> DRAWN_BLOCK_ENTITIES =
      Collections.newSetFromMap(new IdentityHashMap<>());
  private static boolean active = false;

  private EasyModelBlockEntityWorldPass() {}

  public static void begin() {
    DRAWN_BLOCK_ENTITIES.clear();
    active = true;
  }

  public static void end() {
    DRAWN_BLOCK_ENTITIES.clear();
    active = false;
  }

  static boolean isAlreadyDrawn(BlockEntity blockEntity) {
    return active && !DRAWN_BLOCK_ENTITIES.add(blockEntity);
  }
}
