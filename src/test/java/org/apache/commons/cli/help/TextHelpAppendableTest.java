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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.stream.Stream;

import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests {@link TextHelpAppendable}.
 */
final class TextHelpAppendableTest {

    private static final String GRINNING_FACE = new String(Character.toChars(0x1F600));

    private static Stream<Arguments> appendListParameters() {
        final int width = TextHelpAppendable.DEFAULT_WIDTH;
        return Stream.of(
                Arguments.of(false, width, "a\nb", Arrays.asList("  * a", "        b")),
                Arguments.of(true, width, "a\nb", Arrays.asList("  1. a", "        b")),
                Arguments.of(false, width, "ab\ncd", Arrays.asList("  * ab", "        cd")),
                Arguments.of(false, width, "a\r\nb", Arrays.asList("  * a", "        b")),
                Arguments.of(true, width, "a\nlongword", Arrays.asList("  1. a", "        longword")),
                Arguments.of(false, 8, "ab\ncd", Arrays.asList("  * ab", "        c", "        d")),
                Arguments.of(false, 8, "a\n" + GRINNING_FACE + "b", Arrays.asList("  * a", "        " + GRINNING_FACE, "        b")),
                Arguments.of(false, 10, "abc def xy", Arrays.asList("  * abc def", "        xy")),
                Arguments.of(false, 10, "a\nabc def", Arrays.asList("  * a", "        abc", "        def")));
    }

    private StringBuilder sb;
    private TextHelpAppendable underTest;

    @BeforeEach
    void setUp() {
        sb = new StringBuilder();
        underTest = new TextHelpAppendable(sb);
    }

    @Test
    void testAdjustTableFormat() {
        // test width smaller than header
        // @formatter:off
        final TableDefinition tableDefinition = TableDefinition.from("Testing",
                Collections.singletonList(TextStyle.builder().setMaxWidth(3).get()),
                Collections.singletonList("header"),
                // "data" shorter than "header"
                Collections.singletonList(Collections.singletonList("data"))
        );
        // @formatter:on
        final TableDefinition actual = underTest.adjustTableFormat(tableDefinition);
        assertEquals("header".length(), actual.columnTextStyles().get(0).getMaxWidth());
        assertEquals("header".length(), actual.columnTextStyles().get(0).getMinWidth());
    }

    @Test
    void testAdjustTableFormatMinimumWidthsWhenShrinking() {
        underTest.setMaxWidth(2);
        final TextStyle minimum = TextStyle.builder().setMinWidth(3).get();
        final TableDefinition table = TableDefinition.from(null, Arrays.asList(TextStyle.DEFAULT, TextStyle.DEFAULT, minimum, TextStyle.DEFAULT),
                Arrays.asList("", "", "", "Value"), Collections.singletonList(Arrays.asList("", "*", "text", "longer value")));
        final List<TextStyle> styles = underTest.adjustTableFormat(table).columnTextStyles();
        assertEquals(0, styles.get(0).getMaxWidth(), "An empty column needs no space");
        assertEquals(1, styles.get(1).getMaxWidth(), "A populated column needs space for text");
        assertEquals(3, styles.get(2).getMaxWidth(), "Preserve the configured minimum");
        assertEquals(5, styles.get(3).getMaxWidth(), "Preserve the header width");
    }

    @Test
    void testAppend() throws IOException {
        final char c = (char) 0x1F44D;
        underTest.append(c);
        assertEquals(1, sb.length());
        assertEquals(String.valueOf(c), sb.toString());

        sb.setLength(0);
        underTest.append("Hello");
        assertEquals("Hello", sb.toString());
    }

