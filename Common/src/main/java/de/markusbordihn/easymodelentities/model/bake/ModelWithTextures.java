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

import de.markusbordihn.easymodelentities.data.model.decoder.DecodedModel;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileStatus;
import de.markusbordihn.easymodelentities.data.renderprofile.ModelRenderProfileValidationIssue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

record ModelWithTextures(DecodedModel model, ModelTextureResolver.ResolvedTextures textures) {

  ModelWithTextures withModelId(ResourceLocation modelId) {
    return new ModelWithTextures(
        new DecodedModel(
            modelId,
            this.model.textureWidth(),
            this.model.textureHeight(),
            this.model.rootParts(),
            this.model.textures(),
            this.model.animations(),
            this.model.validationIssues()),
        this.textures);
  }

  ModelWithTextures withWarning(String field, String message) {
    List<ModelRenderProfileValidationIssue> issues = new ArrayList<>(this.textures.issues());
    issues.add(
        new ModelRenderProfileValidationIssue(ModelRenderProfileStatus.ACTIVE, field, message));
    return new ModelWithTextures(
        this.model,
        new ModelTextureResolver.ResolvedTextures(
            this.textures.textures(), this.textures.slotNames(), issues));
  }
}
