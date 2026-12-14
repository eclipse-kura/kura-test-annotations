# kura-test-annotations

Eclipse Kura annotations for test traceability.

The annotations trace a test to its specification: the requirements it verifies, its level, the
EN 50716 techniques it applies, its test data, its expected results, its description, its
identifier in the test management system and its issues in the issue tracker. Each one is an
[Allure](https://allurereport.org/) label or link annotation, so the Allure report shows them on
the test and report plugins (e.g. CSV) can turn them into columns.

| Annotation                                         | In the Allure report            | Value                                                         |
|----------------------------------------------------|---------------------------------|---------------------------------------------------------------|
| `@TestRequirement({ "DR-CAN-03", "DR-CAN-04" })`   | `requirement` label             | one label per identifier                                      |
| `@TestLevel(Levels.INTEGRATION)`                   | `level` label                   | `U` (unit), `I` (integration), `T` (end-to-end)               |
| `@TestTechnique({ Techniques.FT, Techniques.EC })` | `technique` label               | one label per code: `FT`, `EC`, `BVA`, `EG`, `ES`, `IT`, `PT` |
| `@TestData("inputs and procedure")`                | `testData` label¹               | the text                                                      |
| `@TestExpectedResults("expected results")`         | `expectedResults` label¹        | the text                                                      |
| `@TestDescription("what the test verifies")`       | description²                    | the text, in Markdown                                         |
| `@TestId("KURA-T-1234")`                           | `tms` link, like `@TmsLink`³    | the identifier                                                |
| `@TestIssue({ "KURA-987", "KURA-988" })`           | `issue` links, like `@Issue`³   | one link per issue                                            |

¹ With the Java 21 variant, the test data and the expected results are the test's
**Precondition** and **Expected result** sections instead of labels: see
[Test data and expected results in the report](#test-data-and-expected-results-in-the-report). In
a parametrized test, set them for each parameter set with `TestSpecification`: see
[Parametrized tests](#parametrized-tests).

² The same as Allure's [`@Description`](https://allurereport.org/docs/junit4-reference/#description),
in both variants: see [Description in the report](#description-in-the-report).

³ The same as Allure's [`@TmsLink` and `@Issue`](https://allurereport.org/docs/junit4-reference/#link):
see [Test ID and issues in the report](#test-id-and-issues-in-the-report).

Each annotation goes on a test method.

## Test data and expected results in the report

The test data and the expected results are long text, which a list of labels shows badly. Allure
(allure-java 3.2.0 and the Allure 3 report 3.22.0) has two text sections for them, rendered from
Markdown like the description: **Precondition**, shown before the steps, and **Expected result**,
shown after the teardown.

The Java 21 variant has an Allure listener, which Allure finds by itself through `ServiceLoader`
(nothing to configure). When a test stops, the listener moves its `testData` label to the
precondition and its `expectedResults` label to the expected result:

- the text is Markdown, so it can hold lists or emphasis;
- a precondition or expected result set with `Allure.precondition(...)`,
  `Allure.expectedResult(...)` or [`TestSpecification`](#parametrized-tests) in the test body wins,
  and the label then stays a label so its text is not lost. The annotations in turn win over a
  value set in a fixture (`@Before`).

| Variant | allure-java at run time | `@TestData` / `@TestExpectedResults` in the report |
|---------|-------------------------|----------------------------------------------------|
| Java 21 | 3.2.0 or later          | Precondition / Expected result sections            |
| Java 8  | 2.12.0 or later         | `testData` / `expectedResults` labels              |

The Java 21 variant **requires allure-java 3.2.0 or later**, the first with a precondition and an
expected result. With an older Allure 3 the listener refuses to load, so Allure fails to start
with a `ServiceConfigurationError` whose cause names the Allure found and the version needed.
Allure 2 has neither field, so the Java 8 variant keeps the labels. The report needs
Allure 3 report 3.22.0 or later to show the sections.

## Parametrized tests

An annotation is the same for every run of its method, so `@TestData` and `@TestExpectedResults`
cannot tell the runs of a parametrized test apart (JUnit 4 `Parameterized`, JUnit 5
`@ParameterizedTest`). Set them from the test body instead, with the parameters of the run, using
`TestSpecification`:

```java
@RunWith(Parameterized.class)
public class ByteOrderTest {

    @Parameters(name = "payload {0}")
    public static Object[][] frames() {
        return new Object[][] { { "01 02", 513 }, { "FF 00", 255 } };
    }

    @Parameter(0)
    public String payload;
    @Parameter(1)
    public int expected;

    @Test
    @TestId("KURA-T-1234")
    @TestTechnique(Techniques.EC)
    @TestLevel(Levels.INTEGRATION)
    @TestDescription("Reads a little-endian word that spans the first two bytes of the frame")
    public void readsLittleEndianWord() {
        TestSpecification.data("byteorder.property LITTLE, UINT_16 channel on bits 0-15 of identifier "
                + "0x123, frame with payload %s received, then read", this.payload);
        TestSpecification.expectedResults("The channel reads %d with SUCCESS", this.expected);
        ...
    }
}
```

- `data(format, args...)` and `expectedResults(format, args...)` build the text with
  `String.format` in `Locale.ROOT`, so the report is the same on every machine (`%.1f` gives
  `1.5`, never `1,5`). Write `%%` for a literal `%`. The text is Markdown.
- With the Java 21 variant they are wrappers of `Allure.precondition(...)` and
  `Allure.expectedResult(...)`: the text is the **Precondition** and the **Expected result** of the
  run. With the Java 8 variant they add the `testData` and `expectedResults` labels, the same as the
  annotations.
- Call each one once, in the test method, and use them **instead of** `@TestData` and
  `@TestExpectedResults` on that method, not together with them. With the Java 21 variant, the
  text set from the body wins and the annotation stays a separate label. With the Java 8 variant,
  the test gets both labels.

## Description in the report

Allure reads the description of a test only from its own `@Description` annotation, so
`@TestDescription` cannot simply wrap it. It is a `description` label instead, and both variants
have an Allure listener, which Allure finds by itself through `ServiceLoader` (nothing to
configure), that moves the label to the description of the test when the test stops:

- the text is Markdown, like with `@Description`;
- a description set with Allure's `@Description`, or with `Allure.description(...)` or
  `Allure.descriptionHtml(...)` in the test body, wins, and the label then stays a label so its
  text is not lost.

## Test ID and issues in the report

`@TestId` and `@TestIssue` are Allure link annotations of the same types as Allure's `@TmsLink`
(`tms`) and `@Issue` (`issue`), so Allure makes the same links from them: each named after the
identifier or the issue key, with the URL made from a pattern, for example in `allure.properties` on
the test class path:

```properties
allure.link.tms.pattern=https://jira.example.com/browse/{}
allure.link.issue.pattern=https://jira.example.com/browse/{}
```

## Variants

The same sources are built twice: one time for Allure 2.x and one for Allure 3.x.

| Artifact                                       | Bytecode | Built against | For                      |
|------------------------------------------------|----------|---------------|--------------------------|
| `org.eclipse.kura:kura-test-annotations-java8` | Java 8   | Allure 2.12+  | Kura 5 / ESF 7 (Java 8)  |
| `org.eclipse.kura:kura-test-annotations`       | Java 21  | Allure 3.2+   | Kura 6 / ESF 8 (Java 21) |

Allure Java 3.x needs Java 17, which is why the Java 8 variant stays on the 2.x line. Both jars hold
the same API in the package `org.eclipse.kura.test.annotations`: the annotations and
`TestSpecification`, whose body differs in each variant (`java8/src/main/java` and
`java21/src/main/java`) since Allure 2 has no precondition. Both jars are OSGi bundles
(`Bundle-SymbolicName: org.eclipse.kura.test.annotations`). The Java 21 jar is also a named JPMS
module, `org.eclipse.kura.test.annotations`. Both jars also hold the Allure listener that moves the
description to its place, and the Java 21 jar the one that shows the test data and the expected
results as sections. The listeners are in a package that is not exported, registered in
`META-INF/services` and, in the Java 21 jar, in `module-info`.

Allure is **required** at run time, but the project that runs the tests brings its own version: the
dependency has `provided` scope. That version must be **2.12.0 or later** for the Java 8 variant,
the first 2.x with the `LinkAnnotation` that `@TestId` and `@TestIssue` use, and **3.2.0 or later**
for the Java 21 variant. A project on an older Allure 2 still compiles against the Java 8 jar, so
check its version: nothing warns about it at build time. The OSGi bundles import Allure's packages,
and the JPMS module requires `io.qameta.allure.commons`.

## Usage

### Maven / surefire

The artifacts are published to the Eclipse Kura Maven repository, so add it to the project if it
is not there already:

```xml
<repository>
    <id>kura-releases</id>
    <url>https://repo.eclipse.org/content/repositories/kura-releases/</url>
</repository>
```

```xml
<dependency>
    <groupId>org.eclipse.kura</groupId>
    <artifactId>kura-test-annotations</artifactId> <!-- or kura-test-annotations-java8 -->
    <version>1.0.0</version>
    <scope>test</scope>
</dependency>
```

All annotations, and `TestSpecification` for [parametrized tests](#parametrized-tests), are in
the package `org.eclipse.kura.test.annotations`; the enums are nested (`TestLevel.Levels`,
`TestTechnique.Techniques`).

```java
public class ByteOrderTest {

    @Test
    @TestId("KURA-T-1234")
    @TestIssue("KURA-987")
    @TestRequirement({ "DR-CAN-03", "DR-CAN-04" })
    @TestTechnique(Techniques.EC)
    @TestLevel(Levels.INTEGRATION)
    @TestDescription("Reads a little-endian word that spans the first two bytes of the frame")
    @TestData("byteorder.property LITTLE, UINT_16 channel on bits 0-15 of identifier 0x123, "
            + "frame with payload 01 02 received, then read")
    @TestExpectedResults("The channel reads 513 (0x0201) with SUCCESS")
    public void readsLittleEndianWord() { ... }
}
```

### Tycho / OSGi test fragments

The JVM reads a meta-annotation, here Allure's `@LabelAnnotation`, through the class loader of the
bundle that defines the annotation. Test fragments built with Tycho usually embed the Allure jars
(they have no OSGi headers) in `lib/` on their `Bundle-ClassPath`, so Allure is not exported. As a
separate bundle, the annotations would not resolve, since they import Allure's packages. If another
bundle exported a different copy of Allure, they would resolve, but they would not see the embedded
`io.qameta.allure.LabelAnnotation` and **the labels would be silently dropped**.

So embed the annotations next to the Allure jars, in the same `maven-dependency-plugin` execution:

```xml
<artifactItem>
    <groupId>org.eclipse.kura</groupId>
    <artifactId>kura-test-annotations-java8</artifactId>
    <version>1.0.0</version>
</artifactItem>
```

and add the jar to the fragment's `META-INF/MANIFEST.MF`:

```
Bundle-ClassPath: .,
 lib/allure-junit4.jar,
 lib/allure-java-commons.jar,
 lib/allure-model.jar,
 lib/allure-test-filter.jar,
 lib/kura-test-annotations-java8.jar
```

Embedding also lets Allure find the listeners of the annotations, which move the description (and,
with the Java 21 variant, the test data and the expected results) to their place: Allure loads them
through `ServiceLoader` with the thread's context class loader, which must see the embedded jar's
`META-INF/services`. If it cannot, they stay labels.

### Allure report (CSV columns)

With the Allure 3 report, the labels and the links can be turned into CSV columns in
`allurerc.mjs`. The description, the test data and the expected results are in `tr.description`,
`tr.precondition` and `tr.expectedResult` when the listeners moved them there, and in their labels
otherwise, so read the field first and fall back to the label:

```js
const label = (name) => (tr) =>
  tr.labels.filter((l) => l.name === name).map((l) => l.value).join(",");
const links = (type) => (tr) =>
  tr.links.filter((l) => l.type === type).map((l) => l.name).join(",");

// in plugins.csv.options.fields
{ header: "Test ID",          accessor: links("tms") },
{ header: "Issues",           accessor: links("issue") },
{ header: "Requirements",     accessor: label("requirement") },
{ header: "Level",            accessor: label("level") },
{ header: "Technique",        accessor: label("technique") },
{ header: "Description",      accessor: (tr) => tr.description ?? label("description")(tr) },
{ header: "Test Data",        accessor: (tr) => tr.precondition ?? label("testData")(tr) },
{ header: "Expected Results", accessor: (tr) => tr.expectedResult ?? label("expectedResults")(tr) },
```

## Building

JDK 21 and Maven 3.9 build both variants:

```
mvn verify
```

The tests in `src/test/java` run once per variant, against Allure 2 and against Allure 3, and check
the labels and links Allure reads from the annotations and the description listener. The tests in
`java8/src/test/java` and `java21/src/test/java` run on one variant only and check its listeners and
its `TestSpecification` up to the result Allure writes.

## Continuous integration and deployment

Like the other Eclipse Kura add-ons, the project is built on the Eclipse Kura Jenkins instance by
the `continuousIntegrationPipeline` of the
[add-ons shared libraries](https://github.com/eclipse-kura/add-ons-shared-libraries), called from
`.jenkins/ci.groovy`. Every branch and pull request runs `mvn clean install`, which builds both
variants and runs their tests. The primary branch runs `mvn clean deploy` instead, which also
deploys both variants and the parent POM to the Eclipse Kura Maven repositories on
`repo.eclipse.org`:

| Project version  | Repository                                                                         |
|------------------|------------------------------------------------------------------------------------|
| `X.Y.Z-SNAPSHOT` | [`kura-snapshots`](https://repo.eclipse.org/content/repositories/kura-snapshots/) |
| `X.Y.Z`          | [`kura-releases`](https://repo.eclipse.org/content/repositories/kura-releases/)    |

A release is a commit on the primary branch that sets the version to `X.Y.Z` (in the root
`pom.xml` and in the `<parent>` of both modules), followed by one that moves it to the next
`-SNAPSHOT`.

Bump `annotations.package.version` in the root `pom.xml` (the OSGi version of the exported package)
by semantic versioning when the API changes.

## License

[Eclipse Public License 2.0](LICENSE)
