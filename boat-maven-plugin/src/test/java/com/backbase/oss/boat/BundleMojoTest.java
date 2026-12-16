package com.backbase.oss.boat;

import com.backbase.oss.boat.loader.OpenAPILoader;
import com.backbase.oss.boat.loader.OpenAPILoaderException;
import com.backbase.oss.boat.serializer.SerializerUtils;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.info.Info;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

import lombok.SneakyThrows;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class BundleMojoTest {

    @Test
    void testRebundlingReplacesTheEntireOutput(@TempDir Path directory)
        throws IOException, MojoExecutionException, MojoFailureException, OpenAPILoaderException {
        Path input = directory.resolve("petstore.yaml");
        Path output = directory.resolve("bundle.yaml");
        try (var fixture = getClass().getResourceAsStream("/oas-examples/petstore.yaml")) {
            Files.copy(fixture, input);
        }

        BundleMojo mojo = new BundleMojo();
        mojo.setInput(input.toFile());
        mojo.setOutput(output.toFile());
        mojo.execute();
        long originalSize = Files.size(output);

        OpenAPI updated = OpenAPILoader.load(input.toFile());
        updated.getPaths().remove("/pets/{petId}");
        Files.writeString(input, SerializerUtils.toYamlString(updated));
        mojo.execute();

        Path freshOutput = directory.resolve("fresh-bundle.yaml");
        mojo.setOutput(freshOutput.toFile());
        mojo.execute();

        assertTrue(Files.size(freshOutput) < originalSize);
        assertArrayEquals(Files.readAllBytes(freshOutput), Files.readAllBytes(output));
    }

    @Test
    @SneakyThrows
    void
    testInputDirectoryAndOutputFile() {
        BundleMojo mojo = new BundleMojo();
        mojo.setInput(new File("."));
        mojo.setOutput(new File("target/testInputDirectoryAndOutputFile.yaml"));

        assertThrows(MojoExecutionException.class, mojo::execute);
    }

    @Test
    @SneakyThrows
    void testSkip() {
        BundleMojo mojo = new BundleMojo();
        mojo.setSkip(true);
        mojo.setInput(new File("target/testInputDirectoryAndOutputFile.yaml"));

        try {
            mojo.execute();
        } catch (MojoExecutionException e) {
            fail("Expecting skip execution but fails on input file not found.");
        }
    }

    @Test
    @SneakyThrows
    void testBundleFolder() {
        var outputFolder = "target/test-bundle-folder";

        BundleMojo mojo = new BundleMojo();

        mojo.setInput(new File(getClass().getResource("/bundler/folder").getFile()));
        mojo.setOutput(new File(outputFolder));
        mojo.setIncludes(new String[]{"*-api-v*.yaml"});
        mojo.setVersionFileName(true);
        mojo.execute();

        assertTrue(new File(outputFolder, "one-client-api-v1.3.5.yaml").exists());
        assertTrue(new File(outputFolder, "one-client-api-v2.0.0.yaml").exists());
        assertTrue(new File(outputFolder, "another-client-api-v1.7.9.yaml").exists());
        assertFalse(new File(outputFolder, "test-client-api-v1.1.1.yaml").exists());
    }

    @Test
    @SneakyThrows
    void testBundleFolder_whenExcludesExists() {
        var outputFolder = "target/test-bundle-bundler";

        BundleMojo mojo = new BundleMojo();

        mojo.setInput(new File(getClass().getResource("/bundler").getFile()));
        mojo.setOutput(new File(outputFolder));
        mojo.setIncludes(new String[]{"**/*-api-v*.yaml"});
        mojo.setExcludes(new String[]{"**/folder/**"});
        mojo.setVersionFileName(true);
        mojo.setFlattenOutput(true);
        mojo.execute();

        assertFalse(new File(outputFolder, "one-client-api-v1.3.5.yaml").exists());
        assertFalse(new File(outputFolder, "one-client-api-v2.0.0.yaml").exists());
        assertFalse(new File(outputFolder, "another-client-api-v1.7.9.yaml").exists());
        assertTrue(new File(outputFolder, "test-client-api-v1.1.1.yaml").exists());
    }

    @Test
    @SneakyThrows
    void testBundleFolder_whenNotToBeFlattened_inSubDirStructure() {
        var outputFolder = "target/test-bundle-folder-with-subdir";

        BundleMojo mojo = new BundleMojo();

        mojo.setInput(new File(getClass().getResource("/bundler").getFile()));
        mojo.setOutput(new File(outputFolder));
        mojo.setIncludes(new String[]{"**/*api-v*.yaml"}); // Includes sub-directories by '**/'
        mojo.setVersionFileName(true);
        mojo.setFlattenOutput(false);

        mojo.execute();

        assertTrue(new File(outputFolder, "/folder/one-client-api-v1.3.5.yaml").exists());
        assertTrue(new File(outputFolder, "/folder/one-client-api-v2.0.0.yaml").exists());
        assertTrue(new File(outputFolder, "/folder/another-client-api-v1.7.9.yaml").exists());
    }

    @Test
    @SneakyThrows
    void testBundleFolder_whenToBeFlattened_inSubDirStructure() {
        var outputFolder = "target/test-bundle-folder-flattened";

        BundleMojo mojo = new BundleMojo();

        mojo.setInput(new File(getClass().getResource("/bundler").getFile()));
        mojo.setOutput(new File(outputFolder));
        mojo.setIncludes(new String[]{"**/*api-v*.yaml"}); // Includes sub-directories by '**/'
        mojo.setVersionFileName(true);
        mojo.setFlattenOutput(true);

        mojo.execute();

        assertTrue(new File(outputFolder, "one-client-api-v1.3.5.yaml").exists());
        assertTrue(new File(outputFolder, "one-client-api-v2.0.0.yaml").exists());
        assertTrue(new File(outputFolder, "another-client-api-v1.7.9.yaml").exists());
    }

    @Test
    @SneakyThrows
    void testVersionFileName() {
        BundleMojo mojo = new BundleMojo();

        assertEquals(
            "payment-order-client-api-v2.0.0.yaml",
            mojo.versionFileName("payment-order-client-api-v2.yaml", createOpenApiWithVersion("2.0.0")));
    }

    @Test
    @SneakyThrows
    void testNoInfoInApi() {
        BundleMojo mojo = new BundleMojo();

        assertThrows(MojoExecutionException.class, () ->
            mojo.versionFileName("payment-order-client-api-v2.yaml", new OpenAPI()));
    }

    @Test
    @SneakyThrows
    void testNoVersionInfoInApi() {
        BundleMojo mojo = new BundleMojo();

        assertThrows(MojoExecutionException.class, () ->
            mojo.versionFileName("payment-order-client-api-v2.yaml", createOpenApiWithVersion(null)));
    }

    @Test
    void testSetVersionAttribute() throws MojoFailureException, MojoExecutionException, IOException {
        File output = getFile("/readWriteFiles/output.yaml");
        BundleMojo mojo = new BundleMojo();
        mojo.setVersion("3.0.0");
        mojo.setInput(getFile("/bundler/folder/another-client-api-v1.yaml"));
        mojo.setOutput(output);
        mojo.execute();

        String outputApi = String.join( " ", Files.readAllLines(Paths.get(output.getPath())));
        assertTrue(outputApi.contains("version: 3.0.0"));
    }

    @Test
    @SneakyThrows
    void testBundleFolder_deduplicatesSchemasByDefault() {
        File output = new File("target/test-bundle-duplicate-schema-dedup.yaml");

        BundleMojo mojo = new BundleMojo();
        mojo.setInput(getFile("/bundler/duplicate-schema/api.yaml"));
        mojo.setOutput(output);
        // deduplicateSchemas is left unset, exercising the default (true).
        mojo.execute();

        OpenAPI bundled = OpenAPILoader.load(output);
        Set<String> schemaNames = bundled.getComponents().getSchemas().keySet();

        assertEquals(1, schemaNames.size(), "The duplicate schema should have been merged away.");
        assertTrue(schemaNames.contains("CurrencyExchangeArrangement"),
            "The properly named (PascalCase) schema should be kept as the canonical one.");

        String responseRef = bundled.getPaths().get("/currency-exchange-arrangements").getGet()
            .getResponses().get("200").getContent().get("application/json").getSchema().get$ref();
        assertEquals("#/components/schemas/CurrencyExchangeArrangement", responseRef,
            "The response schema $ref should be rewritten to point at the canonical schema.");
    }

    @Test
    @SneakyThrows
    void testBundleFolder_keepsDuplicateSchemasWhenOptedOut() {
        File output = new File("target/test-bundle-duplicate-schema-no-dedup.yaml");

        BundleMojo mojo = new BundleMojo();
        mojo.setInput(getFile("/bundler/duplicate-schema/api.yaml"));
        mojo.setOutput(output);
        mojo.setDeduplicateSchemas(false);
        mojo.execute();

        OpenAPI bundled = OpenAPILoader.load(output);
        Set<String> schemaNames = bundled.getComponents().getSchemas().keySet();

        assertEquals(2, schemaNames.size(),
            "With deduplication opted out, both the canonical and the synthesized duplicate should remain.");
        assertTrue(schemaNames.contains("CurrencyExchangeArrangement"));
    }

    /**
     * Guards the plugin classpath: a swagger-parser-v3 older than the swagger-models it runs with writes
     * {@code default: null} on every schema, which code generators reject on non-nullable schemas.
     */
    @Test
    @SneakyThrows
    void testBundleDoesNotAddNullDefaultsOrValues() {
        File output = new File("target/test-bundle-null-defaults.yaml");
        Files.deleteIfExists(output.toPath());

        BundleMojo mojo = new BundleMojo();
        mojo.setInput(getFile("/bundler/null-defaults/api.yaml"));
        mojo.setOutput(output);
        mojo.execute();

        String bundled = new String(Files.readAllBytes(output.toPath()), StandardCharsets.UTF_8);

        assertFalse(bundled.contains("default: null"), "Schemas without a default must not get default: null.");
        assertFalse(bundled.contains("value: null"), "An example $ref must not get value: null next to it.");
        assertTrue(bundled.contains("#/components/examples/"), "The example must still be referenced.");
    }

    /**
     * A root component key that does not match the external file name, with a nested file pointing back at that
     * key, must still bundle. swagger-parser 2.1.48 looks the schema up by file basename instead
     * (swagger-parser#2399).
     */
    @Test
    @SneakyThrows
    void testBundleResolvesComponentKeyThatDiffersFromFileName() {
        File output = new File("target/test-bundle-component-key.yaml");
        Files.deleteIfExists(output.toPath());

        BundleMojo mojo = new BundleMojo();
        mojo.setInput(getFile("/bundler/component-key/api.yaml"));
        mojo.setOutput(output);
        mojo.execute();

        OpenAPI bundled = OpenAPILoader.load(output);
        Set<String> schemaNames = bundled.getComponents().getSchemas().keySet();

        assertTrue(schemaNames.contains("PhoneNumberType"),
            "The declared component key must be resolved, not the file basename phone-number-type.");
        String yaml = new String(Files.readAllBytes(output.toPath()), StandardCharsets.UTF_8);
        assertTrue(yaml.contains("Day"), "The external enum must be part of the bundle.");
    }

    @Test
    @SneakyThrows
    void testInvalidVersionInApi() {
        BundleMojo mojo = new BundleMojo();

        OpenAPI openAPI = new OpenAPI();
        openAPI.setInfo(new Info());
        assertThrowsMojoExecutionExceptionWithMessage(
            () -> mojo.versionFileName("payment-order-client-api-v2.yaml", createOpenApiWithVersion("3.0.0")),
            "Invalid version 3.0.0 in file payment-order-client-api-v2.yaml");
        assertThrowsMojoExecutionExceptionWithMessage(
            () -> mojo.versionFileName("payment-order-client-api-v2.yaml", createOpenApiWithVersion("v2.0")),
            "Version should be semver (or at least have a recognisable major version), but found 'v2.0'");
        assertThrowsMojoExecutionExceptionWithMessage(
            ()  -> mojo.versionFileName("payment-order-client-api-v2.yaml", createOpenApiWithVersion("2dada")),
            "Version should be semver (or at least have a recognisable major version), but found '2dada'");

    }

    @ParameterizedTest
    @ValueSource(strings = { "outputFile.yaml", "/client-api/v1/outputFile.yaml"})
    void testOutputFileName_DefaultBehaviour(String outputFileName) {
        BundleMojo mojo = new BundleMojo();

        var actual = mojo.normalizeOutputFileName(outputFileName);

        assertEquals(outputFileName, actual);
    }

    @Test
    void testOutputFileName_WhenToBeFlattened_SimpleStructure() {
        BundleMojo mojo = new BundleMojo();
        mojo.setFlattenOutput(true);

        var fileName = "outputFile.yaml";

        var expected = fileName;
        var actual = mojo.normalizeOutputFileName(fileName);

        assertEquals(expected, actual);
    }

    @Test
    void testOutputFileName_WhenToBeFlattened_NestedStructure() {
        BundleMojo mojo = new BundleMojo();
        mojo.setFlattenOutput(true);

        var fileName = "/client-api/v1/outputFile.yaml";

        var expected = "outputFile.yaml";
        var actual = mojo.normalizeOutputFileName(fileName);

        assertEquals(expected, actual);
    }

    private void assertThrowsMojoExecutionExceptionWithMessage(Executable executable, String message) {
        MojoExecutionException thrown = assertThrows(MojoExecutionException.class, executable);
        assertTrue(thrown.getMessage().startsWith(message), "Expected message '" + message + "' but got '"
            + thrown.getMessage() + "'");
    }

    private OpenAPI createOpenApiWithVersion(String version) {
        OpenAPI openAPI = new OpenAPI();
        openAPI.setInfo(new Info());
        openAPI.getInfo().setVersion(version);
        return openAPI;
    }
    protected File getFile(String name) {
        URL resource = getClass().getResource(name);
        assert resource != null;
        return new File(resource.getFile());
    }

    /**
     * End-to-end guard for OpenAPI 3.1 support: bundling used to write the document back out through the
     * 3.0 serializer, producing a file that still declared {@code openapi: 3.1.0} while {@code webhooks} and
     * every 3.1-only schema keyword had been silently stripped.
     */
    @Test
    @SneakyThrows
    void testBundleOpenApi31() {
        File output = new File("target/test-bundle-openapi-3-1.yaml");
        Files.deleteIfExists(output.toPath());

        BundleMojo mojo = new BundleMojo();
        mojo.setInput(new File(getClass().getResource("/oas-examples/petstore-3.1.yaml").getFile()));
        mojo.setOutput(output);
        mojo.execute();

        assertTrue(output.exists());
        String bundled = new String(Files.readAllBytes(output.toPath()), StandardCharsets.UTF_8);

        assertTrue(bundled.contains("openapi: 3.1.0"), "The spec version must be preserved.");
        assertTrue(bundled.contains("webhooks:"), "3.1 webhooks must survive bundling.");
        assertTrue(bundled.contains("petAdded:"));
        assertTrue(bundled.contains("const: pet"), "3.1 const must survive bundling.");
        assertTrue(bundled.contains("exclusiveMinimum: 0"), "3.1 numeric exclusiveMinimum must survive bundling.");
        assertTrue(bundled.contains("- \"null\""), "3.1 type arrays must survive bundling.");
        assertFalse(bundled.contains("nickname: {}"), "3.1 schemas must not be flattened by the 3.0 mapper.");

        // and the bundled result must still be loadable as 3.1
        OpenAPI reloaded = OpenAPILoader.load(output);
        assertEquals(SpecVersion.V31, reloaded.getSpecVersion());
    }
}
