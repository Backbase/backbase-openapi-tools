# OpenAPI 3.1 array and allOf schemas

## Issue

Generating a Swift client (`boat-swift5`) from an OpenAPI 3.1 spec failed:

```
java.lang.ClassCastException: class io.swagger.v3.oas.models.media.JsonSchema
  cannot be cast to class io.swagger.v3.oas.models.media.ArraySchema
    at org.openapitools.codegen.languages.BoatSwift5Codegen.getTypeDeclaration(BoatSwift5Codegen.java:94)
```

For OpenAPI 3.0 the parser creates `ArraySchema` and `ComposedSchema` objects. For OpenAPI 3.1 it creates a
`JsonSchema` for every schema and keeps the type in `getTypes()`, while `getType()` stays `null`. Code that checks for
arrays with `instanceof ArraySchema` or casts to it fails for 3.1 specs.

openapi-generator converts most 3.1 arrays back to `ArraySchema` before generation, so not every array fails. Arrays
with `oneOf` items, maps of arrays (`additionalProperties` with `type: array`), and the rich-text style models that
contain them reach the generator as `JsonSchema` and crash it.

The same pattern caused problems in other places:

| Class | Problem with 3.1 |
|---|---|
| `BoatSwift5Codegen` | `ClassCastException`, Swift generation fails |
| `DereferenceComponentsPropertiesTransformer` | `ClassCastException` for a `$ref` through array items, such as `#/components/schemas/Thing/properties/parts/items`; array items and `allOf` are not dereferenced |
| `OpenApiStreamUtil` (used by `UnAliasTransformer`) | Array items are not visited, so aliases in them are not replaced |
| `UnAliasTransformer` | Reads only `getType()`, so a replaced alias loses its type |
| `BoatExampleUtils` | Array responses with `$ref` items get no example in the generated docs |

`BoatAndroidClientCodegen` was checked and is not affected.

## Fix

Arrays are detected by their type instead of their class, and items are read with `getItems()`, which works for both
`ArraySchema` and `JsonSchema`.

- `BoatSwift5Codegen`: reads the items with `ModelUtils.getSchemaItems` instead of casting.
- `BoatExampleUtils`: uses `ModelUtils.isArraySchema` and `getItems()`.
- New `SchemaTypes` helper in `boat-engine`, which does not depend on openapi-generator: `isArray` and `getType`
  work for both 3.0 and 3.1.
- `DereferenceComponentsPropertiesTransformer`: uses `SchemaTypes.isArray`, detects `allOf` with `getAllOf()`, and
  reads items without casting.
- `OpenApiStreamUtil`: walks into the items of 3.1 arrays.
- `UnAliasTransformer`: reads the type with `SchemaTypes.getType` and copies `types` when it replaces an alias.

## Tests

Each test runs for both OpenAPI 3.0 and 3.1.

- `BoatSwift5CodegenTests`: generates Swift from two 3.1 specs in `boat-scaffold/src/test/resources/boat-swift5/`,
  including a rich-text content API.
- `ArraySchemaTransformerTests` (`boat-engine`): dereferencing and unaliasing with the same spec as 3.0 and 3.1.
- `BoatExampleUtilsTest` (`boat-scaffold`): examples for an array response.

## Known limitations

- `UnAliasTransformer` throws a `NullPointerException` for a `$ref` that points inside another schema. This also
  happens with 3.0 specs.
- When an alias is replaced, the 3.1-only fields `const` and numeric `exclusiveMinimum`/`exclusiveMaximum` are not
  copied.

