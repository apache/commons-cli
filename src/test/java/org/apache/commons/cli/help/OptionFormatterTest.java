/*
  Licensed to the Apache Software Foundation (ASF) under one or more
  contributor license agreements.  See the NOTICE file distributed with
  this work for additional information regarding copyright ownership.
  The ASF licenses this file to You under the Apache License, Version 2.0
  (the "License"); you may not use this file except in compliance with
  the License.  You may obtain a copy of the License at

      https://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.
 */
package org.apache.commons.cli.help;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import org.apache.commons.cli.DeprecatedAttributes;
import org.apache.commons.cli.Option;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests {@link OptionFormatter}.
 */
class OptionFormatterTest {

    private static Stream<Arguments> copyConstructorSeparators() {
        return Stream.of(
                Arguments.of(OptionFormatter.builder(), "[-o <arg>]"),
                Arguments.of(OptionFormatter.builder().setOptArgSeparator("="), "[-o=<arg>]"),
                Arguments.of(OptionFormatter.builder().setOptArgSeparator(""), "[-o<arg>]"),
                Arguments.of(OptionFormatter.builder().setOptArgSeparator(null), "[-o<arg>]"));
    }

    public static Stream<Arguments> deprecatedAttributesData() {
        final List<Arguments> lst = new ArrayList<>();

        final DeprecatedAttributes.Builder daBuilder = DeprecatedAttributes.builder();
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated]"));

