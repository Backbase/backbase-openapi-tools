![Build](https://github.com/Backbase/backbase-openapi-tools/workflows/BOAT/badge.svg)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=com.backbase.oss%3Abackbase-openapi-tools&metric=alert_status)](https://sonarcloud.io/dashboard?id=com.backbase.oss%3Abackbase-openapi-tools)
[![Ask DeepWiki](https://deepwiki.com/badge.svg)](https://deepwiki.com/Backbase/backbase-openapi-tools)
# Backbase OpenApi Tools 

The Backbase Open API Tools is a collection of tools created to work efficiently with OpenAPI

It currently consists of

* Create Diff Report between 2 OpenAPI versions of the same spec (Based on https://github.com/quen2404/openapi-diff)
* Decompose Transformer to remove Composed Schemas from OpenAPI specs to aid in code generators
* Case Transformer to view how your API looks like when going from Camel Case to Snake Case  (transforms examples too)
* [Code Generator](boat-maven-plugin/README.md) based on [openapi-generator.tech](https://openapi-generator.tech/) with optimized templates and fixes.
* Lint mojo based on Zalando Zally and Backbase API

# Release Notes
BOAT is still under development and subject to change.

See also: https://github.com/Backbase/backbase-openapi-tools/releases


## 0.20.1
* **Fix**: Rebundling a shorter OpenAPI spec replaces the entire output file.

## 0.20.0
* **Change**: Upgraded openapi-generator from 7.20.0 to 7.28.0, see
  [openapi-generator 7.20.0 → 7.28.0](docs/openapi-generator-7.20.0-to-7.28.0.md) for the upstream changes and their
  impact on BOAT.
  * Spring Boot 3 is now the upstream default (`useSpringBoot3=true`). The Maven plugin already set it, so plugin users
    see no change; generators used directly (CLI, config files) now default to Spring Boot 3. `boat-webhooks` gained a
    `pom-sb3.mustache` template.
  * springfox was removed upstream: `documentationProvider=springfox` is no longer supported.
  * Swift 5 now reserves Foundation type names, so a `boat-swift5` model whose name clashes with one may be renamed.

## 0.19.5
* **Fix**: OpenAPI 3.1 array schemas no longer break code generation, transformers and documentation. OpenAPI 3.1
  schemas are parsed as `JsonSchema`, never as `ArraySchema` or `ComposedSchema`, and keep their type in `types`:
  * `boat-swift5` no longer fails with a `ClassCastException` on arrays, for example arrays with `oneOf` items or arrays
    used as `additionalProperties`.
  * `DereferenceComponentsPropertiesTransformer` no longer fails with a `ClassCastException` on a `$ref` through array
    items, and dereferences array items and `allOf`.
  * `UnAliasTransformer` walks into array items and keeps the type of an alias it replaces.
  * `boat:doc` shows the example of the items schema for array responses with `$ref` items.

## 0.19.4
* **Fix**: `boat:bundle` keeps strings that look like numbers quoted in AsyncAPI bundles. A string such as the
  CloudEvents `specversion` const `"1.0"` was written as the number `1.0`.

## 0.19.3
* **Fix**: Pinned `swagger-parser` to 2.1.47. With 2.1.48, `boat:bundle` failed when a component key differs from the
  name of its external file and a nested schema points back at that key
  ([swagger-parser#2399](https://github.com/swagger-api/swagger-parser/issues/2399)).

## 0.19.2
* **Fix**: `boat:bundle` (and `boat:generate` with `bundleSpecs`) no longer writes `default: null` on every schema.
  From 0.18.4 to 0.19.1 the plugin ran an older `swagger-parser-v3` (2.1.31, pulled in by `openapi-diff-core`) with
  `swagger-models` 2.2.54+, which serializes the `null` default the old parser sets on each schema. Generators reject
  such specs, for example with "default is not of type `object`". Specs bundled with 0.18.4 to 0.19.1 should be
  re-bundled and republished. All swagger-parser modules are now aligned, and the build fails if they diverge again.
* **Fix**: Bundling no longer writes `value: null` next to the `$ref` of an example that was moved to
  `components/examples`.
* **Feature**: New lint rule `B025` reports a `default: null` on a schema that does not allow null (no
  `nullable: true` in OpenAPI 3.0, no `null` in `type` in OpenAPI 3.1). With `failOnWarning` enabled this fails the
  build; add `B025` to `ignoreRules` to opt out.
* **Feature**: `boat:lint` rules for the
  [RESTful API in Backbase v3](https://backbase.atlassian.net/wiki/spaces/GUIL/pages/3446899327/RESTful+API+in+Backbase+v3)
  guideline, all with severity `SHOULD`:
  * `B016` no `405`, `408`, `422` or `5xx` responses.
  * `B017` no verbs in paths, except after `webhooks`.
  * `B018` the path version (`/v2/`) matches the major version of `info.version`.
  * `B019` `application/json` without parameters such as `charset`.
  * `B020` response bodies are objects, list responses have an `items` array and top-level lists do not return `404`.
  * `B021` list endpoints declare an integer `size` query parameter (default 20, maximum 100 for `client-api` and 1000
    otherwise) and a `page` (minimum 0) or `cursor` query parameter.
  * `B022` date and time properties have format `date-time`, `date` or `time`.
  * `B023` amounts are strings with format `number`, currencies are strings with pattern `^[A-Z]{3}$` and no `enum`.
  * `B024` `4xx` `application/json` responses use the Service SDK error body: a string `message`, an optional string
    `key` and optional `errors` objects.
* **Feature**: `boat:lint` has a `previewRules` parameter. Violations of preview rules are reported and marked
  `(preview)`, but never fail the build, even with `failOnWarning`. The new rules, `B004` and `M010` are preview rules
  by default; remove a rule from the list to make it fail the build, see
  [boat-maven-plugin README](boat-maven-plugin/README.md#boatlint).
* **Change**: `M010` follows the guideline casing: camelCase properties (and `_links`, `_metadata`) and path
  parameters, Hyphenated-Pascal-Case headers (and the Service SDK `X-CXT-RequestUUID` and `X-B3-*` headers), and
  snake_case or SCREAMING_SNAKE_CASE enum values. `M010` is no longer ignored by default.
* **Change**: `B004` checks the optional `info.x-api-dashboard-tags` instead of the top-level `tags`.
* **Fix**: `B014` no longer fails with a `ClassCastException` on OpenAPI 3.1 specs, and reads the types of OpenAPI 3.1
  schemas.
* If you redefine `ignoreRules` or `previewRules` in your project, your list replaces the default one: add the rules
  you want to keep ignored or in preview.

## 0.19.0
* **Feature**: Added support for OpenAPI 3.1.x specifications alongside existing 3.0.x support
  * Explicitly allows OpenAPI 3.1.0, 3.1.1, and 3.1.2 instead of regex-based matching
* **Feature**: Added AsyncAPI 3.0 and 3.1 support, see
  [boat-maven-plugin README](boat-maven-plugin/README.md#asyncapi-30-and-31).
  * New `boat:generate-spring-cloud-stream-embedded` goal (generator `boat-spring-cloud-stream`) generating Spring Cloud
    Stream handlers, functions and `StreamBridge` publishers. Whether an operation is produced or consumed follows its
    `action`; `inverseOperations` generates the other side of the same document.
  * `boat:generate` accepts AsyncAPI documents with any generator. Other generators generate the models of the message
    payloads and headers only, so OpenAPI and AsyncAPI documents that share schema files produce the same model classes.
  * JSON Schema payloads in draft-04, draft-06, draft-07, 2019-09 and 2020-12, inline or as Multi Format Schema
    Objects under `components/schemas`. Warnings name the schemas the `projectionOpenApiVersion` cannot express.
  * `boat:validate` validates AsyncAPI documents against the official AsyncAPI JSON Schema of their version, taken from
    the `@asyncapi/specs` WebJar at build time, plus reference checks, and
    `boat:bundle` bundles them into a single document with de-duplicated `components/schemas`; its
    `projectionOpenApiVersion` parameter matches the one of `boat:generate`.
  * `boat:lint`, `boat:doc` and `boat:diff` skip AsyncAPI documents found in directories; `boat:ship` ships them as is.
* **Fix**: Bundling OpenAPI 3.1 specs resolves external references under `allOf`, `anyOf`, `oneOf`, `items`, `not`,
  `if`/`then`/`else` and the other JSON Schema keywords, and in the discriminator mappings of nested schemas.
* **Fix**: `deduplicateSchemas` also rewrites discriminator mappings that pointed at a merged duplicate.
* Added Lombok to fix local build issues

## 0.18.6
 * * Java RestTemplate generator: added `useSingleRequestParameter` support to replace positional parameter lists with named `*Param` objects for multi-parameter operations,
     see [boat-maven-plugin README](boat-maven-plugin/README.md#single-request-parameter).

## 0.18.4
* **Breaking change**: `boat:bundle` and `boat:generate` (when `bundleSpecs` is enabled) now de-duplicate
  `components/schemas` entries that are structurally identical but were registered under different names
  (e.g. because the same model file was reachable both via its canonical component name and via a direct
  `$ref` to the file). Previously this produced two field-for-field identical models; now only one is kept
  and every `$ref` to the discarded duplicate is rewritten to the surviving one.
  * This can rename or remove generated types (Java, Angular/TypeScript, Swift, Android/Kotlin) for specs
    that were affected by the duplication - consumers depending on the previously duplicated type name will
    need to update their references.
  * Added a new `deduplicateSchemas` plugin parameter (default `true`) on `boat:bundle` and `boat:generate`
    to opt out and keep the previous (duplicated) behaviour while migrating.

## 0.18.3

## 0.18.2
* Spring generator: fixed `@ExampleObject` rendering in `api.mustache` by unwrapping escaped quotes in example payloads.
* Added `unwrapEscapedQuotes` lambda to `boat-spring` generator templates to prevent malformed annotation values (for example `value = "\"{...}"`).
* Added a regression test to verify generated Spring API interfaces include valid `@ExampleObject` annotation values and remain parseable Java code.

## 0.18.1
* Use Jackson3 imports in `BigDecimalCustomSerializer.class` when using `useJackson3` set to `true`

## 0.18.0
* openapi-generator `7.20.0` baseline (Spring Boot 4, Jackson 3)
* moved Java and JavaSpring templates to `7.20.0` adding remaing custom features
* removed custom `createApiComponent` in favor of the standard `generateClientAsBean` with default set to `true`
* removed custom `useLombokAnnotations` in favor of built-in `lombokAnnotation` template
* removed custom `useClassLevelBeanValidation` in favor of the standard `useSpringBuiltInValidation` property
* removed custom `useWithModifiers`, fluent setters already included in generated classes (property name methods)
* removed unused `useProtectedFields` property
* removed unused `useDefaultApiClient` property

## 0.17.75
* Fixed duplicate serialization of the discriminator property in Jackson-based Java models by removing allowGetters = true from the @JsonIgnoreProperties annotation.
* In Spring generator added support for type-level validation in collections via the `x-not-null` vendor extension to allow `@NotNull` annotations on generic type arguments.

## 0.17.74
* Swift5: Removed deprecated initializer from model objects. The initializer is now internal and only accessible through the Builder pattern, preventing breaking code from deprecation warnings.

## 0.17.73
Added code related to generate webhook endpoints with different goal
To add prehook and posthook request mappings for all the requests in spec yaml using webhooks.
Created a new Mojo, added codegen and related templates under boat-webhooks.

## 0.17.70
Fix: Examples of responses defined in components/responses were not inlined by the ExamplesProcessor. 

## 0.17.69
Update query parameter handling in Swift5 template (#1177)

## 0.17.68
0.17.67 release publishing failed, 0.17.68 is the public release.

## 0.17.67
Update swift5 template to add support for exploded GET parameters (Swift only).

## 0.17.66
* Add support params of openapi-generator `name-mappings` and `enum-name-mappings`.
Check `Property & Enum Name Mappings (new)` in [boat-maven-plugin](boat-maven-plugin/README.md)
* fixed release process

## 0.17.62
* Fixed reactive generation of code to not include extra Flux<> to return parameter
## 0.17.61
* Added new `excludes` parameter into `bundle` execution to exclude certain files (default: `**/lib/**`) to avoid generating externally downloaded spec files.
## 0.17.60
* Allow references to parent directory of the spec itself, to be able to refer to common examples in a common lib.
* Fix tests... petshop example moved.
## 0.17.59
* Fix bug where java-spring generator puts `@Valid` annoation on return type of Api methods, cause service to blame
  client for invalid generated response with a 400 status.
## 0.17.58

## 0.17.57

## 0.17.56
* Added new `flattenOutput` parameter into `bundle` execution to generate the bundled APIs directly into `output` directory, even though the respective `input` files are located within a subdirectory in the `input`.
## 0.17.55
* Enhanced `boat-swift5` generator to cater for nested freeformObjects. This issue was identified in `ContentServicesApi`
## 0.17.54 and later
Starting from 0.17.54 the release notes are available at https://github.com/Backbase/backbase-openapi-tools/releases
## 0.17.53
* Added 2 Lint rules `B007U` and `B009U` for Unified Backbase API specs:
  * `B007U` checks whether paths do not contain `client-api`, `service-api` and `integration-api` prefixes. Any prefix is not allowed for Unified Backbase API.
  * `B009U` checks whether paths do not contain any version number. Any version number is not allowed for Unified Backbase API.
* These rules are ignored by default, but if you redefine the list of ignored rules in your project, then you need to add these two rules to your list.
## 0.17.52
* Lint rule `B014` fix reference link to component examples
## 0.17.46
* boat-scaffold
  * Enhanced ISO8601 Date Formatting with Fractional Seconds Support for Swift template.
    * The `OpenISO8601DateFormatter` template now supports parsing and formatting ISO8601 dates with none, one, or multiple fractional seconds in Swift 5. This enhancement provides greater flexibility and precision when working with date and time values, accommodating various use cases that require different levels of fractional second accuracy.
## 0.17.36
* Lint rule `B014` doesn't throw a null exception when parsing a string array property in a schema.  
## 0.17.35
* ISSUE: #776 add new lint rule `B014` - to validate if examples contain all defined properties in the schema
* BOAT now supports multiple access control permissions within the tag `x-BbAccessControls` in the OpenAPI spec. 
It contains two parameters `description` which describes the relationship between the permissions and `permissions` 
which is an array of permissions with tags `resource`, `function` and `privilege`. 
* Improve generated client Class Name
* Fix Jakarta native client generation options
## 0.17.30
* Angular 17
## 0.17.29
* Fixed Spring deprecations
## 0.17.24
* boat-spring
  * Fix [Inconsistent @Component for RestTemplate](https://github.com/Backbase/backbase-openapi-tools/issues/661)
## 0.17.23
* *Boat Engine*
  * Added support for byte array examples
* *Boat Scaffold*
  * Removed tag import in order to allow BOAT objects to have the name 'tag'
## 0.17.22
* boat-maven-plugin
  * Issue 211: Fix typo in changelogRenderer parameter in DiffMojo.java (#652) @talbot
## 0.17.21
* boat-spring, boat-java
  * Issue 649: missing BigDecimalCustomSerializer.java (#650) @walaniam
* BOAT Android (#637) @charbelmkh
## 0.17.18
* boat-spring
  * Fix [Regression on putting valid annotation on FQCN,https://github.com/Backbase/backbase-openapi-tools/issues/619]
  * Fix [Broken pojo field validations, https://github.com/Backbase/backbase-openapi-tools/issues/633]
  * Fix Add `@NotNull` for required properties.
  * Fix initiation of `required` property that has `additionalProperties` (generated as Map) when using `containerDefaultToNull=true`
  * Fix [`createApiComponent` option in springtemplate generator is ignored](https://github.com/Backbase/backbase-openapi-tools/issues/630)
  * Fix https://github.com/Backbase/backbase-openapi-tools/issues/635
  * Fix [List of Maps of Strings generated code does not compile. ,https://github.com/Backbase/backbase-openapi-tools/issues/647]
## 0.17.16
* BOAT Angular Generator
  * added `@angular/common` as peer dependency in the generated package.json files
  * replace usages of `isListContainer` with `isArray` in api.service template
## 0.17.15
* boat-spring
  * fix: incorrectly used enum param on collection items (see `collectionDataTypeParam.mustache`)
## 0.17.14
* boat-spring
  * added validation constraints on primitive collection items types in request params (see `collectionDataTypeParam.mustache`)
  * added validation constraints on primitive map value types (see `mapDataType.mustache`) 
## 0.17.13
* boat-spring
  * Fix: generate validation constraints on primitive collection items types (updates in pojo.mustache and new collectionDataType.mustache)
## 0.17.12
* BoatJavaCodeGen, BoatSpringCodeGen
  * Fix: Always generate collection initializer when array is required in the schema (even if containerDefaultToNull=true)
  * Fix: [validated pojo referenced class causes invalid code to be generated](https://github.com/Backbase/backbase-openapi-tools/issues/615)
  * Fix: boat-java pojo template to support `useWithModifier` to generate `withSomething` methods; fixes referencing 'common' classes generated using boat-spring templates.
## 0.17.11
* BoatJavaCodeGen, BoatSpringCodeGen
  * Fix: always generate collection initializer when array is required in the schema (even if containerDefaultToNull=true)
## 0.17.10
* Boat maven plugin
  * Fix: When using Multipart, generate with `@RequestPart` instead of `@RequestParam`
## 0.17.9
* Boat Maven plugin
  * Fix: [containerDefaultToNull=true is not backward compatible](https://github.com/Backbase/backbase-openapi-tools/issues/604)
## 0.17.8
* Boat Spring generator
  * Fix: [Serialization / deserialization issues of JsonSubTypes due to incorrect usage of JsonIgnoreProperties](https://github.com/Backbase/backbase-openapi-tools/issues/601)
## 0.17.7
* Boat maven plugin
  * Fix: Added 'containerDefaultToNull' default option to the MOJO generator
## 0.17.6
* Boat engine
  * Fix: Processing of a single string type example on media-type.
## 0.17.4
* Boat Angular generator
  * New format for Angular mocks, which are now export an array with responses.
## 0.17.3
* Boat Angular generator
  * Map the `Set` type to `Array` by default to avoid breaking changes vs clients generated with 0.16.x. 
## 0.17.2
* Boat Angular generator
  * Remove leading comment from typescript files so that there are fewer differences between files when regenerating with a new spec version (info moved to README)
  * Remove licence field from package.json
## 0.17.1
* Boat Angular generator
  * Added artifact information to generated package.json
## 0.17.0
* General
  * Removed RAML Support
  * Removed custom JavaScript client
  * Update OpenAPI Tools to 6.2.1
* Boat Java Generator
  * Jakarta EE 9 compatibility
  * `spring-mvc` library is removed because it is not supported by OpenAPI Tools anymore
  * Use of `Set` for unique items is now enabled by default as OpenAPI Generator fixed their implementation
## 0.16.15
* Boat engine
  * Fix: Processing of a single string type example on media-type.
* Boat Angular generator
  * New format for Angular mocks, which are now export an array with responses.
## 0.16.13
* Boat Angular generator
  * `@angular/common` added as a peer dependency in the generated package.json files
## 0.16.12
* Boat Angular generator
  * Remove leading comment from typescript files so that there are fewer differences between files when regenerating with a new spec version (info moved to README)
  * Remove licence field from package.json
## 0.16.11
* Boat Angular generator
  * Set `removeComments: false` in generated tsconfig.json files to retain `/*#__PURE__*/` annotation in compiled JS.
## 0.16.10
* Boat Angular generator
  * Remove types from generated mock providers due to a TypeScript which prevents `/*#__PURE__*/` annotation from working
## 0.16.9
* Boat Angular generator
  * Use of `/*#__PURE__*/` for `createMocks` function call in templates to enable tree-shaking
## 0.16.6
* Boat Angular generator
  * Use `^` instead of `>=` for `devDependencies` in the generated project, so project will be built using correct target version of ng-packagr & the Angular CLI
  * Declare some extra `devDependencies` at explicit versions to fix `npm install` issues in the generated project when using `npm` v8
## 0.16.5
* Boat Angular generator
  * Allow any format for spec versions.
## 0.16.4
* Boat Angular generator
  * Add ability to bake the spec version used in the package.json file.
## 0.16.3
* *Maven Plugin*
  * Do not treat spaces as delimiters in configuration properties which take a comma-separated list of values.
    Fixes an issue that prevented the use of tag names containing spaces in the `apisToGenerate` property.
## 0.16.2
* Boat Angular generator
  * Specify minimum Angular-related package versions when Angular v13 is used
## 0.16.1
* Boat Java generator
  * Java 17 compatibility update
## 0.16.0
* Boat Angular generator
  * Use `>=` for main peer dependency to improve forward compatibility
## 0.15.8
* *Boat Scaffold*
  * Makes sure to not autogenerate examples from schema if examples are already present
## 0.15.6
* *Maven Plugin*
  * Add example of use the additional properties like createApiComponent
* *Boat Angular generator*
  * Generate the `ng-package.json` file for use with the `ng-package` CLI
## 0.15.5
* *Boat Lint*
 * Bumped version of Zally Linting Libraries that contain several vulnerability fixes
## 0.15.4
* *Boat Angular generator*
  * Enable partial Ivy compilation for libraries.
## 0.15.3
* *Boat Scaffold*
 * A fix for mapping of Map for query params (in client code). 
## 0.15.2
* *Maven Plugin*
  * Fixed handling of absolute file paths for linting OpenAPI specs
  * Changed boat-bay dateLibrary for upload spec .
## 0.15.1
* *Maven Plugin*
  * Made `boat:radio` goal properties w.r.t boat-bay server unique.
## 0.15.0
* *Maven Plugin*
  * Added new goal `boat:radio`; see the description in the [plugin **documentation**](boat-maven-plugin/README.md#boatradio).
## 0.14.12
* *Boat Scaffold*
  * References to /examples/foo now are also dereferenced
## 0.14.10
* *Boat Scaffold*
  * Makes sure to URLDecode paths while dereferencing examples
## 0.14.9
* *Boat Scaffold*
  * Resolve references to other path operations' examples

## 0.14.8
* *Boat Marina*
  * Removes flatObjects as they are no longer needed
  * response.message was wrongfully escaped, escaping in the docs template instead
  * We no longer need to generate model aliases in boat marina
## 0.14.7
* *Boat Marina*
  * Exports flatObjects as a model to prevent errors with references
## 0.14.6 
* *Maven Plugin*
  * Added `boat:ship` mojo to automagically zip specs found in `src/main/resources` and attach it to the project reactor so `mvn install` or `mvn deploy` will also include a zip archive of the project with with `api` classifier
  * Changed `boat:bundle`  `includes` parameter to an array of patterns to allow recursive patters to discover OpenAPIs 
* *Boat Scaffold*
  * Fixed bug in typescript generator where only one of the overloaded function signatures per deprecated endpoint was marked as deprecated.


## 0.14.5
* *Boat Marina*
  * Added `boat-markers` directory in target to keep track of successful and unsuccessful actions on OpenAPI specs

## 0.14.4

* *Boat Marina*
  * Added a now BOAT Scaffold template called Marina, as that is where the models hang out. The Boat Marina template outputs a single JSON file that is used to offer a rich user interface built from the specs including search, page per operation and many more features!

* *Maven Plugin*
    * The boat:doc goal now recursively search OpenAPI specs in a directory to generate docs for each found spec.  

## 0.14.3

* *Maven Plugin*
  * Added new goal `boat:transform`; see the description in the [plugin documentation](boat-maven-plugin/README.md#boattransform).

## 0.14.2
* *Angular Generator*
  * Added support for Angular version ranges in peer dependencies
  
## 0.14.1
* *Angular Generator*
  * Added support for Angular 11
  
## 0.14.0
* *Angular Generator*
  * Simplify Angular generator options by removing the unused ones (withInterfaces,providedInRoot)
  * fix Mock is not generated if Http status equals to 201 (SDK-2388)

## 0.13.0
* *Lint*
  * Added rules. 
    * Check plurals on paths resource names. 
    * Check prefix for paths should contain version.
  * Enabled rules.
    * Use Standard HTTP Status Codes.

## 0.12.0
* *General*
  * Improved code quality
  * Added more unit tests
  * Added more realistic example projects in boat-maven-plugin
  * Added help:describe support for boat-maven-plugin
  * Fixed building in Windows 
* *Boat Docs*
  * Render response examples from response instead of schema object
* *Lint*
  * Added additional rules. 
    * Check x-icon value in the info block.
    * Check info block description.
    * Check tags allowed.
    * Check info block title.
    * Check prefix for paths. i.e. "client-api", "service-api", "integration-api"
  * Ignore Zalando Ruleset by default in boat-maven-plugin
  
## 0.11.4
* *Java Templates*
  * Correct the import and use of @Qualifier in ApiClient template
  * Only change base type when date useSetForUniqueNames is set true
    
* *Boat Docs*
  * Handle examples for MediaTypes without Schemas (such as text/csv)
  
## 0.11.3

* *Angular Generator*
  * Apply the correct return type when multiple responses are present
  * Generate mocks for examples defined in dereferenced schemas
  
## 0.11.1

* *Java Generator - boat-spring library*
  * Fixed reactive spring templates
  * Avoid importing `HttpServletResponse` when using reactive
* *Angular Generator*
  * Handle empty bodies properly in Mock generation
  * Update foundation-ang to latest version

## 0.11.0

* *Maven Plugin*
   * Added `removeExtensions` mojo parameter to `boat:bundle` to filter out the given vendor extensions from bundle.
   * Added `includes` mojo parameter to `boat:bundle` as a glob pattern selecting the specification files (defaults to `*.yaml`).
   * Added `apisToGenerate` mojo parameter to `boat:generate`
   * Set the default of `httpUserAgent` to `${project.artifactId}-${project.version}`.

* *Java Generator - resttemplate library*
  * Added `useWithModifiers` option to use the `with` prefix for POJO modifiers (defaults to `false`).
  * added `useSetForUniqueItems` to map arrays containing `uniqueItems` to `Set` (defaults to `false`).
  * Added `useClassLevelBeanValidation` option (defaults to `false`).
  * Added `useJacksonConversion` to use Jackson for parameters conversion instead of `toString` (defaults to `false`).
  * Added `restTemplateBeanName` to qualify the autowired RestTemplate bean.

* *Angular Generator*
  * Added an Angular client generator for version 10 and up. 
    The generator template is inherited from the standard one at [openapi-generator.tech](https://openapi-generator.tech/), with the addition of mock responses and a several fixes, among which:
    * Handling of reserved typescript words
    * Added support for Typescript and Javascript for escaping of strings in generators
    * Escaping of model properties when not using `camelCase`
    * Support for multiple `MediaTypes`
  * To enable mocks generation, set the `withMocks` option to `true`  

## 0.10.0
* *Maven Plugin*
   * `boat:lint` mojo will generate an HTML report based on API Guidelines 
   * `boat:docs` mojo will generate HTML documentation from OpenAPI showing multiple examples and requests as well as Custom Annotations
* General Bug Fixes
* Linting Rule Engine extended with reserved word linting
* **NOTE**: The lint rules are still in development. The documentation is still in the works. 

## 0.9.0
* *Maven Plugin*
  * Added `version` parameter to `bundle` goal.
  * Added `bundleSpecs` parameter to `generate` goal to automatically bundle specs into single file
* Modernised BOAT Terminal
* Improved BOAT:Docs Templates
* Properly dereference examples

## 0.8.0
* Improved styling HTML docs
* preview BOAT:QUAY linting mojo for linting OpenAPI specs.
* Avoid circular references when derefenencing OpenAPI specs

## 0.7.0
* Render multiple requests and examples in boat-docs
* Created HTML templates for boat-docs
* Pretty Print JSON Examples
* Added boat:doc mojo for generating beautiful HTML2 docs

* * Spring Generator*
  * Restored `HttpServletRequest` parameter (regression).
* Added boat:yard to create static website based on a collection of specs

## 0.6.0
* simple fix to check for null value in openApi.getComponents().getSchemas()
* ability to resolve references like #/components/schemas/myObject/items or #/components/schemas/myObject/properties/embeddedObject
* simple fix to avoid npe in StaticHtml2Generation escaping response message.

## 0.5.0

* Add DereferenceComponentsPropertiesTransformer (that does a bit extra)
* Fix recursive referencing in UnAliasTransformer

## 0.4.0
* Added bundle skip
* Changed numbering scheme

## 0.3.0

* *Maven Plugin*
  * Added `bundle.skip` parameter to `bundle` goal (defaults to false).

* *HTML2 Generator*
  * Removes examples
  * Adds title of API to the left navigation
  * Removes unnecessary spaces in the docs
  * Fixes item focus on left navigation
  * Updates Json Schema Ref Parser library
  * Updates Json schema view library
  * Adds support for allOf with Json schema merge all of https://github.com/mokkabonna/json-schema-merge-allof
  * Fixes header x- params being escaped. eg X-Total-Count to XMinusTotalMunisCount
  * Fixes markdown in description not being escaped and breaking javascript.
  * Fixes missing references to extended simple types (set `unAlias` option to true).
  * Fixes missing references because confusion over whether to reference name or classname.
  * Moved the code generation into a separate module to be used by other BOAT components.
  * Cleaning up dependencies
  * Added boat:bundle mojo to bundle fragments into a single spec.
  * boat:bundle unaliases the spec. 

* *Spring Generator*
  * Added `useWithModifiers` to use the `with` prefix for POJO modifiers (defaults to `false`; for compatibility with the old RAML generator must be set to `true`).
  * Fixed x-abstract extension (not generated)
  * Reset the defaults of the options added in 0.2.7 to avoid breaking changes.
    - useLombokAnnotations: false
    - openApiNullable: true
    - useSetForUniqueItems: false

## 0.2.7

* *Spring Generator*
  * added in-container validation, e.g. `List<@Size(max = 36) String>` (see [JSR-380 - Container element constraints](https://beanvalidation.org/2.0/spec/#constraintdeclarationvalidationprocess-containerelementconstraints)).
  * added vendor extensions: `x-abstract`, `x-implements`.
  * added `useLombokAnnotations` option (defaults to `true`)
  * added `openApiNullable` option (taken from 5.0,  breaking change, defaults to `false`, set to `true` if not ready).
  * added `useSetForUniqueItems` to map arrays with `uniqueItems` to `Set` instead of `List` (breaking change, defaults to `true`, set to `false` if not ready).
  * added `additionalDependencies` to be used in `spring-boot/pom.mustache` template.
  * formatted method parameters.

* *Maven Plugin*
  * added `addTestCompileSourceRoot` which adds the output directory to the project as a test source root.
  * added `apiNameSuffix` to customise the name of the API interface.
  * corrected `generatorName` property to point to `openapi.generator.maven.plugin.generatorName`.
  * fixed the code generated for properties of type `Map` in model.
  * refactored `GenerateMojo` so `mvn boat:generate -Dcodegen.configHelp -Dopenapi.generator.maven.plugin.generatorName=spring` works correctly.
  * test the generated code in the integration test phase

## 0.2.6
* Ensure RAML traits that are converted to OAS extensions are all using lower case. 

## 0.2.5 
* Fixed a bug how duplicate names are generated if RAML source has duplicate names for references. The parent resource name is now prepended to the schema name without removing the last character of the parent resource name
* Fixed a bug when in RAML resources were inline references instead of global type references for Request Bodies causing Response Schemas being referenced as Request Bodies

## 0.2.4 - Breaking Change!
* **Changed how operationIds are generated**. The previous implementation ended up generating very long and confusing names. 
    The improved generator greatly improves the names of operationId when converting from RAML to OAS3
* Default version of OpenAPI is now **3.0.3**
* Generated STUBS and Clients must be refactored to use the new names! It should not affect the names of Schemas converted from RAML. 


## 0.2.3
* Use RAML Display Name as Summary on Http Operations when converting to OAS3
* Also include integration-spec and artifacts ending on specs as default for conversion using `export-dep`
* Fix HTML2 Titles

## 0.2.2
* Fixed enum conversion. Empty enums are now set to null again when converting from raml to OpenAPI
* Added more robust code gen mojos


## 0.2.1
* Improved Open API Diff
* Sonar Fixes 

## 0.2.0
* Created new Code Generation Mojos with opinionated settings for
** Java Client with Spring WebClient (Reactive)
** Java Server Stubs for WebFlux (Reactive)
** Java Client with Spring Rest Template (Non Reactive)
** Java Server Stubs for Spring Rest Controller (Non Reactive)
** Improved Java Client API's to better cope with reserved words
* Export Dependencies will now traverse through the artifact to find all raml specs
* Improved RAML 2 Open API conversion
* Upgraded OpenAPI Diff library to more current version
* Mojo's can now break the build by setting `continueOnError` to false

## 0.1.9
* Improved how services are named after base url conversion was introduced.

## 0.1.8
* Reversed normalization of schema names as that causes stack overflow errors. 
* Fixed Base URL Conversion from RAML to OpenAPI
* Specify schema type when adding additional properties in Maven plugin using `additionalPropertiesType` configuration option


## 0.1.7
* Added configurable flag to add HttpServletRequest parameters to codegen'd server stubs.
* Extract inline examples from the obtained OpenAPI spec and put them under '<output-dir>/examples/' as json files.
* Changed the normalization of Schema Names to ensure existing casing is not lost

## 0.1.6
* Added documentation on boat-maven-plugin
* Upgraded YAML Libraries to improve output of YAML files
* Use standardized swagger YAML output
* Added Bean Validator in Code Generator
* Changed Open API Loader to correctly resolve references from reading input location instead of string

## 0.1.5

* Upgraded openapi-generator to 4.3.0
* Fixed java doc in the Java templates to allow usage in Java 11 projects
* Rename variable name `accept` to `acceptMediaType` in Java templates to allow OpenAPI Specs with parameters called `accept`


## 0.1.4

* Fixed template for HTML2 generator
* Include conversion of api.raml files found in dependencies

## 0.1.3  

* Added Code Generator Mojo from on [openapi-generator.tech](https://openapi-generator.tech/) with custom templates for Java, JavaSpring and HTML2
* Renamed `export` to `export-dep` mojo for converting RAML specs to oas from dependencies
* Added `export` mojo for converting RAML specs from input file
* Added Normaliser transformer for transforming examples names to be used in Java code generation  as example names cannot have special characters.
* Improve Title and Descriptions of converted RAML specs
* Always wrap examples in example object
* Many code improvements to be not ashamed of Sonar Reports.  


# Build & Install

```shell script
mvn install
```

## Maven Plugin Usage

The following command will generate `index.html` file in the specified output folder that contains API endpoints description.  
 
```bash
mvn boat:generate@generate-docs
```

## Generate API interfaces

Configuration
```
<build>
  <plugins>
    <plugin>
      <groupId>com.backbase.oss</groupId>
      <artifactId>boat-maven-plugin</artifactId>
      <version>${boat-maven-plugin.version}</version>
      <executions>
        <execution>
          <id>generate-api-code</id>
          <goals>
            <goal>generate</goal>
          </goals>
          <phase>generate-sources</phase>
          <configuration>
            <inputSpec>${project.basedir}/src/main/resources/api.yaml</inputSpec>
            <output>${project.build.directory}/generated-sources/api</output>
            <generatorName>spring</generatorName>
            [...]
            <configOptions>
              <library>spring-boot</library>
              <apiPackage>com.example.my.service.api.interfaces</apiPackage>
              <modelPackage>com.example.my.service.models</modelPackage>
              <hideGenerationTimestamp>true</hideGenerationTimestamp>
              <dateLibrary>java8</dateLibrary>
              <interfaceOnly>true</interfaceOnly>
              <skipDefaultInterface>true</skipDefaultInterface>
              <useBeanValidation>true</useBeanValidation>
              <useTags>true</useTags>
              <java8>true</java8>
              <useOptional>false</useOptional>
              [...]
            </configOptions>
          </configuration>
        </execution>
      </executions>
    </plugin>
 </plugins>
</build>
```

A comprehensive list of the Configuration options can be found below.

| Option | Property | Description |
|--------|----------|-------------|
| `verbose` |  `openapi.generator.maven.plugin.verbose` | verbose mode (`false` by default)
| `inputSpec` |  `openapi.generator.maven.plugin.inputSpec` | OpenAPI Spec file path
| `language` |  `openapi.generator.maven.plugin.language` | target generation language (deprecated, replaced by `generatorName` as values here don't represent only 'language' any longer)
| `generatorName` |  `openapi.generator.maven.plugin.generatorName` | target generator name
| `output` |  `openapi.generator.maven.plugin.output` | target output path (default is `${project.build.directory}/generated-sources/openapi`. Can also be set globally through the `openapi.generator.maven.plugin.output` property)
| `gitHost` | `openapi.generator.maven.plugin.gitHost` | The git host, e.g. gitlab.com
| `gitUserId` |  `openapi.generator.maven.plugin.gitUserId` | sets git information of the project
| `gitRepoId` | `openapi.generator.maven.plugin.gitRepoId` | sets the repo ID (e.g. openapi-generator)
| `templateDirectory` |  `openapi.generator.maven.plugin.templateDirectory` | directory with mustache templates
| `templateResourcePath` |  `openapi.generator.maven.plugin.templateResourcePath` | directory with mustache templates via resource path. This option will overwrite any option defined in `templateDirectory`.
| `engine` | `openapi.generator.maven.plugin.engine` | The name of templating engine to use, "mustache" (default) or "handlebars" (beta)
| `auth` |  `openapi.generator.maven.plugin.auth` | adds authorization headers when fetching the OpenAPI definitions remotely. Pass in a URL-encoded string of `name:header` with a comma separating multiple values
| `configurationFile` |  `openapi.generator.maven.plugin.configurationFile` | Path to separate json configuration file. File content should be in a json format {"optionKey":"optionValue", "optionKey1":"optionValue1"...} Supported options can be different for each language. Run `config-help -g {generator name}` command for language specific config options
| `skipOverwrite` |  `openapi.generator.maven.plugin.skipOverwrite` | Specifies if the existing files should be overwritten during the generation. (`false` by default)
| `apiPackage` |  `openapi.generator.maven.plugin.apiPackage` | the package to use for generated api objects/classes
| `modelPackage` |  `openapi.generator.maven.plugin.modelPackage` | the package to use for generated model objects/classes
| `invokerPackage` |  `openapi.generator.maven.plugin.invokerPackage` | the package to use for the generated invoker objects
| `packageName` | `openapi.generator.maven.plugin.packageName` | the default package name to use for the generated objects
| `groupId` | `openapi.generator.maven.plugin.groupId`  | sets project information in generated pom.xml/build.gradle or other build script. Language-specific conversions occur in non-jvm generators
| `artifactId` |  `openapi.generator.maven.plugin.artifactId` | sets project information in generated pom.xml/build.gradle or other build script. Language-specific conversions occur in non-jvm generators
| `artifactVersion` |  `openapi.generator.maven.plugin.artifactVersion` | sets project information in generated pom.xml/build.gradle or other build script. Language-specific conversions occur in non-jvm generators
| `library` |  `openapi.generator.maven.plugin.library` | library template (sub-template)
| `modelNamePrefix` |  `openapi.generator.maven.plugin.modelNamePrefix` | Sets the prefix for model classes and enums
| `modelNameSuffix` |  `openapi.generator.maven.plugin.modelNameSuffix` | Sets the suffix for model classes and enums
| `ignoreFileOverride` |  `openapi.generator.maven.plugin.ignoreFileOverride` | specifies the full path to a `.openapi-generator-ignore` used for pattern based overrides of generated outputs
| `httpUserAgent` | `openapi.generator.maven.plugin.httpUserAgent` | Sets custom User-Agent header value
| `removeOperationIdPrefix` |  `openapi.generator.maven.plugin.removeOperationIdPrefix` | remove operationId prefix (e.g. user_getName => getName)
| `logToStderr` |  `openapi.generator.maven.plugin.logToStderr` | write all log messages (not just errors) to STDOUT
| `enablePostProcessFile` |  `openapi.generator.maven.plugin.` | enable file post-processing hook
| `skipValidateSpec` |  `openapi.generator.maven.plugin.skipValidateSpec` | Whether or not to skip validating the input spec prior to generation. By default, invalid specifications will result in an error.
| `strictSpec` |  `openapi.generator.maven.plugin.strictSpec` | Whether or not to treat an input document strictly against the spec. 'MUST' and 'SHALL' wording in OpenAPI spec is strictly adhered to. e.g. when false, no fixes will be applied to documents which pass validation but don't follow the spec.
| `generateAliasAsModel` |  `openapi.generator.maven.plugin.generateAliasAsModel` | generate alias (array, map) as model
| `configOptions` |  N/A | a **map** of language-specific parameters. To show a full list of generator-specified parameters (options), please use `configHelp` (explained below)
| `instantiationTypes` |  `openapi.generator.maven.plugin.instantiationTypes` | sets instantiation type mappings in the format of type=instantiatedType,type=instantiatedType. For example (in Java): `array=ArrayList,map=HashMap`. In other words array types will get instantiated as ArrayList in generated code. You can also have multiple occurrences of this option
| `importMappings` |  `openapi.generator.maven.plugin.importMappings` | specifies mappings between a given class and the import that should be used for that class in the format of type=import,type=import. You can also have multiple occurrences of this option
| `typeMappings` |  `openapi.generator.maven.plugin.typeMappings` | sets mappings between OpenAPI spec types and generated code types in the format of OpenAPIType=generatedType,OpenAPIType=generatedType. For example: `array=List,map=Map,string=String`. You can also have multiple occurrences of this option
| `languageSpecificPrimitives` |  `openapi.generator.maven.plugin.languageSpecificPrimitives` | specifies additional language specific primitive types in the format of type1,type2,type3,type3. For example: `String,boolean,Boolean,Double`. You can also have multiple occurrences of this option
| `additionalProperties` |  `openapi.generator.maven.plugin.additionalProperties` | sets additional properties that can be referenced by the mustache templates in the format of name=value,name=value. You can also have multiple occurrences of this option
| `serverVariableOverrides` | `openapi.generator.maven.plugin.serverVariableOverrides` | A map of server variable overrides for specs that support server URL templating
| `reservedWordsMappings` |  `openapi.generator.maven.plugin.reservedWordsMappings` | specifies how a reserved name should be escaped to. Otherwise, the default `_<name>` is used. For example `id=identifier`. You can also have multiple occurrences of this option
| `generateApis` |  `openapi.generator.maven.plugin.generateApis` | generate the apis (`true` by default). Specific apis may be defined as a CSV via `apisToGenerate`.
| `apisToGenerate` |  `openapi.generator.maven.plugin.apisToGenerate` | A comma separated list of apis to generate.  All apis is the default.
| `generateModels` |  `openapi.generator.maven.plugin.generateModels` | generate the models (`true` by default). Specific models may be defined as a CSV via `modelsToGenerate`.
| `modelsToGenerate` |  `openapi.generator.maven.plugin.modelsToGenerate` | A comma separated list of models to generate.  All models is the default.
| `generateSupportingFiles` |  `openapi.generator.maven.plugin.generateSupportingFiles` | generate the supporting files (`true` by default)
| `supportingFilesToGenerate` |  `openapi.generator.maven.plugin.supportingFilesToGenerate` | A comma separated list of supporting files to generate.  All files is the default.
| `generateModelTests` |  `openapi.generator.maven.plugin.generateModelTests` | generate the model tests (`true` by default. Only available if `generateModels` is `true`)
| `generateModelDocumentation` |  `openapi.generator.maven.plugin.generateModelDocumentation` | generate the model documentation (`true` by default. Only available if `generateModels` is `true`)
| `generateApiTests` |  `openapi.generator.maven.plugin.generateApiTests` | generate the api tests (`true` by default. Only available if `generateApis` is `true`)
| `generateApiDocumentation` |  `openapi.generator.maven.plugin.generateApiDocumentation` | generate the api documentation (`true` by default. Only available if `generateApis` is `true`)
| `withXml` |  `openapi.generator.maven.plugin.withXml` | enable XML annotations inside the generated models and API (only works with Java `language` and libraries that provide support for JSON and XML)
| `skip` |  `codegen.skip` | skip code generation (`false` by default. Can also be set globally through the `codegen.skip` property)
| `skipIfSpecIsUnchanged` |  `codegen.skipIfSpecIsUnchanged` | Skip the execution if the source file is older than the output folder (`false` by default. Can also be set globally through the `codegen.skipIfSpecIsUnchanged` property)
| `addCompileSourceRoot` |  `openapi.generator.maven.plugin.addCompileSourceRoot` | Add the output directory to the project as a source root, so that the generated java types are compiled and included in the project artifact (`true` by default). Mutually exclusive with `addTestCompileSourceRoot`.
| `addTestCompileSourceRoot` |  `openapi.generator.maven.plugin.addTestCompileSourceRoot` | Add the output directory to the project as a test source root, so that the generated java types are compiled only for the test classpath of the project (`false` by default). Mutually exclusive with `addCompileSourceRoot`.
| `environmentVariables` | N/A | A **map** of items conceptually similar to "environment variables" or "system properties". These are merged into a map of global settings available to all aspects of the generation flow. Use this map for any options documented elsewhere as `systemProperties`.
| `configHelp` |  `codegen.configHelp` | dumps the configuration help for the specified library (generates no sources)

For the `spring` generator, the additional configuration options are:

| Option | Description |
|--------|-------------|
| `sortParamsByRequiredFlag` | Sort method arguments to place required parameters before optional parameters. (Default: true) |
| `sortModelPropertiesByRequiredFlag` | Sort model properties to place required parameters before optional parameters. (Default: true) |
| `ensureUniqueParams` | Whether to ensure parameter names are unique in an operation (rename parameters that are not). (Default: true) |
| `allowUnicodeIdentifiers` | boolean, toggles whether unicode identifiers are allowed in names or not, default is false (Default: false) |
| `prependFormOrBodyParameters` | Add form or body parameters to the beginning of the parameter list. (Default: false) |
| `modelPackage` | package for generated models (Default: org.openapitools.model) |
| `apiPackage` | package for generated api classes (Default: org.openapitools.api) |
| `invokerPackage` | root package for generated code (Default: org.openapitools.api) |
| `groupId` | groupId in generated pom.xml (Default: org.openapitools) |
| `artifactId` | artifactId in generated pom.xml. This also becomes part of the generated library's filename (Default: openapi-spring) |
| `artifactVersion` | artifact version in generated pom.xml. This also becomes part of the generated library's filename (Default: 1.0.0) |
| `artifactUrl` | artifact URL in generated pom.xml (Default: https://github.com/openapitools/openapi-generator) |
| `artifactDescription` | artifact description in generated pom.xml (Default: OpenAPI Java) |
| `scmConnection` | SCM connection in generated pom.xml (Default: scm:git:git@github.com:openapitools/openapi-generator.git) |
| `scmDeveloperConnection` | SCM developer connection in generated pom.xml (Default: scm:git:git@github.com:openapitools/openapi-generator.git) |
| `scmUrl` | SCM URL in generated pom.xml (Default: https://github.com/openapitools/openapi-generator) |
| `developerName` | developer name in generated pom.xml (Default: OpenAPI-Generator Contributors) |
| `developerEmail` | developer email in generated pom.xml (Default: team@openapitools.org) |
| `developerOrganization` | developer organization in generated pom.xml (Default: OpenAPITools.org) |
| `developerOrganizationUrl` | developer organization URL in generated pom.xml (Default: http://openapitools.org) |
| `licenseName` | The name of the license (Default: Unlicense) |
| `licenseUrl` | The URL of the license (Default: http://unlicense.org) |
| `sourceFolder` | source folder for generated code (Default: src/main/java) |
| `serializableModel` | boolean - toggle "implements Serializable" for generated models (Default: false) |
| `bigDecimalAsString` | Treat BigDecimal values as Strings to avoid precision loss. (Default: false) |
| `fullJavaUtil` | whether to use fully qualified name for classes under java.util. This option only works for Java API client (Default: false) |
| `hideGenerationTimestamp` | Hides the generation timestamp when files are generated. (Default: false) |
| `withXml` | whether to include support for application/xml content type and include XML annotations in the model (works with libraries that provide support for JSON and XML) (Default: false) |
| `dateLibrary` | Option. Date library to use (Default: threetenbp)<br>joda - Joda (for legacy app only)<br>legacy - Legacy java.util.Date (if you really have a good reason not to use threetenbp<br>java8-localdatetime - Java 8 using LocalDateTime (for legacy app only)<br>java8 - Java 8 native JSR310 (preferred for jdk 1.8+) - note: this also sets "java8" to true<br>threetenbp - Backport of JSR310 (preferred for jdk < 1.8) |
| `java8` | Option. Use Java8 classes instead of third party equivalents (Default: false)<br>true - Use Java 8 classes such as Base64. Use java8 default interface when a responseWrapper is used<br>false - Various third party libraries as needed |
| `disableHtmlEscaping` | Disable HTML escaping of JSON strings when using gson (needed to avoid problems with byte[] fields) (Default: false) |
| `booleanGetterPrefix` | Set booleanGetterPrefix (Default: get) |
| `additionalModelTypeAnnotations` | Additional annotations for model type(class level annotations) |
| `parentGroupId` | parent groupId in generated pom N.B. parentGroupId, parentArtifactId and parentVersion must all be specified for any of them to take effect |
| `parentArtifactId` | parent artifactId in generated pom N.B. parentGroupId, parentArtifactId and parentVersion must all be specified for any of them to take effect |
| `parentVersion` | parent version in generated pom N.B. parentGroupId, parentArtifactId and parentVersion must all be specified for any of them to take effect |
| `snapshotVersion` | Uses a SNAPSHOT version. true - Use a SnapShot Versionfalse - Use a Release Version |
| `title` | server title name or client service name (Default: OpenAPI Spring) |
| `configPackage` | configuration package for generated code (Default: org.openapitools.configuration) |
| `basePackage` | base package (invokerPackage) for generated code (Default: org.openapitools) |
| `interfaceOnly` | Whether to generate only API interface stubs without the server files. (Default: false) |
| `delegatePattern` | Whether to generate the server files using the delegate pattern (Default: false) |
| `singleContentTypes` | Whether to select only one produces/consumes content-type by operation. (Default: false) |
| `skipDefaultInterface` | Whether to generate default implementations for java8 interfaces (Default: false) |
| `async` | use async Callable controllers (Default: false) |
| `reactive` | wrap responses in Mono/Flux Reactor types (spring-boot only) (Default: false) |
| `responseWrapper` | wrap the responses in given type (Future, Callable, CompletableFuture,ListenableFuture, DeferredResult, HystrixCommand, RxObservable, RxSingle or fully qualified type) |
| `virtualService` | Generates the virtual service. For more details refer - https://github.com/elan-venture/virtualan/wiki (Default: false) |
| `useTags` | use tags for creating interface and controller classnames (Default: false) |
| `useBeanValidation` | Use BeanValidation API annotations (Default: true) |
| `performBeanValidation` | Use Bean Validation Impl. to perform BeanValidation (Default: false) |
| `useLombokAnnotations` | Use Lombok annotations to generate properties accessors and `hashCode`/`equals` methods (Default: false) |
| `addServletRequest` | Adds ServletRequest objects to API method definitions (Default: false) |
| `addBindingResult` | Adds BindingResult to Api method definitions' request bodies if UseBeanValidation true, for this to be effective you must configure UseBeanValidation, this is not done automatically (Default: false)|
| `implicitHeaders` | Skip header parameters in the generated API methods using @ApiImplicitParams annotation. (Default: false) |
| `swaggerDocketConfig` | Generate Spring OpenAPI Docket configuration class. (Default: false) |
| `apiFirst` | Generate the API from the OAI spec at server compile time (API first approach) (Default: false) |
| `useOptional` | Use Optional container for optional parameters (Default: false) |
| `hateoas` | Use Spring HATEOAS library to allow adding HATEOAS links (Default: false) |
| `returnSuccessCode` | Generated server returns 2xx code (Default: false) |
| `unhandledException` | Declare operation methods to throw a generic exception and allow unhandled exceptions (useful for Spring `@ControllerAdvice` directives). (Default: false) |
| `library` | library template (sub-template) (Default: spring-boot)<br>spring-boot - Spring-boot Server application using the SpringFox integration.<br>spring-mvc - Spring-MVC Server application using the SpringFox integration.<br>spring-cloud - Spring-Cloud-Feign client with Spring-Boot auto-configured settings.|
