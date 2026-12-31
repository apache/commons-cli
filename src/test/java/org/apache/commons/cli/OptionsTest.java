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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@SuppressWarnings("deprecation") // tests some deprecated classes
class OptionsTest {

    private void assertToStrings(final Option option) {
        // Should never throw.
        // Should return a String, not null.
        assertNotNull(option.toString());
        assertNotNull(option.toDeprecatedString());
    }

    @Test
    void testAddConflictingOptions() {
        final Options options1 = new Options();
        final OptionGroup optionGroup1 = new OptionGroup();
        optionGroup1.addOption(Option.builder("a").get());
        optionGroup1.addOption(Option.builder("b").get());
        options1.addOptionGroup(optionGroup1);
        options1.addOption(Option.builder("x").get());
        options1.addOption(Option.builder("y").get());
        final Options options2 = new Options();
        final OptionGroup optionGroup2 = new OptionGroup();
        optionGroup2.addOption(Option.builder("x").type(Integer.class).get());
        optionGroup2.addOption(Option.builder("b").type(Integer.class).get());
        options2.addOptionGroup(optionGroup2);
        options2.addOption(Option.builder("c").get());
        assertThrows(IllegalArgumentException.class, () -> options1.addOptions(options2));
    }

    @Test
    void testAddNonConflictingOptions() {
        final Options options1 = new Options();
        final OptionGroup optionGroup1 = new OptionGroup();
        optionGroup1.addOption(Option.builder("a").get());
        optionGroup1.addOption(Option.builder("b").get());
        options1.addOptionGroup(optionGroup1);
        options1.addOption(Option.builder("x").get());
        options1.addOption(Option.builder("y").get());

        final Options options2 = new Options();
        final OptionGroup group2 = new OptionGroup();
        group2.addOption(Option.builder("c").type(Integer.class).get());
        group2.addOption(Option.builder("d").type(Integer.class).get());
        options2.addOptionGroup(group2);
        options1.addOption(Option.builder("e").get());
        options1.addOption(Option.builder("f").get());

        final Options underTest = new Options();
        underTest.addOptions(options1);
        underTest.addOptions(options2);

        final List<OptionGroup> expected = Arrays.asList(optionGroup1, group2);
        assertTrue(expected.size() == underTest.getOptionGroups().size() && expected.containsAll(underTest.getOptionGroups()));
        final Set<Option> expectOpt = new HashSet<>(options1.getOptions());
        expectOpt.addAll(options2.getOptions());
        assertEquals(8, expectOpt.size());
        assertTrue(expectOpt.size() == underTest.getOptions().size() && expectOpt.containsAll(underTest.getOptions()));
    }

    @ParameterizedTest
    @CsvSource({ "c, input", "input, config", ", input" })
    void testAddOptionGroupAllowsDistinctKeys(final String shortName, final String longName) {
        final Option existing = new Option("i", "input", false, "Input");
        final Options options = new Options().addOption(existing);
        final Option member = new Option(shortName, longName, false, "Config");
        final OptionGroup group = new OptionGroup().addOption(member);

        options.addOptionGroup(group);

        assertSame(existing, options.getOption("i"));
        assertSame(member, options.getOption(member.getKey()));
        assertSame(group, options.getOptionGroup(member));
    }

    @ParameterizedTest
    @CsvSource(value = { "f, file, f, file", "f, file, f, config", "f, null, f, null", "null, file, null, file", "f, file, null, f", "null, f, f, file" },
            nullValues = "null")
    void testAddOptionGroupRejectsDuplicateKey(final String shortName, final String longName, final String groupShortName, final String groupLongName) {
        final Option existing = new Option(shortName, longName, true, "Input file");
        existing.setRequired(true);
        final Options options = new Options().addOption(existing);
        final OptionGroup group = new OptionGroup().addOption(new Option(groupShortName, groupLongName, true, "Config file"));

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> options.addOptionGroup(group));

