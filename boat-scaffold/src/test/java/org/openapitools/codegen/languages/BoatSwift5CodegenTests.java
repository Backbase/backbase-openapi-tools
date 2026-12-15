package org.openapitools.codegen.languages;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;

import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;

import io.swagger.v3.parser.util.SchemaTypeUtil;
import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.parser.core.models.ParseOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.CodegenModel;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.CodegenProperty;
import org.openapitools.codegen.model.ModelMap;
import org.openapitools.codegen.model.ModelsMap;

import java.io.File;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;


public class BoatSwift5CodegenTests {
    BoatSwift5Codegen boatSwift5CodeGen = new BoatSwift5Codegen();


    @Test
    void testGeneratorName() {
        assertEquals(boatSwift5CodeGen.getName(), "boat-swift5");
    }
    @Test
    void testGetHelpMessage() {
        assertEquals(boatSwift5CodeGen.getHelp(), "Generates a BOAT Swift 5.x client library.");
    }

    @Test
    void testProcessOptsSetDBSDataProvider() {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingAPI");
        boatSwift5CodeGen.setLibrary(BoatSwift5Codegen.LIBRARY_DBS);
        boatSwift5CodeGen.processOpts();
        boatSwift5CodeGen.postProcess();
        assertEquals(BoatSwift5Codegen.LIBRARY_DBS, boatSwift5CodeGen.getLibrary());
    }

    @ParameterizedTest
    @ValueSource(strings = {BoatSwift5Codegen.DEPENDENCY_MANAGEMENT_PODFILE, "PODFILE", "podFile", "podfile", "podfilE"})
    void testSetDependenciesDoesNotConsiderCase(String arg) {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingAPI");
        boatSwift5CodeGen.additionalProperties().put(BoatSwift5Codegen.DEPENDENCY_MANAGEMENT, arg);
        boatSwift5CodeGen.processOpts();

        final String[]  dependenciesAs = (String[]) boatSwift5CodeGen.additionalProperties().get(BoatSwift5Codegen.DEPENDENCY_MANAGEMENT);
        assertEquals(BoatSwift5Codegen.DEPENDENCY_MANAGEMENT_PODFILE, dependenciesAs[0]);
    }

    @Test
    void testWhenDependenciesAsIsNotSetShouldBeEmpty() {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingAPI");
        boatSwift5CodeGen.processOpts();
        final String[] dependenciesAs = (String[]) boatSwift5CodeGen.additionalProperties().get(BoatSwift5Codegen.DEPENDENCY_MANAGEMENT);
        assertEquals(0,dependenciesAs.length);
    }

    @Test
    void testGetTypeDeclaration() {

        final ArraySchema childSchema = new ArraySchema().items(new StringSchema());

        assertEquals(boatSwift5CodeGen.getTypeDeclaration(childSchema),"[String]");
    }

    @Test
    void testGetTypeDeclarationForOpenApi31ArraySchema() {
        // OpenAPI 3.1 specs are parsed into JsonSchema instances, not ArraySchema
        final Schema<?> childSchema = new JsonSchema().types(Set.of("array")).items(new JsonSchema().types(Set.of("string")));

        assertEquals("[String]", boatSwift5CodeGen.getTypeDeclaration(childSchema));
    }

    @Test
    void testGenerateFromOpenApi31SpecWithArrays() {
        File input = new File("src/test/resources/boat-swift5/openapi-3.1-arrays.yaml");
        BoatSwift5Codegen codegen = new BoatSwift5Codegen();
        codegen.additionalProperties().put("projectName", "DocumentsAPI");
        codegen.setOutputDir("target/boat-swift5-openapi-31");
        codegen.setInputSpec(input.getAbsolutePath());

        OpenAPI openApi = new OpenAPIParser().readLocation(input.getAbsolutePath(), null, new ParseOptions()).getOpenAPI();
        ClientOptInput clientOptInput = new ClientOptInput().config(codegen).openAPI(openApi);

        List<File> files = assertDoesNotThrow(() -> new DefaultGenerator().opts(clientOptInput).generate());
        assertTrue(files.stream().anyMatch(f -> f.getName().equals("Document.swift")));
    }

