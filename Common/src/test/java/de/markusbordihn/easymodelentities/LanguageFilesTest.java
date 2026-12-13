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

package de.markusbordihn.easymodelentities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LanguageFilesTest {

  private static final Pattern FORMAT_PLACEHOLDER = Pattern.compile("%(\\d+\\$)?s");

  private static JsonObject languageFile(String language) throws IOException {
    String path = "assets/" + Constants.MOD_ID + "/lang/" + language + ".json";
    try (InputStream inputStream =
            LanguageFilesTest.class.getClassLoader().getResourceAsStream(path);
        InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
      return JsonParser.parseReader(reader).getAsJsonObject();
    }
  }

  private static Map<String, Integer> placeholderCounts(JsonObject languageFile) {
    Map<String, Integer> placeholderCounts = new TreeMap<>();
    for (String key : languageFile.keySet()) {
      Matcher matcher = FORMAT_PLACEHOLDER.matcher(languageFile.get(key).getAsString());
      int count = 0;
      while (matcher.find()) {
        count++;
      }
      placeholderCounts.put(key, count);
    }
    return placeholderCounts;
  }

  @Test
  @DisplayName("German has the same keys and placeholders as English")
  void germanMatchesEnglish() throws IOException {
    Map<String, Integer> english = placeholderCounts(languageFile("en_us"));
    Map<String, Integer> german = placeholderCounts(languageFile("de_de"));

    assertEquals(List.copyOf(english.keySet()), List.copyOf(german.keySet()));
    assertEquals(english, german);
  }
}
