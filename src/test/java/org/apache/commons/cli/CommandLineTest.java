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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CommandLineTest {

    private enum Count { ONE, TWO, THREE }

    private static Stream<Arguments> createHasOptionParameters() throws ParseException {
        final List<Arguments> lst = new ArrayList<>();
        final Option optT = Option.builder().option("T").longOpt("tee").deprecated().optionalArg(true).get();
        final Option optU = Option.builder("U").longOpt("you").optionalArg(true).get();
        final OptionGroup optionGroup = new OptionGroup().addOption(optT).addOption(optU);

        final String[] foobar = { "foo", "bar" };
        // T set
        lst.add(Arguments.of(new String[] {"-T"}, optT, optionGroup, true, true, true, true, optT));
        lst.add(Arguments.of(new String[] {"-T", "foo"}, optT, optionGroup, true, true, true, true, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optT, optionGroup, true, true, true, true, optT));
        lst.add(Arguments.of(new String[] {"--tee", "foo"}, optT, optionGroup, true, true, true, true, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optT, optionGroup, false, false, false, true, optU));
        lst.add(Arguments.of(new String[] {"-U", "foo", "bar"}, optT, optionGroup, false, false, false, true, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optT, optionGroup, false, false, false, true, optU));
        lst.add(Arguments.of(new String[] {"--you", "foo", "bar"}, optT, optionGroup, false, false, false, true, optU));

        // U set
        lst.add(Arguments.of(new String[] {"-T"}, optU, optionGroup, false, false, true, true, optT));
        lst.add(Arguments.of(new String[] {"-T", "foo", "bar"}, optU, optionGroup, false, false, true, true, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optU, optionGroup, false, false, true, true, optT));
        lst.add(Arguments.of(new String[] {"--tee", "foo", "bar"}, optU, optionGroup, false, false, true, true, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optU, optionGroup, false, true, false, true, optU));
        lst.add(Arguments.of(new String[] {"-U", "foo", "bar"}, optU, optionGroup, false, true, false, true, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optU, optionGroup, false, true, false, true, optU));
        lst.add(Arguments.of(new String[] {"--you", "foo", "bar"},  optU, optionGroup, false, true, false, true, optU));

        return lst.stream();
    }

    private static Stream<Arguments> createOptionValueParameters() throws ParseException {
        final List<Arguments> lst = new ArrayList<>();
        final Option optT = Option.builder().option("T").longOpt("tee").deprecated().optionalArg(true).get();
        final Option optU = Option.builder("U").longOpt("you").optionalArg(true).get();
        final OptionGroup optionGroup = new OptionGroup().addOption(optT).addOption(optU);

        // T set
        lst.add(Arguments.of(new String[] {"-T"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "foo"}, optT, optionGroup, true, "foo", true, "foo", optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "foo"}, optT, optionGroup, true, "foo", true, "foo", optT));

        lst.add(Arguments.of(new String[] {"-U"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "foo"}, optT, optionGroup, false, null, false, "foo", optU));
        lst.add(Arguments.of(new String[] {"--you"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "foo"}, optT, optionGroup, false, null, false, "foo", optU));

        // U set
        lst.add(Arguments.of(new String[] {"-T"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "foo"}, optU, optionGroup, false, null, true, "foo", optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "foo"}, optU, optionGroup, false, null, true, "foo", optT));

        lst.add(Arguments.of(new String[] {"-U"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "foo"}, optU, optionGroup, false, "foo", false, "foo", optU));
        lst.add(Arguments.of(new String[] {"--you"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "foo"},  optU, optionGroup, false, "foo", false, "foo", optU));

        return lst.stream();
    }

    private static Stream<Arguments> createOptionValuesParameters() throws ParseException {
        final List<Arguments> lst = new ArrayList<>();
        final Option optT = Option.builder().option("T").longOpt("tee").numberOfArgs(2).deprecated().optionalArg(true).get();
        final Option optU = Option.builder("U").longOpt("you").numberOfArgs(2).optionalArg(true).get();
        final OptionGroup optionGroup = new OptionGroup().addOption(optT).addOption(optU);

        final String[] foobar = { "foo", "bar" };
        // T set
        lst.add(Arguments.of(new String[] {"-T"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "foo", "bar"}, optT, optionGroup, true, foobar, true, foobar, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "foo", "bar"}, optT, optionGroup, true, foobar, true, foobar, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "foo", "bar"}, optT, optionGroup, false, null, false, foobar, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "foo", "bar"}, optT, optionGroup, false, null, false, foobar, optU));

        // U set
        lst.add(Arguments.of(new String[] {"-T"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "foo", "bar"}, optU, optionGroup, false, null, true, foobar, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "foo", "bar"}, optU, optionGroup, false, null, true, foobar, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "foo", "bar"}, optU, optionGroup, false, foobar, false, foobar, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "foo", "bar"},  optU, optionGroup, false, foobar, false, foobar, optU));

        return lst.stream();
    }

    private static Stream<Arguments> createParsedOptionValueParameters() throws ParseException {
        final List<Arguments> lst = new ArrayList<>();
        final Option optT = Option.builder().option("T").longOpt("tee").deprecated().type(Integer.class).optionalArg(true).get();
        final Option optU = Option.builder("U").longOpt("you").type(Integer.class).optionalArg(true).get();
        final OptionGroup optionGroup = new OptionGroup().addOption(optT).addOption(optU);
        final Integer expected = Integer.valueOf(1);

        // T set
        lst.add(Arguments.of(new String[] {"-T"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "1"}, optT, optionGroup, true, expected, true, expected, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "1"}, optT, optionGroup, true, expected, true, expected, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "1"}, optT, optionGroup, false, null, false, expected, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "1"}, optT, optionGroup, false, null, false, expected, optU));

        // U set
        lst.add(Arguments.of(new String[] {"-T"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "1"}, optU, optionGroup, false, null, true, expected, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "1"}, optU, optionGroup, false, null, true, expected, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "1"}, optU, optionGroup, false, expected, false, expected, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "1"},  optU, optionGroup, false, expected, false, expected, optU));

        return lst.stream();
    }

    private static Stream<Arguments> createParsedOptionValuesParameters() throws ParseException {
        final List<Arguments> lst = new ArrayList<>();
        final Option optT = Option.builder().option("T").longOpt("tee").deprecated().type(Integer.class).optionalArg(true).hasArgs().get();
        final Option optU = Option.builder("U").longOpt("you").type(Integer.class).optionalArg(true).hasArgs().get();
        final OptionGroup optionGroup = new OptionGroup().addOption(optT).addOption(optU);
        final Integer[] expected = {1, 2};

        // T set
        lst.add(Arguments.of(new String[] {"-T"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "1", "2"}, optT, optionGroup, true, expected, true, expected, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optT, optionGroup, true, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "1", "2"}, optT, optionGroup, true, expected, true, expected, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "1", "2"}, optT, optionGroup, false, null, false, expected, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optT, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "1", "2"}, optT, optionGroup, false, null, false, expected, optU));

        // U set
        lst.add(Arguments.of(new String[] {"-T"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"-T", "1", "2"}, optU, optionGroup, false, null, true, expected, optT));
        lst.add(Arguments.of(new String[] {"--tee"}, optU, optionGroup, false, null, true, null, optT));
        lst.add(Arguments.of(new String[] {"--tee", "1", "2"}, optU, optionGroup, false, null, true, expected, optT));

        lst.add(Arguments.of(new String[] {"-U"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"-U", "1", "2"}, optU, optionGroup, false, expected, false, expected, optU));
        lst.add(Arguments.of(new String[] {"--you"}, optU, optionGroup, false, null, false, null, optU));
        lst.add(Arguments.of(new String[] {"--you", "1", "2"},  optU, optionGroup, false, expected, false, expected, optU));

        return lst.stream();
    }

    private static Stream<Arguments> createPrimitiveOptionValuesParameters() {
        return Stream.of(
            Arguments.of(primitiveOption(boolean.class, "1"::equals), new Boolean[] { true, false }),
            Arguments.of(primitiveOption(byte.class, Byte::valueOf), new Byte[] { 1, 2 }),
            Arguments.of(primitiveOption(char.class, value -> value.charAt(0)), new Character[] { '1', '2' }),
            Arguments.of(primitiveOption(double.class, Double::valueOf), new Double[] { 1d, 2d }),
            Arguments.of(primitiveOption(float.class, Float::valueOf), new Float[] { 1f, 2f }),
            Arguments.of(primitiveOption(int.class, Integer::valueOf), new Integer[] { 1, 2 }),
            Arguments.of(primitiveOption(long.class, Long::valueOf), new Long[] { 1L, 2L }),
            Arguments.of(primitiveOption(short.class, Short::valueOf), new Short[] { 1, 2 }),
            Arguments.of(primitiveOption(void.class, value -> null), new Void[2]));
    }

    private static Option primitiveOption(final Class<?> type, final Converter<?, ?> converter) {
        return Option.builder("n").hasArgs().type(type).converter(converter).get();
    }

    char asChar(final Option opt) {
        return opt.getOpt().charAt(0);
    }

    private void assertWritten(final boolean optDep, final ByteArrayOutputStream baos) {
        System.out.flush();
        if (optDep) {
            assertEquals("Option 'T''tee': Deprecated", baos.toString().trim());
        } else {
            assertEquals("", baos.toString());
        }
        baos.reset();
    }

    /**
     * verifies that the deprecation handler has been called only once or not at all.
     * @param optDep {@code true} if the dependency should have been logged.
     * @param handler The list that the deprecation is logged to.
     * @param opt The option that triggered the logging. May be (@code null} if {@code optDep} is {@code false}.
     */
    void checkHandler(final boolean optDep, final List<Option> handler, final Option opt) {
        if (optDep) {
            assertEquals(1, handler.size());
            assertEquals(opt, handler.get(0));
        } else {
            assertEquals(0, handler.size());
        }
        handler.clear();
    }

    @Test
    void testBadGetParsedOptionValue() throws Exception {

        final Options options = new Options();
        options.addOption(Option.builder("i").hasArg().type(Number.class).get());
        options.addOption(Option.builder("c").hasArg().converter(s -> Count.valueOf(s.toUpperCase())).get());

        final CommandLineParser parser = new DefaultParser();
        final CommandLine cmd = parser.parse(options, new String[] {"-i", "foo", "-c", "bar"});

        assertEquals(NumberFormatException.class, assertThrows(ParseException.class, () -> cmd.getParsedOptionValue("i")).getCause().getClass());
        assertEquals(IllegalArgumentException.class, assertThrows(ParseException.class, () -> cmd.getParsedOptionValue("c")).getCause().getClass());
    }

    @Test
    void testBuilderBuild() {
        // @formatter:off
        final CommandLine cmd = CommandLine.builder()
                .addArg("foo")
                .addArg("bar")
                .addOption(Option.builder("T").get())
                .build();
        // @formatter:on
        assertEquals("foo", cmd.getArgs()[0]);
        assertEquals("bar", cmd.getArgList().get(1));
        assertEquals("T", cmd.getOptions()[0].getOpt());
    }

    @Test
    void testBuilderGet() {
        // @formatter:off
        final CommandLine cmd = CommandLine.builder()
                .addArg("foo")
                .addArg("bar")
                .addOption(Option.builder("T").get())
                .get();
        // @formatter:on
        assertEquals("foo", cmd.getArgs()[0]);
        assertEquals("bar", cmd.getArgList().get(1));
        assertEquals("T", cmd.getOptions()[0].getOpt());
    }

    @Test
    void testBuilderNullArgs() {
        final CommandLine.Builder builder = CommandLine.builder();
        builder.addArg(null).addArg(null);
        builder.addOption(Option.builder("T").get());
        final CommandLine cmd = builder.build();

        assertEquals(0, cmd.getArgs().length);
        assertEquals("T", cmd.getOptions()[0].getOpt());
    }

    @Test
    void testBuilderNullOption() {
        final CommandLine.Builder builder = CommandLine.builder();
        builder.addArg("foo").addArg("bar");
        builder.addOption(null);
        builder.addOption(null);
        builder.addOption(null);
        final CommandLine cmd = builder.build();

        assertEquals("foo", cmd.getArgs()[0]);
        assertEquals("bar", cmd.getArgList().get(1));
        assertEquals(0, cmd.getOptions().length);
    }

    @Test
    void testBuilderResultArgumentChangesAreLocal() {
        final CommandLine.Builder builder = CommandLine.builder().addArg("one").addArg("two");
        final CommandLine first = builder.get();
        final CommandLine second = builder.get();

        second.getArgList().clear();
        assertTrue(second.getArgList().isEmpty());
        assertArrayEquals(new String[] { "one", "two" }, first.getArgs());
        assertArrayEquals(new String[] { "one", "two" }, builder.get().getArgs());
    }

    @Test
    void testBuilderResultOptionRemovalIsLocal() {
        final Option option = Option.builder("a").get();
        final CommandLine.Builder builder = CommandLine.builder().addOption(option);
        final CommandLine first = builder.get();
        final CommandLine second = builder.get();

        final Iterator<Option> iterator = first.iterator();
        assertSame(option, iterator.next());
        iterator.remove();
        assertFalse(first.hasOption(option));
        assertTrue(second.hasOption(option));
        assertTrue(builder.get().hasOption(option));
    }

    @Test
    void testBuilderReusePreservesEarlierResults() {
        final Option firstOption = Option.builder("a").get();
        final Option secondOption = Option.builder("b").get();
        final CommandLine.Builder builder = CommandLine.builder();
        final CommandLine empty = builder.get();
        final CommandLine first = builder.addArg("one").addOption(firstOption).get();
        final CommandLine second = builder.addArg("two").addOption(secondOption).get();

        assertTrue(empty.getArgList().isEmpty());
        assertEquals(0, empty.getOptions().length);
        assertArrayEquals(new String[] { "one" }, first.getArgs());
        assertArrayEquals(new Option[] { firstOption }, first.getOptions());
        assertArrayEquals(new String[] { "one", "two" }, second.getArgs());
        assertArrayEquals(new Option[] { firstOption, secondOption }, second.getOptions());
    }

    @Test
    void testGetOptionProperties() throws Exception {
        final String[] args = {"-Dparam1=value1", "-Dparam2=value2", "-Dparam3", "-Dparam4=value4", "-D", "--property", "foo=bar"};

        final Options options = new Options();
        options.addOption(Option.builder("D").valueSeparator().optionalArg(true).numberOfArgs(2).get());
        options.addOption(Option.builder().valueSeparator().numberOfArgs(2).longOpt("property").get());

        final Parser parser = new GnuParser();
        final CommandLine cl = parser.parse(options, args);

        final Properties props = cl.getOptionProperties("D");
        assertNotNull(props, "null properties");
        assertEquals(4, props.size(), "number of properties in " + props);
        assertEquals("value1", props.getProperty("param1"), "property 1");
        assertEquals("value2", props.getProperty("param2"), "property 2");
        assertEquals("true", props.getProperty("param3"), "property 3");
        assertEquals("value4", props.getProperty("param4"), "property 4");

        assertEquals("bar", cl.getOptionProperties("property").getProperty("foo"), "property with long format");
    }

    @ParameterizedTest
    @ValueSource(strings = { "D", "-D", "--D", "define", "-define", "--define" })
    void testGetOptionPropertiesByName(final String name) throws ParseException {
        final Option property = Option.builder("D").longOpt("define").numberOfArgs(2).valueSeparator('=').get();
        final String[] args = { "-Dcolor=red", "-Dverbose", "--define", "foo=bar", "-Dcolor=blue" };
        final CommandLine line = new DefaultParser().parse(new Options().addOption(property), args);

        final Properties expected = new Properties();
        expected.setProperty("color", "blue");
        expected.setProperty("verbose", "true");
        expected.setProperty("foo", "bar");
        assertEquals(expected, line.getOptionProperties(name));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "-", "--", "--def", "---define" })
    void testGetOptionPropertiesForMissingName(final String name) throws ParseException {
        final Option property = Option.builder().longOpt("define").numberOfArgs(2).valueSeparator('=').get();
        final CommandLine line = new DefaultParser().parse(new Options().addOption(property), new String[] { "--define", "foo=bar" });
        assertTrue(line.getOptionProperties(name).isEmpty());
    }

    @Test
    void testGetOptionPropertiesWithLeadingHyphenInLongName() throws ParseException {
        final Option property = Option.builder("D").longOpt("-define").numberOfArgs(2).valueSeparator('=').get();
        final CommandLine line = new DefaultParser().parse(new Options().addOption(property), new String[] { "-Dfoo=bar" });
        assertEquals("bar", line.getOptionProperties("---define").getProperty("foo"));
        assertTrue(line.getOptionProperties("-define").isEmpty());
    }

    @Test
    void testGetOptionPropertiesWithMatchingShortAndLongNames() throws ParseException {
        final Option first = Option.builder("D").longOpt("define").numberOfArgs(2).valueSeparator('=').get();
        final Option second = Option.builder("define").numberOfArgs(2).valueSeparator('=').get();
        final Options options = new Options().addOption(first).addOption(second);
        final CommandLine line = new DefaultParser().parse(options, new String[] { "-Dfoo=bar", "-define", "color=red" });

        final Properties expected = new Properties();
        expected.setProperty("foo", "bar");
        assertEquals(expected, line.getOptionProperties(first));
        assertEquals(expected, line.getOptionProperties("-D"));
        assertArrayEquals(new String[] { "foo", "bar" }, line.getOptionValues("--define"));

        expected.setProperty("color", "red");
        assertEquals(expected, line.getOptionProperties("define"));
        assertEquals(expected, line.getOptionProperties("--define"));
    }

    @Test
    void testGetOptionPropertiesWithOption() throws Exception {
        final String[] args = {"-Dparam1=value1", "-Dparam2=value2", "-Dparam3", "-Dparam4=value4", "-D", "--property", "foo=bar"};

        final Options options = new Options();
        final Option optionD = Option.builder("D").valueSeparator().numberOfArgs(2).optionalArg(true).get();
        final Option optionProperty = Option.builder().valueSeparator().numberOfArgs(2).longOpt("property").get();
        options.addOption(optionD);
        options.addOption(optionProperty);

        final Parser parser = new GnuParser();
        final CommandLine cl = parser.parse(options, args);

        final Properties props = cl.getOptionProperties(optionD);
        assertNotNull(props, "null properties");
        assertEquals(4, props.size(), "number of properties in " + props);
        assertEquals("value1", props.getProperty("param1"), "property 1");
        assertEquals("value2", props.getProperty("param2"), "property 2");
        assertEquals("true", props.getProperty("param3"), "property 3");
        assertEquals("value4", props.getProperty("param4"), "property 4");

        assertEquals("bar", cl.getOptionProperties(optionProperty).getProperty("foo"), "property with long format");
    }

    @Test
    void testGetOptionsBuilder() {
        final CommandLine cmd = CommandLine.builder().build();
        assertNotNull(cmd.getOptions());
        assertEquals(0, cmd.getOptions().length);

        cmd.addOption(null);
        cmd.addOption(new Option("a", null));
        cmd.addOption(new Option("b", null));
        cmd.addOption(new Option("c", null));

        assertEquals(3, cmd.getOptions().length);
    }

    @Test
    void testGetOptionsCtor() {
        final CommandLine cmd = new CommandLine();
        assertNotNull(cmd.getOptions());
        assertEquals(0, cmd.getOptions().length);

        cmd.addOption(new Option("a", null));
        cmd.addOption(new Option("b", null));
        cmd.addOption(new Option("c", null));
        cmd.addOption(null);

        assertEquals(3, cmd.getOptions().length);
    }

    /**
     * Test for get option value with and without default values.  Verifies that deprecated options only report as
     * deprecated once.
     * @param args The argument strings to parse.
     * @param opt The option to check for values with.
     * @param optionGroup The option group to check for values with.
     * @param optDep {@code true} if the opt is deprecated.
     * @param optValue  The value expected from opt.
     * @param grpDep {@code true} if the group is deprecated.
     * @param grpValue The value expected from the group.
     * @param grpOpt The option that is expected to be processed by the group.
     * @throws ParseException on parse error.
     */
    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createOptionValueParameters")
    void testGetOptionValue(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                                   final String optValue, final boolean grpDep, final String grpValue, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final List<Option> handler = new ArrayList<>();
        final CommandLine commandLine = DefaultParser.builder().setDeprecatedHandler(handler::add).get().parse(options, args);
        final Supplier<String> thinger = () -> "thing";
        final OptionGroup otherGroup = new OptionGroup().addOption(Option.builder("o").longOpt("other").hasArg().get())
                .addOption(Option.builder().option("p").longOpt("part").hasArg().get());
        final OptionGroup nullGroup = null;

        // test char option
        assertEquals(optValue, commandLine.getOptionValue(asChar(opt)));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(asChar(opt), "thing"));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(asChar(opt), thinger));
        checkHandler(optDep, handler, opt);

        // test short option arg
        assertEquals(optValue, commandLine.getOptionValue(opt.getOpt()));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getOpt(), "thing"));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getOpt(), thinger));
        checkHandler(optDep, handler, opt);

        // test long option arg
        assertEquals(optValue, commandLine.getOptionValue(opt.getLongOpt()));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getLongOpt(), "thing"));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getLongOpt(), thinger));
        checkHandler(optDep, handler, opt);

        // test Option arg
        assertEquals(optValue, commandLine.getOptionValue(opt));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt, "thing"));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt, thinger));
        checkHandler(optDep, handler, opt);

        // test option group  arg
        assertEquals(grpValue, commandLine.getOptionValue(optionGroup));
        checkHandler(grpDep, handler, grpOpt);

        assertEquals(grpValue == null ? "thing" : grpValue, commandLine.getOptionValue(optionGroup, "thing"));
        checkHandler(grpDep, handler, grpOpt);

        assertEquals(grpValue == null ? "thing" : grpValue, commandLine.getOptionValue(optionGroup, thinger));
        checkHandler(grpDep, handler, grpOpt);

        // test other group arg
        assertNull(commandLine.getOptionValue(otherGroup));
        checkHandler(false, handler, grpOpt);

        assertEquals("thing", commandLine.getOptionValue(otherGroup, "thing"));
        checkHandler(false, handler, grpOpt);

        assertEquals("thing", commandLine.getOptionValue(otherGroup, thinger));
        checkHandler(false, handler, grpOpt);

        // test null Group arg
        assertNull(commandLine.getOptionValue(nullGroup));
        checkHandler(false, handler, grpOpt);

        assertEquals("thing", commandLine.getOptionValue(nullGroup, "thing"));
        checkHandler(false, handler, grpOpt);

        assertEquals("thing", commandLine.getOptionValue(nullGroup, thinger));
        checkHandler(false, handler, grpOpt);

        // test not an option
        assertNull(commandLine.getOptionValue("Nope"));
        checkHandler(false, handler, opt);

        assertEquals("thing", commandLine.getOptionValue("Nope", "thing"));
        checkHandler(false, handler, opt);

        assertEquals("thing", commandLine.getOptionValue("Nope", thinger));
        checkHandler(false, handler, opt);
    }

    /**
     * Test for get option values with and without default values.  Verifies that deprecated options only report as
     * deprecated once.
     * @param args The argument strings to parse.
     * @param opt The option to check for values with.
     * @param optionGroup The option group to check for values with.
     * @param optDep {@code true} if the opt is deprecated.
     * @param optValue  The value expected from opt.
     * @param grpDep {@code true} if the group is deprecated.
     * @param grpValue The value expected from the group.
     * @param grpOpt The option that is expected to be processed by the group.
     * @throws ParseException on parse error.
     */
    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createOptionValuesParameters")
    void testGetOptionValues(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                                    final String[] optValue, final boolean grpDep, final String[] grpValue, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final List<Option> handler = new ArrayList<>();
        final CommandLine commandLine = DefaultParser.builder().setDeprecatedHandler(handler::add).get().parse(options, args);
        final OptionGroup otherGroup = new OptionGroup().addOption(Option.builder("o").longOpt("other").hasArg().get())
                .addOption(Option.builder().option("p").longOpt("part").hasArg().get());
        final OptionGroup nullGroup = null;

        // test char option arg
        assertArrayEquals(optValue, commandLine.getOptionValues(asChar(opt)));
        checkHandler(optDep, handler, opt);

        // test short option arg
        assertArrayEquals(optValue, commandLine.getOptionValues(opt.getOpt()));
        checkHandler(optDep, handler, opt);

        // test long option arg
        assertArrayEquals(optValue, commandLine.getOptionValues(opt.getLongOpt()));
        checkHandler(optDep, handler, opt);

        // test Option arg
        assertArrayEquals(optValue, commandLine.getOptionValues(opt));
        checkHandler(optDep, handler, opt);

        // test OptionGroup arg
        assertArrayEquals(grpValue, commandLine.getOptionValues(optionGroup));
        checkHandler(grpDep, handler, grpOpt);

        // test not an option
        assertNull(commandLine.getOptionValues("Nope"));
        checkHandler(false, handler, opt);

        // test other group arg
        assertNull(commandLine.getOptionValues(otherGroup));
        checkHandler(false, handler, grpOpt);

        // test null group arg
        assertNull(commandLine.getOptionValues(nullGroup));
        checkHandler(false, handler, grpOpt);
    }

    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createParsedOptionValueParameters")
    void testGetParsedOptionValue(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                                         final Integer optValue, final boolean grpDep, final Integer grpValue, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final List<Option> handler = new ArrayList<>();
        final CommandLine commandLine = DefaultParser.builder().setDeprecatedHandler(handler::add).get().parse(options, args);
        final Supplier<Integer> thinger = () -> 2;
        final OptionGroup otherGroup = new OptionGroup().addOption(Option.builder("o").longOpt("other").hasArg().get())
                .addOption(Option.builder().option("p").longOpt("part").hasArg().get());
        final OptionGroup nullGroup = null;
        final Integer thing = 2;

        // test char option arg
        assertEquals(optValue, commandLine.getParsedOptionValue(asChar(opt)));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(asChar(opt), thing));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(asChar(opt), thinger));
        checkHandler(optDep, handler, opt);

        // test short option arg
        assertEquals(optValue, commandLine.getParsedOptionValue(opt.getOpt()));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(opt.getOpt(), thing));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(opt.getOpt(), thinger));
        checkHandler(optDep, handler, opt);

        // test long option arg
        assertEquals(optValue, commandLine.getParsedOptionValue(opt.getLongOpt()));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(opt.getLongOpt(), thing));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(opt.getLongOpt(), thinger));
        checkHandler(optDep, handler, opt);

        // test Option arg
        assertEquals(optValue, commandLine.getParsedOptionValue(opt));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(opt, thing));
        checkHandler(optDep, handler, opt);

        assertEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValue(opt, thinger));
        checkHandler(optDep, handler, opt);

        // test OptionGroup arg
        assertEquals(grpValue, commandLine.getParsedOptionValue(optionGroup));
        checkHandler(grpDep, handler, grpOpt);

        assertEquals(grpValue == null ? thing : grpValue, commandLine.getParsedOptionValue(optionGroup, thing));
        checkHandler(grpDep, handler, grpOpt);

        assertEquals(grpValue == null ? thing : grpValue, commandLine.getParsedOptionValue(optionGroup, thinger));
        checkHandler(grpDep, handler, grpOpt);

        // test other Group arg
        assertNull(commandLine.getParsedOptionValue(otherGroup));
        checkHandler(false, handler, grpOpt);

        assertEquals(thing, commandLine.getParsedOptionValue(otherGroup, thing));
        checkHandler(false, handler, grpOpt);

        assertEquals(thing, commandLine.getParsedOptionValue(otherGroup, thinger));
        checkHandler(false, handler, grpOpt);

        // test null Group arg
        assertNull(commandLine.getParsedOptionValue(nullGroup));
        checkHandler(false, handler, grpOpt);

        assertEquals(thing, commandLine.getParsedOptionValue(nullGroup, thing));
        checkHandler(false, handler, grpOpt);

        assertEquals(thing, commandLine.getParsedOptionValue(nullGroup, thinger));
        checkHandler(false, handler, grpOpt);

        // test not an option
        assertNull(commandLine.getParsedOptionValue("Nope"));
        checkHandler(false, handler, opt);

        assertEquals(thing, commandLine.getParsedOptionValue("Nope", thing));
        checkHandler(false, handler, opt);

        assertEquals(thing, commandLine.getParsedOptionValue("Nope", thinger));
        checkHandler(false, handler, opt);
    }

    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createParsedOptionValuesParameters")
    void testGetParsedOptionValues(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                                         final Integer[] optValue, final boolean grpDep, final Integer[] grpValue, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final List<Option> handler = new ArrayList<>();
        final CommandLine commandLine = DefaultParser.builder().setDeprecatedHandler(handler::add).get().parse(options, args);
        final Supplier<Integer[]> thinger = () -> new Integer[]{2, 3};
        final OptionGroup otherGroup = new OptionGroup().addOption(Option.builder("o").longOpt("other").hasArg().get())
                .addOption(Option.builder().option("p").longOpt("part").hasArg().get());
        final OptionGroup nullGroup = null;
        final Integer[] thing = {2, 3};

        // test char option arg
        assertArrayEquals(optValue, commandLine.getParsedOptionValues(asChar(opt)));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(asChar(opt), thing));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(asChar(opt), thinger));
        checkHandler(optDep, handler, opt);

        // test short option arg
        assertArrayEquals(optValue, commandLine.getParsedOptionValues(opt.getOpt()));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(opt.getOpt(), thing));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(opt.getOpt(), thinger));
        checkHandler(optDep, handler, opt);

        // test long option arg
        assertArrayEquals(optValue, commandLine.getParsedOptionValues(opt.getLongOpt()));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(opt.getLongOpt(), thing));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(opt.getLongOpt(), thinger));
        checkHandler(optDep, handler, opt);

        // test Option arg
        assertArrayEquals(optValue, commandLine.getParsedOptionValues(opt));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(opt, thing));
        checkHandler(optDep, handler, opt);

        assertArrayEquals(optValue == null ? thing : optValue, commandLine.getParsedOptionValues(opt, thinger));
        checkHandler(optDep, handler, opt);

        // test OptionGroup arg
        assertArrayEquals(grpValue, commandLine.getParsedOptionValues(optionGroup));
        checkHandler(grpDep, handler, grpOpt);

        assertArrayEquals(grpValue == null ? thing : grpValue, commandLine.getParsedOptionValues(optionGroup, thing));
        checkHandler(grpDep, handler, grpOpt);

        assertArrayEquals(grpValue == null ? thing : grpValue, commandLine.getParsedOptionValues(optionGroup, thinger));
        checkHandler(grpDep, handler, grpOpt);

        // test other Group arg
        assertNull(commandLine.getParsedOptionValues(otherGroup));
        checkHandler(false, handler, grpOpt);

        assertArrayEquals(thing, commandLine.getParsedOptionValues(otherGroup, thing));
        checkHandler(false, handler, grpOpt);

        assertArrayEquals(thing, commandLine.getParsedOptionValues(otherGroup, thinger));
        checkHandler(false, handler, grpOpt);

        // test null Group arg
        assertNull(commandLine.getParsedOptionValues(nullGroup));
        checkHandler(false, handler, grpOpt);

        assertArrayEquals(thing, commandLine.getParsedOptionValues(nullGroup, thing));
        checkHandler(false, handler, grpOpt);

        assertArrayEquals(thing, commandLine.getParsedOptionValues(nullGroup, thinger));
        checkHandler(false, handler, grpOpt);

        // test not an option
        assertNull(commandLine.getParsedOptionValues("Nope"));
        checkHandler(false, handler, opt);

        assertArrayEquals(thing, commandLine.getParsedOptionValues("Nope", thing));
        checkHandler(false, handler, opt);

        assertArrayEquals(thing, commandLine.getParsedOptionValues("Nope", thinger));
        checkHandler(false, handler, opt);
    }

    @ParameterizedTest
    @MethodSource("createPrimitiveOptionValuesParameters")
    void testGetParsedOptionValuesBoxesPrimitiveTypes(final Option option, final Object[] expected) throws ParseException {
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), new String[] { "-n", "1", "2" });
        assertEquals(expected[0], line.getParsedOptionValue("n"));
        final Object[] values = line.getParsedOptionValues("n");
        assertSame(expected.getClass(), values.getClass());
        assertArrayEquals(expected, values);
    }

    @Test
    void testGetParsedOptionValuesClosesFileInputStreamsOnFailure(@TempDir final Path dir) throws Exception {
        final String file = Files.createFile(dir.resolve("input")).toString();
        final Option option = Option.builder("f").hasArgs().type(FileInputStream.class).get();
        final ResourceConverter<?, ?> opener = assertInstanceOf(ResourceConverter.class, option.getConverter());
        final List<FileInputStream> opened = new ArrayList<>();
        final ResourceConverter<FileInputStream, Exception> trackingOpener = name -> {
            final FileInputStream stream = FileInputStream.class.cast(opener.apply(name));
            opened.add(stream);
            return stream;
        };
        option.setConverter(trackingOpener);
        final String[] args = { "-f", file, file, dir.resolve("missing").toString() };
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), args);
        try {
            final ParseException failure = assertThrows(ParseException.class, () -> line.getParsedOptionValues('f'));
            assertInstanceOf(FileNotFoundException.class, failure.getCause());
            assertEquals(2, opened.size());
            for (final FileInputStream stream : opened) {
                assertThrows(IOException.class, stream::read);
            }
        } finally {
            for (final FileInputStream stream : opened) {
                stream.close();
            }
        }
    }

    @Test
    void testGetParsedOptionValuesClosesResourceOnCastFailure() throws ParseException {
        final AssertionError closeFailure = new AssertionError("Close failed");
        final ResourceConverter<AutoCloseable, IOException> converter = name -> () -> {
            throw closeFailure;
        };
        final Option option = Option.builder("r").hasArg().type(String.class).converter(converter).get();
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), new String[] { "-r", "input" });
        final ParseException failure = assertThrows(ParseException.class, () -> line.getParsedOptionValues(option));
        assertInstanceOf(ClassCastException.class, failure.getCause());
        assertArrayEquals(new Throwable[] { closeFailure }, failure.getCause().getSuppressed());
    }

    @Test
    void testGetParsedOptionValuesClosesResourcesOnError() throws ParseException {
        final AssertionError conversionFailure = new AssertionError("Conversion failed");
        final IllegalStateException closeFailure = new IllegalStateException("Close failed");
        final List<String> closed = new ArrayList<>();
        final ResourceConverter<AutoCloseable, IOException> converter = name -> {
            if ("fail".equals(name)) {
                throw conversionFailure;
            }
            return () -> {
                closed.add(name);
                if ("second".equals(name)) {
                    throw closeFailure;
                }
            };
        };
        final Option option = Option.builder("r").hasArgs().type(AutoCloseable.class).converter(converter).get();
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), new String[] { "-r", "first", "second", "fail" });
        assertSame(conversionFailure, assertThrows(AssertionError.class, () -> line.getParsedOptionValues(option)));
        assertArrayEquals(new Throwable[] { closeFailure }, conversionFailure.getSuppressed());
        assertEquals(Arrays.asList("second", "first"), closed);
    }

    @Test
    void testGetParsedOptionValuesLeavesCustomStreamsOpenOnFailure(@TempDir final Path dir) throws Exception {
        final IOException conversionFailure = new IOException("Conversion failed");
        try (FileInputStream shared = new FileInputStream(Files.write(dir.resolve("input"), new byte[] { 42 }).toFile())) {
            final Converter<FileInputStream, IOException> converter = name -> {
                if ("shared".equals(name)) {
                    return shared;
                }
                throw conversionFailure;
            };
            final Option option = Option.builder("f").hasArgs().type(FileInputStream.class).converter(converter).get();
            final CommandLine line = new DefaultParser().parse(new Options().addOption(option), new String[] { "-f", "shared", "fail" });
            final ParseException failure = assertThrows(ParseException.class, () -> line.getParsedOptionValues("f"));
            assertSame(conversionFailure, failure.getCause());
            assertEquals(42, shared.read());
        }
    }

    @Test
    void testGetParsedOptionValuesPrimitiveConversionFailure() throws ParseException {
        final Option option = primitiveOption(int.class, Integer::valueOf);
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), new String[] { "-n", "1", "invalid" });
        final ParseException failure = assertThrows(ParseException.class, () -> line.getParsedOptionValues(option));
        assertInstanceOf(NumberFormatException.class, failure.getCause());
    }

    @Test
    void testGetParsedOptionValuesPrimitiveTypeMismatch() throws ParseException {
        final Option option = primitiveOption(int.class, Long::valueOf);
        final CommandLine line = new DefaultParser().parse(new Options().addOption(option), new String[] { "-n", "1" });
        final ParseException failure = assertThrows(ParseException.class, () -> line.getParsedOptionValues('n'));
        assertInstanceOf(ClassCastException.class, failure.getCause());
    }

    @Test
    void testGetParsedOptionValuesReturnsOpenFileInputStreams(@TempDir final Path dir) throws Exception {
        final String file = Files.write(dir.resolve("input"), new byte[] { 42 }).toString();
        final Options options = new Options().addOption(Option.builder("f").hasArgs().type(FileInputStream.class).get());
        final CommandLine line = new DefaultParser().parse(options, new String[] { "-f", file, file });
        final FileInputStream[] streams = line.getParsedOptionValues("f");
        try (FileInputStream first = streams[0]; FileInputStream second = streams[1]) {
            assertEquals(42, first.read());
            assertEquals(42, second.read());
        }
    }

    @Test
    void testGetParsedOptionValuesUsesTypeBeforeDeprecatedHandlerRuns() throws ParseException {
        final Option option = Option.builder("n").deprecated().hasArg().type(Integer.class).converter(Integer::valueOf).get();
        final DefaultParser parser = DefaultParser.builder().setDeprecatedHandler(opt -> opt.setType(Number.class)).get();
        final CommandLine line = parser.parse(new Options().addOption(option), new String[] { "-n", "1" });
        assertSame(Integer[].class, line.getParsedOptionValues(option).getClass());
        assertSame(Number[].class, line.getParsedOptionValues(option).getClass());
    }

    /**
     * Tests the hasOption calls.
     * @param args The argument strings to parse.
     * @param opt The option to check for values with.
     * @param optionGroup The option group to check for values with.
     * @param optDep {@code true} if the opt is deprecated.
     * @param has {@code true} if the opt is present.
     * @param grpDep {@code true} if the group is deprecated.
     * @param hasGrp {@code true} if the group is present.
     * @param grpOpt The option that is expected to be processed by the group.
     * @throws ParseException on parsing error.
     */
    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createHasOptionParameters")
    void testHasOption(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                              final boolean has, final boolean grpDep, final boolean hasGrp, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final List<Option> handler = new ArrayList<>();
        final CommandLine commandLine = DefaultParser.builder().setDeprecatedHandler(handler::add).get().parse(options, args);
        final OptionGroup otherGroup = new OptionGroup().addOption(Option.builder("o").longOpt("other").hasArg().get())
                .addOption(Option.builder().option("p").longOpt("part").hasArg().get());
        final OptionGroup nullGroup = null;

        // test char option arg
        assertEquals(has, commandLine.hasOption(asChar(opt)));
        checkHandler(optDep, handler, opt);

        // test short option arg
        assertEquals(has, commandLine.hasOption(opt.getOpt()));
        checkHandler(optDep, handler, opt);

        // test long option arg
        assertEquals(has, commandLine.hasOption(opt.getLongOpt()));
        checkHandler(optDep, handler, opt);

        // test Option arg
        assertEquals(has, commandLine.hasOption(opt));
        checkHandler(optDep, handler, opt);

        // test OptionGroup arg
        assertEquals(hasGrp, commandLine.hasOption(optionGroup));
        checkHandler(grpDep, handler, grpOpt);

        // test other group arg
        assertFalse(commandLine.hasOption(otherGroup));
        checkHandler(false, handler, grpOpt);

        // test null group arg
        assertFalse(commandLine.hasOption(nullGroup));
        checkHandler(false, handler, grpOpt);

        // test not an option
        assertFalse(commandLine.hasOption("Nope"));
        checkHandler(false, handler, opt);
    }

    /**
     * Tests the hasOption calls.
     * @param args The argument strings to parse.
     * @param opt The option to check for values with.
     * @param optionGroup The option group to check for values with.
     * @param optDep {@code true} if the opt is deprecated.
     * @param has {@code true} if the opt is present.
     * @param grpDep {@code true} if the group is deprecated.
     * @param hasGrp {@code true} if the group is present.
     * @param grpOpt The option that is expected to be processed by the group.
     * @throws ParseException on parsing error.
     */
    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createHasOptionParameters")
    void testHasOptionNoDeprecationHandler(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                              final boolean has, final boolean grpDep, final boolean hasGrp, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        final CommandLine commandLine = DefaultParser.builder().get().parse(options, args);
        final PrintStream ps = System.out;
        try {
            System.setOut(new PrintStream(baos));

            // test char option arg
            assertEquals(has, commandLine.hasOption(asChar(opt)));
            assertWritten(optDep, baos);

            // test short option arg
            assertEquals(has, commandLine.hasOption(opt.getOpt()));
            assertWritten(optDep, baos);

            // test long option arg
            assertEquals(has, commandLine.hasOption(opt.getLongOpt()));
            assertWritten(optDep, baos);

            // test Option arg
            assertEquals(has, commandLine.hasOption(opt));
            assertWritten(optDep, baos);

            // test OptionGroup arg
            assertEquals(hasGrp, commandLine.hasOption(optionGroup));
            assertWritten(grpDep, baos);

            // test not an option
            assertFalse(commandLine.hasOption("Nope"));
            assertWritten(false, baos);
        } finally {
            System.setOut(ps);
        }
    }

    /**
     * Tests the hasOption calls.
     * @param args The argument strings to parse.
     * @param opt The option to check for values with.
     * @param optionGroup The option group to check for values with.
     * @param optDep {@code true} if the opt is deprecated.
     * @param has {@code true} if the opt is present.
     * @param grpDep {@code true} if the group is deprecated.
     * @param hasGrp {@code true} if the group is present.
     * @param grpOpt The option that is expected to be processed by the group.
     * @throws ParseException on parsing error.
     */
    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createHasOptionParameters")
    void testHasOptionNullDeprecationHandler(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                                                  final boolean has, final boolean grpDep, final boolean hasGrp, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        final CommandLine commandLine = DefaultParser.builder().setDeprecatedHandler(null).get().parse(options, args);
        final PrintStream ps = System.out;
        try {
            System.setOut(new PrintStream(baos));

            // test char option arg
            assertEquals(has, commandLine.hasOption(asChar(opt)));
            assertWritten(false, baos);

            // test short option arg
            assertEquals(has, commandLine.hasOption(opt.getOpt()));
            assertWritten(false, baos);

            // test long option arg
            assertEquals(has, commandLine.hasOption(opt.getLongOpt()));
            assertWritten(false, baos);

            // test Option arg
            assertEquals(has, commandLine.hasOption(opt));
            assertWritten(false, baos);

            // test OptionGroup arg
            assertEquals(hasGrp, commandLine.hasOption(optionGroup));
            assertWritten(false, baos);

            // test not an option
            assertFalse(commandLine.hasOption("Nope"));
            assertWritten(false, baos);
        } finally {
            System.setOut(ps);
        }
    }

    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("createOptionValueParameters")
    void testNoDeprecationHandler(final String[] args, final Option opt, final OptionGroup optionGroup, final boolean optDep,
                                   final String optValue, final boolean grpDep, final String grpValue, final Option grpOpt) throws ParseException {
        final Options options = new Options().addOptionGroup(optionGroup);
        final CommandLine commandLine = DefaultParser.builder().get().parse(options, args);
        final Supplier<String> thinger = () -> "thing";
        final Supplier<String> nullSupplier = null;
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        final PrintStream ps = System.out;
        try {
            System.setOut(new PrintStream(baos));

            final OptionGroup otherGroup = new OptionGroup().addOption(Option.builder("o").longOpt("other").hasArg().get())
                    .addOption(Option.builder().option("p").longOpt("part").hasArg().get());
            final OptionGroup nullGroup = null;

            // test char option
            assertEquals(optValue, commandLine.getOptionValue(asChar(opt)));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(asChar(opt), "thing"));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(asChar(opt), thinger));
            assertWritten(optDep, baos);

            assertEquals(optValue, commandLine.getOptionValue(asChar(opt), nullSupplier));
            assertWritten(optDep, baos);

            // test short option arg
            assertEquals(optValue, commandLine.getOptionValue(opt.getOpt()));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getOpt(), "thing"));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getOpt(), thinger));
            assertWritten(optDep, baos);

            assertEquals(optValue, commandLine.getOptionValue(opt.getOpt(), nullSupplier));
            assertWritten(optDep, baos);

            // test long option arg
            assertEquals(optValue, commandLine.getOptionValue(opt.getLongOpt()));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getLongOpt(), "thing"));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt.getLongOpt(), thinger));
            assertWritten(optDep, baos);

            assertEquals(optValue, commandLine.getOptionValue(opt.getLongOpt(), nullSupplier));
            assertWritten(optDep, baos);

            // test Option arg
            assertEquals(optValue, commandLine.getOptionValue(opt));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt, "thing"));
            assertWritten(optDep, baos);

            assertEquals(optValue == null ? "thing" : optValue, commandLine.getOptionValue(opt, thinger));
            assertWritten(optDep, baos);

            assertEquals(optValue, commandLine.getOptionValue(opt, nullSupplier));
            assertWritten(optDep, baos);

            // test optionGroup  arg
            assertEquals(grpValue, commandLine.getOptionValue(optionGroup));
            assertWritten(grpDep, baos);

            assertEquals(grpValue == null ? "thing" : grpValue, commandLine.getOptionValue(optionGroup, "thing"));
            assertWritten(grpDep, baos);

            assertEquals(grpValue == null ? "thing" : grpValue, commandLine.getOptionValue(optionGroup, thinger));
            assertWritten(grpDep, baos);

            assertEquals(grpValue, commandLine.getOptionValue(optionGroup, nullSupplier));
            assertWritten(grpDep, baos);

            // test other group arg
            assertNull(commandLine.getOptionValue(otherGroup));
            assertWritten(false, baos);

            assertEquals("thing", commandLine.getOptionValue(otherGroup, "thing"));
            assertWritten(false, baos);

            assertEquals("thing", commandLine.getOptionValue(otherGroup, thinger));
            assertWritten(false, baos);

            assertNull(commandLine.getOptionValue(otherGroup, nullSupplier));
            assertWritten(false, baos);

            // test null Group arg
            assertNull(commandLine.getOptionValue(nullGroup));
            assertWritten(false, baos);

            assertEquals("thing", commandLine.getOptionValue(nullGroup, "thing"));
            assertWritten(false, baos);

            assertEquals("thing", commandLine.getOptionValue(nullGroup, thinger));
            assertWritten(false, baos);

            assertNull(commandLine.getOptionValue(nullGroup, nullSupplier));
            assertWritten(false, baos);

            // test not an option
            assertNull(commandLine.getOptionValue("Nope"));
            assertWritten(false, baos);

            assertEquals("thing", commandLine.getOptionValue("Nope", "thing"));
            assertWritten(false, baos);

            assertEquals("thing", commandLine.getOptionValue("Nope", thinger));
            assertWritten(false, baos);

            assertNull(commandLine.getOptionValue("Nope", nullSupplier));
            assertWritten(false, baos);
        } finally {
            System.setOut(ps);
        }
    }

    @Test
    void testNullOption() throws Exception {
        final Options options = new Options();
        final Option optI = Option.builder("i").hasArg().type(Number.class).get();
        final Option optF = Option.builder("f").hasArg().get();
        options.addOption(optI);
        options.addOption(optF);
        final CommandLineParser parser = new DefaultParser();
        final CommandLine cmd = parser.parse(options, new String[] {"-i", "123", "-f", "foo"});
        assertNull(cmd.getOptionValue((Option) null));
        assertNull(cmd.getParsedOptionValue((Option) null));
        assertNull(cmd.getOptionValue((OptionGroup) null));
        assertNull(cmd.getParsedOptionValue((OptionGroup) null));
    }

    @Test
    void testOptionGroupAfterRemovingFirstOccurrence() throws ParseException {
        final OptionGroup group = new OptionGroup().addOption(Option.builder("n").hasArg().type(Integer.class).deprecated().get());
        final List<Option> warnings = new ArrayList<>();
        final DefaultParser parser = DefaultParser.builder().setDeprecatedHandler(warnings::add).get();
        final CommandLine line = parser.parse(new Options().addOptionGroup(group), new String[] { "-n", "1", "-n", "2" });
        final Iterator<Option> iterator = line.iterator();
        iterator.next();
        iterator.remove();
        final Option remaining = iterator.next();
        remaining.setType(String.class);

        assertEquals("2", line.<String>getParsedOptionValue(group));
        assertSame(remaining, warnings.get(0));
    }

    @Test
    void testOptionGroupAfterReuseWithRepeatedValues() throws ParseException {
        final Option number = Option.builder("n").longOpt("number").hasArg().type(Integer.class).get();
        final OptionGroup group = new OptionGroup().addOption(number).addOption(Option.builder("f").get());
        final Options options = new Options().addOptionGroup(group);
        final DefaultParser parser = new DefaultParser();
        final CommandLine numbers = parser.parse(options, new String[] { "-n", "1", "--number", "2" });
        final CommandLine flag = parser.parse(options, new String[] { "-f" });

        // Conversion must use the option stored in the parsed command line.
        number.setType(String.class);
        assertArrayEquals(new String[] { "1", "2" }, numbers.getOptionValues(group));
        assertEquals(Integer.valueOf(1), numbers.<Integer>getParsedOptionValue(group));
        assertArrayEquals(new Integer[] { 1, 2 }, numbers.<Integer>getParsedOptionValues(group));
        assertEquals("f", group.getSelected());
        assertTrue(flag.hasOption(group));
        assertNull(flag.getOptionValue(group));
    }

    @Test
    void testOptionGroupWithoutSelectionAfterReuse() throws ParseException {
        final OptionGroup group = new OptionGroup().addOption(Option.builder("f").longOpt("file").hasArg().get());
        final Options options = new Options().addOptionGroup(group).addOption("x", "f", true, "Output format");
        final DefaultParser parser = new DefaultParser();
        final CommandLine format = parser.parse(options, new String[] { "-x", "text" });
        final CommandLine file = parser.parse(options, new String[] { "-x", "text", "-f", "out.txt" });

        // The long name of the unrelated option matches the selected member's short name.
        assertEquals("text", format.getOptionValue("x"));
        assertFalse(format.hasOption(group));
        assertNull(format.getOptionValue(group));
        assertEquals("out.txt", file.getOptionValue(group));
    }
}
