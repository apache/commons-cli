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
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.MissingOptionException;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.OptionGroup;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.cli.example.XhtmlHelpAppendable;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests {@link HelpFormatter}.
 */
class HelpFormatterTest {

    private static Stream<Arguments> comparatorParameters() {
        return Stream.of(
                Arguments.of(AbstractHelpFormatter.DEFAULT_COMPARATOR, "a", "b", "c"),
                Arguments.of(AbstractHelpFormatter.DEFAULT_COMPARATOR.reversed(), "c", "b", "a"),
                Arguments.of(null, "b", "a", "c"));
    }

    private Options getTestGroups() {
        // @formatter:off
        return new Options()
            .addOptionGroup(new OptionGroup()
                .addOption(Option.builder("1").longOpt("one").hasArg().desc("English one").get())
                .addOption(Option.builder().longOpt("aon").hasArg().desc("Irish one").get())
                .addOption(Option.builder().longOpt("uno").hasArg().desc("Spanish one").get())
            )
            .addOptionGroup(new OptionGroup()
                .addOption(Option.builder().longOpt("two").hasArg().desc("English two").get())
                .addOption(Option.builder().longOpt("dó").hasArg().desc("Irish twp").get())
                .addOption(Option.builder().longOpt("dos").hasArg().desc("Spanish two").get())
            )
            .addOptionGroup(new OptionGroup()
                .addOption(Option.builder().longOpt("three").hasArg().desc("English three").get())
                .addOption(Option.builder().longOpt("trí").hasArg().desc("Irish three").get())
                .addOption(Option.builder().longOpt("tres").hasArg().desc("Spanish three").get())
            );
        // @formatter:on
    }

    @ParameterizedTest
    @MethodSource("comparatorParameters")
    void testComparatorOrder(final Comparator<Option> comparator, final String first, final String second, final String third) {
        final HelpFormatter formatter = HelpFormatter.builder().setComparator(comparator).get();
        final Options options = new Options().addOption("b", "B").addOption("a", "A").addOption("c", "C");
        final List<Option> expected = Arrays.asList(options.getOption(first), options.getOption(second), options.getOption(third));

        assertEquals(expected, formatter.sort(options));
        assertEquals(expected, formatter.sort(options.getOptions()));
        assertEquals(String.format("[-%s] [-%s] [-%s]", first, second, third), formatter.toSyntaxOptions(options));

        final List<String> labels = new ArrayList<>();
        formatter.getTableDefinition(options.getOptions()).rows().forEach(row -> labels.add(row.get(0)));
        assertEquals(Arrays.asList("-" + first, "-" + second, "-" + third), labels);

        final OptionGroup group = new OptionGroup();
        options.getOptions().forEach(group::addOption);
        assertEquals(String.format("[-%s | -%s | -%s]", first, second, third), formatter.toSyntaxOptions(group));
    }

    @Test
    void testDefault() {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();
        assertEquals(serializer, formatter.getSerializer(), "Unexpected helpAppendable tests may fail unexpectedly");
        assertEquals(AbstractHelpFormatter.DEFAULT_COMPARATOR, formatter.getComparator(), "Unexpected comparator tests may fail unexpectedly");
        assertEquals(AbstractHelpFormatter.DEFAULT_SYNTAX_PREFIX, formatter.getSyntaxPrefix(), "Unexpected syntax prefix tests may fail unexpectedly");
    }

    @Test
    void testDisableSorting() {
        final HelpFormatter.Builder builder = HelpFormatter.builder().setComparator(null);
        assertNull(builder.getComparator());
        final HelpFormatter formatter = builder.get();
        assertNull(formatter.getComparator());
        assertTrue(formatter.sort((Iterable<Option>) null).isEmpty());
        assertTrue(formatter.sort((Options) null).isEmpty());
        assertTrue(formatter.sort(Collections.emptyList()).isEmpty());
        assertIterableEquals(Collections.emptyList(), formatter.getTableDefinition(null).rows());
    }

