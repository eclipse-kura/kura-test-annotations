# Examples

These examples show how to use the annotations of
[kura-test-annotations](README.md) on JUnit 4 tests. To add the dependency, see
[Usage](README.md#usage).

All annotations and `TestSpecification` are in the package `org.eclipse.kura.test.annotations`. The
enums are nested (`TestLevel.Levels`, `TestTechnique.Techniques`), so import them on their own:

```java
import org.eclipse.kura.test.annotations.TestLevel.Levels;
import org.eclipse.kura.test.annotations.TestTechnique.Techniques;
```

The tests in these examples have no `@TestId`, so `@TestDescription` describes them. A test with a
`@TestId` doesn't need `@TestDescription`, because the test management system describes it in
detail: see [Choosing the annotations](README.md#choosing-the-annotations).

- [Linking a test to issues with `@TestIssue`](#example-1-linking-a-test-to-issues-with-testissue)
- [Tracing a test to requirements with `@TestRequirement`](#example-2-tracing-a-test-to-requirements-with-testrequirement)
- [Parametrized test with `TestSpecification`](#example-3-parametrized-test-with-testspecification)

## Example 1: Linking a test to issues with `@TestIssue`

Use `@TestIssue` to link a test to the issues it is about in the issue tracker, for example the bug
that it reproduces as a regression test:

```java
import org.eclipse.kura.test.annotations.TestData;
import org.eclipse.kura.test.annotations.TestDescription;
import org.eclipse.kura.test.annotations.TestExpectedResults;
import org.eclipse.kura.test.annotations.TestIssue;
import org.eclipse.kura.test.annotations.TestLevel;
import org.eclipse.kura.test.annotations.TestLevel.Levels;
import org.eclipse.kura.test.annotations.TestTechnique;
import org.eclipse.kura.test.annotations.TestTechnique.Techniques;
import org.junit.Test;

public class ByteOrderTest {

    @Test
    @TestIssue("KURA-987")
    @TestTechnique(Techniques.FT)
    @TestLevel(Levels.INTEGRATION)
    @TestDescription("Reads a big-endian word that spans the first two bytes of the frame")
    @TestData("byteorder.property BIG, UINT_16 channel on bits 0-15 of identifier 0x123, "
            + "frame with payload 01 02 received, then read")
    @TestExpectedResults("The channel reads 258 (0x0102) with SUCCESS")
    public void readsBigEndianWord() {
        // receive the frame, read the channel, check its value and status
    }
}
```

In the Allure report, `KURA-987` is an `issue` link of the test, the same as with Allure's
`@Issue`. A test about more than one issue lists them all, and each becomes a link:

```java
@TestIssue({ "KURA-987", "KURA-988" })
```

Allure makes the URL of each link from the `allure.link.issue.pattern` property, for example in
`allure.properties` on the test class path:

```properties
allure.link.issue.pattern=https://jira.example.com/browse/{}
```

## Example 2: Tracing a test to requirements with `@TestRequirement`

When a test has no issue in the tracker, fall back to `@TestRequirement` and list the requirements
that it verifies:

```java
import org.eclipse.kura.test.annotations.TestData;
import org.eclipse.kura.test.annotations.TestDescription;
import org.eclipse.kura.test.annotations.TestExpectedResults;
import org.eclipse.kura.test.annotations.TestLevel;
import org.eclipse.kura.test.annotations.TestLevel.Levels;
import org.eclipse.kura.test.annotations.TestRequirement;
import org.eclipse.kura.test.annotations.TestTechnique;
import org.eclipse.kura.test.annotations.TestTechnique.Techniques;
import org.junit.Test;

public class ByteOrderTest {

    @Test
    @TestRequirement({ "DR-CAN-03", "DR-CAN-04" })
    @TestTechnique(Techniques.EC)
    @TestLevel(Levels.INTEGRATION)
    @TestDescription("Reads a little-endian word that spans the first two bytes of the frame")
    @TestData("byteorder.property LITTLE, UINT_16 channel on bits 0-15 of identifier 0x123, "
            + "frame with payload 01 02 received, then read")
    @TestExpectedResults("The channel reads 513 (0x0201) with SUCCESS")
    public void readsLittleEndianWord() {
        // receive the frame, read the channel, check its value and status
    }
}
```

In the Allure report, each identifier is a `requirement` label of the test: here `DR-CAN-03` and
`DR-CAN-04`. A test that verifies one requirement needs no braces:

```java
@TestRequirement("DR-CAN-05")
```

`@TestRequirement` and `@TestIssue` usually replace each other. If the requirement is an issue on
Jira, link it with [`@TestIssue`](#example-1-linking-a-test-to-issues-with-testissue) instead.
Use `@TestRequirement` only when there is no issue to link.

## Example 3: Parametrized test with `TestSpecification`

An annotation is the same for every run of its method, so `@TestData` and `@TestExpectedResults`
cannot tell the runs of a parametrized test apart. Set the test data and the expected results from
the test body with `TestSpecification` instead, using the parameters of the run. The other
annotations stay on the method, because they are the same for every run:

```java
import org.eclipse.kura.test.annotations.TestDescription;
import org.eclipse.kura.test.annotations.TestLevel;
import org.eclipse.kura.test.annotations.TestLevel.Levels;
import org.eclipse.kura.test.annotations.TestIssue;
import org.eclipse.kura.test.annotations.TestSpecification;
import org.eclipse.kura.test.annotations.TestTechnique;
import org.eclipse.kura.test.annotations.TestTechnique.Techniques;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameter;
import org.junit.runners.Parameterized.Parameters;

@RunWith(Parameterized.class)
public class LittleEndianWordTest {

    @Parameters(name = "payload {0}")
    public static Object[][] frames() {
        return new Object[][] { { "01 02", 513 }, { "FF 00", 255 } };
    }

    @Parameter(0)
    public String payload;
    @Parameter(1)
    public int expected;

    @Test
    @TestIssue("KURA-987")
    @TestTechnique(Techniques.EC)
    @TestLevel(Levels.INTEGRATION)
    @TestDescription("Reads a little-endian word that spans the first two bytes of the frame")
    public void readsLittleEndianWord() {
        TestSpecification.data("byteorder.property LITTLE, UINT_16 channel on bits 0-15 of identifier "
                + "0x123, frame with payload %s received, then read", this.payload);
        TestSpecification.expectedResults("The channel reads %d (0x%04X) with SUCCESS", this.expected,
                this.expected);

        // receive the frame, read the channel, check its value and status
    }
}
```

Each run of the test gets its own text in the Allure report:

| Run             | Test data                                          | Expected results                              |
|-----------------|----------------------------------------------------|-----------------------------------------------|
| `payload 01 02` | `... frame with payload 01 02 received, then read` | `The channel reads 513 (0x0201) with SUCCESS` |
| `payload FF 00` | `... frame with payload FF 00 received, then read` | `The channel reads 255 (0x00FF) with SUCCESS` |

With the Java 21 variant, the text is the **Precondition** and the **Expected result** sections of
the run. With the Java 8 variant, it is the `testData` and `expectedResults` labels.

Keep in mind that:

- `data(format, args...)` and `expectedResults(format, args...)` build the text with
  `String.format` in `Locale.ROOT`, so the report is the same on every machine. Write `%%` for a
  literal `%`. The text is Markdown.
- Each of them is called once, in the test method.
- They replace `@TestData` and `@TestExpectedResults` on the method: don't use both.

The same calls work in a JUnit 5 `@ParameterizedTest`. For more details, see
[Parametrized tests](README.md#parametrized-tests).
