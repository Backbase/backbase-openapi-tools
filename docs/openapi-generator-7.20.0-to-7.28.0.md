# openapi-generator 7.20.0 → 7.28.0

Summary of upstream [release notes](https://github.com/OpenAPITools/openapi-generator/releases) (7.21.0 – 7.28.0) and their impact on BOAT.

Legend: 💥 breaking · ✅ affects BOAT · ➖ does not affect BOAT

## Breaking changes

| Version | Change | BOAT |
|---|---|---|
| 7.21.0 | 💥 Spring Boot 3 is the default (`useSpringBoot3=true`) [#23318](https://github.com/OpenAPITools/openapi-generator/pull/23318) | ✅ See below |
| 7.21.0 | 💥 springfox removed from the `spring` generator [#23280](https://github.com/OpenAPITools/openapi-generator/pull/23280) | ✅ See below |
| 7.25.0 | 💥 `SpringCodegen.INTERFACE_ONLY` moved to `CodegenConstants.INTERFACE_ONLY` (not in the release notes) | ✅ See below |
| 7.23.0 | 💥 Kotlin: global `apiNamePrefix`/`apiNameSuffix` used instead of `apiSuffix` [#23926](https://github.com/OpenAPITools/openapi-generator/pull/23926) | ➖ `boat-android` does not set `apiSuffix` |
| 7.21.0 | 💥 C client: option to fall back to non-pointer number/boolean types [#23197](https://github.com/OpenAPITools/openapi-generator/pull/23197) | ➖ |
| 7.21.0 | 💥 c-libcurl: int/boolean moved to `int*` [#23052](https://github.com/OpenAPITools/openapi-generator/pull/23052) | ➖ |
| 7.23.0 | 💥 jaxrs-spec/quarkus: `useQuarkusSecurityAnnotations` renamed to `useJakartaSecurityAnnotations` [#23680](https://github.com/OpenAPITools/openapi-generator/pull/23680) | ➖ |
| 7.27.0 | 💥 csharp: `dateFormat`/`dateTimeFormat` deprecated [#25213](https://github.com/OpenAPITools/openapi-generator/pull/25213) | ➖ |

## What affects BOAT

- **Spring Boot 3 default.** The Maven plugin already sets `useSpringBoot3=true`, so plugin users see no change. Generators used directly (CLI, config, tests) now default to Spring Boot 3. `boat-webhooks` only had `pom.mustache`, so we added `boat-webhooks/pom-sb3.mustache`.
- **springfox removed.** `documentationProvider=springfox` is no longer supported. The `springFoxDocumentationProvider` branches in the `boat-spring` templates are now dead code and can be cleaned up later.
- **`INTERFACE_ONLY` moved.** Updated in `GenerateSpringCloudStreamEmbeddedMojo` and two tests. The option name is still `interfaceOnly`.

## Worth knowing (not breaking)

- New opt-in Spring/Java options: Jackson 3 (`useJackson3`), JSpecify (`useJspecify`), `useRecords` (7.27.0), `additionalNotNullAnnotations`, Spring Boot 4.
- Many OpenAPI normalizer and OAS 3.1 fixes in core. BOAT uses the `REF_AS_PARENT_IN_ALLOF` and `REFACTOR_ALLOF_WITH_PROPERTIES_ONLY` rules.
- Swift 5 now reserves Foundation type names [#24870](https://github.com/OpenAPITools/openapi-generator/pull/24870), so a model that clashes with one may be renamed. This touches `boat-swift5`.
- typescript-angular adds Angular 22 support [#24420](https://github.com/OpenAPITools/openapi-generator/pull/24420). `boat-angular` uses its own templates.

All BOAT tests pass on 7.28.0 with the changes above.
