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

package de.markusbordihn.easymodelentities.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.markusbordihn.easymodelentities.Constants;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.profile.EasyModelEntityProfile;
import de.markusbordihn.easymodelentities.data.profile.ModelAttributes;
import de.markusbordihn.easymodelentities.data.profile.ModelBehaviorMode;
import de.markusbordihn.easymodelentities.data.profile.ModelBehaviorSettings;
import de.markusbordihn.easymodelentities.data.profile.ModelBodyType;
import de.markusbordihn.easymodelentities.data.profile.ModelClientSettings;
import de.markusbordihn.easymodelentities.data.profile.ModelDimensions;
import de.markusbordihn.easymodelentities.data.profile.ModelEntitySettings;
import de.markusbordihn.easymodelentities.data.profile.ModelMovementSettings;
import de.markusbordihn.easymodelentities.data.profile.ModelMovementType;
import de.markusbordihn.easymodelentities.data.profile.ModelProfileStatus;
import de.markusbordihn.easymodelentities.data.profile.ModelType;
import de.markusbordihn.easymodelentities.data.renderprofile.EasyModelRenderProfile;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAnimationMode;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAnimationSettings;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileStatus;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderSettings;
import de.markusbordihn.easymodelentities.profile.EasyModelProfileService;
import de.markusbordihn.easymodelentities.registry.EasyModelServices;
import de.markusbordihn.easymodelentities.registry.ModelEntityTypeIds;
import de.markusbordihn.easymodelentities.renderprofile.EasyModelRenderProfileService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EasyModelItemTooltipTest {

  private static final Identifier PROFILE_ID =
      Identifier.fromNamespaceAndPath("example", "entity/scout");
  private static final Identifier OTHER_PROFILE_ID =
      Identifier.fromNamespaceAndPath("example", "entity/other");
  private static final String UNKNOWN_PROFILE = "tooltip.easy_model_entities.unknown_profile";
  private static final String INVALID_PROFILE = "tooltip.easy_model_entities.invalid_profile";
  private static final String NOT_RENDERABLE = "tooltip.easy_model_entities.not_renderable";

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
    for (Item item : BuiltInRegistries.ITEM) {
      Holder<?> holder = item.builtInRegistryHolder();
      if (holder instanceof Holder.Reference<?> reference && !reference.areComponentsBound()) {
        reference.bindComponents(DataComponentMap.EMPTY);
      }
    }
  }

  @AfterEach
  void resetServices() {
    EasyModelServices.reset();
  }

  private static List<String> warningKeys() {
    List<Component> lines = new ArrayList<>();
    EasyModelItemTooltip.append(
        EasyModelEntitiesItems.forProfile(Items.STICK, PROFILE_ID), lines::add);
    return lines.stream()
        .map(Component::getContents)
        .filter(TranslatableContents.class::isInstance)
        .map(contents -> ((TranslatableContents) contents).getKey())
        .filter(List.of(UNKNOWN_PROFILE, INVALID_PROFILE, NOT_RENDERABLE)::contains)
        .toList();
  }

  private static EasyModelProfileService profileService(EasyModelEntityProfile profile) {
    return new EasyModelProfileService() {
      @Override
      public Optional<EasyModelEntityProfile> getProfile(Identifier profileId) {
        return profile.id().equals(profileId) ? Optional.of(profile) : Optional.empty();
      }

      @Override
      public Collection<EasyModelEntityProfile> getProfiles() {
        return List.of(profile);
      }
    };
  }

  private static EasyModelEntityProfile profile(Identifier profileId, ModelProfileStatus status) {
    return new EasyModelEntityProfile(
        profileId,
        "0.1.0",
        "server-v1",
        ModelType.ENTITY,
        new ModelEntitySettings(
            ModelEntityTypeIds.GROUND_ENTITY, ModelMovementType.GROUND, ModelBodyType.QUADRUPED),
        null,
        new ModelClientSettings(profileId),
        new ModelDimensions(0.6f, 0.8f, 0.5f),
        new ModelMovementSettings(0.22f, 0.6f, true),
        new ModelBehaviorSettings(ModelBehaviorMode.IDLE_ONLY, true, false),
        new ModelAttributes(10.0f, 0.22f, 16.0f),
        status,
        List.of());
  }

  private static EasyModelRenderProfileService renderProfileService(
      ModelRenderProfileStatus status) {
    EasyModelRenderProfile renderProfile =
        new EasyModelRenderProfile(
            PROFILE_ID,
            Constants.SCHEMA_VERSION,
            "render-v1",
            ModelBodyType.QUADRUPED,
            Identifier.fromNamespaceAndPath("example", "model"),
            Identifier.fromNamespaceAndPath("example", "texture"),
            new ModelRenderSettings(1.0f, 0.3f, 0.0f, 0.0f, Vec3f.ZERO),
            new ModelAnimationSettings(ModelAnimationMode.AUTOMATIC, 1.0f, 1.0f),
            status,
            List.of());
    return new EasyModelRenderProfileService() {
      @Override
      public Optional<EasyModelRenderProfile> getRenderProfile(Identifier renderProfileId) {
        return PROFILE_ID.equals(renderProfileId) ? Optional.of(renderProfile) : Optional.empty();
      }

      @Override
      public Collection<EasyModelRenderProfile> getRenderProfiles() {
        return List.of(renderProfile);
      }
    };
  }

  @Test
  @DisplayName("A working spawn item shows no warning")
  void activeProfileShowsNoWarning() {
    EasyModelServices.setProfileService(
        profileService(profile(PROFILE_ID, ModelProfileStatus.ACTIVE)));
    EasyModelServices.setRenderProfileService(
        renderProfileService(ModelRenderProfileStatus.ACTIVE));

    assertEquals(List.of(), warningKeys());
  }

  @Test
  @DisplayName("A spawn item for an invalid profile warns that it cannot spawn")
  void invalidProfileWarns() {
    EasyModelServices.setProfileService(
        profileService(profile(PROFILE_ID, ModelProfileStatus.DISABLED)));

    assertEquals(List.of(INVALID_PROFILE), warningKeys());
  }

  @Test
  @DisplayName("A spawn item for a profile the server does not know warns that it cannot spawn")
  void unknownProfileWarns() {
    EasyModelServices.setProfileService(
        profileService(profile(OTHER_PROFILE_ID, ModelProfileStatus.ACTIVE)));

    assertEquals(List.of(UNKNOWN_PROFILE), warningKeys());
  }

  @Test
  @DisplayName("A spawn item whose model is missing on this client warns about the placeholder")
  void missingModelWarns() {
    EasyModelServices.setProfileService(
        profileService(profile(PROFILE_ID, ModelProfileStatus.ACTIVE)));
    EasyModelServices.setRenderProfileService(
        renderProfileService(ModelRenderProfileStatus.MISSING_MODEL));

    assertEquals(List.of(NOT_RENDERABLE), warningKeys());
  }
}