        final String key = existing.getKey();
        assertEquals("Duplicate key: " + key, exception.getMessage());
        assertSame(existing, options.getOption(key));
        assertTrue(existing.isRequired());
        assertEquals(Collections.singletonList(key), options.getRequiredOptions());
        assertThrows(MissingOptionException.class, () -> new DefaultParser().parse(options, new String[0]));
    }

    @Test
    void testAddOptionGroupRejectsDuplicateKeyAfterRename() {
        final Option first = Option.builder().longOpt("file").required().get();
        final Option second = Option.builder().longOpt("config").get();
        final OptionGroup group = new OptionGroup().addOption(first).addOption(second);
        second.setLongOpt("file");
        final Options options = new Options();

        assertThrows(IllegalArgumentException.class, () -> options.addOptionGroup(group));
        assertTrue(first.isRequired());
        assertTrue(options.getOptions().isEmpty());
        assertTrue(options.getOptionGroups().isEmpty());
    }

    @Test
    void testAddOptionGroupRejectsDuplicateKeyBeforeChangingState() {
        final Option existing = new Option("f", "file", false, "Input file");
        final Options options = new Options().addOption(existing);
        final Option first = Option.builder("x").required().get();
        final OptionGroup group = new OptionGroup().addOption(first).addOption(new Option("f", "config", false, "Config file"));
        group.setRequired(true);

        assertThrows(IllegalArgumentException.class, () -> options.addOptionGroup(group));

        assertTrue(first.isRequired());
        assertFalse(options.hasOption("x"));
        assertFalse(options.hasOption("config"));
        assertSame(existing, options.getOption("f"));
        assertTrue(options.getOptionGroups().isEmpty());
        assertTrue(options.getRequiredOptions().isEmpty());
    }

    @Test
    void testAddOptionGroupRejectsMissingNameBeforeChangingState() {
        final Option first = Option.builder("a").required().get();
        final Option second = Option.builder().longOpt("mode").required().get();
        final OptionGroup group = new OptionGroup().addOption(first).addOption(second);
        group.setRequired(true);
        second.setLongOpt(null);
        final Options options = new Options().addOption(first);

        assertThrows(IllegalArgumentException.class, () -> options.addOptionGroup(group));

        assertTrue(first.isRequired());
        assertTrue(second.isRequired());
        assertSame(first, options.getOption("a"));
        assertEquals(1, options.getOptions().size());
        assertTrue(options.getOptionGroups().isEmpty());
        assertEquals(Collections.singletonList("a"), options.getRequiredOptions());
    }

    @Test
    void testAddOptionRejectsClearedLongOnlyName() {
        final Option option = Option.builder().longOpt("mode").required().get();
        option.setLongOpt(null);
        final Options options = new Options().addOption("v", "verbose", false, "Verbose");

        assertThrows(IllegalArgumentException.class, () -> options.addOption(option));

        assertFalse(options.hasOption(null));
        assertTrue(options.hasOption("verbose"));
        assertEquals(1, options.getOptions().size());
        assertTrue(options.getRequiredOptions().isEmpty());
    }

    @Test
    void testAddOptionRequiresNameAtRegistration() {
        final Options options = new Options();
        final Option option = new Option(null, "Mode");
        assertThrows(IllegalArgumentException.class, () -> options.addOption(option));
        assertThrows(IllegalArgumentException.class, () -> options.addRequiredOption(null, null, false, "Mode"));
        assertTrue(options.getOptions().isEmpty());
        assertTrue(options.getRequiredOptions().isEmpty());

        option.setLongOpt("mode");
        options.addOption(option);
        assertSame(option, options.getOption("--mode"));
    }

    @Test
    void testAddOptions() {
        final Options options = new Options();

        final OptionGroup optionGroup1 = new OptionGroup();
        optionGroup1.addOption(Option.builder("a").get());
        optionGroup1.addOption(Option.builder("b").get());

        options.addOptionGroup(optionGroup1);

        options.addOption(Option.builder("X").get());
        options.addOption(Option.builder("y").get());

        final Options underTest = new Options();
        underTest.addOptions(options);

        assertEquals(options.getOptionGroups(), underTest.getOptionGroups());
        assertArrayEquals(options.getOptions().toArray(), underTest.getOptions().toArray());
    }

    @Test
    void testAddOptions2X() {
        final Options options = new Options();

        final OptionGroup optionGroup1 = new OptionGroup();
        optionGroup1.addOption(Option.builder("a").get());
        optionGroup1.addOption(Option.builder("b").get());

        options.addOptionGroup(optionGroup1);

        options.addOption(Option.builder("X").get());
        options.addOption(Option.builder("y").get());

        assertThrows(IllegalArgumentException.class, () -> options.addOptions(options));
    }

    @Test
    void testAddOptionsCopiesGroupWithSharedLongName() {
        final Option input = new Option("i", "input", false, "Input");
        final Option config = new Option("c", "input", false, "Config");
        final OptionGroup group = new OptionGroup().addOption(input).addOption(config);
        group.setRequired(true);
        final Options source = new Options().addOptionGroup(group);
        final Options copy = new Options().addOptions(source);

        assertSame(group, copy.getOptionGroup(input));
        assertSame(group, copy.getOptionGroup(config));
        final DefaultParser parser = new DefaultParser();
        assertThrows(MissingOptionException.class, () -> parser.parse(copy, new String[0]));
        assertThrows(AlreadySelectedException.class, () -> parser.parse(copy, new String[] { "-i", "-c" }));
    }

    @ParameterizedTest
    @CsvSource({ "a, alpha, -a", ", alpha, --alpha" })
    void testAddOptionsPreservesGroupForSharedOption(final String shortName, final String longName, final String token) throws ParseException {
        final Option shared = new Option(shortName, longName, false, "Shared");
        final OptionGroup left = new OptionGroup().addOption(shared).addOption(new Option("b", "other", false, "Left"));
        final OptionGroup right = new OptionGroup().addOption(shared).addOption(new Option("c", "other", false, "Right"));
        final DefaultParser parser = new DefaultParser();

        // Use the same groups in both registration orders so the test does not depend on their hash codes.
        for (final OptionGroup first : Arrays.asList(left, right)) {
            final OptionGroup last = first == left ? right : left;
            first.setRequired(true);
            last.setRequired(false);
            final Options source = new Options().addOptionGroup(first).addOptionGroup(last);
            final Options copy = new Options().addOptions(source);
            assertSame(last, source.getOptionGroup(shared));
            assertSame(last, copy.getOptionGroup(shared));
            assertSame(source.getOption("other"), copy.getOption("other"));

            final String allowed = first == left ? "-b" : "-c";
            final String conflicting = first == left ? "-c" : "-b";
            final CommandLine line = parser.parse(copy, new String[] { token, allowed });
            assertTrue(line.hasOption(shared));
            assertTrue(line.hasOption(allowed));
            final AlreadySelectedException conflict = assertThrows(AlreadySelectedException.class,
                    () -> parser.parse(copy, new String[] { token, conflicting }));
            assertSame(last, conflict.getOptionGroup());
            assertThrows(AlreadySelectedException.class, () -> parser.parse(copy, new String[] { token, "--other" }));
            final MissingOptionException missing = assertThrows(MissingOptionException.class, () -> parser.parse(copy, new String[] { token }));
            assertEquals(Collections.singletonList(first), missing.getMissingOptions());
        }
    }

    @Test
    void testAddOptionsPreservesLongNameSharedWithStandaloneOption() throws ParseException {
        final OptionGroup group = new OptionGroup().addOption(new Option("a", "First")).addOption(new Option("b", "mode", false, "Grouped"));
        final Option standalone = new Option("c", "mode", false, "Standalone");
        final Options source = new Options().addOptionGroup(group).addOption(standalone);
        final Options copy = new Options().addOptions(source);

        assertSame(standalone, copy.getOption("--mode"));
        final CommandLine line = new DefaultParser().parse(copy, new String[] { "-a", "--mode" });
        assertTrue(line.hasOption("a"));
        assertTrue(line.hasOption("c"));
    }

    @Test
    void testAddOptionsPreservesTargetGroupAfterLongOnlyOptionRename() {
        final Option original = new Option("old", "Original");
        final OptionGroup existing = new OptionGroup().addOption(original);
        final Options target = new Options().addOptionGroup(existing);
        final Option renamed = Option.builder().longOpt("old").get();
        final OptionGroup group = new OptionGroup().addOption(renamed);
        final Option other = Option.builder().longOpt("middle").get();
        final OptionGroup otherGroup = new OptionGroup().addOption(other);
        final Options source = new Options().addOptionGroup(group).addOptionGroup(otherGroup);
        other.setLongOpt("new");
        renamed.setLongOpt("middle");

        target.addOptions(source);

        assertSame(existing, target.getOptionGroup(original));
        assertSame(group, target.getOptionGroup(renamed));
        assertSame(otherGroup, target.getOptionGroup(other));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testAddOptionsRejectsConflictingLateGroupMember(final boolean conflictInTarget) {
        final OptionGroup first = new OptionGroup().addOption(new Option("a", "First"));
        final OptionGroup second = new OptionGroup().addOption(new Option("b", "Second"));
        final Options source = new Options().addOptionGroup(first).addOptionGroup(second);
        final Options target = new Options();
        final Option existing = new Option("f", "Original");
        if (conflictInTarget) {
            target.addOption(existing);
        } else {
            second.addOption(existing);
        }
        first.addOption(new Option("f", "Replacement"));

        assertThrows(IllegalArgumentException.class, () -> target.addOptions(source));
        assertFalse(target.hasOption("a"));
        assertFalse(target.hasOption("b"));
        assertSame(conflictInTarget ? existing : null, target.getOption("f"));
        assertTrue(target.getOptionGroups().isEmpty());
    }

    @Test
    void testAddOptionsRejectsMissingNameBeforeCopying() {
        final Option option = Option.builder().longOpt("mode").get();
        final Options source = new Options().addRequiredOption("a", "alpha", false, "First").addOption(option);
        option.setLongOpt(null);
        final Options target = new Options();

        assertThrows(IllegalArgumentException.class, () -> target.addOptions(source));

        assertTrue(target.getOptions().isEmpty());
        assertFalse(target.hasLongOption("alpha"));
        assertTrue(target.getRequiredOptions().isEmpty());
    }

    @Test
    void testAddOptionsRejectsNamelessLateGroupMemberBeforeCopying() {
        final OptionGroup group = new OptionGroup().addOption(Option.builder("a").get());
        final Options source = new Options().addOptionGroup(group);
        final Option member = Option.builder().longOpt("mode").required().get();
        group.addOption(member);
        member.setLongOpt(null);
        final Options target = new Options();

        assertThrows(IllegalArgumentException.class, () -> target.addOptions(source));

        assertTrue(member.isRequired());
        assertTrue(target.getOptions().isEmpty());
        assertTrue(target.getOptionGroups().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testAddOptionsRejectsReplacedGroupMemberBeforeCopying(final boolean replaceInGroup) {
        final OptionGroup group = new OptionGroup().addOption(new Option("f", "Original")).addOption(new Option("x", "Other"));
        group.setRequired(true);
        final Options source = new Options().addOptionGroup(group);
        final Option replacement = new Option("f", "Replacement");
        if (replaceInGroup) {
            group.addOption(replacement);
        } else {
            source.addOption(replacement);
        }
        final Options target = new Options();

        assertThrows(IllegalArgumentException.class, () -> target.addOptions(source));
        assertTrue(target.getOptions().isEmpty());
        assertTrue(target.getOptionGroups().isEmpty());
        assertTrue(target.getRequiredOptions().isEmpty());
    }

    @Test
    void testAddOptionsWithoutGroups() {
        final Option option = Option.builder("f").longOpt("file").required().get();
        final Options copy = new Options().addOptions(new Options().addOption(option));
        assertSame(option, copy.getOption("file"));
        assertEquals(Collections.singletonList("f"), copy.getRequiredOptions());
    }

    @Test
    void testDeprecated() {
        final Options options = new Options();
        options.addOption(Option.builder().option("a").get());
        options.addOption(Option.builder().option("b").deprecated().get());
        options.addOption(Option.builder().option("c")
        .deprecated(DeprecatedAttributes.builder().setForRemoval(true).setSince("2.0").setDescription("Use X.").get()).get());
        options.addOption(Option.builder().option("d").deprecated().longOpt("longD").hasArgs().get());
        // toString()
        assertTrue(options.getOption("a").toString().startsWith("[ Option a"));
        assertTrue(options.getOption("b").toString().startsWith("[ Option b"));
        assertTrue(options.getOption("c").toString().startsWith("[ Option c"));
        // toDeprecatedString()
        assertFalse(options.getOption("a").toDeprecatedString().startsWith("Option a"));
        assertEquals("Option 'b': Deprecated", options.getOption("b").toDeprecatedString());
        assertEquals("Option 'c': Deprecated for removal since 2.0: Use X.", options.getOption("c").toDeprecatedString());
        assertToStrings(options.getOption("a"));
        assertToStrings(options.getOption("b"));
        assertToStrings(options.getOption("c"));
        assertToStrings(options.getOption("d"));
    }

    @Test
    void testDuplicateLong() {
        final Options options = new Options();
        options.addOption("a", "--a", false, "toggle -a");
        options.addOption("a", "--a", false, "toggle -a*");
        assertEquals("toggle -a*", options.getOption("a").getDescription(), "last one in wins");
        assertToStrings(options.getOption("a"));
    }

    @Test
    void testDuplicateSimple() {
        final Options options = new Options();
        options.addOption("a", false, "toggle -a");
        assertToStrings(options.getOption("a"));
        options.addOption("a", true, "toggle -a*");
        assertEquals("toggle -a*", options.getOption("a").getDescription(), "last one in wins");
        assertToStrings(options.getOption("a"));
    }

    @Test
    void testFailedReplacementPreservesRequiredOption() {
        final Option original = Option.builder("x").longOpt("example").required().get();
        final Options options = new Options().addOption(original);
        final Option replacement = new Option("x", "example", false, "Replacement") {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isRequired() {
                throw new IllegalStateException();
            }
        };

        assertThrows(IllegalStateException.class, () -> options.addOption(replacement));
        assertSame(original, options.getOption("x"));
        assertSame(original, options.getOption("example"));
        assertEquals(Collections.singletonList("x"), options.getRequiredOptions());
    }

    @Test
    void testGetMatchingOpts() {
        final Options options = new Options();
        OptionBuilder.withLongOpt("version");
        options.addOption(OptionBuilder.create());
        OptionBuilder.withLongOpt("verbose");
        options.addOption(OptionBuilder.create());
        assertTrue(options.getMatchingOptions("foo").isEmpty());
        assertEquals(1, options.getMatchingOptions("version").size());
        assertEquals(2, options.getMatchingOptions("ver").size());
        assertToStrings(options.getOption("version"));
        assertToStrings(options.getOption("verbose"));
    }

    @Test
    void testGetMatchingOptsEmptyName() throws Exception {
        final Options options = new Options();
        options.addOption(Option.builder("c").longOpt("config-file").hasArg().get());
        assertTrue(options.getMatchingOptions(null).isEmpty());
        assertTrue(options.getMatchingOptions("").isEmpty());
        assertTrue(options.getMatchingOptions("-").isEmpty());
        assertTrue(options.getMatchingOptions("--").isEmpty());
        // "--=value" names no option, so it must not bind a value to config-file
        for (final CommandLineParser parser : new CommandLineParser[] { new DefaultParser(), new PosixParser() }) {
            assertThrows(UnrecognizedOptionException.class, () -> parser.parse(options, new String[] { "--=/etc/shadow" }));
        }
    }

    @Test
    void testGetOptionsGroups() {
        final Options options = new Options();

        final OptionGroup optionGroup1 = new OptionGroup();
        optionGroup1.addOption(OptionBuilder.create('a'));
        optionGroup1.addOption(OptionBuilder.create('b'));

        final OptionGroup optionGroup2 = new OptionGroup();
        optionGroup2.addOption(OptionBuilder.create('x'));
        optionGroup2.addOption(OptionBuilder.create('y'));

        options.addOptionGroup(optionGroup1);
        options.addOptionGroup(optionGroup2);

        assertNotNull(options.getOptionGroups());
        assertEquals(2, options.getOptionGroups().size());
    }

    @Test
    void testHelpOptions() {
        OptionBuilder.withLongOpt("long-only1");
        final Option longOnly1 = OptionBuilder.create();
        OptionBuilder.withLongOpt("long-only2");
        final Option longOnly2 = OptionBuilder.create();
        final Option shortOnly1 = OptionBuilder.create("1");
        final Option shortOnly2 = OptionBuilder.create("2");
        OptionBuilder.withLongOpt("bothA");
        final Option bothA = OptionBuilder.create("a");
        OptionBuilder.withLongOpt("bothB");
        final Option bothB = OptionBuilder.create("b");

        final Options options = new Options();
        options.addOption(longOnly1);
        options.addOption(longOnly2);
        options.addOption(shortOnly1);
        options.addOption(shortOnly2);
        options.addOption(bothA);
        options.addOption(bothB);

        final Collection<Option> allOptions = new ArrayList<>();
        allOptions.add(longOnly1);
        allOptions.add(longOnly2);
        allOptions.add(shortOnly1);
        allOptions.add(shortOnly2);
        allOptions.add(bothA);
        allOptions.add(bothB);

        final Collection<Option> helpOptions = options.helpOptions();

        assertTrue(helpOptions.containsAll(allOptions), "Everything in all should be in help");
        assertTrue(allOptions.containsAll(helpOptions), "Everything in help should be in all");
    }

    @Test
    void testLong() {
        final Options options = new Options();
        options.addOption("a", "--a", false, "toggle -a");
        options.addOption("b", "--b", true, "set -b");
        assertTrue(options.hasOption("a"));
        assertTrue(options.hasOption("b"));
    }

    @Test
    void testMissingOptionException() throws ParseException {
        final Options options = new Options();
        OptionBuilder.isRequired();
        options.addOption(OptionBuilder.create("f"));
        final MissingOptionException e = assertThrows(MissingOptionException.class, () -> new PosixParser().parse(options, new String[0]));
        assertEquals("Missing required option: f", e.getMessage());
    }

    @Test
    void testMissingOptionsException() throws ParseException {
        final Options options = new Options();
        OptionBuilder.isRequired();
        options.addOption(OptionBuilder.create("f"));
        OptionBuilder.isRequired();
        options.addOption(OptionBuilder.create("x"));
        final MissingOptionException e = assertThrows(MissingOptionException.class, () -> new PosixParser().parse(options, new String[0]));
        assertEquals("Missing required options: f, x", e.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
        "i, false, true", "import, false, true", "-import, false, true", "--import, false, true",
        "x, true, false", "-x, true, false", "--x, true, false", "export, false, true",
        "abc, true, false", "same, true, true", "missing, false, false", "'', false, false", ", false, false"
    })
    void testOptionMembership(final String name, final boolean shortName, final boolean longName) {
        final Options options = new Options()
                .addOption(Option.builder().longOpt("i").get())
                .addOption(Option.builder().longOpt("import").get())
                .addOption(Option.builder("x").longOpt("export").get())
                .addOption(Option.builder("abc").get())
                .addOption(Option.builder("same").longOpt("same").get());
        assertEquals(shortName, options.hasShortOption(name));
        assertEquals(longName, options.hasLongOption(name));
        assertEquals(shortName || longName, options.hasOption(name));
    }

    @Test
    void testReplaceLongOnlyOptionKeepsOtherRegistration() {
        final Option option = Option.builder().longOpt("out").get();
        final Options options = new Options().addOption(option);
        option.setLongOpt("output");
        options.addOption(option);
        options.addOption("out", "Short only");

        assertTrue(options.hasShortOption("out"));
        assertFalse(options.hasLongOption("out"));
        assertTrue(options.hasLongOption("output"));
        assertSame(option, options.getOption("output"));
    }

    @Test
    void testReplaceOptionDropsLongName() {
        final Option replacement = new Option("o", "Short only");
        final Options options = new Options().addOption("o", "out", false, "Original").addOption(replacement);

        assertSame(replacement, options.getOption("o"));
        assertFalse(options.hasOption("out"));
        assertNull(options.getOption("--out"));
        assertTrue(options.getMatchingOptions("--ou").isEmpty());
    }

    @Test
    void testReplaceOptionKeepsLongNameOfAnotherOption() {
        final Option other = new Option("x", "out", false, "Other");
        final Options options = new Options().addOption("o", "out", false, "Original").addOption(other).addOption("o", "output", true, "Replacement");

        assertSame(other, options.getOption("--out"));
        assertEquals("o", options.getOption("--output").getKey());
    }

    @Test
    void testReplaceOptionKeepsLongNameOrder() {
        final Option replacement = new Option("o", "output", true, "Replacement");
        final Options options = new Options().addOption("o", "output", false, "Original").addOption("x", "outside", false, "Other").addOption(replacement);

        assertSame(replacement, options.getOption("--output"));
        assertEquals(Arrays.asList("output", "outside"), options.getMatchingOptions("--ou"));
    }

    @Test
    void testReplaceOptionRemovesObsoleteLongName() throws ParseException {
        final Option replacement = new Option("o", "output", true, "Replacement");
        final Options options = new Options().addOption("o", "out", false, "Original").addOption(replacement);

        assertSame(replacement, options.getOption("o"));
        assertSame(replacement, options.getOption("--output"));
        assertFalse(options.hasLongOption("--out"));
        assertEquals(Collections.singletonList("output"), options.getMatchingOptions("--ou"));
        final DefaultParser parser = new DefaultParser();
        assertEquals("data", parser.parse(options, new String[] { "--ou", "data" }).getOptionValue("o"));
        assertEquals("data", parser.parse(options, new String[] { "--out", "data" }).getOptionValue("o"));
        final DefaultParser exact = DefaultParser.builder().setAllowPartialMatching(false).get();
        assertThrows(UnrecognizedOptionException.class, () -> exact.parse(options, new String[] { "--out", "data" }));
    }

    @ParameterizedTest
    @CsvSource({ "a, along", "a,", ", along" })
    void testReplaceRequiredOptionWithOptional(final String shortName, final String longName) {
        final Options options = new Options();
        options.addRequiredOption(shortName, longName, false, "Required");
        options.addRequiredOption("b", null, false, "Still required");
        final Option replacement = new Option(shortName, longName, false, "Optional");
        options.addOption(replacement);
        assertSame(replacement, options.getOption(replacement.getKey()));
        assertEquals(Collections.singletonList("b"), options.getRequiredOptions());
    }

    @Test
    void testReregisterOptionAfterLongNameChange() {
        final Option option = new Option("o", "out", false, "Output");
        final Options options = new Options().addOption(option);
        option.setLongOpt("output");
        options.addOption(option);

        assertFalse(options.hasLongOption("out"));
        assertSame(option, options.getOption("output"));

        option.setLongOpt(null);
        options.addOption(option);
        assertFalse(options.hasLongOption("output"));
        assertSame(option, options.getOption("o"));
    }

    @Test
    void testReregisterOptionGroupAfterRequiredChange() throws ParseException {
        final OptionGroup group = new OptionGroup().addOption(new Option("a", "First")).addOption(new Option("b", "Second"));
        group.setRequired(true);
        final OptionGroup other = new OptionGroup().addOption(new Option("x", "Other"));
        other.setRequired(true);
        final Options options = new Options().addOptionGroup(group).addOptionGroup(other);
        final DefaultParser parser = new DefaultParser();

        group.setRequired(false);
        options.addOptionGroup(group);
        assertEquals(Collections.singletonList(other), options.getRequiredOptions());
        assertFalse(parser.parse(options, new String[] { "-x" }).hasOption(group));
        assertThrows(AlreadySelectedException.class, () -> parser.parse(options, new String[] { "-x", "-a", "-b" }));

        group.setRequired(true);
        options.addOptionGroup(group);
        assertEquals(Arrays.asList(other, group), options.getRequiredOptions());
        assertThrows(MissingOptionException.class, () -> parser.parse(options, new String[] { "-x" }));
        assertTrue(parser.parse(options, new String[] { "-x", "-b" }).hasOption(group));
    }

    @Test
    void testReregisterRequiredGroupKeepsOrderAndAddsNewMembers() {
        final OptionGroup group = new OptionGroup().addOption(new Option("a", "First"));
        group.setRequired(true);
        final Options options = new Options().addOptionGroup(group).addRequiredOption("x", null, false, "Other");
        final Option added = Option.builder("b").required().get();
        group.addOption(added);
        options.addOptionGroup(group);

        assertEquals(Arrays.asList(group, "x"), options.getRequiredOptions());
        assertSame(added, options.getOption("b"));
        assertSame(group, options.getOptionGroup(added));
        assertFalse(added.isRequired());
    }

    @ParameterizedTest
    @CsvSource({ "a, along", "a,", ", along" })
    void testRequiredOptionInGroupShouldNotBeInRequiredList(final String shortName, final String longName) {
        final Option option = new Option(shortName, longName, false, "Option A");
        final String key = option.getKey();
        option.setRequired(true);
        final Options options = new Options();
        options.addOption(option);
        assertTrue(options.getRequiredOptions().contains(key));
        final OptionGroup optionGroup = new OptionGroup();
        optionGroup.addOption(option);
        options.addOptionGroup(optionGroup);
        assertSame(option, options.getOption(key));
        assertSame(optionGroup, options.getOptionGroup(option));
        assertFalse(options.getOption(key).isRequired());
        assertFalse(options.getRequiredOptions().contains(key), "Option in group shouldn't be in required options list.");
    }

    @Test
    void testSimple() {
        final Options options = new Options();
        options.addOption("a", false, "toggle -a");
        options.addOption("b", true, "toggle -b");
        assertTrue(options.hasOption("a"));
        assertTrue(options.hasOption("b"));
    }

    @Test
    void testToString() {
        final Options options = new Options();
        options.addOption("f", "foo", true, "Foo");
        options.addOption("b", "bar", false, "Bar");
        final String s = options.toString();
        assertNotNull(s, "null string returned");
        assertTrue(s.toLowerCase().contains("foo"), "foo option missing");
        assertTrue(s.toLowerCase().contains("bar"), "bar option missing");
    }
}