    @Test
    void testGetTableDefinitionUsesDefaultComparator() {
        final HelpFormatter formatter = HelpFormatter.builder().setShowSince(false).get();
        final Option alpha = new Option("a", "Alpha");
        final Option beta = Option.builder().longOpt("beta").desc("Beta").get();
        final Option charlie = new Option("C", "Charlie");
        final List<Option> options = Arrays.asList(charlie, beta, alpha);

        final TableDefinition table = formatter.getTableDefinition(options);
        final List<List<String>> expected = Arrays.asList(
                Arrays.asList("-a", "Alpha"),
                Arrays.asList("--beta", "Beta"),
                Arrays.asList("-C", "Charlie"));
        assertIterableEquals(expected, table.rows());
        assertEquals(Arrays.asList(charlie, beta, alpha), options);
    }

    @ParameterizedTest
    @CsvSource({
        "true,  false, -v <LEVEL>,     -v <LEVEL>",
        "true,  true,  -v [<LEVEL>],   -v [<LEVEL>]",
        "false, false, [-v <LEVEL>],   -v <LEVEL>",
        "false, true,  [-v [<LEVEL>]], -v [<LEVEL>]"
    })
    void testOptionalArgument(final boolean required, final boolean optionalArg, final String syntax, final String label) {
        final HelpFormatter formatter = HelpFormatter.builder().get();
        final Option option = Option.builder("v").required(required).hasArg().optionalArg(optionalArg).argName("LEVEL").get();
        final Options options = new Options().addOption(option);
        assertEquals(syntax, formatter.toSyntaxOptions(options));
        assertEquals(label, formatter.getTableDefinition(options.getOptions()).rows().iterator().next().get(0));
    }

    @Test
    void testOptionalArgumentInOptionGroup() {
        final HelpFormatter formatter = HelpFormatter.builder().get();
        final OptionGroup group = new OptionGroup()
                .addOption(Option.builder("q").get())
                .addOption(Option.builder().longOpt("verbose").optionalArg(true).get());
        assertEquals("[-q | --verbose [<arg>]]", formatter.toSyntaxOptions(group));
        group.setRequired(true);
        assertEquals("-q | --verbose [<arg>]", formatter.toSyntaxOptions(group));
    }

    @Test
    void testPrintHelp() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();

        final Options options = new Options().addOption(Option.builder("a").since("1853").hasArg().desc("aaaa aaaa aaaa aaaa aaaa").get());

        List<String> expected = new ArrayList<>();
        expected.add(" usage:  commandSyntax [-a <arg>]");
        expected.add("");
        expected.add(" header");
        expected.add("");
        expected.add(" Options      Since           Description       ");
        expected.add(" -a <arg>     1853      aaaa aaaa aaaa aaaa aaaa");
        expected.add("");
        expected.add(" footer");
        expected.add("");

        formatter.printHelp("commandSyntax", "header", options, "footer", true);
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        formatter = HelpFormatter.builder().setShowSince(false).setHelpAppendable(serializer).get();
        expected = new ArrayList<>();
        expected.add(" usage:  commandSyntax [-a <arg>]");
        expected.add("");
        expected.add(" header");
        expected.add("");
        expected.add(" Options            Description       ");
        expected.add(" -a <arg>     aaaa aaaa aaaa aaaa aaaa");
        expected.add("");
        expected.add(" footer");
        expected.add("");