    @Test
    void testAppendHeader() throws IOException {
        final String[] expected = { " Hello World", " ===========", "" };

        sb.setLength(0);
        underTest.appendHeader(1, "Hello World");
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(Arrays.asList(expected), actual, "header 1 failed");

        sb.setLength(0);
        underTest.appendHeader(2, "Hello World");
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        expected[1] = " %%%%%%%%%%%";
        assertEquals(Arrays.asList(expected), actual, "header 2 failed");

        sb.setLength(0);
        underTest.appendHeader(3, "Hello World");
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        expected[1] = " +++++++++++";
        assertEquals(Arrays.asList(expected), actual, "header 3 failed");

        sb.setLength(0);
        underTest.appendHeader(4, "Hello World");
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        expected[1] = " ___________";
        assertEquals(Arrays.asList(expected), actual, "header 4 failed");

        sb.setLength(0);
        underTest.appendHeader(5, "Hello World");
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(Arrays.asList(expected), actual, "header 5 failed");

        sb.setLength(0);
        assertThrows(IllegalArgumentException.class, () -> underTest.appendHeader(0, "Hello World"));

        sb.setLength(0);
        underTest.appendHeader(5, "");
        assertEquals(0, sb.length(), "empty string test failed");

        sb.setLength(0);
        underTest.appendHeader(5, null);
        assertEquals(0, sb.length(), "null test failed");
    }

    @Test
    void testAppendList() throws IOException {
        final List<String> expected = new ArrayList<>();
        final String[] entries = { "one", "two", "three" };
        for (int i = 0; i < entries.length; i++) {
            expected.add(String.format("  %s. %s", i + 1, entries[i]));
        }
        expected.add("");

        sb.setLength(0);
        underTest.appendList(true, Arrays.asList(entries));
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "ordered list failed");

