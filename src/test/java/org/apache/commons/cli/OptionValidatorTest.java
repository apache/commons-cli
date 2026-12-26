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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class OptionValidatorTest {

    /*
     * Exemplars of various types of characters
     */

    private static final String LETTERS = "a\u00D1"; // a and Ñ

    // '\u0660' through '\u0669', Arabic-Indic digits, '\u06F0' through '\u06F9',
    // Extended Arabic-Indic digits
    // '\u0966' through '\u096F', Devanagari digits, '\uFF10' through '\uFF19',
    // Fullwidth digits
    private static final String DIGITS = "1\u0661\u06f2\u0968\uFF14";

    private static final String CURRENCY = "€$";

    // this is the complete puncutation set do not modify it as Character.isJavaIdentifierPart filters
    // the good and bad ones out in the setup.
    private static final String PUNCTUATION = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";

    private static final String COMBINING_MARK = "\u0303";

    private static final String NON_SPACING_MARK = "\u0CBF";

    private static String acceptablePunctuation;

    private static String notAcceptablePunctuation;

    private static String additionalOptonChars;
    private static String additionalLongChars;

    private static String firstChars;
    private static String notFirstChars;

    private static String restChars;
    private static String notRestChars;

    private static IntStream controlAndFormatCharacters() {
        final IntStream controls = IntStream.concat(IntStream.rangeClosed(0, 0x1F), IntStream.rangeClosed(0x7F, 0x9F));
        final IntStream formats = IntStream.of(0x00AD, 0x061C, 0x200B, 0x200C, 0x200D, 0x202E, 0x2060, 0x2066, 0x2067, 0x2068, 0x2069, 0xFEFF, 0xE0001);
        return IntStream.concat(controls, formats);
    }

    private static Stream<Arguments> optionParameters() {

        final List<Arguments> args = new ArrayList<>();

        args.add(Arguments.of("CamelCase", true, "Camel case error"));
        args.add(Arguments.of("Snake_case", true, "Snake case error"));
        args.add(Arguments.of("_leadingUnderscore", true, "Leading underscore error"));
        args.add(Arguments.of("kabob-case", true, "Kabob case error"));
        args.add(Arguments.of("-leadingDash", false, "Leading dash error"));
        args.add(Arguments.of("lowercase", true, "Lower case error"));
        args.add(Arguments.of("UPPERCASE", true, "Upper case error"));

        // build passing test cases
        for (final char c : firstChars.toCharArray()) {
            final String s = String.format("%sMoreText", c);
            args.add(Arguments.of(s, true, String.format("testing: First character '%s'", c)));
        }

        for (final char c : restChars.toCharArray()) {
            final String s = String.format("Some%sText", c);
            args.add(Arguments.of(s, true, String.format("testing: Middle character '%s'", c)));
        }

        // build failing test cases
        for (final char c : notFirstChars.toCharArray()) {
            final String s = String.format("%sMoreText", c);
            args.add(Arguments.of(s, false, String.format("testing: Bad first character '%s'", c)));
        }

        for (final char c : notRestChars.toCharArray()) {
            final String s = String.format("Some%sText", c);
            args.add(Arguments.of(s, false, String.format("testing: Bad middle character '%s'", c)));
        }

        return args.stream();
    }

    @BeforeAll
    public static void setup() {
        StringBuilder sb = new StringBuilder();
        final StringBuilder sb2 = new StringBuilder();
        int idx;

        for (final char c : PUNCTUATION.toCharArray()) {
            if (Character.isJavaIdentifierPart(c)) {
                sb.append(c);
            } else {
                sb2.append(c);
            }
        }
        acceptablePunctuation = sb.toString();
        notAcceptablePunctuation = sb2.toString();

        sb = new StringBuilder();
        for (final char c : OptionValidator.ADDITIONAL_LONG_CHARS) {
            sb.append(c);
        }
        additionalLongChars = sb.toString();

        sb = new StringBuilder();
        for (final char c : OptionValidator.ADDITIONAL_OPTION_CHARS) {
            sb.append(c);
        }
        additionalOptonChars = sb.toString();

        final String javaIdentifierPart = LETTERS + DIGITS + CURRENCY + acceptablePunctuation + COMBINING_MARK + NON_SPACING_MARK;

        firstChars = additionalOptonChars + javaIdentifierPart;

        sb = new StringBuilder(notAcceptablePunctuation).append(additionalLongChars);
        for (final char c : OptionValidator.ADDITIONAL_OPTION_CHARS) {
            while ((idx = sb.indexOf(Character.toString(c))) > -1) {
                sb.deleteCharAt(idx);
            }
        }
        notFirstChars = sb.toString();

        restChars = additionalLongChars + javaIdentifierPart;
        sb = new StringBuilder(notAcceptablePunctuation).append(additionalOptonChars);
        for (final char c : OptionValidator.ADDITIONAL_LONG_CHARS) {
            while ((idx = sb.indexOf(Character.toString(c))) > -1) {
                sb.deleteCharAt(idx);
            }
        }
        notRestChars = sb.toString();

    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "file-name", "a b", "a=b", "-name", "résumé", "日本語", "a\u0303", "\uD801\uDC00", "\u2065" })
    void testAcceptedLongOption(final String name) {
        final Option option = new Option("x", name, false, "description");
        assertEquals(name, option.getLongOpt());
        assertEquals(name, Option.builder("x").longOpt(name).get().getLongOpt());
        option.setLongOpt("previous");
        option.setLongOpt(name);
        assertEquals(name, option.getLongOpt());
    }

    @Test
    void testExclusivity() {
        /* since we modify acceptable chars by add and removing ADDITIONAL* chars we must verify that they do not exist in the
         * base javaIdentiferPart that is used in OptionValidator to validate basic characters  */
        for (final char c : OptionValidator.ADDITIONAL_LONG_CHARS) {
            assertFalse(Character.isJavaIdentifierPart(c), () -> String.format("'%s' should not be in 'ADDITIONAL_LONG_CHARS", c));
        }
        for (final char c : OptionValidator.ADDITIONAL_OPTION_CHARS) {
            assertFalse(Character.isJavaIdentifierPart(c), () -> String.format("'%s' should not be in 'ADDITIONAL_OPTION_CHARS", c));
        }
    }

    @ParameterizedTest
    @MethodSource("controlAndFormatCharacters")
    void testInvalidLongOption(final int codePoint) {
        final String character = new String(Character.toChars(codePoint));
        final String name = "a" + character + "b";
        assertThrows(IllegalArgumentException.class, () -> OptionValidator.validateLongOption(character + "b"));
        assertThrows(IllegalArgumentException.class, () -> OptionValidator.validateLongOption("a" + character));
        final Option option = new Option("x", "previous", false, "description");
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> option.setLongOpt(name));
        assertEquals(String.format("Invalid character U+%04X at index 1 in long option name.", codePoint), exception.getMessage());
        assertEquals("previous", option.getLongOpt());
        assertThrows(IllegalArgumentException.class, () -> Option.builder().longOpt(name));
        assertThrows(IllegalArgumentException.class, () -> new Option("x", name, false, "description"));
        assertThrows(IllegalArgumentException.class, () -> new Options().addOption("x", name, false, "description"));
        assertThrows(IllegalArgumentException.class, () -> new Options().addRequiredOption("x", name, false, "description"));
    }

    @Test
    void testInvalidLongOptionAfterSupplementaryCharacter() {
        final String name = new String(Character.toChars(0x10400)) + "\u200D";
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> OptionValidator.validateLongOption(name));
        assertEquals("Invalid character U+200D at index 2 in long option name.", exception.getMessage());
    }

    @ParameterizedTest
    @MethodSource("controlAndFormatCharacters")
    void testInvalidShortOption(final int codePoint) {
        final String character = new String(Character.toChars(codePoint));
        assertThrows(IllegalArgumentException.class, () -> Option.builder(character));
        assertThrows(IllegalArgumentException.class, () -> OptionValidator.validate(character + "b"));
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> OptionValidator.validate("a" + character + "b"));
        assertEquals(String.format("Invalid character U+%04X at index 1 in short option name.", codePoint), exception.getMessage());
    }

    @ParameterizedTest(name = "{2}")
    @MethodSource("optionParameters")
    void testValidate(final String str, final boolean expected, final String name) {
        if (expected) {
            assertEquals(str, OptionValidator.validate(str));
        } else {
            assertThrows(IllegalArgumentException.class, () -> OptionValidator.validate(str));
        }
    }
}
