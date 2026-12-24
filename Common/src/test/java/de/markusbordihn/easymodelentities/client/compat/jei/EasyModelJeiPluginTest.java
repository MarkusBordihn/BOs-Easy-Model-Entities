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

package de.markusbordihn.easymodelentities.client.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.markusbordihn.easymodelentities.item.EasyModelEntitiesItems;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelJeiPluginTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  private static Object subtypeOf(String profilePath) {
    return EasyModelJeiPlugin.PROFILE_SUBTYPE.getSubtypeData(
        EasyModelEntitiesItems.forProfile(
            Items.STICK, ResourceLocation.fromNamespaceAndPath("example", profilePath)),
        UidContext.Ingredient);
  }

  @Test
  @DisplayName("Spawn items of different profiles are different entries in JEI")
  void subtypeFollowsTheProfile() {
    assertEquals(subtypeOf("entity/alpha"), subtypeOf("entity/alpha"));
    assertNotEquals(subtypeOf("entity/alpha"), subtypeOf("entity/zeta"));
    assertNull(
        EasyModelJeiPlugin.PROFILE_SUBTYPE.getSubtypeData(
            new ItemStack(Items.STICK), UidContext.Ingredient));
  }
}