        daBuilder.setSince("now");
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated since now]"));

        daBuilder.setForRemoval(true);
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated for removal since now]"));

        daBuilder.setSince(null);
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated for removal]"));

        daBuilder.setForRemoval(false);
        daBuilder.setDescription("Use something else");
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated. Use something else]"));

        daBuilder.setForRemoval(true);
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated for removal. Use something else]"));

        daBuilder.setForRemoval(false);
        daBuilder.setSince("then");
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated since then. Use something else]"));

        daBuilder.setForRemoval(true);
        lst.add(Arguments.of(daBuilder.get(), "[Deprecated for removal since then. Use something else]"));

        return lst.stream();
    }

    private void assertEquivalent(final OptionFormatter formatter, final OptionFormatter formatter2) {
        assertEquals(formatter.toSyntaxOption(), formatter2.toSyntaxOption());
        assertEquals(formatter.toSyntaxOption(true), formatter2.toSyntaxOption(true));
        assertEquals(formatter.toSyntaxOption(false), formatter2.toSyntaxOption(false));
        assertEquals(formatter.getOpt(), formatter2.getOpt());
        assertEquals(formatter.getLongOpt(), formatter2.getLongOpt());
        assertEquals(formatter.getBothOpt(), formatter2.getBothOpt());
        assertEquals(formatter.getDescription(), formatter2.getDescription());
        assertEquals(formatter.getArgName(), formatter2.getArgName());
        assertEquals(formatter.toOptional("foo"), formatter2.toOptional("foo"));
    }

    @Test
    void testAsOptional() {
        OptionFormatter underTest;
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();

        underTest = OptionFormatter.from(option);
        assertEquals("[what]", underTest.toOptional("what"));
        assertEquals("", underTest.toOptional(""), "empty string should return empty string");
        assertEquals("", underTest.toOptional(null), "null should return empty string");

        underTest = OptionFormatter.builder().setOptionalDelimiters("-> ", " <-").build(option);
        assertEquals("-> what <-", underTest.toOptional("what"));

    }

    @Test
    void testAsSyntaxOption() {
        OptionFormatter underTest;

        Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        underTest = OptionFormatter.from(option);
        assertEquals("[-o <arg>]", underTest.toSyntaxOption(), "optional arg failed");

        option = Option.builder().option("o").longOpt("opt").hasArg().argName("other").get();
        underTest = OptionFormatter.from(option);
        assertEquals("[-o <other>]", underTest.toSyntaxOption(), "optional 'other' arg failed");

        option = Option.builder().option("o").longOpt("opt").hasArg().required().argName("other").get();
        underTest = OptionFormatter.from(option);
        assertEquals("-o <other>", underTest.toSyntaxOption(), "required 'other' arg failed");

        option = Option.builder().option("o").longOpt("opt").required().argName("other").get();
        underTest = OptionFormatter.from(option);
        assertEquals("-o", underTest.toSyntaxOption(), "required no arg failed");

        option = Option.builder().option("o").argName("other").get();
        underTest = OptionFormatter.from(option);
        assertEquals("[-o]", underTest.toSyntaxOption(), "optional option without an argument failed");

        option = Option.builder().longOpt("opt").hasArg().argName("other").get();
        underTest = OptionFormatter.from(option);
        assertEquals("[--opt <other>]", underTest.toSyntaxOption(), "optional longOpt 'other' arg failed");

        option = Option.builder().longOpt("opt").required().hasArg().argName("other").get();
        underTest = OptionFormatter.from(option);
        assertEquals("--opt <other>", underTest.toSyntaxOption(), "required longOpt 'other' arg failed");

        option = Option.builder().option("ot").longOpt("opt").hasArg().get();
        underTest = OptionFormatter.from(option);
        assertEquals("[-ot <arg>]", underTest.toSyntaxOption(), "optional multi char opt arg failed");
    }

    @Test
    void testBuilderReusePreservesArgumentNameDelimiters() {
        final Option option = Option.builder("o").hasArg().get();
        final OptionFormatter.Builder builder = OptionFormatter.builder();
        final OptionFormatter first = builder.build(option);
        final OptionFormatter second = builder.setArgumentNameDelimiters("(", ")").build(option);

        assertEquals("<arg>", first.getArgName());
        assertEquals("[-o <arg>]", first.toSyntaxOption());
        assertEquals("[-o (arg)]", second.toSyntaxOption());
    }

    @Test
    void testBuilderReusePreservesOptionalDelimiters() {
        final Option option = Option.builder("v").optionalArg(true).argName("LEVEL").get();
        final OptionFormatter.Builder builder = OptionFormatter.builder().setOptionalDelimiters("{", "}");
        final OptionFormatter first = builder.build(option);
        final OptionFormatter second = builder.setOptionalDelimiters("(", ")").build(option);

        assertEquals("{-v {<LEVEL>}}", first.toSyntaxOption());
        assertEquals("(-v (<LEVEL>))", second.toSyntaxOption());
    }

    @Test
    void testCli343Part1() {
        assertThrows(IllegalStateException.class, () -> Option.builder().required(false).build());
        assertThrows(IllegalStateException.class, () -> Option.builder().required(false).get());
    }

    @Test
    void testCli343Part2() {
        assertThrows(IllegalStateException.class, () -> Option.builder().desc("description").build());
        assertThrows(IllegalStateException.class, () -> Option.builder().desc("description").get());
    }

    @ParameterizedTest(name = "{index} {0}")
    @MethodSource("deprecatedAttributesData")
    void testComplexDeprecationFormat(final DeprecatedAttributes da, final String expected) {
        final Option.Builder builder = Option.builder("o").deprecated(da);
        final Option.Builder builderWithDesc = Option.builder("o").desc("The description").deprecated(da);

        assertEquals(expected, OptionFormatter.COMPLEX_DEPRECATED_FORMAT.apply(builder.get()));
        assertEquals(expected + " The description", OptionFormatter.COMPLEX_DEPRECATED_FORMAT.apply(builderWithDesc.get()));
    }

    @Test
    void testCopyConstructor() {
        final Function<Option, String> depFunc = o -> "Ooo Deprecated";
        final BiFunction<OptionFormatter, Boolean, String> fmtFunc = (o, b) -> "Yep, it worked";
        // @formatter:off
        final OptionFormatter.Builder builder = OptionFormatter.builder()
                .setLongOptPrefix("l")
                .setOptPrefix("s")
                .setArgumentNameDelimiters("{", "}")
                .setDefaultArgName("Some Argument")
                .setOptSeparator(" and ")
                .setOptionalDelimiters("?>", "<?")
                .setSyntaxFormatFunction(fmtFunc)
                .setDeprecatedFormatFunction(depFunc);
        // @formatter:on

        Option option = Option.builder("o").longOpt("opt").get();

        OptionFormatter formatter = builder.build(option);
        OptionFormatter.Builder builder2 = new OptionFormatter.Builder(formatter);
        assertEquivalent(formatter, builder2.build(option));

        option = Option.builder("o").longOpt("opt").deprecated().required().get();
        formatter = builder.build(option);
        builder2 = new OptionFormatter.Builder(formatter);
        assertEquivalent(formatter, builder2.build(option));
    }

    @Test
    void testCopyConstructorCustomSyntaxFunction() {
        final Option option = Option.builder("o").hasArg().get();
        final OptionFormatter original = OptionFormatter.builder().setOptArgSeparator("=").setSyntaxFormatFunction((o, required) -> "custom").build(option);
        final OptionFormatter.Builder copy = new OptionFormatter.Builder(original);

        assertEquals("custom", copy.build(option).toSyntaxOption());
        assertEquals("[-o=<arg>]", copy.setSyntaxFormatFunction(null).build(option).toSyntaxOption());
        assertEquals("custom", original.toSyntaxOption());
    }

    @ParameterizedTest
    @MethodSource("copyConstructorSeparators")
    void testCopyConstructorOptArgSeparator(final OptionFormatter.Builder builder, final String expected) {
        final Option option = Option.builder("o").longOpt("opt").hasArg().get();
        final OptionFormatter original = builder.build(option);
        final OptionFormatter.Builder copy = new OptionFormatter.Builder(original);

        assertEquals(expected, original.toSyntaxOption());
        assertEquivalent(original, copy.build(option));
        assertEquivalent(original, copy.setSyntaxFormatFunction(null).build(option));
    }

    @ParameterizedTest
    @CsvSource({ ":, [-o:<arg>], --out:<file>", "'', [-o<arg>], --out<file>", ", [-o<arg>], --out<file>" })
    void testCopyConstructorOverrideOptArgSeparator(final String separator, final String expectedShort, final String expectedLong) {
        final Option shortOption = Option.builder("o").longOpt("opt").hasArg().get();
        final Option longOption = Option.builder().longOpt("out").hasArg().argName("file").required().get();
        final OptionFormatter original = OptionFormatter.builder().setOptArgSeparator("=").build(shortOption);
        final OptionFormatter.Builder copy = new OptionFormatter.Builder(original).setOptArgSeparator(separator);

        assertEquals(expectedShort, copy.build(shortOption).toSyntaxOption());
        assertEquals(expectedLong, copy.build(longOption).toSyntaxOption());
        assertEquals("[-v]", copy.build(Option.builder("v").get()).toSyntaxOption());
        assertEquals("[-o=<arg>]", original.toSyntaxOption());
    }

    @Test
    void testDefaultSyntaxFormat() {

        Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        OptionFormatter formatter = OptionFormatter.from(option);
        assertEquals("[-o <arg>]", formatter.toSyntaxOption());
        assertEquals("-o <arg>", formatter.toSyntaxOption(true));

        option = Option.builder().option("o").longOpt("opt").hasArg().required().get();
        formatter = OptionFormatter.from(option);
        assertEquals("-o <arg>", formatter.toSyntaxOption());
        assertEquals("[-o <arg>]", formatter.toSyntaxOption(false));
    }

    @Test
    void testGetBothOpt() {
        OptionFormatter underTest;

        Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        underTest = OptionFormatter.from(option);
        assertEquals("-o, --opt", underTest.getBothOpt());

        option = Option.builder().longOpt("opt").hasArg().get();
        underTest = OptionFormatter.from(option);
        assertEquals("--opt", underTest.getBothOpt());

        option = Option.builder().option("o").hasArg().get();
        underTest = OptionFormatter.from(option);
        assertEquals("-o", underTest.getBothOpt());
    }

    @Test
    void testGetDescription() {
        final Option normalOption = Option.builder().option("o").longOpt("one").hasArg().desc("The description").get();

        final Option deprecatedOption = Option.builder().option("o").longOpt("one").hasArg().desc("The description").deprecated().get();

        final Option deprecatedOptionWithAttributes = Option.builder().option("o").longOpt("one").hasArg().desc("The description")
        .deprecated(DeprecatedAttributes.builder().setForRemoval(true).setSince("now").setDescription("Use something else").get()).get();

        assertEquals("The description", OptionFormatter.from(normalOption).getDescription(), "normal option failure");
        assertEquals("The description", OptionFormatter.from(deprecatedOption).getDescription(), "deprecated option failure");
        assertEquals("The description", OptionFormatter.from(deprecatedOptionWithAttributes).getDescription(), "complex deprecated option failure");

        OptionFormatter.Builder builder = OptionFormatter.builder().setDeprecatedFormatFunction(OptionFormatter.SIMPLE_DEPRECATED_FORMAT);

        assertEquals("The description", builder.build(normalOption).getDescription(), "normal option failure");
        assertEquals("[Deprecated] The description", builder.build(deprecatedOption).getDescription(), "deprecated option failure");
        assertEquals("[Deprecated] The description", builder.build(deprecatedOptionWithAttributes).getDescription(), "complex deprecated option failure");

        builder = OptionFormatter.builder().setDeprecatedFormatFunction(OptionFormatter.COMPLEX_DEPRECATED_FORMAT);

        assertEquals("The description", builder.build(normalOption).getDescription(), "normal option failure");
        assertEquals("[Deprecated] The description", builder.build(deprecatedOption).getDescription(), "deprecated option failure");
        assertEquals("[Deprecated for removal since now. Use something else] The description", builder.build(deprecatedOptionWithAttributes).getDescription(),
                "complex deprecated option failure");
    }

    @ParameterizedTest
    @CsvSource({ "' ', -v {(LEVEL)}", "=, -v{=(LEVEL)}", "' = ', -v {= (LEVEL)}", "'', -v{(LEVEL)}", ", -v{(LEVEL)}" })
    void testOptionalArgumentDelimiters(final String separator, final String expected) {
        final Option option = Option.builder("v").optionalArg(true).argName("LEVEL").get();
        final OptionFormatter formatter = OptionFormatter.builder().setOptionalDelimiters("{", "}").setArgumentNameDelimiters("(", ")")
                .setOptArgSeparator(separator).build(option);
        assertEquals("(LEVEL)", formatter.getArgName());
        assertEquals(expected, formatter.toSyntaxOption(true));
        assertEquals("{" + expected + "}", formatter.toSyntaxOption(false));
    }

    @Test
    void testOptionalArgumentWithZeroArguments() {
        final Option option = Option.builder("v").optionalArg(true).numberOfArgs(0).get();
        assertEquals("[-v]", OptionFormatter.builder().setOptArgSeparator("=").build(option).toSyntaxOption());
    }

    @Test
    void testSetArgumentNameDelimiters() {
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        OptionFormatter.Builder builder = OptionFormatter.builder().setArgumentNameDelimiters("with argument named ", ".");
        assertEquals("with argument named arg.", builder.build(option).getArgName());

        builder = OptionFormatter.builder().setArgumentNameDelimiters(null, "");
        assertEquals("arg", builder.build(option).getArgName());

        builder = OptionFormatter.builder().setArgumentNameDelimiters("", null);
        assertEquals("arg", builder.build(option).getArgName());

    }

    @Test
    void testSetDefaultArgName() {
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        OptionFormatter.Builder builder = OptionFormatter.builder().setDefaultArgName("foo");
        assertEquals("<foo>", builder.build(option).getArgName());

        builder = OptionFormatter.builder().setDefaultArgName("");
        assertEquals("<arg>", builder.build(option).getArgName());

        builder = OptionFormatter.builder().setDefaultArgName(null);
        assertEquals("<arg>", builder.build(option).getArgName());
    }

    @Test
    void testSetLongOptPrefix() {
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        OptionFormatter.Builder builder = OptionFormatter.builder().setLongOptPrefix("fo");
        assertEquals("foopt", builder.build(option).getLongOpt());

        builder = OptionFormatter.builder().setLongOptPrefix("");
        assertEquals("opt", builder.build(option).getLongOpt());

        builder = OptionFormatter.builder().setLongOptPrefix(null);
        assertEquals("opt", builder.build(option).getLongOpt());
    }

    @Test
    void testSetOptArgumentSeparator() {
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        OptionFormatter.Builder builder = OptionFormatter.builder().setOptArgSeparator(" with argument named ");
        assertEquals("[-o with argument named <arg>]", builder.build(option).toSyntaxOption());

        builder = OptionFormatter.builder().setOptArgSeparator(null);
        assertEquals("[-o<arg>]", builder.build(option).toSyntaxOption());

        builder = OptionFormatter.builder().setOptArgSeparator("=");
        assertEquals("[-o=<arg>]", builder.build(option).toSyntaxOption());
    }

    @Test
    void testSetOptSeparator() {
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();
        OptionFormatter.Builder builder = OptionFormatter.builder().setOptSeparator(" and ");
        assertEquals("-o and --opt", builder.build(option).getBothOpt());

        builder = OptionFormatter.builder().setOptSeparator("");
        assertEquals("-o--opt", builder.build(option).getBothOpt(), "An empty string should omit the separator");

        builder = OptionFormatter.builder().setOptSeparator(null);
        assertEquals("-o--opt", builder.build(option).getBothOpt(), "A null string should omit the separator");
    }

    @Test
    void testSetSyntaxFormatFunction() {
        final BiFunction<OptionFormatter, Boolean, String> func = (o, b) -> "Yep, it worked";
        final Option option = Option.builder().option("o").longOpt("opt").hasArg().get();

        OptionFormatter.Builder builder = OptionFormatter.builder().setSyntaxFormatFunction(func);
        assertEquals("Yep, it worked", builder.build(option).toSyntaxOption());

        builder = OptionFormatter.builder().setSyntaxFormatFunction(null);
        assertEquals("[-o <arg>]", builder.build(option).toSyntaxOption());
    }
}
