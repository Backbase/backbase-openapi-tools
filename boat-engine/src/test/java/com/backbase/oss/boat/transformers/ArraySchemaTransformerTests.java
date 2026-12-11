package com.backbase.oss.boat.transformers;

import static java.util.Collections.emptyMap;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.backbase.oss.boat.loader.OpenAPILoader;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks that the transformers handle arrays and allOf the same way for OpenAPI 3.0 and 3.1. The parser represents
 * OpenAPI 3.1 schemas as JsonSchema instead of ArraySchema or ComposedSchema.
 */
@SuppressWarnings("rawtypes")
class ArraySchemaTransformerTests {

    private static final Path SPEC = Path.of("src/test/resources/openapi/array-schemas/openapi.yaml");

    @ParameterizedTest
    @ValueSource(strings = {"3.0.3", "3.1.0"})
    void dereferenceComponentsHandlesArraysAndAllOf(String version) throws Exception {
        OpenAPI openAPI = load(version);

        assertDoesNotThrow(() -> new DereferenceComponentsPropertiesTransformer().transform(openAPI, emptyMap()));

        Schema partsItems = property(openAPI, "Thing", "parts").getItems();
        assertNull(partsItems.get$ref(), "array items are dereferenced");
        assertEquals(Set.of("id"), partsItems.getProperties().keySet());

        Schema firstPart = property(openAPI, "Holder", "firstPart");
        assertEquals(Set.of("id"), firstPart.getProperties().keySet(), "ref through array items is resolved");

        Schema composite = schema(openAPI, "Composite");
        assertNull(composite.getAllOf(), "allOf is merged");
        assertEquals(Set.of("id", "extra"), composite.getProperties().keySet());
    }

    @ParameterizedTest
    @ValueSource(strings = {"3.0.3", "3.1.0"})
    void unAliasHandlesArraysAndSimpleTypes(String version) throws Exception {
        OpenAPI openAPI = load(version);
        // A ref that points into another schema is not supported by the UnAliasTransformer.
        openAPI.getComponents().getSchemas().remove("Holder");

        new UnAliasTransformer().transform(openAPI, emptyMap());

        Schema code = property(openAPI, "Thing", "code");
        assertNull(code.get$ref(), "property alias is replaced");
        assertEquals("string", type(code));
        assertEquals(10, code.getMaxLength());

        Schema codesItems = property(openAPI, "Thing", "codes").getItems();
        assertNull(codesItems.get$ref(), "array items alias is replaced");
        assertEquals("string", type(codesItems));

        Schema partList = property(openAPI, "Thing", "partList");
        assertEquals("#/components/schemas/Parts", partList.get$ref(), "array alias is kept");
        Schema parts = property(openAPI, "Thing", "parts");
        assertNotNull(parts.getItems().get$ref(), "object reference is kept");
    }

    private static OpenAPI load(String version) throws Exception {
        String spec = Files.readString(SPEC, StandardCharsets.UTF_8).replace("openapi: 3.0.3", "openapi: " + version);
        OpenAPI openAPI = OpenAPILoader.parse(spec);
        assertEquals(version, openAPI.getOpenapi());
        return openAPI;
    }

    private static Schema schema(OpenAPI openAPI, String name) {
        return openAPI.getComponents().getSchemas().get(name);
    }

    private static Schema property(OpenAPI openAPI, String schema, String property) {
        return (Schema) schema(openAPI, schema).getProperties().get(property);
    }

    private static String type(Schema schema) {
        if (schema.getType() != null) {
            return schema.getType();
        }
        return schema.getTypes() == null || schema.getTypes().size() != 1
            ? null : (String) schema.getTypes().iterator().next();
    }
}