        sb.setLength(0);
        expected.clear();
        for (final String entry : entries) {
            expected.add(String.format("  * %s", entry));
        }
        expected.add("");
        underTest.appendList(false, Arrays.asList(entries));
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "unordered list failed");

        sb.setLength(0);
        expected.clear();
        underTest.appendList(false, Collections.emptyList());
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "empty list failed");

        sb.setLength(0);
        expected.clear();
        underTest.appendList(false, null);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "null list failed");
    }

    @Test
    void testAppendListAtIndentWidth() {
        underTest.setMaxWidth(TextHelpAppendable.DEFAULT_LIST_INDENT);
        assertThrows(IllegalArgumentException.class, () -> underTest.appendList(false, Collections.singletonList("a\nb")));
    }

    @Test
    void testAppendListWithMixedEntries() throws IOException {
        underTest.appendList(true, Arrays.asList("first", "a\nb", "last"));
        assertEquals(String.join(System.lineSeparator(), "  1. first", "  2. a", "        b", "  3. last", "", ""), sb.toString());
    }

    @ParameterizedTest
    @MethodSource("appendListParameters")
    void testAppendListWrapping(final boolean ordered, final int width, final String entry, final List<String> expected) throws IOException {
        underTest.setMaxWidth(width);
        underTest.appendList(ordered, Collections.singletonList(entry));
        final String newline = System.lineSeparator();
        assertEquals(String.join(newline, expected) + newline + newline, sb.toString());
    }

    @Test
    void testAppendParagraph() throws IOException {
        final String[] expected = { " Hello World", "" };

        sb.setLength(0);
        underTest.appendParagraph("Hello World");
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(Arrays.asList(expected), actual);

        sb.setLength(0);
        underTest.appendParagraph("");
        assertEquals(0, sb.length(), "empty string test failed");

        sb.setLength(0);
        underTest.appendParagraph(null);
        assertEquals(0, sb.length(), "null test failed");
    }

    @Test
    void testAppendParagraphFormat() throws IOException {
        final String[] expected = { " Hello Joe World 309", "" };

        sb.setLength(0);
        underTest.appendParagraphFormat("Hello %s World %,d", "Joe", 309);
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(Arrays.asList(expected), actual);

        sb.setLength(0);
        underTest.appendParagraphFormat("");
        assertEquals(0, sb.length(), "empty string test failed");
    }

    @Test
    void testAppendTable() throws IOException {
        final TextStyle.Builder styleBuilder = TextStyle.builder();
        final List<TextStyle> styles = new ArrayList<>();
        styles.add(styleBuilder.setIndent(2).get());
        styles.add(styleBuilder.setIndent(0).setLeftPad(5).setAlignment(TextStyle.Alignment.RIGHT).get());
        final String[] headers = { "fox", "time" };
        // @formatter:off
        final List<List<String>> rows = Arrays.asList(
                Arrays.asList("The quick brown fox jumps over the lazy dog",
                        "Now is the time for all good people to come to the aid of their country"),
                Arrays.asList("Léimeann an sionnach donn gasta thar an madra leisciúil",
                        "Anois an t-am do na daoine maithe go léir teacht i gcabhair ar a dtír")
        );
        // @formatter:on

        List<String> expected = new ArrayList<>();
        expected.add(" Common Phrases");
        expected.add("");
        expected.add("               fox                                       time                   ");
        expected.add(" The quick brown fox jumps over           Now is the time for all good people to");
        expected.add("   the lazy dog                                 come to the aid of their country");
        expected.add(" Léimeann an sionnach donn gasta       Anois an t-am do na daoine maithe go léir");
        expected.add("   thar an madra leisciúil                           teacht i gcabhair ar a dtír");
        expected.add("");

        TableDefinition table = TableDefinition.from("Common Phrases", styles, Arrays.asList(headers), rows);
        sb.setLength(0);
        underTest.setMaxWidth(80);
        underTest.appendTable(table);
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "full table failed");

        table = TableDefinition.from(null, styles, Arrays.asList(headers), rows);
        expected.remove(1);
        expected.remove(0);
        sb.setLength(0);
        underTest.appendTable(table);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);

        table = TableDefinition.from(null, styles, Arrays.asList(headers), Collections.emptyList());
        expected = new ArrayList<>();
        expected.add(" fox     time");
        expected.add("");
        sb.setLength(0);
        underTest.appendTable(table);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "no rows test failed");
    }

    @Test
    void testAppendTableNull() throws IOException {
        sb.append("Existing output");
        underTest.appendTable(null);
        assertEquals("Existing output", sb.toString());
    }

    @Test
    void testAppendTableWithBlankHeaderAndNarrowColumn() throws IOException {
        underTest.setMaxWidth(12);
        final TableDefinition table = TableDefinition.from(null, Arrays.asList(TextStyle.DEFAULT, TextStyle.DEFAULT), Arrays.asList("", "Value"),
                Collections.singletonList(Arrays.asList("*", "a reasonably long value")));
        underTest.appendTable(table);
        assertEquals(String.join(System.lineSeparator(), "     Value   ", " *a          ", "  reasonably ", "  long value ", "", ""), sb.toString());
    }

    @ParameterizedTest
    @CsvSource({ "true, 4, 3", "false, 3, 4" })
    void testAppendTableWithIndentAtLeastAsWideAsColumn(final boolean scalable, final int width, final int indent) throws IOException {
        underTest.setLeftPad(0);
        underTest.setMaxWidth(width);
        final TextStyle style = TextStyle.builder().setScalable(scalable).setIndent(indent).get();
        final TableDefinition table = TableDefinition.from(null, Arrays.asList(style, TextStyle.DEFAULT), Arrays.asList("", "H"),
                Collections.singletonList(Arrays.asList("a\nb", "x")));
        underTest.appendTable(table);
        assertEquals(String.join(System.lineSeparator(), "   H", "a  x", "  b ", "", ""), sb.toString());
        assertEquals(indent, style.getIndent());
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2 })
    void testAppendTableWithNoSpaceAfterFixedColumn(final int width) throws IOException {
        underTest.setMaxWidth(width);
        final TextStyle fixed = TextStyle.builder().setScalable(false).get();
        final TextStyle indented = TextStyle.builder().setIndent(2).get();
        final TableDefinition table = TableDefinition.from(null, Arrays.asList(fixed, indented), Arrays.asList("Id", ""),
                Arrays.asList(Arrays.asList("1", ""), Arrays.asList("2", "abc")));
        underTest.appendTable(table);
        assertEquals(String.join(System.lineSeparator(), " Id ", " 1  ", " 2 a", "   b", "   c", "", ""), sb.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "H" })
    void testAppendTableWithSingleCharacterColumn(final String header) throws IOException {
        underTest.setLeftPad(0);
        underTest.setMaxWidth(1);
        final TextStyle style = TextStyle.builder().setMaxWidth(3).setIndent(1).get();
        final TableDefinition table = TableDefinition.from(null, Collections.singletonList(style), Collections.singletonList(header),
                Collections.singletonList(Collections.singletonList("abc")));
        underTest.appendTable(table);
        assertEquals(String.join(System.lineSeparator(), header.isEmpty() ? " " : header, "a", "b", "c", "", ""), sb.toString());
    }

    @Test
    void testAppendTitle() throws IOException {
        final String[] expected = { " Hello World", " ###########", "" };

        sb.setLength(0);
        underTest.appendTitle("Hello World");
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(Arrays.asList(expected), actual);

        sb.setLength(0);
        underTest.appendTitle("");
        assertEquals(0, sb.length(), "empty string test failed");

        sb.setLength(0);
        underTest.appendTitle(null);
        assertEquals(0, sb.length(), "null test failed");

    }

    @Test
    void testGetStyleBuilder() {
        final TextStyle.Builder builder = underTest.getTextStyleBuilder();
        assertEquals(TextHelpAppendable.DEFAULT_INDENT, builder.getIndent(), "Default indent value was changed, some tests may fail");
        assertEquals(TextHelpAppendable.DEFAULT_LEFT_PAD, builder.getLeftPad(), "Default left pad value was changed, some tests may fail");
        assertEquals(TextHelpAppendable.DEFAULT_WIDTH, builder.getMaxWidth(), "Default width value was changed, some tests may fail");
    }

    @ParameterizedTest
    @CsvSource({ "0, 1", "1, 2", "2, 3", "3, 3" })
    void testIndexOfWrapAtWidthOne(final int start, final int expected) {
        assertEquals(expected, TextHelpAppendable.indexOfWrap("abc", 1, start));
    }

    @ParameterizedTest
    @CsvSource({ "3, 0, 2", "4, 0, 2", "5, 0, 4", "3, 1, 2", "1, 2, 4", "2, 2, 4" })
    void testIndexOfWrapPreservesSurrogatePairs(final int width, final int start, final int expected) {
        final CharSequence text = new StringBuilder("ab").append(GRINNING_FACE).append("cd");
        assertEquals(expected, TextHelpAppendable.indexOfWrap(text, width, start));
    }

    @ParameterizedTest
    @ValueSource(chars = { '\r', '\u000e', '\u2028', '\u2029' })
    void testIndexOfWrapRecognizesExplicitBreaksWhenTextFits(final char separator) {
        final String text = "a" + separator + "b";
        assertEquals(1, TextHelpAppendable.indexOfWrap(text, TextHelpAppendable.DEFAULT_WIDTH, 0));
    }

    @Test
    void testindexOfWrapPos() {
        final String testString = "The quick brown fox jumps over\tthe lazy dog";

        assertEquals(9, TextHelpAppendable.indexOfWrap(testString, 10, 0), "did not find end of word");
        assertEquals(9, TextHelpAppendable.indexOfWrap(testString, 14, 0), "did not backup to end of word");
        assertEquals(15, TextHelpAppendable.indexOfWrap(testString, 15, 0), "did not find word at 15");
        assertEquals(15, TextHelpAppendable.indexOfWrap(testString, 16, 0));
        assertEquals(30, TextHelpAppendable.indexOfWrap(testString, 15, 20), "did not find break character");
        assertEquals(30, TextHelpAppendable.indexOfWrap(testString, 150, 0), "did not handle text shorter than width");

        assertThrows(IllegalArgumentException.class, () -> TextHelpAppendable.indexOfWrap("", 0, 0));
        assertEquals(3, TextHelpAppendable.indexOfWrap("Hello", 4, 0));

        // startPos + width must not overflow when width is TextStyle.UNSET_MAX_WIDTH
        assertEquals(30, TextHelpAppendable.indexOfWrap(testString, TextStyle.UNSET_MAX_WIDTH, 0), "did not find break character with unbounded width");
        assertEquals(testString.length(), TextHelpAppendable.indexOfWrap(testString, TextStyle.UNSET_MAX_WIDTH, 31), "overflow produced a negative wrap index");
    }

    @ParameterizedTest
    @MethodSource("org.apache.commons.cli.help.UtilTest#charArgs")
    void testindexOfWrapPosWithWhitespace(final Character c, final boolean isWhitespace) {
        final String text = String.format("Hello%cWorld", c);
        assertEquals(isWhitespace ? 5 : 6, TextHelpAppendable.indexOfWrap(text, 7, 0));
    }

    @Test
    void testMakeColumnQueue() {
        final String text = "The quick brown fox jumps over the lazy dog";
        final TextStyle.Builder styleBuilder = TextStyle.builder().setMaxWidth(10).setIndent(0).setLeftPad(0);

        Queue<String> expected = new LinkedList<>();
        expected.add("The quick ");
        expected.add("brown fox ");
        expected.add("jumps over");
        expected.add("the lazy  ");
        expected.add("dog       ");

        Queue<String> result = underTest.makeColumnQueue(text, styleBuilder.get());
        assertEquals(expected, result, "left aligned failed");

        expected.clear();
        expected.add(" The quick");
        expected.add(" brown fox");
        expected.add("jumps over");
        expected.add("  the lazy");
        expected.add("       dog");
        styleBuilder.setAlignment(TextStyle.Alignment.RIGHT);

        result = underTest.makeColumnQueue(text, styleBuilder.get());
        assertEquals(expected, result, "right aligned failed");

        expected.clear();
        expected.add("The quick ");
        expected.add("brown fox ");
        expected.add("jumps over");
        expected.add(" the lazy ");
        expected.add("   dog    ");
        styleBuilder.setAlignment(TextStyle.Alignment.CENTER);

        result = underTest.makeColumnQueue(text, styleBuilder.get());
        assertEquals(expected, result, "center aligned failed");

        expected = new LinkedList<>();
        expected.add("      The quick");
        expected.add("          brown");
        expected.add("            fox");
        expected.add("          jumps");
        expected.add("       over the");
        expected.add("       lazy dog");
        styleBuilder.setAlignment(TextStyle.Alignment.RIGHT).setLeftPad(5).setIndent(2);

        result = underTest.makeColumnQueue(text, styleBuilder.get());
        assertEquals(expected, result, "right aligned failed");
    }

    @ParameterizedTest
    @CsvSource({ "1, 0, 'a', 'b', 'c'", "2, 1, 'a ', ' b', ' c'" })
    void testMakeColumnQueueWithEffectiveWidthOne(final int width, final int indent, final String first, final String second, final String third) {
        final TextStyle style = TextStyle.builder().setMaxWidth(width).setIndent(indent).get();
        assertEquals(Arrays.asList(first, second, third), new ArrayList<>(underTest.makeColumnQueue("abc", style)));
    }

    @ParameterizedTest
    @ValueSource(chars = { '\u000e', '\u2028', '\u2029' })
    void testMakeColumnQueueWithMultipleTrailingLineBreaks(final char separator) {
        final String text = "Header\t" + separator;
        final TextStyle.Builder styleBuilder = TextStyle.builder().setMaxWidth(10).setIndent(0).setLeftPad(0);

        final Queue<String> expected = new LinkedList<>();
        expected.add("Header    ");
        expected.add("          ");

        final Queue<String> result = underTest.makeColumnQueue(text, styleBuilder.get());
        assertEquals(expected, result, "left aligned failed");
    }

    @Test
    void testPrintWrapped() throws IOException {
        String text = "The quick brown fox jumps over the lazy dog";
        final TextStyle.Builder styleBuilder = TextStyle.builder().setMaxWidth(10).setIndent(0).setLeftPad(0);

        final List<String> expected = new ArrayList<>();
        expected.add("The quick");
        expected.add("brown fox");
        expected.add("jumps over");
        expected.add("the lazy");
        expected.add("dog");
        underTest.printWrapped(text, styleBuilder.get());
        List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "left aligned failed");

        sb.setLength(0);
        expected.clear();
        expected.add(" The quick");
        expected.add(" brown fox");
        expected.add("jumps over");
        expected.add("  the lazy");
        expected.add("       dog");
        styleBuilder.setAlignment(TextStyle.Alignment.RIGHT);

        underTest.printWrapped(text, styleBuilder.get());
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "right aligned failed");

        sb.setLength(0);
        expected.clear();
        expected.add("The quick");
        expected.add("brown fox");
        expected.add("jumps over");
        expected.add(" the lazy");
        expected.add("   dog");
        styleBuilder.setAlignment(TextStyle.Alignment.CENTER);

        underTest.printWrapped(text, styleBuilder.get());
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "center aligned failed");

        sb.setLength(0);
        expected.clear();
        expected.add(" The quick brown fox jumps over the lazy dog");

        assertEquals(1, underTest.getLeftPad(), "unexpected page left pad");
        assertEquals(3, underTest.getIndent(), "unexpected page indent");
        assertEquals(74, underTest.getMaxWidth(), "unexpected page width");
        underTest.printWrapped(text);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "default format aligned failed");

        sb.setLength(0);
        text += ".\nNow is the time for all good people to come to the aid of their country.";
        expected.clear();
        expected.add(" The quick brown fox jumps over the lazy dog.");
        expected.add("    Now is the time for all good people to come to the aid of their");
        expected.add("    country.");
        underTest.printWrapped(text);
        actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual, "default format aligned failed");
    }

    @ParameterizedTest
    @CsvSource({ "LEFT, 'ab', '   '", "RIGHT, '  ab', '   '", "CENTER, ' ab', ' '" })
    void testPrintWrappedPreservesAlignmentForSurrogatePair(final TextStyle.Alignment alignment, final String first, final String pad) throws IOException {
        final TextStyle style = TextStyle.builder().setMaxWidth(4).setIndent(3).setAlignment(alignment).get();
        underTest.printWrapped("ab" + GRINNING_FACE + "cd", style);
        assertEquals(String.join(System.lineSeparator(), first, pad + GRINNING_FACE, pad + "c", pad + "d", ""), sb.toString());
    }

    @Test
    void testPrintWrappedPreservesSurrogatePairs() throws IOException {
        underTest.setLeftPad(0);
        underTest.setMaxWidth(4);
        underTest.setIndent(0);
        underTest.printWrapped("ab" + GRINNING_FACE + "cd");
        assertTrue(StandardCharsets.UTF_8.newEncoder().canEncode(sb));
        assertEquals(String.join(System.lineSeparator(), "ab", GRINNING_FACE + "cd", ""), sb.toString());
    }

    @ParameterizedTest
    @ValueSource(ints = { Character.MIN_SUPPLEMENTARY_CODE_POINT, 0x1F600, Character.MAX_CODE_POINT })
    void testPrintWrappedPreservesSurrogatePairsAtWidthOne(final int codePoint) throws IOException {
        final String character = new String(Character.toChars(codePoint));
        underTest.setLeftPad(0);
        underTest.setMaxWidth(1);
        underTest.setIndent(0);
        underTest.printWrapped(character + character + "x");
        assertEquals(String.join(System.lineSeparator(), character, character, "x", ""), sb.toString());
    }

    @ParameterizedTest
    @CsvSource({ "1, 0", "2, 1" })
    void testPrintWrappedWithEffectiveWidthOne(final int width, final int indent) throws IOException {
        underTest.setLeftPad(0);
        underTest.setMaxWidth(width);
        underTest.setIndent(indent);
        underTest.printWrapped("abc");
        final String pad = indent == 0 ? "" : " ";
        assertEquals(String.join(System.lineSeparator(), "a", pad + "b", pad + "c", ""), sb.toString());
    }

    @ParameterizedTest
    @CsvSource({ "0, 0", "-1, 0", "2, 2", "2, 3" })
    void testPrintWrappedWithInvalidWidth(final int width, final int indent) {
        underTest.setMaxWidth(width);
        underTest.setIndent(indent);
        assertThrows(IllegalArgumentException.class, () -> underTest.printWrapped("abc"));
    }

    @Test
    void testPrintWrappedWithUnicodeSeparators() throws IOException {
        underTest.setLeftPad(0);
        underTest.setIndent(2);
        underTest.printWrapped("a\u2028b\u2029c");
        assertEquals(String.join(System.lineSeparator(), "a", "  b", "  c", ""), sb.toString());
    }

    @Test
    void testResize() {
        TextStyle.Builder tsBuilder = TextStyle.builder().setIndent(2).setMaxWidth(3);
        underTest.resize(tsBuilder, 0.5);
        assertEquals(0, tsBuilder.getIndent());

        tsBuilder = TextStyle.builder().setIndent(4).setMaxWidth(6);
        underTest.resize(tsBuilder, 0.5);
        assertEquals(1, tsBuilder.getIndent());
    }

    @Test
    void testResizeTableFormat() {
        underTest.setMaxWidth(150);
        final TableDefinition tableDefinition = TableDefinition.from("Caption",
                Collections.singletonList(TextStyle.builder().setMinWidth(20).setMaxWidth(100).get()), Collections.singletonList("header"),
                Collections.singletonList(Collections.singletonList("one")));
        final TableDefinition result = underTest.adjustTableFormat(tableDefinition);
        assertEquals(20, result.columnTextStyles().get(0).getMinWidth(), "Minimum width should not be reset");
        assertEquals(100, result.columnTextStyles().get(0).getMaxWidth(), "Maximum width should not be reset");
    }

    @Test
    void testSetIndent() {
        assertEquals(TextHelpAppendable.DEFAULT_INDENT, underTest.getIndent(), "Default indent value was changed, some tests may fail");
        underTest.setIndent(TextHelpAppendable.DEFAULT_INDENT + 2);
        assertEquals(underTest.getIndent(), TextHelpAppendable.DEFAULT_INDENT + 2);
    }

    @Test
    void testWriteColumnQueues() throws IOException {
        final List<Queue<String>> queues = new ArrayList<>();

        Queue<String> queue = new LinkedList<>();
        queue.add("The quick ");
        queue.add("brown fox ");
        queue.add("jumps over");
        queue.add("the lazy  ");
        queue.add("dog       ");

        queues.add(queue);

        queue = new LinkedList<>();
        queue.add("     Now is the");
        queue.add("     time for  ");
        queue.add("     all good  ");
        queue.add("     people to ");
        queue.add("     come to   ");
        queue.add("     the aid of");
        queue.add("     their     ");
        queue.add("     country   ");

        queues.add(queue);

        final TextStyle.Builder styleBuilder = TextStyle.builder().setMaxWidth(10).setIndent(0).setLeftPad(0);

        final List<TextStyle> columns = new ArrayList<>();
        columns.add(styleBuilder.get());
        columns.add(styleBuilder.setLeftPad(5).get());

        final List<String> expected = new ArrayList<>();
        expected.add(" The quick      Now is the");
        expected.add(" brown fox      time for  ");
        expected.add(" jumps over     all good  ");
        expected.add(" the lazy       people to ");
        expected.add(" dog            come to   ");
        expected.add("                the aid of");
        expected.add("                their     ");
        expected.add("                country   ");

        sb.setLength(0);
        underTest.writeColumnQueues(queues, columns);
        final List<String> actual = IOUtils.readLines(new StringReader(sb.toString()));
        assertEquals(expected, actual);
    }
}
