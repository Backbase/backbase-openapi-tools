package com.backbase.oss.boat.transformers;

import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import java.util.Set;
import lombok.experimental.UtilityClass;

/**
 * Reads schema types for both OpenAPI 3.0 and 3.1.
 *
 * <p>The parser represents OpenAPI 3.1 schemas as {@code JsonSchema}, never as {@link ArraySchema} or
 * {@code ComposedSchema}, and keeps their type in {@link Schema#getTypes()} instead of {@link Schema#getType()}.
 */
@UtilityClass
@SuppressWarnings("rawtypes")
class SchemaTypes {

    private static final String NULL_TYPE = "null";

    static boolean isArray(Schema schema) {
        return schema instanceof ArraySchema || "array".equals(getType(schema));
    }

    /**
     * Returns the type of the schema, or {@code null} when it has none. For an OpenAPI 3.1 type list such as
     * {@code [string, "null"]} it returns the type that is not {@code "null"}.
     */
    static String getType(Schema schema) {
        if (schema == null) {
            return null;
        }
        if (schema.getType() != null) {
            return schema.getType();
        }
        Set<?> types = schema.getTypes();
        if (types == null) {
            return null;
        }
        return types.stream()
            .map(String::valueOf)
            .filter(type -> !NULL_TYPE.equals(type))
            .findFirst()
            .orElse(null);
    }
}
