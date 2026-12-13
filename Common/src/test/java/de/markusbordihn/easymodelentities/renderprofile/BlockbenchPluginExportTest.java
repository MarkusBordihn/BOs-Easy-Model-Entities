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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.markusbordihn.easymodelentities.data.profile.EasyModelEntityProfile;
import de.markusbordihn.easymodelentities.data.renderprofile.EasyModelRenderProfile;
import de.markusbordihn.easymodelentities.model.bake.ModelBakeService;
import de.markusbordihn.easymodelentities.profile.EasyModelProfileManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class BlockbenchPluginExportTest {

  private static final String EXPORT_DIRECTORY_VARIABLE = "EASY_MODEL_ENTITIES_PLUGIN_EXPORTS";
  private static final String CASE_FILE = "case.json";
  private static final String FAILURE_FILE = "mod-failure.txt";

  private static Optional<Resource> resource(Path namespacesRoot, ResourceLocation location) {
    Path file = namespacesRoot.resolve(location.getNamespace()).resolve(location.getPath());
    if (!Files.isRegularFile(file)) {
      return Optional.empty();
    }

    return Optional.of(new Resource(mock(PackResources.class), () -> Files.newInputStream(file)));
  }

  private static Map<ResourceLocation, Resource> listResources(
      Path namespacesRoot, String directory, Predicate<ResourceLocation> filter)
      throws IOException {
    Map<ResourceLocation, Resource> resources = new LinkedHashMap<>();
    if (!Files.isDirectory(namespacesRoot)) {
      return resources;
    }

    try (Stream<Path> namespaces = Files.list(namespacesRoot)) {
      for (Path namespaceDirectory : namespaces.toList()) {
        Path searchRoot = namespaceDirectory.resolve(directory);
        if (!Files.isDirectory(searchRoot)) {
          continue;
        }

        try (Stream<Path> files = Files.walk(searchRoot)) {
          for (Path file : files.filter(Files::isRegularFile).toList()) {
            String path = namespaceDirectory.relativize(file).toString().replace('\\', '/');
            ResourceLocation location =
                ResourceLocation.tryBuild(namespaceDirectory.getFileName().toString(), path);
            if (location != null && filter.test(location)) {
              resources.put(
                  location,
                  new Resource(mock(PackResources.class), () -> Files.newInputStream(file)));
            }
          }
        }
      }
    }
    return resources;
  }

  private static ResourceManager resourceManager(Path packRoot, String packDirectory) {
    Path namespacesRoot = packRoot.resolve(packDirectory);
    ResourceManager resourceManager = mock(ResourceManager.class);
    when(resourceManager.getResource(any()))
        .thenAnswer(invocation -> resource(namespacesRoot, invocation.getArgument(0)));
    when(resourceManager.listResources(anyString(), any()))
        .thenAnswer(
            invocation ->
                listResources(
                    namespacesRoot, invocation.getArgument(0), invocation.getArgument(1)));
    return resourceManager;
  }

  private static JsonObject readCase(Path caseFile) {
    try {
      return JsonParser.parseString(Files.readString(caseFile)).getAsJsonObject();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void verifyServerProfile(
      JsonObject exportCase, Path dataRoot, ResourceLocation profileId) {
    EasyModelProfileManager profileManager =
        EasyModelProfileManager.load(resourceManager(dataRoot, "data"));
    assertEquals(List.of(), List.copyOf(profileManager.getRejectedResources()));
    EasyModelEntityProfile profile =
        profileManager
            .getProfile(profileId)
            .orElseThrow(() -> new AssertionError("Missing server profile " + profileId));
    assertEquals(List.of(), profile.validationIssues());
    assertTrue(profile.isActive(), "Server profile is not active: " + profile.status());
    if ("entity".equals(exportCase.get("modelType").getAsString())) {
      assertEquals(
          exportCase.get("invulnerable").getAsBoolean(), profile.behavior().invulnerable());
      assertEquals(exportCase.get("silent").getAsBoolean(), profile.behavior().silent());
    }
  }

  private static void verifyRenderProfile(Path assetRoot, ResourceLocation renderProfileId) {
    ModelRenderProfileManager renderProfileManager =
        ModelRenderProfileManager.load(
            resourceManager(assetRoot, "assets"), ModelBakeService.createDefault());
    assertEquals(List.of(), List.copyOf(renderProfileManager.getRejectedResources()));
    EasyModelRenderProfile renderProfile =
        renderProfileManager
            .getRenderProfile(renderProfileId)
            .orElseThrow(() -> new AssertionError("Missing render profile " + renderProfileId));
    assertEquals(List.of(), renderProfile.validationIssues());
    assertTrue(renderProfile.isActive(), "Render profile is not active: " + renderProfile.status());
    assertTrue(renderProfile.isRenderable(), "Render profile is not renderable");
  }

  private static void verifyCase(Path caseFile) {
    JsonObject exportCase = readCase(caseFile);
    Path caseDirectory = caseFile.getParent();
    ResourceLocation profileId =
        new ResourceLocation(
            exportCase.get("namespace").getAsString(),
            exportCase.get("modelType").getAsString()
                + "/"
                + exportCase.get("profileId").getAsString());
    JsonObject roots = exportCase.getAsJsonObject("roots");
    try {
      if (roots.has("data")) {
        verifyServerProfile(
            exportCase, caseDirectory.resolve(roots.get("data").getAsString()), profileId);
      }
      if (roots.has("assets")) {
        verifyRenderProfile(caseDirectory.resolve(roots.get("assets").getAsString()), profileId);
      }
    } catch (AssertionError | RuntimeException e) {
      writeFailure(caseDirectory, e);
      throw e;
    }
  }

  private static void writeFailure(Path caseDirectory, Throwable failure) {
    try {
      Files.writeString(caseDirectory.resolve(FAILURE_FILE), String.valueOf(failure));
    } catch (IOException e) {
      failure.addSuppressed(e);
    }
  }

  @TestFactory
  @DisplayName("Every exported Blockbench plugin case loads in the mod without issues")
  Stream<DynamicTest> exportedCasesLoadWithoutIssues() throws IOException {
    String exportDirectory = System.getenv(EXPORT_DIRECTORY_VARIABLE);
    assumeTrue(
        exportDirectory != null && !exportDirectory.isBlank(),
        EXPORT_DIRECTORY_VARIABLE + " is not set");

    List<Path> caseFiles;
    try (Stream<Path> caseDirectories = Files.list(Path.of(exportDirectory, "cases"))) {
      caseFiles =
          caseDirectories
              .map(caseDirectory -> caseDirectory.resolve(CASE_FILE))
              .filter(Files::isRegularFile)
              .filter(caseFile -> readCase(caseFile).has("roots"))
              .sorted()
              .toList();
    }
    assertFalse(caseFiles.isEmpty(), "No exported cases in " + exportDirectory);

    return caseFiles.stream()
        .map(
            caseFile ->
                DynamicTest.dynamicTest(
                    caseFile.getParent().getFileName().toString(), () -> verifyCase(caseFile)));
  }
}
