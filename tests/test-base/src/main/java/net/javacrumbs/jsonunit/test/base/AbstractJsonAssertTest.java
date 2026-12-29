/**
 * Copyright 2009-2019 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.javacrumbs.jsonunit.test.base;

import static java.math.BigDecimal.ZERO;
import static java.math.BigDecimal.valueOf;
import static java.util.Collections.singletonMap;
import static java.util.Objects.requireNonNull;
import static net.javacrumbs.jsonunit.JsonAssert.assertJsonEquals;
import static net.javacrumbs.jsonunit.JsonAssert.assertJsonNodeAbsent;
import static net.javacrumbs.jsonunit.JsonAssert.assertJsonNodePresent;
import static net.javacrumbs.jsonunit.JsonAssert.assertJsonNotEquals;
import static net.javacrumbs.jsonunit.JsonAssert.assertJsonPartEquals;
import static net.javacrumbs.jsonunit.JsonAssert.assertJsonPartNotEquals;
import static net.javacrumbs.jsonunit.JsonAssert.setOptions;
import static net.javacrumbs.jsonunit.JsonAssert.setTolerance;
import static net.javacrumbs.jsonunit.JsonAssert.when;
import static net.javacrumbs.jsonunit.JsonAssert.whenIgnoringPaths;
import static net.javacrumbs.jsonunit.JsonAssert.withMatcher;
import static net.javacrumbs.jsonunit.core.ConfigurationWhen.path;
import static net.javacrumbs.jsonunit.core.ConfigurationWhen.paths;
import static net.javacrumbs.jsonunit.core.ConfigurationWhen.rootPath;
import static net.javacrumbs.jsonunit.core.ConfigurationWhen.then;
import static net.javacrumbs.jsonunit.core.ConfigurationWhen.thenIgnore;
import static net.javacrumbs.jsonunit.core.ConfigurationWhen.thenNot;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_ARRAY_ITEMS;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_VALUES;
import static net.javacrumbs.jsonunit.core.Option.TREATING_NULL_AS_ABSENT;
import static net.javacrumbs.jsonunit.core.internal.JsonUtils.jsonSource;
import static net.javacrumbs.jsonunit.jsonpath.JsonPathAdapter.inPath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.extractor.Extractors.toStringMethod;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.greaterThan;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import net.javacrumbs.jsonunit.JsonAssert;
import net.javacrumbs.jsonunit.core.Configuration;
import net.javacrumbs.jsonunit.core.ParametrizedMatcher;
import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

public abstract class AbstractJsonAssertTest {

    @AfterEach
    void reset() {
        JsonAssert.setTolerance(null);
        JsonAssert.resetOptions();
    }

    @Test
    void testEquals() {
        assertJsonEquals("{\"test\":1}", "{\n\"test\": 1\n}");
        assertJsonEquals("{\"foo\":\"bar\",\"test\": 1}", "{\n\"test\": 1,\n\"foo\":\"bar\"}");
        assertJsonEquals("{}", "{}");
    }

    @Test
    protected void shouldParseExpectedValueLeniently() {
        assertJsonEquals("{//Comment\ntest:'1'}", "{\n\"test\": \"1\"\n}");
    }

    @Test
    public void shouldFailIfQuotationMarksMissingOnActualKeys() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{test: 1}"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void testArray() {
        assertJsonEquals("[{\"test\":1}, {\"test\":2}]", "[{\n\"test\": 1\n}, {\"test\": 2}]");
    }

    @Test
    void testArrayDifferent() {
        assertThatThrownBy(() -> assertJsonEquals("[{\"test\":1}, {\"test\":2}]", "[{\n\"test\": 1\n}, {\"test\": 4}]"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "[1].test", expected: <2> but was: <4>.
                    """);
    }

    @Test
    void testSimple() {
        assertJsonEquals("1", "1");
    }

    @Test
    void testNumberAndString() {
        setTolerance(0.001);
        assertThatThrownBy(() -> assertJsonEquals(1, "\"hi\"")).hasMessage("""
            JSON documents are different:
            Different value found in node "", expected: <1> but was: <"hi">.
            """);
    }

    @Test
    void testSimpleDifferent() {
        assertThatThrownBy(() -> assertJsonEquals("1", "\n2\n")).hasMessage("""
            JSON documents are different:
            Different value found in node "", expected: <1> but was: <2>.
            """);
    }

    @Test
    void testSimpleIgnore() {
        assertJsonEquals("\"${json-unit.ignore}\"", "\n2\n");
    }

    @Test
    void testInvalidJsonActual() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{\n\"foo\": 1\n"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void testObjectName() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{\n\"foo\": 1\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "", missing: "test", extra: "foo", expected: <{"test":1}> but was: <{"foo":1}>
                    """);
    }

    @Test
    void testEmptyValues() {
        assertJsonEquals("", "");
    }

    @Test
    void testNulls() {
        assertJsonEquals(null, null);
    }

    @Test
    protected void testNotEqualWhenToleranceNotSet() {
        assertThatThrownBy(() -> assertJsonEquals("1", "\n1.0\n")).hasMessage("""
            JSON documents are different:
            Different value found in node "", expected: <1> but was: <1.0>.
            """);
    }

    @Test
    void testComparisonWhenWithinTolerance() {
        JsonAssert.setTolerance(0.01);
        assertJsonEquals("{\"test\":1}", "{\"test\":1.009}");
    }

    @Test
    void testComparisonWhenWithinToleranceInlineConfig() {
        assertJsonEquals("{\"test\":1}", "{\"test\":1.009}", JsonAssert.withTolerance(0.01));
    }

    @Test
    void testComparisonWhenWithinToleranceNegative() {
        JsonAssert.setTolerance(0.01);
        assertJsonEquals("1", "\n0.9999\n");
    }

    @Test
    void testComparisonWhenOverTolerance() {
        setTolerance(0.01);
        assertThatThrownBy(() -> assertJsonEquals("1", "\n1.1\n")).hasMessage("""
            JSON documents are different:
            Different value found in node "", expected: <1> but was: <1.1>, difference is 0.1, tolerance is 0.01
            """);
    }

    @Test
    void testComparisonWhenOverZeroTolerance() {
        setTolerance(0);
        assertThatThrownBy(() -> assertJsonEquals("1", "\n1.1\n")).hasMessage("""
            JSON documents are different:
            Different value found in node "", expected: <1> but was: <1.1>.
            """);
    }

    @Test
    void testNullOk() {
        assertJsonEquals("{\"test\":null}", "{\n\"test\": null\n}");
    }

    @Test
    void testNullFail() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":null}", "{\n\"test\": 1\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <null> but was: <1>.
                    """);
    }

    @Test
    void testExtraRootKey() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{\n\"test\": 1\n, \"foo\": 2}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "", extra: "foo", expected: <{"test":1}> but was: <{"foo":2,"test":1}>
                    """);
    }

    @Test
    void testIgnoreOneElement() {
        assertThatThrownBy(
                        () -> assertJsonEquals("{\"test\":\"${json-unit.ignore}\"}", "{\n\"test\": 1\n, \"foo\": 2}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "", extra: "foo", expected: <{"test":"${json-unit.ignore}"}> but was: <{"foo":2,"test":1}>
                    """);
    }

    @Test
    void testMissingRootKey() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1, \"foo\": 2}", "{\n\"test\": 1\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "", missing: "foo", expected: <{"foo":2,"test":1}> but was: <{"test":1}>
                    """);
    }

    @Test
    void testDifferentNumericValue() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{\n\"test\": 2\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <1> but was: <2>.
                    """);
    }

    @Test
    void testDifferentBooleanValue() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":true}", "{\n\"test\": false\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <true> but was: <false>.
                    """);
    }

    @Test
    void testSameArrayValue() {
        assertJsonEquals("{\"test\":[1, 2, 3]}", "{\n\"test\": [1, 2, 3]\n}");
    }

    @Test
    void testIgnoreArray() {
        assertJsonEquals("{\"test\":\"${json-unit.ignore}\"}", "{\n\"test\": [1, 2, 3]\n}");
    }

    @Test
    void testDifferentArrayLength() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":[1, 2, 3]}", "{\n\"test\": [1, 2]\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has different length, expected: <3> but was: <2>.
                    Array "test" has different content. Missing values: [3], expected: <[1,2,3]> but was: <[1,2]>
                    """);
    }

    @Test
    void testDifferentArrayLengthWhenIgnoringArrayOrder() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[\"a\", \"b\", \"c\"]}",
                        "{\n\"test\": [\"a\", \"b\"]\n}",
                        when(IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has different length, expected: <3> but was: <2>.
                    Array "test" has different content. Missing values: ["c"], extra values: [], expected: <["a","b","c"]> but was: <["a","b"]>
                    """);
    }

    @Test
    void testDifferentArrayValue() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":[1, 2, 3]}", "{\n\"test\": [1, 2, 5]\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test[2]", expected: <3> but was: <5>.
                    """);
    }

    @Test
    void testDifferentArrayType() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":[1, 2, 3]}", "{\n\"test\": [1, false, 3]\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test[1]", expected: <2> but was: <false>.
                    """);
    }

    @Test
    void testComplexOk() {
        assertJsonEquals(
                "{\"test\":[1, 2, {\"child\":{\"value1\":1, \"value2\":true, \"value3\": \"test\","
                        + " \"value4\":{\"leaf\":5}}}], \"root2\": false}",
                "{\"test\":[1, 2, {\"child\":{\"value1\":1, \"value2\":true, \"value3\": \"test\","
                        + " \"value4\":{\"leaf\":5}}}], \"root2\": false}");
    }

    @Test
    void testComplexErrors() {
        assertThatThrownBy(() -> assertJsonEquals("""
            {
               "test":[
                  1,
                  2,
                  {
                     "child":{
                        "value1":1,
                        "value2":true,
                        "value3":"test",
                        "value4":{
                           "leaf":5
                        }
                     }
                  }
               ],
               "root2":false,
               "root3":1
            }\
            """, """
            {
               "test":[
                  5,
                  false,
                  {
                     "child":{
                        "value1":5,
                        "value2":"true",
                        "value3":"test",
                        "value4":{
                           "leaf2":5
                        }
                     },
                     "child2":{

                     }
                  }
               ],
               "root4":"bar"
            }\
            """)).hasMessage("""
                JSON documents are different:
                Different keys found in node "", missing: "root2","root3", extra: "root4", expected: <{"root2":false,"root3":1,"test":[1, 2, {"child":{"value1":1,"value2":true,"value3":"test","value4":{"leaf":5}}}]}> but was: <{"root4":"bar","test":[5, false, {"child":{"value1":5,"value2":"true","value3":"test","value4":{"leaf2":5}},"child2":{}}]}>
                Different value found in node "test[0]", expected: <1> but was: <5>.
                Different value found in node "test[1]", expected: <2> but was: <false>.
                Different keys found in node "test[2]", extra: "test[2].child2", expected: <{"child":{"value1":1,"value2":true,"value3":"test","value4":{"leaf":5}}}> but was: <{"child":{"value1":5,"value2":"true","value3":"test","value4":{"leaf2":5}},"child2":{}}>
                Different value found in node "test[2].child.value1", expected: <1> but was: <5>.
                Different value found in node "test[2].child.value2", expected: <true> but was: <"true">.
                Different keys found in node "test[2].child.value4", missing: "test[2].child.value4.leaf", extra: "test[2].child.value4.leaf2", expected: <{"leaf":5}> but was: <{"leaf2":5}>
                """);
    }

    @Test
    void testIgnoreObject() {
        assertJsonEquals("{\"test\":\"${json-unit.ignore}\"}", "{\n\"test\": {\"object\" : {\"another\" : 1}}}");
    }

    @Test
    void testIgnoreObjectDifferentPlaceholder() {
        JsonAssert.setIgnorePlaceholder("@IGNORE");
        assertJsonEquals("{\"test\":\"@IGNORE\"}", "{\n\"test\": {\"object\" : {\"another\" : 1}}}");
        JsonAssert.setIgnorePlaceholder("${json-unit.ignore}");
    }

    @Test
    void testIgnoreObjectErrorInSibling() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":{\"object\": \"${json-unit.ignore}\"}, \"sibling\":1}",
                        "{\n\"test\": {\"object\" : {\"another\" : 1}}, \"sibling\" : 2}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "sibling", expected: <1> but was: <2>.
                    """);
    }

    @Test
    protected void testDifferentNumericTypes() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{\n\"test\": 1.0\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <1> but was: <1.0>.
                    """);
    }

    @Test
    void testDifferentType() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":1}", "{\n\"test\": \"something\"\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <1> but was: <"something">.
                    """);
    }

    @Test
    void testEmpty() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":{}}", "{\n\"test\": \"something\"\n}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <{}> but was: <"something">.
                    """);
    }

    @Test
    void testEmptyOk() {
        assertJsonEquals("{\"test\":{}}", "{\n\"test\": {}\n}");
    }

    @Test
    void testAssertPartOk() {
        assertJsonPartEquals("1", "{\"test\":{\"value\":1}}", "test.value");
    }

    @Test
    void testAssertPartOkNumber() {
        assertJsonPartEquals(1, "{\"test\":{\"value\":1}}", "test.value");
    }

    @Test
    void testAssertPartOkFloat() {
        assertJsonPartEquals(1.1, "{\"test\":{\"value\":1.1}}", "test.value");
    }

    @Test
    void testAssertPartOkDouble() {
        assertJsonPartEquals(1.1d, "{\"test\":{\"value\":1.1}}", "test.value");
    }

    @Test
    void testAssertPartOkReaders() {
        assertJsonPartEquals(new StringReader("1"), new StringReader("{\"test\":{\"value\":1}}"), "test.value");
    }

    @Test
    void testAssertPartWithJsonPath() {
        assertJsonPartEquals("[1]", "{\"test\":{\"value\":1}}", "$..value");
    }

    @Test
    void testAssertPartOkString() {
        assertJsonPartEquals("a b", "{\"test\":{\"value\":\"a b\"}}", "test.value");
    }

    @Test
    void testAssertPart() {
        assertThatThrownBy(() -> assertJsonPartEquals("2", "{\"test\":{\"value\":1}}", "test.value"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test.value", expected: <2> but was: <1>.
                    """);
    }

    @Test
    void testAssertJsonNodeAbsent() {
        assertThatThrownBy(() -> assertJsonNodeAbsent("{\"test\":{\"value\":1}}", "test.value"))
                .hasMessage("Node \"test.value\" is present.");
    }

    @Test
    void testAssertJsonNodeAbsentOk() {
        assertJsonNodeAbsent("{\"test\":{\"value\":1}}", "test.different");
    }

    @Test
    void testAssertJsonNodePresent() {
        assertThatThrownBy(() -> assertJsonNodePresent("{\"test\":{\"value\":1}}", "test.different"))
                .hasMessage("Node \"test.different\" is missing.");
    }

    @Test
    void testAssertJsonNodePresentInArray() {
        assertThatThrownBy(() -> assertJsonNodePresent("{\"array\":[1, 2]}", "array[3]"))
                .hasMessage("Node \"array[3]\" is missing.");
    }

    @Test
    void testAssertJsonNodePresentOk() {
        assertJsonNodePresent("{\"test\":{\"value\":1}}", "test.value");
    }

    @Test
    void testAssertPartComplex() {
        assertThatThrownBy(() -> assertJsonPartEquals("{\"value\":2}", "{\"test\":{\"value\":1}}", "test"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test.value", expected: <2> but was: <1>.
                    """);
    }

    @Test
    void testAssertPartArrayOk() {
        assertJsonPartEquals("2", "{\"test\":[{\"value\":1},{\"value\":2}]}", "test[1].value");
    }

    @Test
    void testAssertPartArray() {
        assertThatThrownBy(() -> assertJsonPartEquals(3, "{\"test\":[{\"value\":1},{\"value\":2}]}", "test[1].value"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test[1].value", expected: <3> but was: <2>.
                    """);
    }

    @Test
    void testAssertPartNonexisting() {
        assertThatThrownBy(() -> assertJsonPartEquals("2", "{\"test\":{\"value\":1}}", "test.bogus"))
                .hasMessage("JSON documents are different:\nMissing node in path \"test.bogus\".\n");
    }

    @Test
    void testNullAndAbsent() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":{\"a\":1}}", "{\"test\":{\"a\":1, \"b\": null}}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "test", extra: "test.b", expected: <{"a":1}> but was: <{"a":1,"b":null}>
                    """);
    }

    @Test
    void testTreatNullAsAbsent() {
        JsonAssert.setOptions(TREATING_NULL_AS_ABSENT);
        assertJsonEquals("{\"test\":{\"a\":1}}", "{\"test\":{\"a\":1, \"b\": null}}");
    }

    @Test
    void testTreatNullAsAbsentInNode() {
        JsonAssert.setOptions(TREATING_NULL_AS_ABSENT);
        assertJsonNodeAbsent("{\"test\": null}", "test");
    }

    @Test
    void testTreatNullAsAbsentTwoValues() {
        JsonAssert.setOptions(TREATING_NULL_AS_ABSENT);
        assertJsonEquals("{\"test\":{\"a\":1}}", "{\"test\":{\"a\":1, \"b\": null, \"c\": null}}");
    }

    @Test
    void testTreatNullAsNullInExpected() {
        setOptions(TREATING_NULL_AS_ABSENT);
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":{\"a\":1, \"b\": null}}", "{\"test\":{\"a\":1}}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "test", missing: "test.b", expected: <{"a":1,"b":null}> but was: <{"a":1}>
                    """);
    }

    @Test
    void testTreatNullAsNullInExpectedInline() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":{\"a\":1, \"b\": null}}", "{\"test\":{\"a\":1}}", when(TREATING_NULL_AS_ABSENT)))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "test", missing: "test.b", expected: <{"a":1,"b":null}> but was: <{"a":1}>
                    """);
    }

    @Test
    void shouldIgnoreArrayOrder() {
        JsonAssert.setOptions(IGNORING_ARRAY_ORDER);
        assertJsonEquals("{\"test\":[1,2,3]}", "{\"test\":[3,2,1]}");
    }

    @Test
    void shouldIgnoreArrayOrderOnObjectArrays() {
        JsonAssert.setOptions(IGNORING_ARRAY_ORDER);
        assertJsonEquals(
                "{\"test\":[{\"key\":1},{\"key\":2},{\"key\":3}]}", "{\"test\":[{\"key\":3},{\"key\":2},{\"key\":1}]}");
    }

    @Test
    void shouldReportOnDifferentValuesWhenIgnoringOrder() {
        try {
            assertJsonEquals(
                    "{\"test\":[{\"key\":1},{\"key\":2},{\"key\":3}]}",
                    "{\"test\":[{\"key\":4},{\"key\":2},{\"key\":1}]}",
                    when(IGNORING_ARRAY_ORDER));
        } catch (AssertionError e) {
            assertEquals("""
                JSON documents are different:
                Different value found when comparing expected array element test[2] to actual element test[0].
                Different value found in node "test[0].key", expected: <3> but was: <4>.
                """, e.getMessage());
        }
    }

    @Test
    void shouldReportOnDifferentValuesWhenIgnoringOrderActualsSame() {
        try {
            assertJsonEquals(
                    "{\"test\":[{\"key\":1},{\"key\":1},{\"key\":2}]}",
                    "{\"test\":[{\"key\":1},{\"key\":1},{\"key\":1}]}",
                    when(IGNORING_ARRAY_ORDER));
        } catch (AssertionError e) {
            assertEquals("""
                JSON documents are different:
                Different value found when comparing expected array element test[2] to actual element test[2].
                Different value found in node "test[2].key", expected: <2> but was: <1>.
                """, e.getMessage());
        }
    }

    @Test
    void shouldFailIfArrayContentIsDifferent() {
        setOptions(IGNORING_ARRAY_ORDER);
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":[1,2,3]}", "{\"test\":[3,2,4]}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element test[0] to actual element test[2].
                    Different value found in node "test[2]", expected: <1> but was: <4>.
                    """);
    }

    @Test
    void arraysShouldMatchEvenWhenIgnoringExtraFields() {
        assertJsonEquals("[[2],[1]]", "[[1,2],[2]]", when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void arraysShouldMatchEvenWhenIgnoringExtraFieldsComplex() {
        assertJsonEquals(
                "[[3],[2],[1]]", "[[1,2],[2,3],[3,1]]", when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void arraysShouldMatchEvenWhenIgnoringExtraFieldsInEmbeddedObjects() {
        assertJsonEquals(
                "[{\"a\":[\"b\"]},{\"a\":[\"a\"]}]",
                "[{\"a\":[\"b\",\"a\"]},{\"a\":[\"b\",\"c\"]}]",
                when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void arraysMatchShouldReportErrorCorrectlyWhenIgnoringExtraFields() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "[[2],[1]]", "[[1,2],[3]]", when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element [1] to actual element [1].
                    Different value found when comparing expected array element [1][0] to actual element [1][0].
                    Different value found in node "[1][0]", expected: <1> but was: <3>.
                    """);
    }

    @Test
    void exactArrayMatch() {
        assertThatThrownBy(() -> assertJsonEquals("[1,2,3]", "[1,3,2]")).hasMessage("""
            JSON documents are different:
            Different value found in node "[1]", expected: <2> but was: <3>.
            Different value found in node "[2]", expected: <3> but was: <2>.
            """);
    }

    @Test
    void arrayShouldMatch() {
        assertJsonEquals(
                "[[3],[2],[1]]", "[[1,2],[2,3],[2,4]]", when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void arraysMatchShouldReportErrorCorrectlyWhenIgnoringExtraFieldsComplex() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "[[3],[2],[1]]", "[[1,2],[2,3],[4,4]]", when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element [2] to actual element [2].
                    Array "[2]" has different content. Missing values: [1], expected: <[1]> but was: <[4,4]>
                    """);
    }

    @Test
    void arraysMatchShouldReportErrorCorrectlyWhenIgnoringExtraFieldsInEmbeddedObjects() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "[{\"a\":[\"b\"]},{\"a\":[\"a\"]}]",
                        "[{\"a\":[\"b\",\"a\"]},{\"a\":[\"d\",\"c\"]}]",
                        when(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element [1] to actual element [1].
                    Array "[1].a" has different content. Missing values: ["a"], expected: <["a"]> but was: <["d","c"]>
                    """);
    }

    @Test
    void shouldFailIfArrayContentIsDifferentMoreThaOneDifference() {
        RecordingDifferenceListener listener = new RecordingDifferenceListener();
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[1,2,3]}",
                        "{\"test\":[3,4,5]}",
                        when(IGNORING_ARRAY_ORDER).withDifferenceListener(listener)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has different content. Missing values: [1, 2], extra values: [4, 5], expected: <[1,2,3]> but was: <[3,4,5]>
                    """);

        assertThat(listener.getDifferenceList()).hasSize(4);
        assertThat(listener.getDifferenceList())
                .extracting(toStringMethod())
                .containsExactly(
                        "MISSING 1 in test[0]", "MISSING 2 in test[1]", "EXTRA 4 in test[1]", "EXTRA 5 in test[2]");
    }

    @Test
    void shouldFailIfArrayContentIsDifferentOnObjectArrays() {
        setOptions(IGNORING_ARRAY_ORDER);
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[{\"key\":1},{\"key\":2},{\"key\":3}]}",
                        "{\"test\":[{\"key\":3},{\"key\":2},{\"key\":4}]}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element test[0] to actual element test[2].
                    Different value found in node "test[2].key", expected: <1> but was: <4>.
                    """);
    }

    @Test
    void shouldIgnoreExtraFieldsIfRequested() {
        JsonAssert.setOptions(IGNORING_EXTRA_FIELDS);
        assertJsonEquals("{\"test\":{\"b\":2}}", "{\"test\":{\"a\":1, \"b\":2, \"c\":3}}");
    }

    @Test
    void shouldIgnoreExtraFieldsInArray() {
        JsonAssert.setOptions(IGNORING_ARRAY_ORDER, IGNORING_EXTRA_FIELDS);
        assertJsonEquals(
                "{\"test\":[{\"key\":1},{\"key\":2},{\"key\":3}]}",
                "{\"test\":[{\"key\":3},{\"key\":2, \"extraField\":2},{\"key\":1}]}");
    }

    @Test
    void shouldIgnoreValues() {
        JsonAssert.setOptions(IGNORING_VALUES);
        assertJsonEquals("{\"test\":{\"a\":1,\"b\":2,\"c\":3}}", "{\"test\":{\"a\":3,\"b\":2,\"c\":1}}");
    }

    @Test
    void shouldIgnoreValuesInArray() {
        JsonAssert.setOptions(IGNORING_VALUES);
        assertJsonEquals("{\"test\":[{\"a\":1},{\"b\":2},{\"c\":3}]}", "{\"test\":[{\"a\":3},{\"b\":2},{\"c\":1}]}");
    }

    @Test
    void shouldFailIfIgnoringValuesButTypesAreDifferent() {
        setOptions(IGNORING_VALUES);
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":{\"a\":1,\"b\":2,\"c\":3}}", "{\"test\":{\"a\":3,\"b\":\"2\",\"c\":1}}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test.b", expected: <2> but was: <"2">.
                    """);
    }

    @Test
    void shouldFailIfIgnoringValuesButTypesAreDifferentInArray() {
        setOptions(IGNORING_VALUES);
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[{\"a\":1},{\"b\":2},{\"c\":3}]}", "{\"test\":[{\"a\":1},{\"b\":\"2\"},{\"c\":3}]}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test[1].b", expected: <2> but was: <"2">.
                    """);
    }

    @Test
    void shouldIgnoreValuesWhenToleranceSet() {
        JsonAssert.setTolerance(0.01);
        JsonAssert.setOptions(IGNORING_VALUES);
        assertJsonEquals("5", "\n0.9999\n");
    }

    @Test
    void assertPartNotEqualsShouldPass() {
        assertJsonPartNotEquals("2", "{\"test\":{\"value\":1}}", "test.value");
    }

    @Test
    void assertPartNotEqualsShouldFailWithCorrectMessage() {
        assertThatThrownBy(() -> assertJsonPartNotEquals("1", "{\"test\":{\"value\":1}}", "test.value"))
                .hasMessage("Expected different values in node \"test.value\" but the values were equal.");
    }

    @Test
    void assertPartNotEqualsShouldFailWithJsonPath() {
        assertThatThrownBy(() -> assertJsonPartNotEquals("[1]", "{\"test\":{\"value\":1}}", "$..value"))
                .hasMessage("Expected different values in node \"$..value\" but the values were equal.");
    }

    @Test
    void assertNotEqualsShouldPass() {
        assertJsonNotEquals("{\"test\":{\"value\":2}}", "{\"test\":{\"value\":1}}");
    }

    @Test
    void assertNotEqualsShouldFailWithCorrectMessage() {
        assertThatThrownBy(() -> assertJsonNotEquals("{\"test\":{\"value\":1}}", "{\"test\":{\"value\":1}}"))
                .hasMessage("Expected different values but the values were equal.");
    }

    @Test
    void strictStructureEqualsShouldFailOnNull() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": 3}", null, when(IGNORING_VALUES)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "", expected: <{"test":3}> but was: <null>.
                    """);
    }

    @Test
    void strictStructureEqualsShouldFailOnDifferentType() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": 3}", "{\"test\": \"3\"}", when(IGNORING_VALUES)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <3> but was: <"3">.
                    """);
    }

    @Test
    void strictStructureEqualsShouldPassOnDifferentValue() {
        assertJsonEquals("{\"test\": \"4\"}", "{\"test\": \"3\"}", when(IGNORING_VALUES));
    }

    @Test
    void shouldNotAssertArraySizeWithEmptyArrays() {
        assertJsonEquals("{\"test\":[]}", "{\"test\":[]}", when(IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void shouldNotAssertArraySizeWithExpectedArrayEmpty() {
        assertJsonEquals("{\"test\":[]}", "{\"test\":[\"a\"]}", when(IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void shouldNotAssertArraySize() {
        assertJsonEquals("{\"test\":[\"a\"]}", "{\"test\":[\"a\",\"b\",\"c\"]}", when(IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void shouldCompareOnlyFirstElements() {
        assertJsonEquals(
                "{\"test\":[{\"a\":1},{\"b\":2}]}",
                "{\"test\":[{\"a\":1},{\"b\":2},{\"c\":3}]}",
                when(IGNORING_EXTRA_ARRAY_ITEMS));
    }

    @Test
    void shouldFailIfFirstElementsDoNotMatch() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[1,2,3]}", "{\"test\":[1,2,5,4]}", when(IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test[2]", expected: <3> but was: <5>.
                    """);
    }

    @Test
    void shouldIgnoreExtraItemInTheMiddleIfOrderIsIgnored() {
        assertJsonEquals(
                "{\"test\":[{\"a\":1},{\"b\":2}]}",
                "{\"test\":[{\"a\":1},{\"c\":3},{\"b\":2}]}",
                when(IGNORING_EXTRA_ARRAY_ITEMS, IGNORING_ARRAY_ORDER));
    }

    @Test
    void shouldAcceptLongerShuffledArray() {
        assertJsonEquals(
                "{\"test\":[1,2,3]}",
                "{\"test\":[5,5,4,4,3,3,2,2,1,1]}",
                when(IGNORING_EXTRA_ARRAY_ITEMS, IGNORING_ARRAY_ORDER));
    }

    @Test
    void shouldFailIfOneValueIsMissing() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[1,2,3,9]}",
                        "{\"test\":[5,5,4,4,3,3,2,2,1,1]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS, IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has different content. Missing values: [9], expected: <[1,2,3,9]> but was: <[5,5,4,4,3,3,2,2,1,1]>
                    """);
    }

    @Test
    void shouldFailIfIfExpectedIsLongerAndOrderIsIgnored() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[1,2,3,9]}",
                        "{\"test\":[3,2,1]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS, IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has invalid length, expected: <at least 4> but was: <3>.
                    Array "test" has different content. Missing values: [9], expected: <[1,2,3,9]> but was: <[3,2,1]>
                    """);
    }

    @Test
    void shouldFailIfIfExpectedIsLongerAndOrderIsIgnoredAndTheItemsDoNotMatch() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[5,6,7,8]}",
                        "{\"test\":[3,2,1]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS, IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has invalid length, expected: <at least 4> but was: <3>.
                    Array "test" has different content. Missing values: [5, 6, 7, 8], expected: <[5,6,7,8]> but was: <[3,2,1]>
                    """);
    }

    @Test
    void shouldNotIgnoreExtraItemInTheMiddle() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[{\"a\":1},{\"b\":2}]}",
                        "{\"test\":[{\"a\":1},{\"c\":3},{\"b\":2}]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "test[1]", missing: "test[1].b", extra: "test[1].c", expected: <{"b":2}> but was: <{"c":3}>
                    """);
    }

    @Test
    void shouldFailIfFirstElementsAreDifferent() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[{\"a\":1},{\"b\":2}]}",
                        "{\"test\":[{\"a\":1},{\"b\":1}]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test[1].b", expected: <2> but was: <1>.
                    """);
    }

    @Test
    void shouldFailIfExpectsMoreArrayItems() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[{\"a\":1},{\"b\":1},{\"c\":3}]}",
                        "{\"test\":[{\"a\":1},{\"b\":1}]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has invalid length, expected: <at least 3> but was: <2>.
                    Array "test" has different content. Missing values: [{"c":3}], expected: <[{"a":1},{"b":1},{"c":3}]> but was: <[{"a":1},{"b":1}]>
                    """);
    }

    @Test
    void shouldFailIfExpectsMoreArrayItemsAndDifferentValues() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\":[{\"a\":1},{\"b\":2},{\"c\":3}]}",
                        "{\"test\":[{\"a\":1},{\"b\":1}]}",
                        when(IGNORING_EXTRA_ARRAY_ITEMS)))
                .hasMessage("""
                    JSON documents are different:
                    Array "test" has invalid length, expected: <at least 3> but was: <2>.
                    Array "test" has different content. Missing values: [{"c":3}], expected: <[{"a":1},{"b":2},{"c":3}]> but was: <[{"a":1},{"b":1}]>
                    Different value found in node "test[1].b", expected: <2> but was: <1>.
                    """);
    }

    @Test
    void shouldAddPathPrefixToPath() {
        assertThatThrownBy(() -> assertJsonPartEquals("2", jsonSource("{\"test\":1}", "$"), "test"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "$.test", expected: <2> but was: <1>.
                    """);
    }

    @Test
    void testEqualsNode() {
        assertJsonEquals(readValue("{\"test\":1}"), readValue("{\"test\": 1}"));
    }

    @Test
    void testEqualsNodeIgnore() {
        assertJsonEquals(readValue("{\"test\":\"${json-unit.ignore}\"}"), readValue("{\"test\": 1}"));
    }

    @Test
    void testRegex() {
        assertJsonEquals("{\"test\": \"${json-unit.regex}[A-Z]+\"}", "{\"test\": \"ABCD\"}");
    }

    @Test
    void regexShouldFail() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": \"${json-unit.regex}[A-Z]+\"}", "{\"test\": \"123\"}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test". Pattern "[A-Z]+" did not match "123".
                    """);
    }

    @Test
    void regexShouldFailOnNullGracefully() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": \"${json-unit.regex}[A-Z]+\"}", "{\"test\": null}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <"${json-unit.regex}[A-Z]+"> but was: <null>.
                    """);
    }

    @Test
    void regexShouldFailOnNumberGracefully() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": \"#{json-unit.regex}[A-Z]+\"}", "{\"test\": 123}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <"#{json-unit.regex}[A-Z]+"> but was: <123>.
                    """);
    }

    @Test
    void regexShouldFailOnNonexistingGracefully() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": \"${json-unit.regex}[A-Z]+\"}", "{\"test2\": 123}"))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "", missing: "test", extra: "test2", expected: <{"test":"${json-unit.regex}[A-Z]+"}> but was: <{"test2":123}>
                    """);
    }

    @Test
    void matcherShouldMatch() {
        assertJsonEquals(
                "{\"test\": \"${json-unit.matches:positive}\"}",
                "{\"test\":1}",
                JsonAssert.withMatcher("positive", greaterThan(valueOf(0))));
    }

    @Test
    void matcherParameterShouldBeIgnored() {
        assertJsonEquals(
                "{\"test\": \"${json-unit.matches:positive}param\"}",
                "{\"test\":1}",
                JsonAssert.withMatcher("positive", greaterThan(valueOf(0))));
    }

    @Test
    void parametrizedMatcherShouldFail() {
        Matcher<?> divisionMatcher = new DivisionMatcher();
        try {
            assertJsonEquals(
                    "{\"test\": \"${json-unit.matches:isDivisibleBy}3\"}",
                    "{\"test\":5}",
                    JsonAssert.withMatcher("isDivisibleBy", divisionMatcher));
        } catch (AssertionError e) {
            assertEquals("""
                JSON documents are different:
                Matcher "isDivisibleBy" does not match value 5 in node "test". Expected value divisible by <3> but was <5>
                """, e.getMessage());
        }
    }

    @Test
    void parametrizedMatcherShouldMatch() {
        Matcher<?> divisionMatcher = new DivisionMatcher();
        assertJsonEquals(
                "{\"test\": \"${json-unit.matches:isDivisibleBy}3\"}",
                "{\"test\":6}",
                JsonAssert.withMatcher("isDivisibleBy", divisionMatcher));
    }

    @Test
    void missingParameterShouldResultInEmptyString() {
        Matcher<?> divisionMatcher = new DivisionMatcher();
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\": \"${json-unit.matches:isDivisibleBy}\"}",
                        "{\"test\":6}",
                        JsonAssert.withMatcher("isDivisibleBy", divisionMatcher)))
                .isInstanceOf(NumberFormatException.class);
    }

    @Test
    void shouldUseMultipleMatchers() {
        Matcher<?> divisionMatcher = new DivisionMatcher();
        Matcher<?> emptyMatcher = empty();

        assertJsonEquals(
                "{\"test\": \"${json-unit.matches:isDivisibleBy}3\", \"x\": \"${json-unit.matches:isEmpty}\"}",
                "{\"test\":6, \"x\": []}",
                JsonAssert.withMatcher("isDivisibleBy", divisionMatcher).withMatcher("isEmpty", emptyMatcher));
    }

    @Test
    void matcherNameShouldBeParsedUntilFirstCurlyBrace() {
        String expected = "{ \"o\" : \"${json-unit.matches:embedded}{\\\"x\\\" : \\\"y\\\"}\" }";
        String actual = "{ \"o\" : \"{\\\"x\\\" : \\\"y\\\"}\" }";

        JsonAssert.assertJsonEquals(expected, actual, JsonAssert.withMatcher("embedded", new TrueMatcher()));
    }

    @Test
    void parameterMatchingShouldWork() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\": [\"${json-unit.matches:eq}1\", \"${json-unit.matches:eq}2\"]}",
                        "{\"test\":[2, 2]}",
                        withMatcher("eq", new NumEqualsMatcher()).when(IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element test[0] to actual element test[1].
                    Matcher "eq" does not match value 2 in node "test[1]". Expected number equal to <1> but was <2>
                    """);
    }

    static class DivisionMatcher extends BaseMatcher<Object> implements ParametrizedMatcher {
        private @Nullable BigDecimal param;

        @Override
        public boolean matches(Object item) {
            return ((BigDecimal) item).remainder(param).compareTo(ZERO) == 0;
        }

        @Override
        public void describeTo(Description description) {
            description.appendText("value divisible by ").appendValue(param);
        }

        @Override
        public void setParameter(@Nullable String parameter) {
            requireNonNull(parameter, "Parameter for matcher cannot be null");
            this.param = new BigDecimal(parameter);
        }
    }

    private static class TrueMatcher extends BaseMatcher<Object> implements ParametrizedMatcher {
        private @Nullable String param;

        @Override
        public boolean matches(Object item) {
            return true;
        }

        @Override
        public void describeTo(Description description) {
            description.appendValue(param);
        }

        @Override
        public void describeMismatch(Object item, Description description) {}

        @Override
        public void setParameter(@Nullable String parameter) {
            this.param = parameter;
        }
    }

    private static class NumEqualsMatcher extends BaseMatcher<Object> implements ParametrizedMatcher {
        private @Nullable BigDecimal param;

        @Override
        public boolean matches(Object item) {
            return requireNonNull(param).compareTo((BigDecimal) item) == 0;
        }

        @Override
        public void describeTo(Description description) {
            description.appendText("number equal to ").appendValue(param);
        }

        @Override
        public void setParameter(@Nullable String parameter) {
            requireNonNull(parameter, "Parameter for matcher cannot be null");
            this.param = new BigDecimal(parameter);
        }
    }

    @Test
    void pathShouldBeIgnoredForDifferentValue() {
        assertJsonEquals(
                "{\"root\":{\"test\":1, \"ignored\": 2}}",
                "{\"root\":{\"test\":1, \"ignored\": 1}}",
                JsonAssert.whenIgnoringPaths("root.ignored"));
    }

    @Test
    void pathShouldBeIgnoredForDifferentValueWithWhen() {
        assertJsonEquals(
                "{\"root\":{\"test\":1, \"ignored\": 2}}",
                "{\"root\":{\"test\":1, \"ignored\": 1}}",
                JsonAssert.when(path("root.ignored"), thenIgnore()));
    }

    @Test
    void arrayWildcardForPathIgnoring() {
        assertJsonEquals(
                "[{\"a\":1, \"b\":0},{\"a\":2, \"b\":0}]",
                "[{\"a\":1, \"b\":2},{\"a\":2, \"b\":3}]",
                JsonAssert.whenIgnoringPaths("[*].b"));
    }

    @Test
    void arrayWildcardForPathIgnoringWithRootPrefix() {
        assertJsonEquals(
                "{\"root\":{\"array\":[{\"a\":1, \"b\":0},{\"a\":2, \"b\":0}]}}",
                "{\"root\":{\"array\":[{\"a\":1, \"b\":2},{\"a\":2, \"b\":3}]}}",
                JsonAssert.whenIgnoringPaths("$.root.array[*].b"));
    }

    @Test
    void arrayWildcardForPathIgnoringArrayOrder() {
        assertJsonEquals(
                "[{\"a\":1, \"b\":0},{\"a\":2, \"b\":0}]",
                "[{\"a\":2, \"b\":2},{\"a\":1, \"b\":3}]",
                JsonAssert.whenIgnoringPaths("[*].b").when(IGNORING_ARRAY_ORDER));
    }

    @Test
    void inPathShouldWork() {
        assertJsonEquals("[1]", inPath("{\"root\":{\"test\":1, \"ignored\": 2}}", "$..test"));
    }

    @Test
    void arrayWildcardShouldWorkWhenIgnoringArrayOrder() {
        String expected = """
            {
              "calendars": [
                {
                  "dates": [
                    {
                      "id": "date-8c9c9ffa58fee47b47c2c1eb511c4e6c",
                      "type": "NOTIFICATION",
                      "from": 1
                    }
                  ]
                }
              ]
            }\
            """;

        String actual = """
            {
              "calendars": [
                {
                  "dates": [
                    {
                      "id": "date-8c9c9ffa58fee47b47c2c1eb511c4e6c",
                      "type": "NOTIFICATION",
                      "from": 2
                    }
                  ]
                }
              ]
            }\
            """;

        assertJsonEquals(
                expected,
                actual,
                JsonAssert.whenIgnoringPaths("calendars[*].dates[*].from").when(IGNORING_ARRAY_ORDER));
    }

    @Test
    void arrayWildcardForPathIgnoringMultidimensional() {
        assertJsonEquals(
                "[[1, 2], [3, 4], [5, 6]]", "[[2, 2], [2, 4], [2, 6]]", JsonAssert.whenIgnoringPaths("[*][0]"));
    }

    @Test
    void multidimensionalArrayCompareFailure() {
        try {
            assertJsonEquals("[[1, 2], [3, 4], [5, 6]]", "[[2, 2], [2, 4], [2, 6]]");
        } catch (AssertionError e) {
            assertEquals("""
                JSON documents are different:
                Different value found in node "[0][0]", expected: <1> but was: <2>.
                Different value found in node "[1][0]", expected: <3> but was: <2>.
                Different value found in node "[2][0]", expected: <5> but was: <2>.
                """, e.getMessage());
        }
    }

    @Test
    void arrayWildcardForPathIgnoringFail() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "[{\"a\":1, \"b\":5},{\"a\":1, \"b\":5}]",
                        "[{\"a\":1, \"b\":2},{\"a\":1, \"b\":3}]",
                        whenIgnoringPaths("[*].a")))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "[0].b", expected: <5> but was: <2>.
                    Different value found in node "[1].b", expected: <5> but was: <3>.
                    """);
    }

    @Test
    void ifMatcherDoesNotMatchReportDifference() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"test\": \"${json-unit.matches:positive}\"}",
                        "{\"test\":-1}",
                        withMatcher("positive", greaterThan(valueOf(0)))))
                .hasMessage("""
                    JSON documents are different:
                    Matcher "positive" does not match value -1 in node "test". Expected a value greater than <0> but <-1> was less than <0>
                    """);
    }

    @Test
    void failIfMatcherNotFound() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\": \"${json-unit.matches:unknown}\"}", "{\"test\":-1}"))
                .hasMessage("JSON documents are different:\nMatcher \"unknown\" not found.\n");
    }

    @Test
    void testEqualsNodeFail() {
        assertThatThrownBy(() -> assertJsonEquals(readValue("{\"test\":1}"), "{\"test\": 2}"))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <1> but was: <2>.
                    """);
    }

    @Test
    void testEqualsNodeStringFail() {
        assertThatThrownBy(() -> assertJsonEquals("{\"test\":\"a\"}", readValue("{\"test\": \"b\"}")))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "test", expected: <"a"> but was: <"b">.
                    """);
    }

    @Test
    protected void testBinary() {
        assertJsonEquals("{\"binary\":\"aGk=\"}", singletonMap("binary", "hi".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void shouldSupportJsonPath() {
        assertJsonEquals(
                /* id omitted everywhere in expected  */ """
                {
                  "name": "someName",
                  "children": [
                    {
                      "name": "someName",
                      "children": [
                      ]
                    },
                    {
                      "name": "someName",
                      "children": [
                      ]
                    }
                  ]
                }\
                """,
                /* id present in children in actual  */ """
                {
                  "name": "someName",
                  "children": [
                    {
                      "id": "randomId",
                      "name": "someName",
                      "children": [
                      ]
                    },
                    {
                      "id": "randomId",
                      "name": "someName",
                      "children": [
                      ]
                    }
                  ]
                }\
                """,
                Configuration.empty().whenIgnoringPaths("$.children[*].id"));
    }

    @Test
    void shouldSupportJsonPathWhenActualIsNull() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"name\":\"someName\"}", null, Configuration.empty().whenIgnoringPaths("$.children[*].id")))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "", expected: <{"name":"someName"}> but was: <null>.
                    """);
    }

    @Test
    void shouldSupportJsonPathInNotEquals() {
        assertThatThrownBy(() -> assertJsonNotEquals(
                        /* id omitted everywhere in expected  */ """
                        {
                          "name": "someName",
                          "children": [
                            {
                              "name": "someName",
                              "children": [
                              ]
                            },
                            {
                              "name": "someName",
                              "children": [
                              ]
                            }
                          ]
                        }\
                        """,
                        /* id present in children in actual  */ """
                        {
                          "name": "someName",
                          "children": [
                            {
                              "id": "randomId",
                              "name": "someName",
                              "children": [
                              ]
                            },
                            {
                              "id": "randomId",
                              "name": "someName",
                              "children": [
                              ]
                            }
                          ]
                        }\
                        """,
                        Configuration.empty().whenIgnoringPaths("$.children[*].id")))
                .hasMessage("Expected different values but the values were equal.");
    }

    @Test
    void shouldCompareArrays() {
        String actualFileM = "{\"skeletonKeys\":["
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":81,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":47,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-1\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":120,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":110,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":93,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":136,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":156,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":96,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":247,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":8,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":124,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-1\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":162,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":182,\"child\":true},"
                + "{\"contentId\":\"d04b643f-c74b-5f3f-8042-5a5346a2c34a\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":0,\"child\":false},"
                + "{\"contentId\":\"d04b643f-c74b-5f3f-8042-5a5346a2c34a\",\"namespace\":\"testcustomer-bulk-client-1\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":0,\"child\":false}"
                + "]}";

        String expectedFileM = "{\"skeletonKeys\":["
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":81,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":47,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-1\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":120,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":110,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":93,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":136,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":156,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":96,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":247,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":8,\"child\":true},"
                + "{\"contentId\":\"category::samplecategory\",\"namespace\":\"testcustomer-bulk-client-3\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":124,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-1\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":162,\"child\":true},"
                + "{\"contentId\":\"product::product11\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":182,\"child\":true},"
                + "{\"contentId\":\"d04b643f-c74b-5f3f-8042-5a5346a2c34a\",\"namespace\":\"testcustomer-bulk-client-2\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":0,\"child\":false},"
                + "{\"contentId\":\"d04b643f-c74b-5f3f-8042-5a5346a2c34a\",\"namespace\":\"testcustomer-bulk-client-1\",\"type\":\"contributor\",\"dateString\":\"\",\"sortIndex\":0,\"child\":false}"
                + "]}";

        assertThatThrownBy(() -> assertJsonEquals(
                        actualFileM,
                        expectedFileM,
                        when(IGNORING_ARRAY_ORDER).whenIgnoringPaths("skeletonKeys[*].sortIndex")))
                .hasMessage("""
                    JSON documents are different:
                    Different value found when comparing expected array element skeletonKeys[10] to actual element skeletonKeys[10].
                    Different value found in node "skeletonKeys[10].namespace", expected: <"testcustomer-bulk-client-2"> but was: <"testcustomer-bulk-client-3">.
                    """);
    }

    @Test
    void shouldCompareLongArrays() {
        String expected =
                "[1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1]";

        String actual =
                "[1,8,9,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1]";

        assertThatThrownBy(() -> assertJsonEquals(expected, actual, when(IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Array "" has different content. Missing values: [1, 1], extra values: [8, 9], expected: <[1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1]> but was: <[1,8,9,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1]>
                    """);
    }

    @Test
    void shouldCompareLongArraysWithTwoEquivalentSets() {
        String expected =
                "[1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5]";

        String actual =
                "[1,8,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,5,9,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5]";

        assertThatThrownBy(() -> assertJsonEquals(expected, actual, when(IGNORING_ARRAY_ORDER)))
                .hasMessage("""
                    JSON documents are different:
                    Array "" has different content. Missing values: [1, 5], extra values: [8, 9], expected: <[1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5]> but was: <[1,8,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,5,9,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5]>
                    """);
    }

    @Test
    void shouldUseRightValuesWhenComparingArrays() {
        assertJsonEquals("[\"${json-unit.ignore}\",\"${json-unit.ignore}\",2]", "[1,2,1]", when(IGNORING_ARRAY_ORDER));
    }

    @Test
    void shouldIgnoreArrayOrderInSpecificPath() {
        assertJsonEquals(
                "[{\"b\":[1,2,3]},{\"b\":[4,5,6]}]",
                "[{\"b\":[2,1,3]},{\"b\":[6,4,5]}]",
                when(path("[*].b"), then(IGNORING_ARRAY_ORDER)));
    }

    @Test
    void shouldNotIgnoreArrayOrderWhenNotSpecified() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "[{\"b\":[1,2,3]},{\"b\":[4,5,6]}]",
                        "[{\"b\":[6,4,5]},{\"b\":[2,1,3]}]",
                        when(path("[*].b"), then(IGNORING_ARRAY_ORDER))))
                .hasMessage("""
                    JSON documents are different:
                    Array "[0].b" has different content. Missing values: [1, 2, 3], extra values: [6, 4, 5], expected: <[1,2,3]> but was: <[6,4,5]>
                    Array "[1].b" has different content. Missing values: [4, 5, 6], extra values: [2, 1, 3], expected: <[4,5,6]> but was: <[2,1,3]>
                    """);
    }

    @Test
    void shouldExcludeIgnoringArrayOrderFromPath() {
        assertJsonEquals(
                "[{\"b\":[1,2,3]},{\"b\":[4,5,6]}]",
                "[{\"b\":[4,5,6]},{\"b\":[1,2,3]}]",
                when(IGNORING_ARRAY_ORDER).when(path("[*].b"), thenNot(IGNORING_ARRAY_ORDER)));
    }

    @Test
    void shouldExcludeIgnoringArrayOrderFromPathAndIgnoreInRoot() {
        assertJsonEquals(
                "[{\"b\":[1,2,3]},{\"b\":[4,5,6]}]",
                "[{\"b\":[4,5,6]},{\"b\":[1,2,3]}]",
                when(rootPath(), then(IGNORING_ARRAY_ORDER)).when(path("[*].b"), thenNot(IGNORING_ARRAY_ORDER)));
    }

    @Test
    void shouldIgnoreArrayOrderEverywhereButTheFirstElement() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "[{\"b\":[1,2,3]},{\"b\":[4,5,6]},{\"b\":[7,8,9]}]",
                        "[{\"b\":[1,3,2]},{\"b\":[5,4,6]},{\"b\":[8,7,9]}]",
                        when(path("[*].b"), then(IGNORING_ARRAY_ORDER))
                                .when(path("[0].b"), thenNot(IGNORING_ARRAY_ORDER))))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "[0].b[1]", expected: <2> but was: <3>.
                    Different value found in node "[0].b[2]", expected: <3> but was: <2>.
                    """);
    }

    @Test
    void shouldIgnoreArrayOrderInSeveralSpecificPaths() {
        assertJsonEquals(
                "[{\"b\":[1,2,3],\"c\":[-1,-2,-3]},{\"b\":[4,5,6],\"c\":[-4,-5,-6]}]",
                "[{\"b\":[3,1,2],\"c\":[-2,-3,-1]},{\"b\":[6,5,4],\"c\":[-5,-4,-6]}]",
                when(paths("[*].b", "[*].c"), then(IGNORING_ARRAY_ORDER)));
    }

    @Test
    void shouldTreatNullAsAbsentInSpecificPath() {
        assertJsonEquals("{\"a\":1}", "{\"a\":1,\"b\":null}", when(path("b"), then(TREATING_NULL_AS_ABSENT)));
    }

    @Test
    void shouldNotTreatNullAsAbsentWhenNotSpecified() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"a\":1}", "{\"a\":1,\"b\":null,\"c\":null}", when(path("b"), then(TREATING_NULL_AS_ABSENT))))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "", extra: "c", expected: <{"a":1}> but was: <{"a":1,"b":null,"c":null}>
                    """);
    }

    @Test
    void shouldIgnoreExtraFieldsInSpecificPath() {
        assertJsonEquals(
                "{\"a\":{\"a1\":1}}", "{\"a\":{\"a1\":1,\"a2\":2}}", when(path("a"), then(IGNORING_EXTRA_FIELDS)));
    }

    @Test
    void shouldNotIgnoreExtraFieldsWhenNotSpecified() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"a\":{\"a1\":1},\"b\":{\"b1\":1}}",
                        "{\"a\":{\"a1\":1,\"a2\":2},\"b\":{\"b1\":1,\"b2\":2}}",
                        when(path("a"), then(IGNORING_EXTRA_FIELDS))))
                .hasMessage("""
                    JSON documents are different:
                    Different keys found in node "b", extra: "b.b2", expected: <{"b1":1}> but was: <{"b1":1,"b2":2}>
                    """);
    }

    @Test
    void shouldIgnoreExtraArrayItemsInSpecificPath() {
        assertJsonEquals("{\"a\":[1,2]}", "{\"a\":[1,2,3]}", when(path("a"), then(IGNORING_EXTRA_ARRAY_ITEMS)));
    }

    @Test
    void shouldNotIgnoreExtraArrayItemsWhenNotSpecified() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"a\":[1,2],\"b\":[1,2]}",
                        "{\"a\":[1,2,3],\"b\":[1,2,3]}",
                        when(path("a"), then(IGNORING_EXTRA_ARRAY_ITEMS))))
                .hasMessage("""
                    JSON documents are different:
                    Array "b" has different length, expected: <2> but was: <3>.
                    Array "b" has different content. Extra values: [3], expected: <[1,2]> but was: <[1,2,3]>
                    """);
    }

    @Test
    void shouldIgnoreValuesInSpecificPath() {
        assertJsonEquals(
                "{\"a\":1,\"b\":\"string\"}",
                "{\"a\":2,\"b\":\"string2\"}",
                when(paths("a", "b"), then(IGNORING_VALUES)));
    }

    @Test
    void shouldNotIgnoreValuesWhenNotSpecified() {
        assertThatThrownBy(() -> assertJsonEquals(
                        "{\"a\":1,\"b\":\"string\",\"c\":2}",
                        "{\"a\":2,\"b\":\"string2\",\"c\":3}",
                        when(paths("a", "b"), then(IGNORING_VALUES))))
                .hasMessage("""
                    JSON documents are different:
                    Different value found in node "c", expected: <2> but was: <3>.
                    """);
    }

    @Test
    void assertSame() {
        String s = "{ \"a\": 0.0 }";
        assertJsonEquals(s, s);
    }

    protected abstract @Nullable Object readValue(String value);
}