        sb.setLength(0);
        formatter.printHelp("commandSyntax", "header", options, "footer", true);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", "header", options, "footer", false);
        expected.set(0, " usage:  commandSyntax");
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", "", options, "footer", false);
        expected.remove(3);
        expected.remove(2);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", null, options, "footer", false);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", null, options, "", false);
        expected.remove(6);
        expected.remove(5);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", null, options, null, false);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        final HelpFormatter fHelp = formatter;
        assertThrows(IllegalArgumentException.class, () -> fHelp.printHelp("", "header", options, "footer", true));
        assertEquals(0, sb.length(), "Should not write to output");
        assertThrows(IllegalArgumentException.class, () -> fHelp.printHelp(null, "header", options, "footer", true));
        assertEquals(0, sb.length(), "Should not write to output");
    }

    /**
     * Tests example from the mailing list that caused an infinite loop.
     *
     * @see <a href="https://issues.apache.org/jira/browse/CLI-351">[CLI-351] Multiple traililng BREAK_CHAR_SET characters cause infinite loop in
     *      HelpFormatter</a>
     */
    @Test
    void testPrintHelpHeader() throws IOException {
        HelpFormatter.builder().get().printHelp("CL syntax", "Header", Collections.emptyList(), "Footer", true);
        HelpFormatter.builder().get().printHelp("CL syntax", "Header\n\n", // This makes printHelp enter into an infinite loop
                Collections.emptyList(), "Footer", true);
    }

    @Test
    void testPrintHelpWithDefaults() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();

        final Options options = new Options().addOption(Option.builder("a").since("1853").hasArg().desc("aaaa aaaa aaaa aaaa aaaa").get());

        final List<String> expected = new ArrayList<>();
        expected.add(" usage:  commandSyntax");
        expected.add("");
        expected.add(" Options      Since           Description       ");
        expected.add(" -a <arg>     1853      aaaa aaaa aaaa aaaa aaaa");
        expected.add("");

        formatter.printHelp("commandSyntax", options);
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);
    }

    @Test
    void testPrintHelpWithIterableOptions() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();

        final List<Option> options = new ArrayList<>();
        options.add(Option.builder("a").since("1853").hasArg().desc("aaaa aaaa aaaa aaaa aaaa").build());

        List<String> expected = new ArrayList<>();
        expected.add(" usage:  commandSyntax [-a <arg>]");
        expected.add("");
        expected.add(" header");
        expected.add("");
        expected.add(" Options      Since           Description       ");
        expected.add(" -a <arg>     1853      aaaa aaaa aaaa aaaa aaaa");
        expected.add("");
        expected.add(" footer");
        expected.add("");

        formatter.printHelp("commandSyntax", "header", options, "footer", true);
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        formatter = HelpFormatter.builder().setShowSince(false).setHelpAppendable(serializer).get();
        expected = new ArrayList<>();
        expected.add(" usage:  commandSyntax [-a <arg>]");
        expected.add("");
        expected.add(" header");
        expected.add("");
        expected.add(" Options            Description       ");
        expected.add(" -a <arg>     aaaa aaaa aaaa aaaa aaaa");
        expected.add("");
        expected.add(" footer");
        expected.add("");

        sb.setLength(0);
        formatter.printHelp("commandSyntax", "header", options, "footer", true);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", "header", options, "footer", false);
        expected.set(0, " usage:  commandSyntax");
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", "", options, "footer", false);
        expected.remove(3);
        expected.remove(2);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", null, options, "footer", false);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", null, options, "", false);
        expected.remove(6);
        expected.remove(5);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        formatter.printHelp("commandSyntax", null, options, null, false);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        final HelpFormatter fHelp = formatter;
        assertThrows(IllegalArgumentException.class, () -> fHelp.printHelp("", "header", options, "footer", true));
        assertEquals(0, sb.length(), "Should not write to output");
        assertThrows(IllegalArgumentException.class, () -> fHelp.printHelp(null, "header", options, "footer", true));
        assertEquals(0, sb.length(), "Should not write to output");
    }

    /**
     * Continuation description lines must share the same indent.
     *
     * @see <a href="https://issues.apache.org/jira/browse/CLI-354">[CLI-354] HelpFormatter: Description indentation is incorrect</a>
     */
    @Test
    void testPrintHelpWrappedDescriptionIndent() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).setShowSince(false).get();
        final String description = "an argument passed to the remote command. The value will be wrapped in double quotes "
                + "and appended to the command-line. This option can be added multiple times.";
        final Options options = new Options().addOption(Option.builder("V").longOpt("argument-value").hasArg().desc(description).get());

        final List<String> expected = new ArrayList<>();
        expected.add(" usage:  cs [-V <arg>]");
        expected.add("");
        expected.add(" header");
        expected.add("");
        expected.add("          Options                               Description                ");
        expected.add(" -V, --argument-value <arg>     an argument passed to the remote command.  ");
        expected.add("                                 The value will be wrapped in double quotes");
        expected.add("                                 and appended to the command-line. This    ");
        expected.add("                                 option can be added multiple times.       ");
        expected.add("");
        expected.add(" footer");
        expected.add("");

        formatter.printHelp("cs", "header", options, "footer", true);
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);
    }

    @Test
    void testPrintHelpXML() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final XhtmlHelpAppendable serializer = new XhtmlHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();

        final Options options = new Options().addOption("a", false, "aaaa aaaa aaaa aaaa aaaa");

        final List<String> expected = new ArrayList<>();
        expected.add("<p>usage:  commandSyntax [-a]</p>");
        expected.add("<p>header</p>");
        expected.add("<table class='commons_cli_table'>");
        expected.add("  <tr>");
        expected.add("    <th>Options</th>");
        expected.add("    <th>Since</th>");
        expected.add("    <th>Description</th>");
        expected.add("  </tr>");
        expected.add("  <tr>");
        expected.add("    <td>-a</td>");
        expected.add("    <td>--</td>");
        expected.add("    <td>aaaa aaaa aaaa aaaa aaaa</td>");
        expected.add("  </tr>");
        expected.add("</table>");
        expected.add("<p>footer</p>");

        formatter.printHelp("commandSyntax", "header", options, "footer", true);
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));

        assertEquals(expected, actual);
    }

    @Test
    void testPrintOptions() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).setShowSince(false).get();

        // help format default column styles
        // col options description helpAppendable
        // styl FIXED VARIABLE VARIABLE
        // LPad 0 5 1
        // indent 1 1 3
        //
        // default helpAppendable

        Options options;
        List<String> expected = new ArrayList<>();
        expected.add(" Options           Description       ");
        expected.add(" -a          aaaa aaaa aaaa aaaa aaaa");
        expected.add("");

        options = new Options().addOption("a", false, "aaaa aaaa aaaa aaaa aaaa");

        formatter.printOptions(options);
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        sb.setLength(0);
        serializer.setMaxWidth(30);
        expected = new ArrayList<>();
        expected.add(" Options        Description    ");
        expected.add(" -a          aaaa aaaa aaaa    ");
        expected.add("              aaaa aaaa        ");
        expected.add("");
        formatter.printOptions(options);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(31, actual.get(0).length());
        assertEquals(expected, actual);

        sb.setLength(0);
        serializer.setLeftPad(5);
        expected = new ArrayList<>();
        expected.add("     Options        Description    ");
        expected.add("     -a          aaaa aaaa aaaa    ");
        expected.add("                  aaaa aaaa        ");
        expected.add("");
        formatter.printOptions(options);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);
    }

    @Test
    void testSetOptionFormatBuilderTest() {
        final HelpFormatter.Builder underTest = HelpFormatter.builder();
        final OptionFormatter.Builder ofBuilder = OptionFormatter.builder().setOptPrefix("Just Another ");
        underTest.setOptionFormatBuilder(ofBuilder);
        final HelpFormatter formatter = underTest.get();
        final OptionFormatter oFormatter = formatter.getOptionFormatter(Option.builder("thing").get());
        assertEquals("Just Another thing", oFormatter.getOpt());

    }

    @Test
    void testSetOptionGroupSeparatorTest() {
        final HelpFormatter.Builder underTest = HelpFormatter.builder().setOptionGroupSeparator(" and ");
        final HelpFormatter formatter = underTest.get();
        final String result = formatter.toSyntaxOptions(new OptionGroup().addOption(Option.builder("this").get()).addOption(Option.builder("that").get()));
        assertTrue(result.contains("-that and -this"));
    }

    @Test
    void testSortOptionGroupsTest() {
        final Options options = getTestGroups();
        final List<Option> optList = new ArrayList<>(options.getOptions());
        final HelpFormatter underTest = HelpFormatter.builder().get();
        final List<Option> expected = new ArrayList<>();
        expected.add(optList.get(0)); // because 1 sorts before all long values
        expected.add(optList.get(1));
        expected.add(optList.get(5));
        expected.add(optList.get(4));
        expected.add(optList.get(6));
        expected.add(optList.get(8));
        expected.add(optList.get(7));
        expected.add(optList.get(3));
        expected.add(optList.get(2));
        assertEquals(expected, underTest.sort(options));
    }

    @Test
    void testSortOptionsTest() {
        // @formatter:off
        final Options options = new Options()
            .addOption(Option.builder("a").longOpt("optA").hasArg().desc("The description of A").get())
            .addOption(Option.builder("b").longOpt("BOpt").hasArg().desc("B description").get())
            .addOption(Option.builder().longOpt("COpt").hasArg().desc("A COpt description").get());
        // @formatter:on

        HelpFormatter underTest = HelpFormatter.builder().get();
        final List<Option> expected = new ArrayList<>();
        expected.add(options.getOption("a"));
        expected.add(options.getOption("b"));
        expected.add(options.getOption("COpt"));

        assertEquals(expected, underTest.sort(options));

        expected.set(0, expected.get(2));
        expected.set(2, options.getOption("a"));
        underTest = HelpFormatter.builder().setComparator(AbstractHelpFormatter.DEFAULT_COMPARATOR.reversed()).get();
        assertEquals(expected, underTest.sort(options));

        assertEquals(0, underTest.sort(Collections.emptyList()).size(), "empty colleciton should return empty list");
        assertEquals(0, underTest.sort((Iterable<Option>) null).size(), "null iterable should return empty list");
        assertEquals(0, underTest.sort((Options) null).size(), "null Options should return empty list");
    }

    @Test
    void testSyntaxPrefix() {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();
        formatter.setSyntaxPrefix("Something new");
        assertEquals("Something new", formatter.getSyntaxPrefix());
        assertEquals(0, sb.length(), "Should not write to output");
    }

    @Test
    void testToArgNameTest() {
        final StringBuilder sb = new StringBuilder();
        final TextHelpAppendable serializer = new TextHelpAppendable(sb);
        final HelpFormatter formatter = HelpFormatter.builder().setHelpAppendable(serializer).get();

        assertEquals("<some Arg>", formatter.toArgName("some Arg"));
        assertEquals("<>", formatter.toArgName(""));
        assertEquals("<>", formatter.toArgName(null));
    }

    @Test
    void testToSyntaxOptionGroupTest() {
        final HelpFormatter underTest = HelpFormatter.builder().get();
        // @formatter:off
        final OptionGroup optionGroup = new OptionGroup()
            .addOption(Option.builder().option("o").longOpt("one").hasArg().get())
            .addOption(Option.builder().option("t").longOpt("two").hasArg().required().argName("other").get())
            .addOption(Option.builder().option("th").longOpt("three").required().argName("other").get())
            .addOption(Option.builder().option("f").argName("other").get())
            .addOption(Option.builder().longOpt("five").hasArg().argName("other").get())
            .addOption(Option.builder().longOpt("six").required().hasArg().argName("other").get())
            .addOption(Option.builder().option("s").longOpt("sevem").hasArg().get());
        // @formatter:on
        assertEquals("[-f | --five <other> | -o <arg> | -s <arg> | --six <other> | -t <other> | -th]", underTest.toSyntaxOptions(optionGroup));

        optionGroup.setRequired(true);
        assertEquals("-f | --five <other> | -o <arg> | -s <arg> | --six <other> | -t <other> | -th", underTest.toSyntaxOptions(optionGroup));

        assertEquals("", underTest.toSyntaxOptions(new OptionGroup()), "empty group should return empty string");
    }

    @Test
    void testToSyntaxOptionIterableTest() {
        final HelpFormatter underTest = HelpFormatter.builder().get();
        final List<Option> options = new ArrayList<>();

        options.add(Option.builder().option("o").longOpt("one").hasArg().get());
        options.add(Option.builder().option("t").longOpt("two").hasArg().required().argName("other").get());
        options.add(Option.builder().option("th").longOpt("three").required().argName("other").get());
        options.add(Option.builder().option("f").argName("other").get());
        options.add(Option.builder().longOpt("five").hasArg().argName("other").get());
        options.add(Option.builder().longOpt("six").required().hasArg().argName("other").get());
        options.add(Option.builder().option("s").longOpt("sevem").hasArg().get());
        assertEquals("[-f] [--five <other>] [-o <arg>] [-s <arg>] --six <other> -t <other> -th", underTest.toSyntaxOptions(options));

    }

    @Test
    void testToSyntaxOptionOptionsTest() {
        final HelpFormatter underTest = HelpFormatter.builder().get();
        Options options = getTestGroups();
        assertEquals("[-1 <arg> | --aon <arg> | --uno <arg>] [--dos <arg> | --dó <arg> | --two <arg>] [--three <arg> | --tres <arg> | --trí <arg>]",
                underTest.toSyntaxOptions(options), "getTestGroup options failed");

        // @formatter:off
        options = new Options()
            .addOption(Option.builder().option("o").longOpt("one").hasArg().get())
            .addOption(Option.builder().option("t").longOpt("two").hasArg().required().argName("other").get())
            .addOption(Option.builder().option("th").longOpt("three").required().argName("other").get())
            .addOption(Option.builder().option("f").argName("other").get())
            .addOption(Option.builder().longOpt("five").hasArg().argName("other").get())
            .addOption(Option.builder().longOpt("six").required().hasArg().argName("other").get())
            .addOption(Option.builder().option("s").longOpt("seven").hasArg().get());
        // @formatter:on
        assertEquals("[-f] [--five <other>] [-o <arg>] [-s <arg>] --six <other> -t <other> -th", underTest.toSyntaxOptions(options), "assorted options failed");
        // @formatter:off
        options = new Options()
            .addOption(Option.builder().option("o").longOpt("one").hasArg().get())
            .addOptionGroup(
                new OptionGroup()
                    .addOption(Option.builder().option("t").longOpt("two").hasArg().required().argName("other").get())
                    .addOption(Option.builder().option("th").longOpt("three").required().argName("other").get()))
            .addOption(Option.builder().option("f").argName("other").get())
            .addOption(Option.builder().longOpt("five").hasArg().argName("other").get())
            .addOption(Option.builder().longOpt("six").required().hasArg().argName("other").get())
            .addOption(Option.builder().option("s").longOpt("seven").hasArg().get());
        // @formatter:on
        assertEquals("[-f] [--five <other>] [-o <arg>] [-s <arg>] --six <other> [-t <other> | -th]", underTest.toSyntaxOptions(options),
                "option with group failed");

        // @formatter:off
        final OptionGroup group1 = new OptionGroup()
            .addOption(Option.builder().option("t").longOpt("two").hasArg().required().argName("other").get())
            .addOption(Option.builder().option("th").longOpt("three").required().argName("other").get());
        // @formatter:on
        group1.setRequired(true);
        // @formatter:off
        options = new Options()
            .addOption(Option.builder().option("o").longOpt("one").hasArg().get())
            .addOptionGroup(group1)
            .addOption(Option.builder().option("f").argName("other").get())
            .addOption(Option.builder().longOpt("five").hasArg().argName("other").get())
            .addOption(Option.builder().longOpt("six").required().hasArg().argName("other").get())
            .addOption(Option.builder().option("s").longOpt("seven").hasArg().get());
        // @formatter:on
        assertEquals("[-f] [--five <other>] [-o <arg>] [-s <arg>] --six <other> -t <other> | -th", underTest.toSyntaxOptions(options),
                "options with required group failed");
    }

    @Test
    void testToSyntaxOptionsCustomGroupLookup() {
        final Option option = Option.builder("a").get();
        final Option alternative = Option.builder("b").get();
        final HelpFormatter formatter = HelpFormatter.builder().get();
        assertEquals("[-a | -b]", formatter.toSyntaxOptions(Collections.singletonList(option), opt -> new OptionGroup().addOption(opt).addOption(alternative)));
    }

    @ParameterizedTest
    @CsvSource({ "a,", "b,b" })
    void testToSyntaxOptionsFiltersGroupSelection(final String selected, final String expected) throws ParseException {
        final Option shared = Option.builder("a").get();
        final OptionGroup first = new OptionGroup().addOption(shared).addOption(Option.builder("b").get());
        final Options options = new Options().addOptionGroup(first);
        new DefaultParser().parse(options, new String[] { "-" + selected });
        options.addOptionGroup(new OptionGroup().addOption(shared));

        final List<String> selections = new ArrayList<>();
        final HelpFormatter formatter = new HelpFormatter(HelpFormatter.builder()) {
            @Override
            public String toSyntaxOptions(final OptionGroup group) {
                selections.add(group.getSelected());
                return super.toSyntaxOptions(group);
            }
        };
        assertEquals("[-a] [-b]", formatter.toSyntaxOptions(options));
        assertEquals(Arrays.asList(null, expected), selections);
        assertEquals(selected, first.getSelected());
    }

    @Test
    void testToSyntaxOptionsSharedOptionUsesLastGroup() throws ParseException {
        final Option shared = Option.builder("a").get();
        final OptionGroup required = new OptionGroup().addOption(shared).addOption(Option.builder("b").get());
        required.setRequired(true);
        final OptionGroup optional = new OptionGroup().addOption(shared).addOption(Option.builder("c").get());
        final Options options = new Options().addOptionGroup(required).addOptionGroup(optional);
        final DefaultParser parser = new DefaultParser();
        assertThrows(MissingOptionException.class, () -> parser.parse(options, new String[] { "-a" }));
        assertTrue(parser.parse(options, new String[] { "-b" }).hasOption("b"));

        final HelpFormatter formatter = HelpFormatter.builder().get();
        assertEquals("[-a | -c] -b", formatter.toSyntaxOptions(options));
        assertEquals("[-a | -c] -b", formatter.toSyntaxOptions(new Options().addOptions(options)));
        assertEquals("-a | -b", formatter.toSyntaxOptions(required));

        options.addOptionGroup(required);
        assertEquals("-a | -b [-c]", formatter.toSyntaxOptions(options));
        assertEquals("[-a | -c]", formatter.toSyntaxOptions(optional));
    }

    @Test
    void testToSyntaxOptionsSharedOptionWithSortingDisabled() {
        final Option shared = Option.builder().longOpt("all").get();
        final OptionGroup first = new OptionGroup().addOption(Option.builder("d").get()).addOption(shared).addOption(Option.builder("b").get());
        final OptionGroup second = new OptionGroup().addOption(Option.builder("c").get()).addOption(shared);
        final Options options = new Options().addOptionGroup(first).addOptionGroup(second);
        final HelpFormatter formatter = HelpFormatter.builder().setComparator(null).setOptionGroupSeparator(" or ").get();
        assertEquals("[-d or -b] [-c or --all]", formatter.toSyntaxOptions(options));
        assertEquals("[-d or --all or -b]", formatter.toSyntaxOptions(first));
    }

    @Test
    void verifyOptionGroupingOutput() throws IOException {
         // create options and groups
         final Option o1 = new Option("o1", "Descr");
         final Option o2 = new Option("o2", "Descr");

         final Options options = new Options();
         options.addOption(o1);
         options.addOption(o2);

         final OptionGroup group = new OptionGroup();
         group.addOption(o1);
         group.addOption(o2);
         options.addOptionGroup(group);

         final StringBuilder output = new StringBuilder();
         //format options with new formatter
         final org.apache.commons.cli.help.HelpFormatter newFormatter =
                 org.apache.commons.cli.help.HelpFormatter.builder().setShowSince(false)
        .setHelpAppendable(new TextHelpAppendable(output)).get();
         newFormatter.printHelp("Command", null, options, null, true);
         assertTrue(output.toString().contains("[-o1 | -o2]"));
     }

}
