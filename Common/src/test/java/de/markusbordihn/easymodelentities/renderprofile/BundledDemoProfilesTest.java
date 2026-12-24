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

package de.markusbordihn.easymodelentities.renderprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.markusbordihn.easymodelentities.data.model.bake.ModelBakeResult;
import de.markusbordihn.easymodelentities.data.profile.EasyModelEntityProfile;
import de.markusbordihn.easymodelentities.data.profile.ModelBodyType;
import de.markusbordihn.easymodelentities.data.renderprofile.*;
import de.markusbordihn.easymodelentities.model.bake.ModelBakeService;
import de.markusbordihn.easymodelentities.profile.EasyModelProfileParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BundledDemoProfilesTest {

  private static final String EXAMPLES_NAMESPACE = "easy_model_entities_examples";
  private static final String VANILLA_NAMESPACE = "minecraft";

  private static final List<Demo> DEMOS =
      List.of(
          new Demo("entity/training_dummy", ModelBodyType.STATIC),
          new Demo("entity/little_explorer", ModelBodyType.BIPED),
          new Demo("entity/stone_crawler", ModelBodyType.QUADRUPED),
          new Demo("entity/stone_turtle", ModelBodyType.AMPHIBIOUS),
          new Demo("entity/coral_drifter", ModelBodyType.AQUATIC),
          new Demo("entity/dawn_sparrow", ModelBodyType.WINGED),
          new Demo("entity/skybound_wanderer", ModelBodyType.WINGED_HUMANOID),
          new Demo("entity/dust_skitter", ModelBodyType.ARTHROPOD),
          new Demo("entity/rune_cube", ModelBodyType.CUBOID),
          new Demo("entity/wisp_lantern", ModelBodyType.FLOATING),
          new Demo("entity/orientation_test", ModelBodyType.STATIC),
          new Demo("entity/disguised_chestling", ModelBodyType.CUBOID),
          new Demo("entity/perched_sparrow", ModelBodyType.WINGED),
          new Demo("entity/custom_strider", ModelBodyType.QUADRUPED),
          new Demo("entity/text_example", ModelBodyType.STATIC),
          new Demo("block_entity/shrine", ModelBodyType.STATIC),
          new Demo("block_entity/scarecrow", ModelBodyType.STATIC),
          new Demo("entity/acorn_trotter", ModelBodyType.QUADRUPED),
          new Demo("entity/patchwork_traveller", ModelBodyType.BIPED),
          new Demo("block_entity/music_box", ModelBodyType.STATIC));

  private static void assertDemo(String path, ModelBodyType bodyType) throws Exception {
    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(EXAMPLES_NAMESPACE, path);
    ResourceLocation renderProfileId =
        ResourceLocation.fromNamespaceAndPath(EXAMPLES_NAMESPACE, path);
    EasyModelEntityProfile profile = parseProfile(id);
    EasyModelRenderProfile renderProfile = parseRenderProfile(profile.renderProfileId());
    ModelBakeResult bakeResult =
        ModelBakeService.createDefault().bake(renderProfile, bundledResourceManager());

    assertTrue(profile.isActive());
    assertTrue(renderProfile.isActive());
    assertTrue(bakeResult.successful());
    assertEquals(List.of(), missingTextures(bakeResult), path);
    assertEquals(id, profile.id());
    assertEquals(renderProfileId, profile.renderProfileId());
    assertEquals(profile.renderProfileId(), renderProfile.id());
    assertEquals(bodyType, profile.bodyType());
    assertEquals(bodyType, renderProfile.bodyType());
    assertEquals(profile.version(), renderProfile.version());
  }

  private static EasyModelEntityProfile parseProfile(ResourceLocation id) throws IOException {
    try (InputStream inputStream =
            resourceStream(
                "data/"
                    + id.getNamespace()
                    + "/easy_model_entities/profiles/"
                    + id.getPath()
                    + ".json");
        InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
      return EasyModelProfileParser.parse(id, reader);
    }
  }

  private static EasyModelRenderProfile parseRenderProfile(ResourceLocation id) throws IOException {
    try (InputStream inputStream =
            resourceStream(
                "assets/"
                    + id.getNamespace()
                    + "/easy_model_entities/render_profiles/"
                    + id.getPath()
                    + ".json");
        InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
      return ModelRenderProfileParser.parse(id, reader);
    }
  }

  private static List<ModelRenderProfileValidationIssue> missingTextures(
      ModelBakeResult bakeResult) {
    return bakeResult.validationIssues().stream()
        .filter(issue -> issue.status() == ModelRenderProfileStatus.MISSING_TEXTURE)
        .toList();
  }

  private static ResourceLocation exampleTexture(String name) {
    return ResourceLocation.fromNamespaceAndPath(
        EXAMPLES_NAMESPACE, "textures/entity/" + name + ".png");
  }

  private static ResourceManager bundledResourceManager() {
    ResourceManager resourceManager = mock(ResourceManager.class);
    when(resourceManager.getResource(any(ResourceLocation.class)))
        .thenAnswer(invocation -> bundledResource(invocation.getArgument(0)));
    return resourceManager;
  }

  private static Optional<Resource> bundledResource(ResourceLocation location)
      throws IOException {
    InputStream inputStream =
        BundledDemoProfilesTest.class
            .getClassLoader()
            .getResourceAsStream("assets/" + location.getNamespace() + "/" + location.getPath());
    if (inputStream == null && VANILLA_NAMESPACE.equals(location.getNamespace())) {
      return Optional.of(resource(png()));
    }

    if (inputStream == null) {
      return Optional.empty();
    }

    try (inputStream) {
      return Optional.of(resource(inputStream.readAllBytes()));
    }
  }

  private static InputStream resourceStream(String path) throws IOException {
    InputStream inputStream =
        BundledDemoProfilesTest.class.getClassLoader().getResourceAsStream(path);
    if (inputStream == null) {
      throw new IOException("Missing resource " + path);
    }

    return inputStream;
  }

  private static Resource resource(byte[] bytes) throws IOException {
    PackResources packResources = mock(PackResources.class);
    return new Resource(packResources, () -> new ByteArrayInputStream(bytes));
  }

  private static byte[] png() throws IOException {
    BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    ImageIO.write(image, "png", outputStream);
    return outputStream.toByteArray();
  }

  @Test
  void bundledDemoProfilesParseAndBake() throws Exception {
    for (Demo demo : DEMOS) {
      assertDemo(demo.path(), demo.bodyType());
    }
  }

  @Test
  @DisplayName("The scarecrow takes its three textures from the model, one per index")
  void scarecrowResolvesTexturesFromModel() throws Exception {
    EasyModelRenderProfile renderProfile =
        parseRenderProfile(
            ResourceLocation.fromNamespaceAndPath(EXAMPLES_NAMESPACE, "block_entity/scarecrow"));
    ModelBakeResult bakeResult =
        ModelBakeService.createDefault().bake(renderProfile, bundledResourceManager());

    assertTrue(renderProfile.textures().isEmpty());
    assertEquals(
        Map.of(
            0, exampleTexture("scarecrow_post"),
            1, exampleTexture("scarecrow_crow"),
            2, exampleTexture("scarecrow_body")),
        bakeResult.bakedModel().textures());
    assertEquals(List.of(), bakeResult.validationIssues());
  }

  @Test
  @DisplayName("The patchwork traveller wears its gear add-on with all five textures")
  void patchworkTravellerWearsItsGear() throws Exception {
    EasyModelRenderProfile renderProfile =
        parseRenderProfile(
            ResourceLocation.fromNamespaceAndPath(
                EXAMPLES_NAMESPACE, "entity/patchwork_traveller"));
    ModelBakeResult bakeResult =
        ModelBakeService.createDefault().bake(renderProfile, bundledResourceManager());

    assertEquals(
        Set.of(
            exampleTexture("patchwork_traveller_skin"),
            exampleTexture("patchwork_traveller_coat"),
            exampleTexture("patchwork_traveller_bag"),
            exampleTexture("patchwork_traveller_hat"),
            exampleTexture("patchwork_traveller_lamp")),
        Set.copyOf(bakeResult.bakedModel().textures().values()));
    assertEquals(List.of(), bakeResult.validationIssues());
  }

  @Test
  @DisplayName("The patchwork traveller swings its lamp and bag, which belong to the add-on")
  void patchworkTravellerSwingsItsGear() throws Exception {
    EasyModelRenderProfile renderProfile =
        parseRenderProfile(
            ResourceLocation.fromNamespaceAndPath(
                EXAMPLES_NAMESPACE, "entity/patchwork_traveller"));
    ModelBakeResult bakeResult =
        ModelBakeService.createDefault().bake(renderProfile, bundledResourceManager());

    assertTrue(
        bakeResult
            .bakedModel()
            .animations()
            .get("walk")
            .boneTracks()
            .keySet()
            .containsAll(Set.of("left_leg", "right_leg", "lamp", "bag")));
  }

  @Test
  @DisplayName("Every bundled example model names its author")
  void bundledModelsNameTheirAuthor() throws Exception {
    Path modelsFolder =
        Path.of(
            BundledDemoProfilesTest.class
                .getClassLoader()
                .getResource("assets/" + EXAMPLES_NAMESPACE + "/easy_model_entities/models")
                .toURI());
    try (Stream<Path> files = Files.walk(modelsFolder)) {
      for (Path model : files.filter(file -> file.toString().endsWith(".bbmodel")).toList()) {
        JsonElement credit =
            JsonParser.parseString(Files.readString(model)).getAsJsonObject().get("credit");
        assertEquals(
            new JsonPrimitive("Markus Bordihn"), credit, modelsFolder.relativize(model).toString());
      }
    }
  }

  @Test
  @DisplayName("Every bundled example profile is in the demo list")
  void demoListCoversEveryBundledProfile() throws Exception {
    Path profilesFolder =
        Path.of(
            BundledDemoProfilesTest.class
                .getClassLoader()
                .getResource("data/" + EXAMPLES_NAMESPACE + "/easy_model_entities/profiles")
                .toURI());
    Set<String> bundledProfiles;
    try (Stream<Path> files = Files.walk(profilesFolder)) {
      bundledProfiles =
          files
              .filter(file -> file.toString().endsWith(".json"))
              .map(file -> profilesFolder.relativize(file).toString().replace('\\', '/'))
              .map(file -> file.substring(0, file.length() - ".json".length()))
              .collect(Collectors.toSet());
    }

    assertEquals(bundledProfiles, DEMOS.stream().map(Demo::path).collect(Collectors.toSet()));
  }

  @Test
  @DisplayName("The music box block entity plays its idle clip on its own")
  void musicBoxPlaysItsClipsAutomatically() throws Exception {
    EasyModelRenderProfile renderProfile =
        parseRenderProfile(
            ResourceLocation.fromNamespaceAndPath(EXAMPLES_NAMESPACE, "block_entity/music_box"));
    ModelBakeResult bakeResult =
        ModelBakeService.createDefault().bake(renderProfile, bundledResourceManager());

    assertEquals(ModelBodyType.STATIC, renderProfile.bodyType());
    assertEquals(ModelAnimationMode.AUTOMATIC, renderProfile.animation().mode());
    assertTrue(bakeResult.bakedModel().animations().containsKey("idle"));
  }

  @Test
  @DisplayName("The shrine has two idle clips to pick from at random")
  void shrineHasTwoIdleClips() throws Exception {
    EasyModelRenderProfile renderProfile =
        parseRenderProfile(
            ResourceLocation.fromNamespaceAndPath(EXAMPLES_NAMESPACE, "block_entity/shrine"));
    ModelBakeResult bakeResult =
        ModelBakeService.createDefault().bake(renderProfile, bundledResourceManager());

    assertEquals(ModelAnimationMode.RANDOM_IDLE, renderProfile.animation().mode());
    assertTrue(
        bakeResult.bakedModel().animations().keySet().containsAll(Set.of("idle", "idle_2")));
  }

  @Test
  void bundledDemosCoverEveryBodyType() {
    Set<ModelBodyType> coveredBodyTypes = EnumSet.noneOf(ModelBodyType.class);
    for (Demo demo : DEMOS) {
      coveredBodyTypes.add(demo.bodyType());
    }

    assertEquals(EnumSet.allOf(ModelBodyType.class), coveredBodyTypes);
  }

  private record Demo(String path, ModelBodyType bodyType) {}
}
