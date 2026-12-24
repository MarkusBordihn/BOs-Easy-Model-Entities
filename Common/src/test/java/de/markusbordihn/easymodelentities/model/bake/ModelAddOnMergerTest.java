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

package de.markusbordihn.easymodelentities.model.bake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.markusbordihn.easymodelentities.data.contract.ModelAssetBudgets;
import de.markusbordihn.easymodelentities.data.model.CubeFaceVisibility;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationBoneTrack;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationClip;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationInterpolation;
import de.markusbordihn.easymodelentities.data.model.ModelAnimationKeyframe;
import de.markusbordihn.easymodelentities.data.model.ModelCubeFaceUvs;
import de.markusbordihn.easymodelentities.data.model.Vec3f;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModel;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModelCube;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModelPart;
import de.markusbordihn.easymodelentities.data.model.decoder.DecodedTexture;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelAddOn;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileStatus;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModelAddOnMergerTest {

  private static final ResourceLocation BASE_ID =
      ResourceLocation.fromNamespaceAndPath("example", "easy_model_entities/models/body");
  private static final ResourceLocation ADD_ON_ID =
      ResourceLocation.fromNamespaceAndPath("example", "easy_model_entities/models/gear");
  private static final ResourceLocation SKIN =
      ResourceLocation.fromNamespaceAndPath("example", "textures/entity/guard.png");
  private static final ResourceLocation GEAR =
      ResourceLocation.fromNamespaceAndPath("example", "textures/entity/gear.png");
  private static final Vec3f GROUND = new Vec3f(0.0f, 24.0f, 0.0f);

  private final ResourceManager resourceManager = mock(ResourceManager.class);

  private static DecodedModelCube cube(int textureIndex) {
    int[] uvOffset = {0, 0};
    return new DecodedModelCube(
        uvOffset,
        ModelCubeFaceUvs.fromBoxUv(uvOffset, new float[] {4.0f, 4.0f, 4.0f}),
        Vec3f.ZERO,
        new Vec3f(4.0f, 4.0f, 4.0f),
        false,
        "cube",
        Vec3f.ZERO,
        Vec3f.ZERO,
        Vec3f.ZERO,
        textureIndex,
        CubeFaceVisibility.ALL);
  }

  private static DecodedModelPart bone(
      String name, Vec3f offset, List<DecodedModelCube> cubes, DecodedModelPart... children) {
    return new DecodedModelPart(name, offset, Vec3f.ZERO, cubes, List.of(children));
  }

  private static DecodedTexture texture(int index, String name) {
    return new DecodedTexture(index, "example", "entity", "", name, 0, 0);
  }

  private static DecodedTexture textureWithoutLocation(String name) {
    return new DecodedTexture(0, "", "", name + ".png", name + ".png", 0, 0);
  }

  private static ModelWithTextures base(
      List<DecodedModelPart> parts, Map<String, ModelAnimationClip> clips) {
    return base(parts, texture(0, "skin"), clips);
  }

  private static ModelWithTextures base(List<DecodedModelPart> parts, DecodedTexture texture) {
    return base(parts, texture, Map.of());
  }

  private static ModelWithTextures base(
      List<DecodedModelPart> parts,
      DecodedTexture texture,
      Map<String, ModelAnimationClip> clips) {
    return new ModelWithTextures(
        new DecodedModel(BASE_ID, 32, 32, parts, List.of(texture), clips, List.of()),
        new ModelTextureResolver.ResolvedTextures(
            Map.of(0, SKIN), Map.of("default", 0, "skin", 0), List.of()));
  }

  private static DecodedModel addOnModel(
      int resolution,
      List<DecodedModelPart> parts,
      List<DecodedTexture> textures,
      Map<String, ModelAnimationClip> clips) {
    return new DecodedModel(
        ADD_ON_ID, resolution, resolution, parts, textures, clips, List.of());
  }

  private static ModelAnimationClip clip(String name, float length, String bone, float rotation) {
    Vec3f value = new Vec3f(rotation, 0.0f, 0.0f);
    return new ModelAnimationClip(
        name,
        length,
        true,
        Map.of(
            bone,
            new ModelAnimationBoneTrack(
                List.of(
                    new ModelAnimationKeyframe(
                        0.0f, value, value, ModelAnimationInterpolation.LINEAR)),
                List.of(),
                List.of())));
  }

  @BeforeEach
  void provideEveryTexture() throws IOException {
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "png", outputStream);
    Resource png =
        new Resource(
            mock(PackResources.class), () -> new ByteArrayInputStream(outputStream.toByteArray()));
    when(this.resourceManager.getResource(any())).thenReturn(Optional.of(png));
  }

  private ModelWithTextures merge(ModelWithTextures base, DecodedModel addOnModel) {
    return this.merge(base, addOnModel, Map.of());
  }

  private ModelWithTextures merge(
      ModelWithTextures base, DecodedModel addOnModel, Map<Integer, ResourceLocation> textures) {
    return ModelAddOnMerger.merge(
        base, new ModelAddOn(ADD_ON_ID, textures), addOnModel, "add_ons.0", this.resourceManager);
  }

  @Test
  @DisplayName("Parts join the bone of the same name and follow the pivot of the base model")
  void addsPartsToTheMatchingBone() {
    Vec3f baseBodyOffset = new Vec3f(0.0f, -20.0f, 0.0f);
    Vec3f pouchOffset = new Vec3f(1.0f, 2.0f, 3.0f);
    ModelWithTextures base =
        base(
            List.of(
                bone("root", GROUND, List.of(), bone("body", baseBodyOffset, List.of(cube(0))))),
            Map.of());
    DecodedModel gear =
        addOnModel(
            32,
            List.of(
                bone(
                    "root",
                    GROUND,
                    List.of(),
                    bone(
                        "Body",
                        new Vec3f(0.0f, -16.0f, 0.0f),
                        List.of(cube(0)),
                        bone("pouch", pouchOffset, List.of(cube(0)))))),
            List.of(texture(0, "gear")),
            Map.of());

    ModelWithTextures merged = this.merge(base, gear);

    DecodedModelPart body = merged.model().rootParts().get(0).children().get(0);
    assertEquals(baseBodyOffset, body.offset());
    assertEquals(2, body.cubes().size());
    assertEquals("pouch", body.children().get(0).name());
    assertEquals(pouchOffset, body.children().get(0).offset());
    assertTrue(merged.textures().issues().isEmpty());
  }

  @Test
  @DisplayName("Root is optional in both models and an unknown bone keeps its position below root")
  void addsUnknownBonesToRoot() {
    ModelWithTextures base =
        base(List.of(bone("body", new Vec3f(0.0f, 4.0f, 0.0f), List.of(cube(0)))), Map.of());
    DecodedModel flag =
        addOnModel(
            32,
            List.of(bone("flag", new Vec3f(0.0f, 8.0f, 0.0f), List.of(cube(0)))),
            List.of(texture(0, "flag")),
            Map.of());

    ModelWithTextures merged = this.merge(base, flag);

    DecodedModelPart root = merged.model().rootParts().get(0);
    assertEquals("root", root.name());
    assertEquals(GROUND, root.offset());
    assertEquals(new Vec3f(0.0f, -20.0f, 0.0f), root.children().get(0).offset());
    assertEquals(new Vec3f(0.0f, -16.0f, 0.0f), root.children().get(1).offset());
    assertEquals(1, merged.textures().issues().size());
  }

  @Test
  @DisplayName("The base texture is shared, own textures get a free index and a matching UV scale")
  void combinesTextures() {
    ModelWithTextures base =
        base(List.of(bone("body", Vec3f.ZERO, List.of(cube(0)))), Map.of());
    DecodedModel gear =
        addOnModel(
            64,
            List.of(bone("body", Vec3f.ZERO, List.of(cube(0), cube(1)))),
            List.of(texture(0, "gear"), texture(1, "skin")),
            Map.of());

    ModelWithTextures merged = this.merge(base, gear);

    List<DecodedModelCube> cubes = merged.model().rootParts().get(0).children().get(0).cubes();
    assertEquals(Map.of(0, SKIN, 1, GEAR), merged.textures().textures());
    assertEquals(
        Map.of("default", 0, "skin", 0, "gear", 1), merged.textures().slotNames());
    assertEquals(1, cubes.get(1).textureIndex());
    assertEquals(0, cubes.get(2).textureIndex());
    assertEquals(
        cubes.get(0).faceUvs().north().maxU() / 2.0f, cubes.get(1).faceUvs().north().maxU());
  }

  @Test
  @DisplayName("A texture of the same name from another file or the profile keeps its own index")
  void keepsDifferentTexturesOfTheSameName() {
    ModelWithTextures base =
        base(List.of(bone("body", Vec3f.ZERO, List.of(cube(0)))), Map.of());
    List<DecodedModelPart> parts = List.of(bone("body", Vec3f.ZERO, List.of(cube(0))));
    DecodedModel otherFile =
        addOnModel(
            32,
            parts,
            List.of(new DecodedTexture(0, "example", "gear", "", "skin", 0, 0)),
            Map.of());
    DecodedModel sameFile = addOnModel(32, parts, List.of(texture(0, "skin")), Map.of());

    assertEquals(
        ResourceLocation.fromNamespaceAndPath("example", "textures/gear/skin.png"),
        this.merge(base, otherFile).textures().textures().get(1));
    assertEquals(
        GEAR, this.merge(base, sameFile, Map.of(0, GEAR)).textures().textures().get(1));
  }

  @Test
  @DisplayName("A texture with a location is not replaced by a base texture without one")
  void keepsOwnTextureWhenTheBaseHasNoLocation() {
    List<DecodedModelPart> parts = List.of(bone("body", Vec3f.ZERO, List.of(cube(0))));
    ModelWithTextures base = base(parts, textureWithoutLocation("gear"));

    ModelWithTextures ownFile =
        this.merge(base, addOnModel(32, parts, List.of(texture(0, "gear")), Map.of()));
    ModelWithTextures noFile =
        this.merge(base, addOnModel(32, parts, List.of(textureWithoutLocation("gear")), Map.of()));

    assertEquals(Map.of(0, SKIN, 1, GEAR), ownFile.textures().textures());
    assertEquals(Map.of(0, SKIN), noFile.textures().textures());
    assertTrue(noFile.textures().issues().isEmpty());
  }

  @Test
  @DisplayName("A texture without a location warns when it takes over the base texture")
  void warnsAboutTexturesSharedByName() {
    List<DecodedModelPart> parts = List.of(bone("body", Vec3f.ZERO, List.of(cube(0))));
    ModelWithTextures base = base(parts, Map.of());
    DecodedModel gear =
        addOnModel(32, parts, List.of(textureWithoutLocation("skin")), Map.of());

    ModelWithTextures shared = this.merge(base, gear);
    ModelWithTextures mapped = this.merge(base, gear, Map.of(0, GEAR));

    assertEquals(Map.of(0, SKIN), shared.textures().textures());
    assertEquals(1, shared.textures().issues().size());
    assertEquals(ModelRenderProfileStatus.ACTIVE, shared.textures().issues().get(0).status());
    assertEquals(Map.of(0, SKIN, 1, GEAR), mapped.textures().textures());
    assertTrue(mapped.textures().issues().isEmpty());
  }

  @Test
  @DisplayName("Clips are inherited, added and combined per bone")
  void combinesClips() {
    ModelWithTextures base =
        base(
            List.of(bone("body", Vec3f.ZERO, List.of(cube(0)))),
            Map.of(
                "idle", clip("idle", 2.0f, "body", 1.0f),
                "walk", clip("walk", 1.0f, "body", 1.0f)));
    DecodedModel gear =
        addOnModel(
            32,
            List.of(bone("body", Vec3f.ZERO, List.of(cube(0)))),
            List.of(texture(0, "gear")),
            Map.of(
                "walk", clip("walk", 1.0f, "pouch", 2.0f),
                "wave", clip("wave", 1.0f, "body", 2.0f)));

    Map<String, ModelAnimationClip> clips = this.merge(base, gear).model().animations();

    assertEquals(3, clips.size());
    assertEquals(1.0f, clips.get("walk").track("body").rotationAt(0.0f).x());
    assertEquals(2.0f, clips.get("walk").track("pouch").rotationAt(0.0f).x());
  }

  @Test
  @DisplayName("An add-on that exceeds the cube limit is left out with a warning")
  void skipsAddOnAboveTheBudget() {
    ModelWithTextures base =
        base(List.of(bone("body", Vec3f.ZERO, List.of(cube(0)))), Map.of());
    DecodedModel huge =
        addOnModel(
            32,
            List.of(
                bone(
                    "body",
                    Vec3f.ZERO,
                    Collections.nCopies(ModelAssetBudgets.MAX_CUBE_COUNT, cube(0)))),
            List.of(texture(0, "gear")),
            Map.of());

    ModelWithTextures merged = this.merge(base, huge);

    assertSame(base.model(), merged.model());
    assertEquals(
        ModelRenderProfileStatus.ACTIVE, merged.textures().issues().get(0).status());
  }
}
