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

package org.apache.commons.cli;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

import org.apache.commons.cli.DefaultParser.Builder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ArgumentsProvider;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class DefaultParserTest extends AbstractParserTestCase {

    /** Looks up options registered with lowercase names regardless of the input case. */
    private static class CaseInsensitiveOptions extends Options {

        private static final long serialVersionUID = 1L;

        private static String normalize(final String name) {
            return name == null ? null : name.toLowerCase(Locale.ROOT);
        }

        @Override
        public List<String> getMatchingOptions(final String opt) {
            return super.getMatchingOptions(normalize(opt));
        }

        @Override
        public Option getOption(final String opt) {
            return super.getOption(normalize(opt));
        }

        @Override
        public boolean hasLongOption(final String opt) {
            return super.hasLongOption(normalize(opt));
        }

        @Override
        public boolean hasOption(final String opt) {
            return super.hasOption(normalize(opt));
        }

        @Override
        public boolean hasShortOption(final String opt) {
            return super.hasShortOption(normalize(opt));
        }
    }

    static class ExternalArgumentsProvider implements ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(final ExtensionContext context) {
            return Stream.of(
                    /* Arguments:
                     * 1. test case name
                     * 2. parser
                     * 3. input string
                     * 4. expected option value
                     * 5. checked option
                     * 6. assertion message
                     */
                    Arguments.of(
                            "Long option quote handling DEFAULT behavior",
                            DefaultParser.builder().get(),
                            new String[]{"--bfile", "\"quoted string\""},
                            "quoted string",
                            "b",
                            "Confirm --bfile=\"arg\" strips quotes"
                    ),
                    Arguments.of(
                            "Long option with equals quote handling DEFAULT behavior",
                            DefaultParser.builder().get(),
                            new String[]{"--bfile=\"quoted string\""},
                            "\"quoted string\"",
                            "b",
                            "Confirm --bfile=\"arg\" keeps quotes"
                    ),
                    Arguments.of(
                            "Short option quote handling DEFAULT behavior",
                            DefaultParser.builder().get(),
                            new String[]{"-b", "\"quoted string\""},
                            "quoted string",
                            "b",
                            "Confirm -b\"arg\" strips quotes"
                    ),
                    Arguments.of(
                            "Short option concatenated quote handling DEFAULT behavior",
                            DefaultParser.builder().get(),
                            new String[]{"-b\"quoted string\""},
                            "\"quoted string\"",
                            "b",
                            "Confirm -b\"arg\" keeps quotes"
                    ),
                    Arguments.of(
                            "Long option quote handling WITHOUT strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(false).get(),
                            new String[]{"--bfile", "\"quoted string\""},
                            "\"quoted string\"",
                            "b",
                            "Confirm --bfile \"arg\" keeps quotes"
                    ),
                    Arguments.of(
                            "Long option with equals quote handling WITHOUT strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(false).get(),
                            new String[]{"--bfile=\"quoted string\""},
                            "\"quoted string\"",
                            "b",
                            "Confirm --bfile=\"arg\" keeps quotes"
                    ),
                    Arguments.of(
                            "Short option quote handling WITHOUT strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(false).get(),
                            new String[]{"-b", "\"quoted string\""},
                            "\"quoted string\"",
                            "b",
                            "Confirm -b\"arg\" keeps quotes"
                    ),
                    Arguments.of(
                            "Short option concatenated quote handling WITHOUT strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(false).get(),
                            new String[]{"-b\"quoted string\""},
                            "\"quoted string\"",
                            "b",
                            "Confirm -b\"arg\" keeps quotes"
                    ),
                    Arguments.of(
                            "Long option quote handling WITH strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(true).get(),
                            new String[]{"--bfile", "\"quoted string\""},
                            "quoted string",
                            "b",
                            "Confirm --bfile \"arg\" strips quotes"
                    ),
                    Arguments.of(
                            "Long option With Equals Quote Handling WITH Strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(true).get(),
                            new String[]{"--bfile=\"quoted string\""},
                            "quoted string",
                            "b",
                            "Confirm --bfile=\"arg\" strips quotes"
                    ),
                    Arguments.of(
                            "Short option quote handling WITH strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(true).get(),
                            new String[]{"-b", "\"quoted string\""},
                            "quoted string",
                            "b",
                            "Confirm -b \"arg\" strips quotes"
                    ),
                    Arguments.of(
                            "Short option concatenated quote handling WITH strip",
                            DefaultParser.builder().setStripLeadingAndTrailingQuotes(true).get(),
                            new String[]{"-b\"quoted string\""},
                            "quoted string",
                            "b",
                            "Confirm -b\"arg\" strips quotes"
                    )
            );
        }
    }

    private static Stream<Option> fixedArityOptions() {
        return Stream.of(
                Option.builder("p").numberOfArgs(2).get(),
                Option.builder("p").numberOfArgs(2).valueSeparator(',').get(),
                Option.builder("p").numberOfArgs(3).valueSeparator('=').get(),
                Option.builder("pair").numberOfArgs(2).valueSeparator('=').get());
    }

    private static Stream<Arguments> quoteHandlingModes(final String value, final String expectedWhenEnabled) {
        return Stream.of(
                Arguments.of(null, value, value),
                Arguments.of(false, value, value),
                Arguments.of(true, value, expectedWhenEnabled));
    }

    private static Stream<Arguments> quoteHandlingWithEquals() {
        return Stream.of(
                quoteHandlingModes("\"quoted string\"", "quoted string"),
                quoteHandlingModes("\"\"", ""),
                quoteHandlingModes("\"a=b\"", "a=b"),
                quoteHandlingModes("value", "value"),
                quoteHandlingModes("\"value", "\"value"),
                quoteHandlingModes("value\"", "value\""),
                quoteHandlingModes("\"a\"b\"", "\"a\"b\"")).flatMap(cases -> cases);
    }

    private static Stream<Arguments> singleLetterLongAliasNonOptionActions() {
        return Stream.of(
                Arguments.of(DefaultParser.NonOptionAction.IGNORE, true, new String[0]),
                Arguments.of(DefaultParser.NonOptionAction.SKIP, true, new String[] { "-aec" }),
                Arguments.of(DefaultParser.NonOptionAction.STOP, false, new String[] { "ec", "-x" }));
    }

    private static Stream<Arguments> zeroArgsNonOptionActions() {
        return Stream.of(
                Arguments.of(DefaultParser.NonOptionAction.IGNORE, true, new String[0]),
                Arguments.of(DefaultParser.NonOptionAction.SKIP, true, new String[] { "-o=x" }),
                Arguments.of(DefaultParser.NonOptionAction.STOP, false, new String[] { "-o=x", "-a" }));
    }

    @Override
    @BeforeEach
    public void setUp() {
        super.setUp();
        parser = new DefaultParser();
    }

    @Test
    void testBuilder() {
        // @formatter:off
        final Builder builder = DefaultParser.builder()
                .setStripLeadingAndTrailingQuotes(false)
                .setAllowPartialMatching(false)
                .setDeprecatedHandler(null);
        // @formatter:on
        parser = builder.build();
        assertEquals(DefaultParser.class, parser.getClass());
        parser = builder.get();
        assertEquals(DefaultParser.class, parser.getClass());
    }

    @Test
    void testCaseInsensitiveConcatenatedOptions() throws ParseException {
        final Options options = new CaseInsensitiveOptions()
                .addOption(Option.builder("p").hasArg().optionalArg(true).get())
                .addOption("x", "First flag")
                .addOption("y", "Second flag");
        final CommandLine line = parser.parse(options, new String[] { "-p", "-Xy" });
        assertTrue(line.hasOption("p"));
        assertNull(line.getOptionValue("p"));
        assertTrue(line.hasOption("x"));
        assertTrue(line.hasOption("y"));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testCaseInsensitiveLongOptionCollidingWithShortName(final boolean allowPartialMatching) throws ParseException {
        final Options options = new CaseInsensitiveOptions().addOption("i", "input", true, "Input").addOption("input", "config", false, "Config");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final CommandLine line = parser.parse(options, new String[] { "--INPUT", "one", "--INPUT=two", "-INPUTthree", "--CONFIG" });

        assertArrayEquals(new String[] { "one", "two", "three" }, line.getOptionValues("i"));
        assertTrue(line.hasOption("config"));
        assertTrue(line.getArgList().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({ "-X, x", "-ZZ, zz", "-I, i", "-VERBOSE, verbose" })
    void testCaseInsensitiveOptionKeys(final String token, final String key) throws ParseException {
        final Options options = new CaseInsensitiveOptions()
                .addOption(Option.builder("p").hasArg().optionalArg(true).get())
                .addOption(Option.builder().longOpt("i").get())
                .addOption(Option.builder().longOpt("verbose").get())
                .addOption("x", "First flag")
                .addOption("zz", "Second flag");
        final CommandLine line = parser.parse(options, new String[] { "-p", token });
        assertTrue(line.hasOption("p"));
        assertNull(line.getOptionValue("p"));
        assertTrue(line.hasOption(key));
    }

    @Test
    void testConcatenatedShortOptionPrecedesLongAlias() throws ParseException {
        options.addOption("q", "e", false, "Long alias").addOption("e", "Short flag");
        final CommandLine line = parser.parse(options, new String[] { "-ae" });
        assertTrue(line.hasOption("a"));
        assertTrue(line.hasOption("e"));
        assertFalse(line.hasOption("q"));
    }

    @Test
    void testConcatenatedShortOptionWithoutAttachedValueAcceptsMultipleArguments() throws ParseException {
        options.addOption(Option.builder("u").hasArgs().get());
        final CommandLine line = parser.parse(options, new String[] { "-au", "one", "tail" });
        assertTrue(line.hasOption("a"));
        assertArrayEquals(new String[] { "one", "tail" }, line.getOptionValues("u"));
        assertTrue(line.getArgList().isEmpty());
    }

    @Test
    void testDeprecated() throws ParseException {
        final Set<Option> handler = new HashSet<>();
        parser = DefaultParser.builder().setDeprecatedHandler(handler::add).build();
        final Option opt1 = Option.builder().option("d1").deprecated().get();
        // @formatter:off
        final Option opt2 = Option.builder().option("d2").deprecated(DeprecatedAttributes.builder()
        .setForRemoval(true)
        .setSince("1.0")
        .setDescription("Do this instead.").get()).get();
        // @formatter:on
        final Option opt3 = Option.builder().option("a").get();
        // @formatter:off
        final CommandLine cl = parser.parse(new Options()
                .addOption(opt1)
                .addOption(opt2)
                .addOption(opt3),
                new String[] {"-d1", "-d2", "-a"});
        // @formatter:on
        // Trigger handler:
        assertTrue(cl.hasOption(opt1.getOpt()));
        assertTrue(cl.hasOption(opt2.getOpt()));
        assertTrue(cl.hasOption(opt3.getOpt()));
        // Assert handler was triggered
        assertTrue(handler.contains(opt1));
        assertTrue(handler.contains(opt2));
        assertFalse(handler.contains(opt3));
    }

    @Test
    void testExactFlagRejectsJavaPropertyValue() {
        options.addOption(Option.builder("D").hasArgs().valueSeparator('=').get());
        options.addOption("d", "Debug", false, "Debug");
        final String token = "-Debug=true";
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, ex.getOption());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testExactLongOptionPrecedesJavaProperty(final boolean allowPartialMatching) throws ParseException {
        final Option pair = Option.builder("p").longOpt("pair").numberOfArgs(2).get();
        options.addOption(pair);
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final CommandLine line = parser.parse(options, new String[] { "-pair=one", "two", "tail" });

        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues(pair));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> parser.parse(options, new String[] { "-pair=one" }));
        assertEquals(pair, ex.getOption());
    }

    @Test
    void testExactOptionLookupPrecedesJavaProperty() throws ParseException {
        final Options options = new Options() {
            private static final long serialVersionUID = 1L;

            @Override
            public Option getOption(final String opt) {
                return super.getOption(CaseInsensitiveOptions.normalize(opt));
            }
        };
        options.addOption(Option.builder("p").longOpt("pair").numberOfArgs(2).get());
        options.addOption("i", "input", true, "Input");
        final CommandLine line = parser.parse(options, new String[] { "-PAIR=one", "two" });

        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues("p"));
        assertTrue(line.getArgList().isEmpty());
        // Overriding getOption alone does not change ordinary long name matching.
        assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "-INPUT=one" }));
    }

    @Test
    void testExactShortFlagRejectsValueForPartialLongOption() throws ParseException {
        options.addOption("input", "Flag").addOption("p", "input-file", true, "File");
        final String token = "-input=data";
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, ex.getOption());
        assertEquals("data", parser.parse(options, new String[] { "--input=data" }).getOptionValue("p"));
    }

    @Test
    void testExactShortOptionPrecedesJavaProperty() throws ParseException {
        options.addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get());
        options.addOption("Dkey", true, "Key");

        final CommandLine exact = parser.parse(options, new String[] { "-Dkey=value" });
        assertEquals("value", exact.getOptionValue("Dkey"));
        assertFalse(exact.hasOption("D"));

        final CommandLine property = parser.parse(options, new String[] { "-D", "key=value" });
        assertEquals("value", property.getOptionProperties("D").getProperty("key"));
        assertFalse(property.hasOption("Dkey"));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testExactShortOptionPrecedesPartialLongOption(final boolean allowPartialMatching) throws ParseException {
        options.addOption("input", true, "Input").addOption("p", "input-file", true, "File");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final CommandLine line = parser.parse(options, new String[] { "-input", "one", "-input=two" });

        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues("input"));
        assertFalse(line.hasOption("p"));
    }

    @Test
    void testExactShortOptionWithEqualsRequiresRemainingArguments() throws ParseException {
        final Option pair = Option.builder("pair").numberOfArgs(2).get();
        options.addOption(pair);
        final CommandLine line = parser.parse(options, new String[] { "-pair=one", "two", "tail" });

        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues(pair));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> parser.parse(options, new String[] { "-pair=one" }));
        assertEquals(pair, ex.getOption());
    }

    @ParameterizedTest
    @MethodSource("fixedArityOptions")
    void testFixedArgumentCountBeforeNextOption(final Option option) {
        options.addOption(option);
        final String[] args = { "-" + option.getOpt(), "one", "-a" };
        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> parser.parse(options, args));
        assertEquals(option, ex.getOption());
    }

    @Test
    void testFixedArgumentCountIgnoresUnrelatedShortOption() throws ParseException {
        final Option pair = Option.builder().longOpt("pair").numberOfArgs(2).get();
        options.addOption(pair);
        final String[] args = { "--pair", "one" };
        assertThrows(MissingArgumentException.class, () -> parser.parse(options, args));

        options.addOption(Option.builder("p").numberOfArgs(3).get());
        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> parser.parse(options, args));
        assertEquals(pair, ex.getOption());

        final CommandLine line = parser.parse(options, new String[] { "--pair", "one", "two" });
        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues(pair));
    }

    @ParameterizedTest
    @ValueSource(strings = { "--pair=one", "-pair=one", "-x=one", "-xone", "-axone" })
    void testFixedArgumentCountWithAttachedValue(final String token) throws ParseException {
        final Option pair = Option.builder("x").longOpt("pair").numberOfArgs(2).get();
        options.addOption(pair);
        final CommandLine line = parser.parse(options, new String[] { token, "two", "tail" });
        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues(pair));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
    }

    @ParameterizedTest
    @ValueSource(strings = { "--pair=one", "-pair=one", "-x=one", "-xone", "-axone" })
    void testFixedArgumentCountWithAttachedValueMissingArgument(final String token) {
        final Option pair = Option.builder("x").longOpt("pair").numberOfArgs(2).get();
        options.addOption(pair);
        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(pair, ex.getOption());
        assertThrows(MissingArgumentException.class, () -> parser.parse(options, new String[] { token, "-a" }));
        assertThrows(MissingArgumentException.class, () -> parser.parse(options, new String[] { token, "--", "two" }));
    }

    @ParameterizedTest
    @ValueSource(strings = { "--triple=one,two", "-tone=two", "-tone,two" })
    void testFixedArgumentCountWithMultipleAttachedValues(final String token) throws ParseException {
        final Option triple = Option.builder("t").longOpt("triple").numberOfArgs(3).valueSeparator(',').get();
        options.addOption(triple);
        final CommandLine line = parser.parse(options, new String[] { token, "three", "tail" });
        assertArrayEquals(new String[] { "one", "two", "three" }, line.getOptionValues(triple));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testJavaPropertyPrecedesPartialLongOption(final boolean allowPartialMatching) throws ParseException {
        options.addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get());
        options.addOption("k", "Dkeyboard", true, "Keyboard");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final CommandLine line = parser.parse(options, new String[] { "-Dkey=value", "-Dkeyboard=us" });

        assertArrayEquals(new String[] { "key", "value" }, line.getOptionValues("D"));
        assertEquals("us", line.getOptionValue("k"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "-Dverbose", "-aDverbose" })
    void testJavaPropertyWithAttachedKeyOnly(final String token) throws ParseException {
        options.addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get());
        final CommandLine line = parser.parse(options, new String[] { token, "tail" });
        assertEquals("true", line.getOptionProperties("D").getProperty("verbose"));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
    }

    @ParameterizedTest
    @ValueSource(strings = { "-D", "--define" })
    void testJavaPropertyWithKeyOnly(final String token) throws ParseException {
        options.addOption(Option.builder("D").longOpt("define").numberOfArgs(2).valueSeparator('=').get());
        final CommandLine line = parser.parse(options, new String[] { token, "verbose" });
        assertEquals("true", line.getOptionProperties("D").getProperty("verbose"));
    }

    @Test
    void testLegacyStopAtNonOption() throws ParseException {
        final Option a = Option.builder().option("a").longOpt("first-letter").get();
        final Option b = Option.builder().option("b").longOpt("second-letter").get();
        final Option c = Option.builder().option("c").longOpt("third-letter").get();

        final Options options = new Options();
        options.addOption(a);
        options.addOption(b);
        options.addOption(c);

        final String[] args = {"-a", "-b", "-c", "-d", "arg1", "arg2"}; // -d is rogue option

        final DefaultParser parser = new DefaultParser();

        final CommandLine commandLine = parser.parse(options, args, null, true);
        assertEquals(3, commandLine.getOptions().length);
        assertEquals(3, commandLine.getArgs().length);
        assertTrue(commandLine.getArgList().contains("-d"));
        assertTrue(commandLine.getArgList().contains("arg1"));
        assertTrue(commandLine.getArgList().contains("arg2"));

        final UnrecognizedOptionException e = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, args, null, false));
        assertTrue(e.getMessage().contains("-d"));
    }

    @Test
    void testLongOnlyOptionKeepsPrecedenceOverSharedLongName() throws ParseException {
        final Option input = Option.builder().longOpt("input").hasArg().get();
        final Options options = new Options().addOption(input).addOption("i", "input", false, "Flag");
        final CommandLine line = parser.parse(options, new String[] { "--input", "one", "--inp=two", "-inputthree" });

        assertArrayEquals(new String[] { "one", "two", "three" }, line.getOptionValues(input));
        assertFalse(line.hasOption("i"));
        assertTrue(line.getArgList().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testLongOnlyOptionKeysWithSingleDash(final boolean allowPartialMatching) throws ParseException {
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final Options options = new Options()
                .addOption(Option.builder().longOpt("i").get())
                .addOption(Option.builder().longOpt("import").get())
                .addOption("x", "Flag")
                .addOption(Option.builder("p").hasArg().optionalArg(true).get());

        final CommandLine exact = parser.parse(options, new String[] { "-i", "-import" });
        assertTrue(exact.hasOption("i"));
        assertTrue(exact.hasOption("import"));

        final CommandLine combined = parser.parse(options, new String[] { "-p", "-ix" });
        assertTrue(combined.hasOption("p"));
        assertNull(combined.getOptionValue("p"));
        assertTrue(combined.hasOption("i"));
        assertTrue(combined.hasOption("x"));
    }

    @ParameterizedTest
    @CsvSource({ ", '\"two\"'", "false, '\"two\"'", "true, two" })
    void testJavaPropertyWithEqualsPreservesQuotedKey(final Boolean strip, final String expected) throws ParseException {
        options.addOption(Option.builder("D").hasArgs().valueSeparator('=').get());
        final DefaultParser defaultParser = DefaultParser.builder().setStripLeadingAndTrailingQuotes(strip).get();
        final CommandLine line = defaultParser.parse(options, new String[] { "-Dkey=one", "-D\"key\"=\"two\"" });
        final Properties properties = line.getOptionProperties("D");
        assertEquals(2, properties.size());
        assertEquals("one", properties.getProperty("key"));
        assertEquals(expected, properties.getProperty("\"key\""));
    }

    @ParameterizedTest
    @MethodSource("quoteHandlingWithEquals")
    void testJavaPropertyWithEqualsQuoteHandling(final Boolean strip, final String value, final String expected) throws ParseException {
        options.addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get());
        final DefaultParser defaultParser = DefaultParser.builder().setStripLeadingAndTrailingQuotes(strip).get();
        final CommandLine line = defaultParser.parse(options, new String[] { "-Dkey=" + value });
        assertArrayEquals(new String[] { "key", expected }, line.getOptionValues("D"));
        assertEquals(expected, line.getOptionProperties("D").getProperty("key"));
    }

    @ParameterizedTest
    @CsvSource({
        "true, --input data", "false, --input data",
        "true, --input=data", "false, --input=data",
        "true, --inp data", "true, --inp=data",
        "true, -inp data", "true, -inp=data",
        "true, -inputdata", "false, -inputdata"
    })
    void testLongOptionCollidingWithShortName(final boolean allowPartialMatching, final String input) throws ParseException {
        final Options options = new Options().addOption("i", "input", true, "Input").addOption("input", "config", false, "Config");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final CommandLine line = parser.parse(options, input.split(" "));

        assertEquals("data", line.getOptionValue("i"));
        assertFalse(line.hasOption("config"));
        assertTrue(line.getArgList().isEmpty());
    }

    @Test
    void testLongOptionCollidingWithShortNameKeepsFlagSemantics() throws ParseException {
        final Options options = new Options().addOption("x", "input", false, "Input").addOption("input", "config", true, "Config");
        final CommandLine line = parser.parse(options, new String[] { "--input", "data" });

        assertTrue(line.hasOption("x"));
        assertFalse(line.hasOption("config"));
        assertArrayEquals(new String[] { "data" }, line.getArgs());
        assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "--input=data" }));
        assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "-inputdata" }));
    }

    @Test
    void testLongOptionCollidingWithShortNamePreservesExactShortKey() throws ParseException {
        final Options options = new Options().addOption("i", "input", true, "Input").addOption("input", "config", true, "Config");
        final CommandLine line = parser.parse(options, new String[] { "-input", "one", "-input=two" });

        assertEquals("config", options.getOption("--input").getLongOpt());
        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues("config"));
        assertFalse(line.hasOption("i"));
    }

    @Test
    void testLongOptionCollisionWithPartialMatchingDisabled() throws ParseException {
        final Options options = new Options() {
            private static final long serialVersionUID = 1L;

            @Override
            public List<String> getMatchingOptions(final String opt) {
                throw new AssertionError("Unexpected partial lookup for " + opt);
            }
        };
        options.addOption("i", "input", true, "Input").addOption("input", "config", false, "Config");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(false).get();
        final CommandLine line = parser.parse(options, new String[] { "--input=one", "-inputtwo", "--config" });

        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues("i"));
        assertTrue(line.hasOption("config"));
        assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "--inp=three" }));
    }

    @ParameterizedTest
    @CsvSource({ "true, --input", "true, --inp", "false, --input" })
    void testLongOptionHonorsLookupOverrideWithOverlappingNames(final boolean allowPartialMatching, final String token) throws ParseException {
        final Option input = new Option("i", "input", true, "Input");
        final Options options = new CaseInsensitiveOptions() {
            private static final long serialVersionUID = 1L;

            @Override
            public Option getOption(final String opt) {
                return "input".equalsIgnoreCase(Util.stripLeadingHyphens(opt)) ? input : super.getOption(opt);
            }
        };
        options.addOption(input).addOption("input", "config", false, "Config").addOption("z", "i", false, "Other");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final CommandLine line = parser.parse(options, new String[] { token, "one", "--INPUT=two", "-INPUTthree" });

        assertArrayEquals(new String[] { "one", "two", "three" }, line.getOptionValues("i"));
        assertFalse(line.hasOption("config"));
        assertFalse(line.hasOption("z"));
        assertTrue(line.getArgList().isEmpty());
    }

    @Test
    void testLongOptionHonorsLookupOverrideWithoutCollision() throws ParseException {
        final Option registered = new Option("i", "input", false, "Flag");
        final Option replacement = new Option("i", "input", true, "Input");
        final Options options = new Options() {
            private static final long serialVersionUID = 1L;

            @Override
            public Option getOption(final String opt) {
                final Option option = super.getOption(opt);
                return option == registered ? replacement : option;
            }
        };
        options.addOption(registered);
        final CommandLine line = parser.parse(options, new String[] { "--input=one", "--inp=two", "-inputthree" });
        assertArrayEquals(new String[] { "one", "two", "three" }, line.getOptionValues("i"));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testLongOptionWithAttachedValue(final boolean allowPartialMatching) throws ParseException {
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final Options options = new Options().addOption(Option.builder().longOpt("Xmx").hasArg().get());
        final CommandLine line = parser.parse(options, new String[] { "-Xmx1", "-Xmx12" });
        assertArrayEquals(new String[] { "1", "12" }, line.getOptionValues("Xmx"));
    }

    @Test
    void testLongOptionWithAttachedValueAfterOptionalArgument() throws ParseException {
        options.addOption(Option.builder("p").optionalArg(true).get());
        options.addOption(Option.builder().longOpt("Xmx").hasArg().get());
        final CommandLine line = parser.parse(options, new String[] { "-p", "-Xmx1" });
        assertTrue(line.hasOption("p"));
        assertNull(line.getOptionValue("p"));
        assertEquals("1", line.getOptionValue("Xmx"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "1", "12" })
    void testLongOptionWithAttachedValueFixedArgumentCount(final String value) throws ParseException {
        final Option pair = Option.builder().longOpt("pair").numberOfArgs(2).get();
        options.addOption(pair);
        final String token = "-pair" + value;
        final CommandLine line = parser.parse(options, new String[] { token, "two", "tail" });
        assertArrayEquals(new String[] { value, "two" }, line.getOptionValues(pair));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(pair, ex.getOption());
    }

    @ParameterizedTest
    @CsvSource({ "true, XmsM, 5", "false, Xms, M5" })
    void testLongOptionWithAttachedValueLongestPrefix(final boolean hasArg, final String name, final String value) throws ParseException {
        options.addOption(Option.builder().longOpt("Xms").hasArg().get());
        options.addOption(Option.builder().longOpt("XmsM").hasArg(hasArg).get());
        final CommandLine line = parser.parse(options, new String[] { "-XmsM5" });
        assertEquals(1, line.getOptions().length);
        assertEquals(value, line.getOptionValue(name));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testLongOptionWithAttachedValuePrecedesConcatenatedShortOptions(final boolean allowPartialMatching) throws ParseException {
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(allowPartialMatching).get();
        final Options options = new Options()
                .addOption("a", "First flag")
                .addOption("b", "Second flag")
                .addOption("x", "Third flag")
                .addOption(Option.builder().longOpt("ab").hasArg().get());

        final CommandLine attached = parser.parse(options, new String[] { "-abx" });
        assertEquals("x", attached.getOptionValue("ab"));
        assertEquals(1, attached.getOptions().length);

        final CommandLine separate = parser.parse(options, new String[] { "-a", "-b", "-x" });
        assertTrue(separate.hasOption("a"));
        assertTrue(separate.hasOption("b"));
        assertTrue(separate.hasOption("x"));
        assertFalse(separate.hasOption("ab"));
    }

    @Test
    void testLongOptionWithAttachedValuePrefersExactMatch() throws ParseException {
        options.addOption(Option.builder().longOpt("Xmx").hasArg().get());
        options.addOption(Option.builder("m").longOpt("Xmx1").get());
        final CommandLine line = parser.parse(options, new String[] { "-Xmx1" });
        assertTrue(line.hasOption("Xmx1"));
        assertFalse(line.hasOption("Xmx"));
    }

    @Override
    @Test
    @Disabled("Test case handled in the parameterized tests as \"DEFAULT behavior\"")
    void testLongOptionWithEqualsQuoteHandling() throws Exception {
    }

    @ParameterizedTest
    @ValueSource(strings = { "---mo one", "---mo=one" })
    void testLongOptionWithLeadingHyphen(final String input) throws ParseException {
        options.addOption("x", "-mode", true, "Literal hyphen");
        final CommandLine line = parser.parse(options, input.split(" "));
        assertEquals("one", line.getOptionValue("x"));
        assertTrue(line.getArgList().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({ "-mode, ---MO", "--mode, ----MO" })
    void testLongOptionWithLeadingHyphensKeepsDistinctNames(final String longName, final String abbreviation) throws ParseException {
        final Option literal = Option.builder().longOpt(longName).hasArg().get();
        final Options options = new CaseInsensitiveOptions().addOption(literal).addOption("m", "mode", true, "Plain name");
        final CommandLine line = parser.parse(options, new String[] { abbreviation + "=one", "--mo=two" });

        assertEquals("one", line.getOptionValue(literal));
        assertEquals("two", line.getOptionValue("m"));
    }

    @Test
    void testLongOptionWithLeadingHyphenWithoutPartialMatching() throws ParseException {
        options.addOption("x", "-mode", true, "Literal hyphen");
        final DefaultParser parser = DefaultParser.builder().setAllowPartialMatching(false).get();
        assertEquals("one", parser.parse(options, new String[] { "---mode=one" }).getOptionValue("x"));
        assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "---mo=one" }));
    }

    @ParameterizedTest
    @ValueSource(strings = { "-flagx", "-flagxy" })
    void testLongOptionWithoutArgumentDoesNotMatchPrefix(final String token) throws ParseException {
        options.addOption(Option.builder("p").hasArg().get());
        options.addOption(Option.builder().longOpt("flag").get());
        final CommandLine line = parser.parse(options, new String[] { "-p", token });
        assertEquals(token, line.getOptionValue("p"));
        assertFalse(line.hasOption("flag"));
    }

    @ParameterizedTest
    @CsvSource({ "-o=one, o", "-oone, o", "-aoone, o", "--list=one, list", "-uone, u", "-auone, u", "-D=one, D" })
    void testOptionWithAttachedValueLeavesPositionalArgument(final String token, final String key) throws ParseException {
        options.addOption(Option.builder("o").numberOfArgs(2).optionalArg(true).get());
        options.addOption(Option.builder().longOpt("list").hasArgs().get());
        options.addOption(Option.builder("u").hasArgs().get());
        options.addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get());
        final CommandLine line = parser.parse(options, new String[] { token, "tail" });
        assertArrayEquals(new String[] { "one" }, line.getOptionValues(key));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
    }

    @ParameterizedTest(name = "{index}. {0}")
    @ArgumentsSource(ExternalArgumentsProvider.class)
    void testParameterized(final String testName, final CommandLineParser parser, final String[] args, final String expected,
        final String option, final String message) throws Exception {
        final CommandLine cl = parser.parse(options, args);

        assertEquals(expected, cl.getOptionValue(option), message);
    }

    @Test
    void testParseIgnoreHappyPath() throws ParseException {
        final Option a = Option.builder().option("a").longOpt("first-letter").get();
        final Option b = Option.builder().option("b").longOpt("second-letter").get();
        final Option c = Option.builder().option("c").longOpt("third-letter").get();
        final Option d = Option.builder().option("d").longOpt("fourth-letter").get();

        final Options baseOptions = new Options();
        baseOptions.addOption(a);
        baseOptions.addOption(b);
        final Options specificOptions = new Options();
        specificOptions.addOption(a);
        specificOptions.addOption(b);
        specificOptions.addOption(c);
        specificOptions.addOption(d);

        final String[] args = {"-a", "-b", "-c", "-d", "arg1", "arg2"};

        final DefaultParser parser = new DefaultParser();

        final CommandLine baseCommandLine = parser.parse(baseOptions, null, DefaultParser.NonOptionAction.IGNORE, args);
        assertEquals(2, baseCommandLine.getOptions().length);
        assertEquals(2, baseCommandLine.getArgs().length);
        assertTrue(baseCommandLine.hasOption("a"));
        assertTrue(baseCommandLine.hasOption("b"));
        assertFalse(baseCommandLine.hasOption("c"));
        assertFalse(baseCommandLine.hasOption("d"));
        assertFalse(baseCommandLine.getArgList().contains("-a"));
        assertFalse(baseCommandLine.getArgList().contains("-b"));
        assertFalse(baseCommandLine.getArgList().contains("-c"));
        assertFalse(baseCommandLine.getArgList().contains("-d"));
        assertTrue(baseCommandLine.getArgList().contains("arg1"));
        assertTrue(baseCommandLine.getArgList().contains("arg2"));

        final CommandLine specificCommandLine = parser.parse(specificOptions, null, DefaultParser.NonOptionAction.THROW, args);
        assertEquals(4, specificCommandLine.getOptions().length);
        assertEquals(2, specificCommandLine.getArgs().length);
        assertTrue(specificCommandLine.hasOption("a"));
        assertTrue(specificCommandLine.hasOption("b"));
        assertTrue(specificCommandLine.hasOption("c"));
        assertTrue(specificCommandLine.hasOption("d"));
        assertFalse(specificCommandLine.getArgList().contains("-a"));
        assertFalse(specificCommandLine.getArgList().contains("-b"));
        assertFalse(specificCommandLine.getArgList().contains("-c"));
        assertFalse(specificCommandLine.getArgList().contains("-d"));
        assertTrue(specificCommandLine.getArgList().contains("arg1"));
        assertTrue(specificCommandLine.getArgList().contains("arg2"));
    }

    @Test
    void testParseIgnoreNonHappyPath() throws ParseException {
        final Option a = Option.builder().option("a").longOpt("first-letter").get();
        final Option b = Option.builder().option("b").longOpt("second-letter").get();
        final Option c = Option.builder().option("c").longOpt("third-letter").get();

        final Options baseOptions = new Options();
        baseOptions.addOption(a);
        baseOptions.addOption(b);
        final Options specificOptions = new Options();
        specificOptions.addOption(a);
        specificOptions.addOption(b);
        specificOptions.addOption(c);

        final String[] args = {"-a", "-b", "-c", "-d", "arg1", "arg2"}; // -d is rogue option

        final DefaultParser parser = new DefaultParser();

        final CommandLine baseCommandLine = parser.parse(baseOptions, null, DefaultParser.NonOptionAction.IGNORE, args);
        assertEquals(2, baseCommandLine.getOptions().length);
        assertEquals(2, baseCommandLine.getArgs().length);

        final UnrecognizedOptionException e = assertThrows(UnrecognizedOptionException.class,
                () -> parser.parse(specificOptions, null, DefaultParser.NonOptionAction.THROW, args));
        assertTrue(e.getMessage().contains("-d"));
    }

    @Test
    void testParseNullOption() throws ParseException {
        // Edge case
        assertThrows(NullPointerException.class, () -> new DefaultParser().parse(null, null, DefaultParser.NonOptionAction.IGNORE, "-a"));
    }

    @Test
    void testParseSkipHappyPath() throws ParseException {
        final Option a = Option.builder().option("a").longOpt("first-letter").get();
        final Option b = Option.builder().option("b").longOpt("second-letter").get();
        final Option c = Option.builder().option("c").longOpt("third-letter").get();
        final Option d = Option.builder().option("d").longOpt("fourth-letter").get();

        final Options baseOptions = new Options();
        baseOptions.addOption(a);
        baseOptions.addOption(b);
        final Options specificOptions = new Options();
        specificOptions.addOption(a);
        specificOptions.addOption(b);
        specificOptions.addOption(c);
        specificOptions.addOption(d);

        final String[] args = {"-a", "-b", "-c", "-d", "arg1", "arg2"};

        final DefaultParser parser = new DefaultParser();

        final CommandLine baseCommandLine = parser.parse(baseOptions, null, DefaultParser.NonOptionAction.SKIP, args);
        assertEquals(2, baseCommandLine.getOptions().length);
        assertEquals(4, baseCommandLine.getArgs().length);
        assertTrue(baseCommandLine.hasOption("a"));
        assertTrue(baseCommandLine.hasOption("b"));
        assertFalse(baseCommandLine.hasOption("c"));
        assertFalse(baseCommandLine.hasOption("d"));
        assertFalse(baseCommandLine.getArgList().contains("-a"));
        assertFalse(baseCommandLine.getArgList().contains("-b"));
        assertTrue(baseCommandLine.getArgList().contains("-c"));
        assertTrue(baseCommandLine.getArgList().contains("-d"));
        assertTrue(baseCommandLine.getArgList().contains("arg1"));
        assertTrue(baseCommandLine.getArgList().contains("arg2"));

        final CommandLine specificCommandLine = parser.parse(specificOptions, null, DefaultParser.NonOptionAction.THROW, args);
        assertEquals(4, specificCommandLine.getOptions().length);
        assertEquals(2, specificCommandLine.getArgs().length);
        assertTrue(specificCommandLine.hasOption("a"));
        assertTrue(specificCommandLine.hasOption("b"));
        assertTrue(specificCommandLine.hasOption("c"));
        assertTrue(specificCommandLine.hasOption("d"));
        assertFalse(specificCommandLine.getArgList().contains("-a"));
        assertFalse(specificCommandLine.getArgList().contains("-b"));
        assertFalse(specificCommandLine.getArgList().contains("-c"));
        assertFalse(specificCommandLine.getArgList().contains("-d"));
        assertTrue(specificCommandLine.getArgList().contains("arg1"));
        assertTrue(specificCommandLine.getArgList().contains("arg2"));
    }

    @Test
    void testParseSkipNonHappyPath() throws ParseException {
        final Option a = Option.builder().option("a").longOpt("first-letter").get();
        final Option b = Option.builder().option("b").longOpt("second-letter").get();
        final Option c = Option.builder().option("c").longOpt("third-letter").get();

        final Options baseOptions = new Options();
        baseOptions.addOption(a);
        baseOptions.addOption(b);
        final Options specificOptions = new Options();
        specificOptions.addOption(a);
        specificOptions.addOption(b);
        specificOptions.addOption(c);

        final String[] args = {"-a", "-b", "-c", "-d", "arg1", "arg2"}; // -d is rogue option

        final DefaultParser parser = new DefaultParser();

        final CommandLine baseCommandLine = parser.parse(baseOptions, null, DefaultParser.NonOptionAction.SKIP, args);
        assertEquals(2, baseCommandLine.getOptions().length);
        assertEquals(4, baseCommandLine.getArgs().length);

        final UnrecognizedOptionException e = assertThrows(UnrecognizedOptionException.class,
                () -> parser.parse(specificOptions, null, DefaultParser.NonOptionAction.THROW, args));
        assertTrue(e.getMessage().contains("-d"));
    }

    @ParameterizedTest
    @ValueSource(ints = { 2, Option.UNLIMITED_VALUES })
    void testPropertiesAllowAttachedJavaPropertyKeys(final int count) throws ParseException {
        final Option define = Option.builder("D").numberOfArgs(count).valueSeparator('=').required().get();
        options.addOption(define);
        final Properties defaults = new Properties();
        defaults.setProperty("Dcolor", "blue");
        defaults.setProperty("Dexpression", "a=b");
        final DefaultParser defaultParser = new DefaultParser();

        final CommandLine line = defaultParser.parse(options, new String[0], defaults);
        final Properties values = line.getOptionProperties(define);
        assertEquals(2, values.size());
        assertEquals("blue", values.getProperty("color"));
        assertEquals("a=b", values.getProperty("expression"));
        assertNull(define.getValues());

        final CommandLine explicit = defaultParser.parse(options, new String[] { "-Dcolor=red" }, defaults);
        assertArrayEquals(new String[] { "color", "red" }, explicit.getOptionValues(define));
        assertEquals(values, line.getOptionProperties(define));
    }

    @Test
    void testPropertiesAllowJavaPropertyWithKeyOnly() throws ParseException {
        options.addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get());
        final Properties properties = new Properties();
        properties.setProperty("D", "verbose");

        final CommandLine line = new DefaultParser().parse(options, new String[0], properties);
        assertEquals("true", line.getOptionProperties("D").getProperty("verbose"));
    }

    @Test
    void testPropertiesApplyToFlagWithOverlappingName() throws ParseException {
        options.addOption("v", "verbose", false, "Verbose").addOption("verbose", "trace", false, "Trace");
        final Properties properties = new Properties();
        properties.setProperty("verbose", "true");

        final CommandLine line = new DefaultParser().parse(options, new String[] { "-v" }, properties);
        assertTrue(line.hasOption("v"));
        assertTrue(line.hasOption("trace"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "-i", "--input" })
    void testPropertiesApplyToRequiredOptionWithOverlappingName(final String token) throws ParseException {
        final Option input = Option.builder("i").longOpt("input").hasArg().get();
        final Option config = Option.builder("input").longOpt("config").hasArg().required().get();
        options.addOption(input).addOption(config);
        final Properties properties = new Properties();
        properties.setProperty("input", "default-config");

        final CommandLine line = new DefaultParser().parse(options, new String[] { token, "data" }, properties);
        assertEquals("data", line.getOptionValue(input));
        assertEquals("default-config", line.getOptionValue(config));
    }

    @Test
    void testPropertiesCheckDeprecatedOptionUsingParsedCopy() throws ParseException {
        options.addOption(Option.builder("o").longOpt("output").hasArg().deprecated().get());
        final Properties properties = new Properties();
        properties.setProperty("output", "fallback");
        final List<Option> warnings = new ArrayList<>();
        final DefaultParser parser = DefaultParser.builder().setDeprecatedHandler(warnings::add).get();

        final CommandLine line = parser.parse(options, new String[] { "-o", "explicit" }, properties);
        assertEquals(1, warnings.size());
        assertSame(line.getOptions()[0], warnings.get(0));
    }

    @Test
    void testPropertiesDoNotChangeRegisteredOption() throws ParseException {
        final Options options = new Options();
        options.addOption(Option.builder("o").hasArg().get());
        final Properties properties = new Properties();
        properties.setProperty("o", "fromProperties");
        final CommandLine cmd = new DefaultParser().parse(options, new String[0], properties);
        assertEquals("fromProperties", cmd.getOptionValue("o"));
        assertNull(options.getOption("o").getValues());
    }

    @Test
    void testPropertiesDoNotLeakIntoNextParse() throws ParseException {
        final Options options = new Options();
        options.addOption(Option.builder("o").hasArg().get());
        options.addOption(Option.builder("D").hasArgs().valueSeparator('=').get());
        final Properties properties = new Properties();
        properties.setProperty("o", "fromProperties");
        properties.setProperty("D", "key1=value1");
        final DefaultParser defaultParser = new DefaultParser();
        defaultParser.parse(options, new String[0], properties);
        // parse again with the same Options and without properties
        final CommandLine cmd = defaultParser.parse(options, new String[] { "-o", "fromArgs", "-Dkey2=value2" });
        assertEquals("fromArgs", cmd.getOptionValue("o"));
        assertTrue(cmd.getArgList().isEmpty());
        final Properties expected = new Properties();
        expected.setProperty("key2", "value2");
        assertEquals(expected, cmd.getOptionProperties("D"));
    }

    @Test
    void testPropertiesExactOptionPrecedesJavaProperty() throws ParseException {
        options.addOption(Option.builder("D").hasArgs().valueSeparator('=').get());
        options.addOption("Dmode", true, "Mode");
        final Properties defaults = new Properties();
        defaults.setProperty("Dmode", "fast");

        final CommandLine line = new DefaultParser().parse(options, new String[0], defaults);
        assertEquals("fast", line.getOptionValue("Dmode"));
        assertFalse(line.hasOption("D"));
    }

    @Test
    void testPropertiesHonorCaseInsensitiveLookupForExplicitOption() throws ParseException {
        final Options options = new CaseInsensitiveOptions().addOption("o", "output", true, "Output");
        final Properties properties = new Properties();
        properties.setProperty("OUTPUT", "fallback");

        final CommandLine line = new DefaultParser().parse(options, new String[] { "-o", "explicit" }, properties);
        assertArrayEquals(new String[] { "explicit" }, line.getOptionValues("o"));
    }

    @Test
    void testPropertiesIgnoreIncompleteDefaultForExplicitOption() throws ParseException {
        final Option pair = Option.builder("p").longOpt("pair").numberOfArgs(2).valueSeparator(',').get();
        options.addOption(pair);
        final Properties properties = new Properties();
        properties.setProperty("pair", "incomplete");

        final CommandLine line = new DefaultParser().parse(options, new String[] { "-p", "one", "two" }, properties);
        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues(pair));
    }

    @Test
    void testPropertiesJavaPropertyOptionGroup() throws ParseException {
        final OptionGroup group = new OptionGroup().addOption(Option.builder("D").numberOfArgs(2).valueSeparator('=').get())
                .addOption(new Option("q", "Quiet"));
        group.setRequired(true);
        options.addOptionGroup(group);
        final Properties defaults = new Properties();
        defaults.setProperty("Done", "1");
        defaults.setProperty("Dtwo", "2");
        final DefaultParser defaultParser = new DefaultParser();

        assertEquals(2, defaultParser.parse(options, new String[0], defaults).getOptionProperties("D").size());
        assertFalse(defaultParser.parse(options, new String[] { "-q" }, defaults).hasOption("D"));
    }

    @Test
    void testPropertiesPreferExactDefaultToAttachedKeys() throws ParseException {
        options.addOption(Option.builder("D").longOpt("define").numberOfArgs(2).valueSeparator('=').get());
        final Properties defaults = new Properties();
        defaults.setProperty("Dcolor", "blue");
        defaults.setProperty("define", "color=green");

        final CommandLine line = new DefaultParser().parse(options, new String[0], defaults);
        assertArrayEquals(new String[] { "color", "green" }, line.getOptionValues("D"));
    }

    @Test
    void testPropertiesPreserveExistingOptionValue() throws ParseException {
        final Option option = Option.builder("o").hasArg().get();
        option.getValuesList().add("preset");
        final Options options = new Options().addOption(option);
        final Properties properties = new Properties();
        properties.setProperty("o", "fallback");

        final CommandLine cmd = new DefaultParser().parse(options, new String[0], properties);

        assertEquals("preset", cmd.getOptionValue("o"));
        assertEquals("preset", option.getValue());
    }

    @Test
    void testPropertiesRejectIncompletePresetValues() {
        final Option pair = Option.builder("p").numberOfArgs(2).valueSeparator(',').get();
        pair.getValuesList().add("preset");
        options.addOption(pair);
        final Properties properties = new Properties();
        properties.setProperty("p", "one,two");

        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> new DefaultParser().parse(options, new String[0], properties));
        assertEquals(pair, ex.getOption());
        assertArrayEquals(new String[] { "preset" }, pair.getValues());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "bname", "pname", "Lname", "Tname", "unknown" })
    void testPropertiesRejectUnrelatedPrefixes(final String name) {
        options.addOption(Option.builder("p").numberOfArgs(2).valueSeparator(',').get());
        options.addOption(Option.builder().longOpt("L").hasArgs().valueSeparator('=').get());
        options.addOption(Option.builder("T").numberOfArgs(3).valueSeparator('=').get());
        final Properties defaults = new Properties();
        defaults.setProperty(name, "value");
        final DefaultParser defaultParser = new DefaultParser();
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> defaultParser.parse(options, new String[0], defaults));
        assertEquals(name, ex.getOption());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testPropertiesRequireAllOptionArguments(final boolean required) throws ParseException {
        final Option pair = Option.builder().longOpt("pair").required(required).numberOfArgs(2).valueSeparator(',').get();
        options.addOption(pair);
        final DefaultParser defaultParser = new DefaultParser();
        final Properties properties = new Properties();
        properties.setProperty("pair", "one");

        final MissingArgumentException ex = assertThrows(MissingArgumentException.class, () -> defaultParser.parse(options, new String[0], properties));
        assertEquals(pair, ex.getOption());
        assertArrayEquals(new String[] { "one" }, ex.getOption().getValues());
        assertNull(pair.getValues());

        properties.setProperty("pair", "one,two");
        final CommandLine line = defaultParser.parse(options, new String[0], properties);
        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues(pair));
    }

    @Test
    void testPropertiesReuseOptions() throws ParseException {
        final Options options = new Options();
        options.addOption(Option.builder("o").hasArg().get());
        final DefaultParser defaultParser = new DefaultParser();
        final Properties first = new Properties();
        first.setProperty("o", "first");
        assertEquals("first", defaultParser.parse(options, new String[0], first).getOptionValue("o"));
        final Properties second = new Properties();
        second.setProperty("o", "second");
        assertEquals("second", defaultParser.parse(options, new String[0], second).getOptionValue("o"));
    }

    @ParameterizedTest
    @CsvSource({ "--tee=x, x", "-T=x, x", "-teexy, xy", "-Tx, x", "--tee x, x", "-T x, x", "--tee,", "-T," })
    void testSetOptionalArg(final String input, final String expected) throws ParseException {
        final Option option = new Option("T", "tee", false, "Optional argument");
        option.setOptionalArg(true);
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), input.split(" "));
        assertTrue(line.hasOption("T"));
        assertEquals(expected, line.getOptionValue("T"));
        assertTrue(line.getArgList().isEmpty());
    }

    @Override
    @Test
    @Disabled("Test case handled in the parameterized tests as \"DEFAULT behavior\"")
    void testShortOptionConcatenatedQuoteHandling() throws Exception {
    }

    @ParameterizedTest
    @ValueSource(strings = { "two=three", "two=three=four", "two,three=four", "two=", "=three" })
    void testShortOptionKeepsEqualsInLastValue(final String lastValue) throws ParseException {
        final Option pair = Option.builder("p").numberOfArgs(2).valueSeparator(',').get();
        options.addOption(pair);
        final String value = "one," + lastValue;
        final CommandLine line = parser.parse(options, new String[] { "-p" + value, "tail" });

        assertArrayEquals(new String[] { "one", lastValue }, line.getOptionValues(pair));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
        assertArrayEquals(parser.parse(options, new String[] { "-p", value }).getOptionValues(pair), line.getOptionValues(pair));
    }

    @Test
    void testShortOptionKeepsEqualsInQuotedValue() throws ParseException {
        options.addOption(Option.builder("p").numberOfArgs(2).valueSeparator(',').get());
        final DefaultParser defaultParser = DefaultParser.builder().setStripLeadingAndTrailingQuotes(true).get();
        final CommandLine line = defaultParser.parse(options, new String[] { "-p\"one,two=three\"" });
        assertArrayEquals(new String[] { "one", "two=three" }, line.getOptionValues("p"));
    }

    @Test
    void testShortOptionKeepsEqualsWithPresetValue() throws ParseException {
        final Option triple = Option.builder("t").numberOfArgs(3).valueSeparator(':').get();
        triple.getValuesList().add("preset");
        options.addOption(triple);
        final CommandLine line = parser.parse(options, new String[] { "-tone:two=three" });

        assertArrayEquals(new String[] { "preset", "one", "two=three" }, line.getOptionValues(triple));
        assertArrayEquals(new String[] { "preset" }, triple.getValues());
    }

    @Test
    void testShortOptionRejectsAttachedPropertyWhenFull() {
        final Option pair = Option.builder("p").numberOfArgs(2).valueSeparator(',').get();
        pair.getValuesList().add("first");
        pair.getValuesList().add("second");
        options.addOption(pair);
        final String token = "-pone,two=three";
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, ex.getOption());
    }

    @ParameterizedTest
    @ValueSource(ints = { 3, Option.UNLIMITED_VALUES })
    void testShortOptionSplitsAtEqualsWhenAnotherValueFits(final int count) throws ParseException {
        options.addOption(Option.builder("t").numberOfArgs(count).valueSeparator(',').get());
        final CommandLine line = parser.parse(options, new String[] { "-tone,two=three", "tail" });
        assertArrayEquals(new String[] { "one", "two", "three" }, line.getOptionValues("t"));
        assertArrayEquals(new String[] { "tail" }, line.getArgs());
    }

    @ParameterizedTest
    @MethodSource("quoteHandlingWithEquals")
    void testShortOptionWithEqualsQuoteHandling(final Boolean strip, final String value, final String expected) throws ParseException {
        final DefaultParser defaultParser = DefaultParser.builder().setStripLeadingAndTrailingQuotes(strip).get();
        final CommandLine line = defaultParser.parse(options, new String[] { "-b=" + value });
        assertEquals(expected, line.getOptionValue("b"));
    }

    @Test
    void testSingleLetterLongAliasDoesNotHideLongerNames() throws ParseException {
        options.addOption(Option.builder("q").longOpt("e").numberOfArgs(2).valueSeparator('=').get());
        options.addOption("k", "ekeyboard", true, "Keyboard");
        final CommandLine line = parser.parse(options, new String[] { "-ekeyboard=us", "-ekey=uk" });
        assertArrayEquals(new String[] { "us", "uk" }, line.getOptionValues("k"));
        assertFalse(line.hasOption("q"));

        final DefaultParser exact = DefaultParser.builder().setAllowPartialMatching(false).get();
        assertThrows(UnrecognizedOptionException.class, () -> exact.parse(options, new String[] { "-ekey=uk" }));
    }

    @ParameterizedTest
    @ValueSource(strings = { "-ae", "-ea" })
    void testSingleLetterLongAliasInConcatenatedOptions(final String token) {
        options.addOption("q", "e", false, "Flag");
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, ex.getOption());
    }

    @Test
    void testSingleLetterLongAliasIsNotAnOptionKey() throws ParseException {
        final Options options = new Options().addOption("q", "e", false, "Flag");
        assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "-e" }));
        assertTrue(parser.parse(options, new String[] { "--e" }).hasOption("q"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "-ekey", "-ekey=value" })
    void testSingleLetterLongAliasIsNotAPropertyPrefix(final String token) throws ParseException {
        final Option property = Option.builder("q").longOpt("e").numberOfArgs(2).valueSeparator('=').get();
        options.addOption(property);
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, ex.getOption());
        final CommandLine line = parser.parse(options, new String[] { "-qkey=value" });
        assertEquals("value", line.getOptionProperties(property).getProperty("key"));
    }

    @ParameterizedTest
    @MethodSource("singleLetterLongAliasNonOptionActions")
    void testSingleLetterLongAliasNonOptionAction(final DefaultParser.NonOptionAction action, final boolean hasNextOption, final String[] expectedArgs)
            throws ParseException {
        options.addOption("q", "e", false, "Flag").addOption("x", "Next flag");
        final CommandLine line = new DefaultParser().parse(options, null, action, "-aec", "-x");
        assertTrue(line.hasOption("a"));
        assertFalse(line.hasOption("q"));
        assertFalse(line.hasOption("c"));
        assertEquals(hasNextOption, line.hasOption("x"));
        assertArrayEquals(expectedArgs, line.getArgs());
    }

    @Test
    void testSingleLetterLongAliasWithEquals() throws ParseException {
        options.addOption("q", "e", true, "Value");
        final String token = "-e=arg";
        final UnrecognizedOptionException ex = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, ex.getOption());
        final CommandLine line = parser.parse(options, new String[] { "--e=one", "-q=two" });
        assertArrayEquals(new String[] { "one", "two" }, line.getOptionValues("q"));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testSingleLetterOptionKeyWithAttachedValues(final boolean longOnly) throws ParseException {
        final Option.Builder builder = longOnly ? Option.builder().longOpt("e") : Option.builder("e");
        final Option property = builder.numberOfArgs(2).valueSeparator('=').get();
        options.addOption("q", "e", true, "Alias").addOption(property);
        final CommandLine line = parser.parse(options, new String[] { "-e=first", "-esecond", "-ethird=value" });
        assertArrayEquals(new String[] { "first", "second", "third", "value" }, line.getOptionValues(property));
        assertFalse(line.hasOption("q"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "-o", "--opt" })
    void testZeroArgsLeavesNextTokenPositional(final String token) throws ParseException {
        final Option option = Option.builder("o").longOpt("opt").optionalArg(true).numberOfArgs(0).get();
        final CommandLine line = parser.parse(new Options().addOption(option), new String[] { token, "x" });
        assertTrue(line.hasOption("o"));
        assertNull(line.getOptionValue("o"));
        assertArrayEquals(new String[] { "x" }, line.getArgs());
    }

    @ParameterizedTest
    @MethodSource("zeroArgsNonOptionActions")
    void testZeroArgsNonOptionAction(final DefaultParser.NonOptionAction action, final boolean hasFlag, final String[] expectedArgs) throws ParseException {
        final Option option = Option.builder("o").numberOfArgs(0).optionalArg(true).get();
        final Options options = new Options().addOption(option).addOption("a", "Flag");
        final CommandLine line = new DefaultParser().parse(options, null, action, "-o=x", "-a");
        assertFalse(line.hasOption("o"));
        assertEquals(hasFlag, line.hasOption("a"));
        assertArrayEquals(expectedArgs, line.getArgs());
    }

    @ParameterizedTest
    @ValueSource(strings = { "-o=x", "--opt=x", "-opt=x", "-ox", "-optxy" })
    void testZeroArgsRejectsAttachedValue(final String token) {
        final Option option = new Option("o", "opt", false, "Flag");
        option.setArgs(0);
        option.setOptionalArg(true);
        final Options options = new Options().addOption(option);
        final UnrecognizedOptionException exception = assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { token }));
        assertEquals(token, exception.getOption());
    }
}
