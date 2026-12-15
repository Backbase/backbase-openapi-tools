package com.backbase.oss.codegen.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.parser.core.models.ParseOptions;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BoatExampleUtilsTest {

    private static final Path SPEC = Path.of("src/test/resources/boat-doc-examples/array-response.yaml");

    @ParameterizedTest
    @ValueSource(strings = {"3.0.3", "3.1.0"})
    void convertExamplesUsesExampleOfArrayItemsSchema(String version) throws Exception {
        String spec = Files.readString(SPEC, StandardCharsets.UTF_8).replace("openapi: 3.0.3", "openapi: " + version);
        OpenAPI openAPI = new OpenAPIParser().readContents(spec, null, new ParseOptions()).getOpenAPI();
        assertEquals(version, openAPI.getOpenapi());
        MediaType mediaType = openAPI.getPaths().get("/things").getGet().getResponses().get("200")
            .getContent().get("application/json");

        List<BoatExample> examples = new ArrayList<>();
        BoatExampleUtils.convertExamples(openAPI, mediaType, "200", "application/json", examples);

        assertEquals(1, examples.size());
        assertEquals("example", examples.get(0).getKey());
    }
}