    @Test
    void testGenerateFromOpenApi31RichTextContentSpec() {
        File input = new File("src/test/resources/boat-swift5/openapi-3.1-help-guides.yaml");
        BoatSwift5Codegen codegen = new BoatSwift5Codegen();
        codegen.additionalProperties().put("projectName", "HelpGuidesAPI");
        codegen.setOutputDir("target/boat-swift5-openapi-31-help-guides");
        codegen.setInputSpec(input.getAbsolutePath());

        OpenAPI openApi = new OpenAPIParser().readLocation(input.getAbsolutePath(), null, new ParseOptions()).getOpenAPI();
        ClientOptInput clientOptInput = new ClientOptInput().config(codegen).openAPI(openApi);

        List<File> files = assertDoesNotThrow(() -> new DefaultGenerator().opts(clientOptInput).generate());
        assertTrue(files.stream().anyMatch(f -> f.getName().equals("Guide.swift")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"3.0", "3.1"})
    void testGenerateTypedStringMaps(String version) throws Exception {
        File input = new File("src/test/resources/boat-swift5/openapi-" + version + "-string-maps.yaml");
        BoatSwift5Codegen codegen = new BoatSwift5Codegen();
        codegen.additionalProperties().put("projectName", "TypedMapsAPI");
        codegen.setOutputDir("target/boat-swift5-string-maps-" + version);
        codegen.setInputSpec(input.getAbsolutePath());

        OpenAPI openApi = new OpenAPIParser().readLocation(input.getAbsolutePath(), null, new ParseOptions()).getOpenAPI();
        ClientOptInput clientOptInput = new ClientOptInput().config(codegen).openAPI(openApi);

        List<File> files = new DefaultGenerator().opts(clientOptInput).generate();
        File errorItem = files.stream().filter(f -> f.getName().equals("ErrorItem.swift")).findFirst().orElseThrow();
        String swift = java.nio.file.Files.readString(errorItem.toPath());

        // typed maps must be decoded with their own value type, not through AnyCodable
        assertTrue(swift.contains("public var context: [String: String]?"), swift);
        assertTrue(swift.contains("context = try container.decodeIfPresent([String: String].self, forKey: \"context\")"), swift);
        assertTrue(swift.contains("requiredContext = try container.decode([String: String].self, forKey: \"requiredContext\")"), swift);
        assertTrue(swift.contains("counts = try container.decodeIfPresent([String: Int].self, forKey: \"counts\")"), swift);
        // a free-form map still goes through AnyCodable
        assertTrue(swift.contains("freeForm = (try container.decodeIfPresent([String:AnyCodable].self, forKey: \"freeForm\"))?.mapValues { $0.value }"), swift);
    }

    @Test
    void testGenerateTypedStringMapsFromExternalFilesForOpenApi31() throws Exception {
        // typed string maps referenced through a component alias to an external file, and declared
        // inline with a title inside titled array items of an external error schema
        File input = new File("src/test/resources/boat-swift5/openapi-3.1-external-string-maps/openapi.yaml");
        BoatSwift5Codegen codegen = new BoatSwift5Codegen();
        codegen.additionalProperties().put("projectName", "NotesAPI");
        codegen.setOutputDir("target/boat-swift5-external-string-maps");
        codegen.setInputSpec(input.getAbsolutePath());

        ParseOptions parseOptions = new ParseOptions();
        parseOptions.setResolve(true);
        OpenAPI openApi = new OpenAPIParser().readLocation(input.getAbsolutePath(), null, parseOptions).getOpenAPI();
        ClientOptInput clientOptInput = new ClientOptInput().config(codegen).openAPI(openApi);

        List<File> files = new DefaultGenerator().opts(clientOptInput).generate();
        String note = readGenerated(files, "Note.swift");
        String violation = readGenerated(files, "Violation.swift");

        assertTrue(note.contains("public var labels: [String: String]?"), note);
        assertTrue(note.contains("labels = try container.decodeIfPresent([String: String].self, forKey: \"labels\")"), note);
        assertTrue(violation.contains("public var params: [String: String]?"), violation);
        assertTrue(violation.contains("params = try container.decodeIfPresent([String: String].self, forKey: \"params\")"), violation);
    }

    private static String readGenerated(List<File> files, String name) throws Exception {
        File file = files.stream().filter(f -> f.getName().equals(name)).findFirst()
            .orElseThrow(() -> new AssertionError(name + " not generated"));
        return java.nio.file.Files.readString(file.toPath());
    }
    @Test
    void testCapitalizedReservedWord() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("AS", null), "_as");
    }

    @Test
    void testReservedWord() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("Public", null), "_public");
    }

    @Test
    void shouldNotBreakNonReservedWord() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("Error", null), "error");
    }

    @Test
    void shouldNotBreakCorrectName() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("EntryName", null), "entryName");
    }

    @Test
    void testSingleWordAllCaps() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("VALUE", null), "value");
    }

    @Test
    void testSingleWordLowercase() throws Exception {
       assertEquals(boatSwift5CodeGen.toEnumVarName("value", null), "value");
    }

    @Test
    void testCapitalsWithUnderscore() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("ENTRY_NAME", null), "entryName");
    }

    @Test
    void testCapitalsWithDash() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("ENTRY-NAME", null), "entryName");
    }

    @Test
    void testCapitalsWithSpace() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("ENTRY NAME", null), "entryName");
    }

    @Test
    void testLowercaseWithUnderscore() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("entry_name", null), "entryName");
    }

    @Test
    void testStartingWithNumber() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("123EntryName", null), "_123entryName");
        assertEquals(boatSwift5CodeGen.toEnumVarName("123Entry_name", null), "_123entryName");
        assertEquals(boatSwift5CodeGen.toEnumVarName("123EntryName123", null), "_123entryName123");
    }

    @Test
    void testSpecialCharacters() throws Exception {
        assertEquals(boatSwift5CodeGen.toEnumVarName("1:1", null), "_1Colon1");
        assertEquals(boatSwift5CodeGen.toEnumVarName("1:One", null), "_1ColonOne");
        assertEquals(boatSwift5CodeGen.toEnumVarName("Apple&Swift", null), "appleAmpersandSwift");
        assertEquals(boatSwift5CodeGen.toEnumVarName("$", null), "dollar");
        assertEquals(boatSwift5CodeGen.toEnumVarName("+1", null), "plus1");
        assertEquals(boatSwift5CodeGen.toEnumVarName(">=", null), "greaterThanOrEqualTo");
    }

    @Test
    void prefixExceptionTest() {

        boatSwift5CodeGen.setModelNamePrefix("API");

        final String result = boatSwift5CodeGen.toModelName("AnyCodable");
        assertEquals(result, "AnyCodable");
    }

    @Test
    void suffixExceptionTest() {

        boatSwift5CodeGen.setModelNameSuffix("API");

        final String result = boatSwift5CodeGen.toModelName("AnyCodable");
        assertEquals(result, "AnyCodable");
    }

    @Test
    void prefixTest() {
        boatSwift5CodeGen.setModelNamePrefix("API");
        final String result = boatSwift5CodeGen.toModelName("MyType");
        assertEquals(result, "APIMyType");
    }

    @Test
    void suffixTest() {
        boatSwift5CodeGen.setModelNameSuffix("API");
        final String result = boatSwift5CodeGen.toModelName("MyType");
        assertEquals(result, "MyTypeAPI");
    }

    @Test
    void testDefaultPodAuthors() throws Exception {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingAPI");
        // Given
        // When
        boatSwift5CodeGen.processOpts();
        // Then
        final String podAuthors = (String) boatSwift5CodeGen.additionalProperties().get(Swift5ClientCodegen.POD_AUTHORS);
        assertEquals(podAuthors, Swift5ClientCodegen.DEFAULT_POD_AUTHORS);
    }

    @Test
    void testPodAuthors() throws Exception {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingAPI");
        // Given
        final String openAPIDevs = "OpenAPI Devs";
        boatSwift5CodeGen.additionalProperties().put(Swift5ClientCodegen.POD_AUTHORS, openAPIDevs);

        // When
        boatSwift5CodeGen.processOpts();

        // Then
        final String podAuthors = (String) boatSwift5CodeGen.additionalProperties().get(Swift5ClientCodegen.POD_AUTHORS);
        assertEquals(podAuthors, openAPIDevs);
    }

    @Test
    void testFromModelCodegenModel() {

        final CodegenModel cm = prepareForModelTests();

        assertEquals(cm.name, "sample");
        assertEquals(cm.classname, "Sample");
        assertEquals(cm.description, "a sample model");
        assertEquals(cm.vars.size(), 7);
        assertEquals(cm.getDiscriminatorName(), "test");
    }

    @Test
    void testFromModelProperty1() {
        final CodegenModel cm = prepareForModelTests();

        final CodegenProperty property1 = cm.vars.get(0);
        assertEquals(property1.baseName, "id");
        assertEquals(property1.dataType, "Int64");
        assertEquals(property1.name, "id");
        assertNull(property1.defaultValue);
        assertEquals(property1.baseType, "Int64");
        assertTrue(property1.required);
        assertTrue(property1.isPrimitiveType);
        assertFalse(property1.isContainer);
    }
    @Test
    void testFromModelProperty2() {
        final CodegenModel cm = prepareForModelTests();

        final CodegenProperty property2 = cm.vars.get(1);
        assertEquals(property2.baseName, "name");
        assertEquals(property2.dataType, "String");
        assertEquals(property2.name, "name");
        assertNull(property2.defaultValue);
        assertEquals(property2.baseType, "String");
        assertTrue(property2.required);
        assertTrue(property2.isPrimitiveType);
        assertFalse(property2.isContainer);
    }
    @Test
    void testFromModelProperty3() {
        final CodegenModel cm = prepareForModelTests();

        final CodegenProperty property3 = cm.vars.get(2);
        assertEquals(property3.baseName, "content");
        assertEquals(property3.dataType, "Any");
        assertEquals(property3.name, "content");
        assertNull(property3.defaultValue);
        assertEquals(property3.baseType, "Any");
        assertFalse(property3.required);
        assertFalse(property3.isContainer);
        assertTrue(property3.isFreeFormObject);
    }
    @Test
    void testFromModelProperty4() {
        final CodegenModel cm = prepareForModelTests();

        final CodegenProperty property4 = cm.vars.get(3);
        assertEquals(property4.baseName, "nested");
        assertEquals(property4.dataType, "[Any]");
        assertEquals(property4.name, "nested");
        assertNull(property4.defaultValue);
        assertEquals(property4.baseType, "Array");
        assertFalse(property4.required);
        assertTrue(property4.isContainer);
        assertTrue(property4.isFreeFormObject);
        assertTrue(property4.items.isFreeFormObject);
    }
    @Test
    void testFromModelProperty5() {
        final CodegenModel cm = prepareForModelTests();

        final CodegenProperty property5 = cm.vars.get(4);
        assertEquals(property5.baseName, "map");
        assertEquals(property5.dataType, "[String: Any]");
        assertEquals(property5.name, "map");
        assertNull(property5.defaultValue);
        assertEquals(property5.baseType, "Dictionary");
        assertFalse(property5.required);
        assertTrue(property5.isContainer);
        assertTrue(property5.isFreeFormObject);
        assertTrue(property5.isMap);
        assertTrue(property5.items.isFreeFormObject);

    }
    @Test
    void testFromModelProperty6() {
        final CodegenModel cm = prepareForModelTests();

        final CodegenProperty property6 = cm.vars.get(5);
        assertEquals(property6.baseName, "secondMap");
        assertEquals(property6.dataType, "[String: String]");
        assertEquals(property6.name, "secondMap");
        assertNull(property6.defaultValue);
        assertEquals(property6.baseType, "Dictionary");
        assertFalse(property6.required);
        assertTrue(property6.isContainer);
        assertTrue(property6.isMap);
        assertFalse(property6.isFreeFormObject);
        assertFalse(property6.items.isFreeFormObject);

    }

    @Test
    void testPostProcessAllModels() {
        final CodegenModel parent = new CodegenModel();
        Map<String, ModelsMap> models = new HashMap<>();

        final CodegenModel parentModel = new CodegenModel();
        parentModel.setName("ActionParent");
        parentModel.classname = "ActionParent";

        final List<CodegenProperty> codegenProperties = new ArrayList<>();

        final CodegenModel actionRecipeItemParentModel = new CodegenModel();
        actionRecipeItemParentModel.setName("ActionRecipeItemParent");

        final Set<String> child = new HashSet<>();
        child.add("ActionRecipeItemParent");

        parent.allOf = child;
        parent.setAllVars(codegenProperties);
        parent.parentModel = parentModel;
        parent.setIsModel(true);
        parent.modelJson = "{'required': ['true'], 'type': 'object', 'properties': {'type':{'maxLength':64, 'minLength':1, type: 'string'}}}";


        models.put("ActionParent", createCodegenModelWrapper(parent));
        models.put("ActionRecipeItemParent", createCodegenModelWrapper(actionRecipeItemParentModel));

        assertEquals(boatSwift5CodeGen.postProcessAllModels(models), models);
    }

    @Test
    void test_processOptsThrowsWhenProjectNameIsInvalid() {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingClient");
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> boatSwift5CodeGen.processOpts());
        assertEquals("SomethingClient is not valid. projectName should end with `API or `Api`", exception.getMessage());
    }

    @Test
    void test_processOptsSetsStrippedModuleNameIsAProjectNameEndingWithAPIIsProvided() {
        boatSwift5CodeGen.additionalProperties().put("projectName","SomethingAPI");
        String expectedModuleName = "Something";
        boatSwift5CodeGen.processOpts();
        assertEquals(boatSwift5CodeGen.additionalProperties().get("moduleName"), expectedModuleName);
    }

    @Test
    void test_processOptsSetsOriginalProjectNameAsModuleNameIfNameDoesNotEndWithAPIOrClient() {
        String expectedModuleName = "Something";
        boatSwift5CodeGen.additionalProperties().put("projectName",expectedModuleName);
        boatSwift5CodeGen.processOpts();
        assertEquals(boatSwift5CodeGen.additionalProperties().get("moduleName"), expectedModuleName);
    }

    /*
    Test that when a moduleName is provided sanitize is not called
     */
    @Test
    void test_processOptsDoesNotSetModuleNameIfAlreadySet() {
        String projectName = "CustomerAPI";
        String moduleName = "CustomerAPIModified";
        boatSwift5CodeGen.additionalProperties().put("projectName",projectName);
        boatSwift5CodeGen.additionalProperties().put("moduleName",moduleName);
        boatSwift5CodeGen.processOpts();
        assertEquals(boatSwift5CodeGen.additionalProperties().get("moduleName"), moduleName);
    }

    private CodegenModel prepareForModelTests() {

        final ObjectSchema objectSchema = new ObjectSchema();
        objectSchema.setDescription("Sample ObjectSchema");

        final ArraySchema nestedArraySchema = new ArraySchema().items(new ObjectSchema());

        final MapSchema mapSchema = new MapSchema();
        mapSchema.additionalProperties(objectSchema);

        final MapSchema mapSchema1 = new MapSchema();
        mapSchema1.setDescription("Sample ObjectSchema");
        mapSchema1.additionalProperties(new StringSchema());

        final ObjectSchema oneLevelNestedObjectSchema = new ObjectSchema();
        final ObjectSchema nestedObjectSchema = new ObjectSchema();
        nestedObjectSchema.additionalProperties(oneLevelNestedObjectSchema);
        final ObjectSchema objectSchema1 = new ObjectSchema();
        objectSchema1.additionalProperties(nestedObjectSchema);

        final Schema schema = new Schema()
                .description("a sample model")
                .addProperty("id", new IntegerSchema().format(SchemaTypeUtil.INTEGER64_FORMAT))
                .addProperty("name", new StringSchema())
                .addProperty("content", objectSchema)
                .addProperty("nested", nestedArraySchema)
                .addProperty("map", mapSchema)
                .addProperty("secondMap", mapSchema1)
                .addProperty("link", objectSchema1)
                .addRequiredItem("id")
                .addRequiredItem("name")
                .name("sample")
                .discriminator(new Discriminator().propertyName("test"));

        OpenAPI openAPI = createOpenAPIWithOneSchema("sample", schema);
        boatSwift5CodeGen.setOpenAPI(openAPI);
        return boatSwift5CodeGen.fromModel("sample", schema);
    }

    static ModelsMap createCodegenModelWrapper(CodegenModel cm) {
        ModelsMap objs = new ModelsMap();
        List<ModelMap> modelMaps = new ArrayList<>();
        ModelMap modelMap = new ModelMap();
        modelMap.setModel(cm);
        modelMaps.add(modelMap);
        objs.setModels(modelMaps);
        return objs;
    }

    static OpenAPI createOpenAPIWithOneSchema(String name, Schema schema) {
        OpenAPI openAPI = createOpenAPI();
        openAPI.setComponents(new Components());
        openAPI.getComponents().addSchemas(name, schema);
        return openAPI;
    }
    static OpenAPI createOpenAPI() {
        OpenAPI openAPI = new OpenAPI();
        openAPI.setComponents(new Components());
        openAPI.setPaths(new Paths());

        final Info info = new Info();
        info.setDescription("API under test");
        info.setVersion("1.0.7");
        info.setTitle("My title");
        openAPI.setInfo(info);

        final Server server = new Server();
        server.setUrl("https://localhost:9999/root");
        openAPI.setServers(Collections.singletonList(server));
        return openAPI;
    }
}
