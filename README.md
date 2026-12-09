# kura-test-annotations

Eclipse Kura annotations for test traceability.

The annotations trace a test to its specification: the requirements it verifies, its level, the
EN 50716 techniques it applies, its test data and its expected results. Each one is an
[Allure](https://allurereport.org/) label annotation, so the Allure report shows them on the test
and report plugins (e.g. CSV) can turn them into columns.

| Annotation                                         | Allure label       | Label value                                             |
|----------------------------------------------------|--------------------|---------------------------------------------------------|
| `@Requirement({ "DR-CAN-03", "DR-CAN-04" })`       | `requirement`      | one label per identifier                                |
| `@TestLevel(Levels.INTEGRATION)`                   | `level`            | `U` (unit), `I` (integration), `T` (target)             |
| `@TestTechnique({ Techniques.FT, Techniques.EC })` | `technique`        | one label per code: `FT`, `EC`, `BVA`, `ES`, `IT`, `PT` |
| `@TestData("inputs and procedure")`                | `testData`¹        | the text                                                |
| `@TestExpectedResults("expected results")`         | `expectedResults`¹ | the text                                                |

¹ With the Java 21 variant and allure-java 3.2.0 or later, the test data and the expected results
are the test's **Precondition** and **Expected result** sections instead of labels: see
[Test data and expected results in the report](#test-data-and-expected-results-in-the-report).

Each annotation goes on a test method or on its class.

## Test data and expected results in the report

The test data and the expected results are long text, which a list of labels shows badly. Allure
(allure-java 3.2.0 and the Allure 3 report 3.22.0) has two text sections for them, rendered from
Markdown like the description: **Precondition**, shown before the steps, and **Expected result**,
shown after the teardown.

The Java 21 variant has an Allure listener, which Allure finds by itself through `ServiceLoader`
(nothing to configure). When a test stops, the listener moves its `testData` label to the
precondition and its `expectedResults` label to the expected result:

- the text is Markdown, so it can hold lists or emphasis;
- when the class and the method both carry the annotation, both texts are kept, as separate
  paragraphs;
- a precondition or expected result set with `Allure.precondition(...)` or
  `Allure.expectedResult(...)` in the test body wins, and the label then stays a label so its text is
  not lost. The annotations in turn win over a value set in a fixture (`@Before`).

| Variant | allure-java at run time | `@TestData` / `@TestExpectedResults` in the report |
|---------|-------------------------|----------------------------------------------------|
| Java 21 | 3.2.0 or later          | Precondition / Expected result sections            |
| Java 21 | 3.0.x, 3.1.x            | `testData` / `expectedResults` labels              |
| Java 8  | 2.x                     | `testData` / `expectedResults` labels              |

Allure 2 has no precondition and no expected result, so the Java 8 variant keeps the labels. The
report needs Allure 3 report 3.22.0 or later to show the sections.

## Variants

The same sources are built twice, like JetBrains'
[`annotations` / `annotations-java5`](https://github.com/JetBrains/java-annotations):

| Artifact                                       | Bytecode | Built against | For                      |
|------------------------------------------------|----------|---------------|--------------------------|
| `org.eclipse.kura:kura-test-annotations-java8` | Java 8   | Allure 2.x    | Kura 5 / ESF 7 (Java 8)  |
| `org.eclipse.kura:kura-test-annotations`       | Java 21  | Allure 3.x    | Kura 6 / ESF 8 (Java 21) |

Allure Java 3.x needs Java 17, which is why the Java 8 variant stays on the 2.x line. Both jars hold
the same API in the package `org.eclipse.kura.test.annotations`, and both are OSGi bundles
(`Bundle-SymbolicName: org.eclipse.kura.test.annotations`). The Java 21 jar is also a named JPMS
module, `org.eclipse.kura.test.annotations`. It also holds the Allure listener that shows the test
data and the expected results as sections (in a package that is not exported), registered in
`META-INF/services` and in `module-info`.

Allure is an **optional** dependency (`provided` scope, `resolution:=optional` import). The project
that runs the tests brings its own Allure. Without Allure on the class path the annotations still
compile and can be read by reflection; they just add no label.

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

All annotations are in the package `org.eclipse.kura.test.annotations`; the enums are nested
(`TestLevel.Levels`, `TestTechnique.Techniques`).

```java
@Requirement({ "DR-CAN-03", "DR-CAN-04" })
@TestTechnique(Techniques.EC)
@TestLevel(Levels.INTEGRATION)
public class ByteOrderTest {

    @Test
    @TestData("byteorder.property LITTLE, UINT_16 channel on bits 0-15 of identifier 0x123, "
            + "frame with payload 01 02 received, then read")
    @TestExpectedResults("The channel reads 513 (0x0201) with SUCCESS")
    public void readsLittleEndianWord() { ... }
}
```

### Tycho / OSGi test fragments

The JVM reads a meta-annotation, here Allure's `@LabelAnnotation`, through the class loader of the
bundle that defines the annotation. Test fragments built with Tycho usually embed the Allure jars
(they have no OSGi headers) in `lib/` on their `Bundle-ClassPath`, so Allure is not exported. If the
annotations were resolved as a separate bundle, they could not see `io.qameta.allure.LabelAnnotation`
and **the labels would be silently dropped**.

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

With the Java 21 variant (`kura-test-annotations`), embedding also lets Allure find the listener
that moves the test data and the expected results to their sections: Allure loads it through
`ServiceLoader` with the thread's context class loader, which must see the embedded jar's
`META-INF/services`. If it cannot, the two stay labels.

### Allure report (CSV columns)

With the Allure 3 report, the labels can be turned into CSV columns in `allurerc.mjs`. The test data
and the expected results are in `tr.precondition` and `tr.expectedResult` when the Java 21 variant
moved them there, and in their labels otherwise, so read the field first and fall back to the label:

```js
const label = (name) => (tr) =>
  tr.labels.filter((l) => l.name === name).map((l) => l.value).join(",");

// in plugins.csv.options.fields
{ header: "Requirements",     accessor: label("requirement") },
{ header: "Level",            accessor: label("level") },
{ header: "Technique",        accessor: label("technique") },
{ header: "Test Data",        accessor: (tr) => tr.precondition ?? label("testData")(tr) },
{ header: "Expected Results", accessor: (tr) => tr.expectedResult ?? label("expectedResults")(tr) },
```

## Building

JDK 21 and Maven 3.9 build both variants:

```
mvn verify
```

The tests in `src/test/java` run once per variant, against Allure 2 and against Allure 3, and check
the labels Allure reads from the annotations. The tests in `java21/src/test/java` run on the Java 21
variant only and check the listener, up to the result Allure writes.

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
