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

import java.util.Locale;

/**
 * Validates short and long option names.
 */
final class OptionValidator {

    /**
     * The array of additional characters allowed as the first character in the option but not in the rest of the option. Package private for tests.
     */
    static final char[] ADDITIONAL_OPTION_CHARS = { '?', '@' };

    /** The array of additional characters allowed in the rest of the option but not in the first position. Package private for tests. */
    static final char[] ADDITIONAL_LONG_CHARS = { '-' };

    /** Arabic letter mark, introduced in Unicode 6.3. */
    private static final int ARABIC_LETTER_MARK = 0x061C;

    /** First bidirectional isolate control, introduced in Unicode 6.3. */
    private static final int LEFT_TO_RIGHT_ISOLATE = 0x2066;

    /** Last bidirectional isolate control, introduced in Unicode 6.3. */
    private static final int POP_DIRECTIONAL_ISOLATE = 0x2069;

    /**
     * Creates a diagnostic without reproducing the invalid name.
     *
     * @param kind The kind of option name.
     * @param name The option name.
     * @param index The UTF-16 index of the invalid character.
     * @return The exception describing the invalid character.
     */
    private static IllegalArgumentException invalidCharacter(final String kind, final String name, final int index) {
        final String message = String.format(Locale.ROOT, "Invalid character U+%04X at index %d in %s option name.", name.codePointAt(index), index, kind);
        return new IllegalArgumentException(message);
    }

    /**
     * Tests whether a code point is an ISO control or Unicode format character.
     *
     * @param codePoint The code point to test.
     * @return Whether the code point is prohibited in both short and long names.
     */
    private static boolean isControlOrFormat(final int codePoint) {
        // Java 8 uses Unicode 6.2, which does not classify the Arabic letter mark or bidirectional isolates as format characters.
        final boolean isolate = codePoint >= LEFT_TO_RIGHT_ISOLATE && codePoint <= POP_DIRECTIONAL_ISOLATE;
        return Character.isISOControl(codePoint) || Character.getType(codePoint) == Character.FORMAT || codePoint == ARABIC_LETTER_MARK || isolate;
    }

    /**
     * Tests whether the array contains the specified character.
     *
     * @param chars The character array to search.
     * @param c The char to look for.
     * @return {@code true} if {@code c} was in {@code chars}, {@code false} otherwise.
     */
    private static boolean search(final char[] chars, final char c) {
        for (final char a : chars) {
            if (a == c) {
                return true;
            }
        }
        return false;
    }

    /**
     * Validates a short option name.
     *
     * <p>
     * Each character must be a Java identifier part other than a control or format character. The first character may also be {@code ?} or {@code @}.
     * Subsequent characters may also be hyphens.
     * </p>
     *
     * @param option The short option name, or {@code null}.
     * @return The validated name, or {@code null}.
     * @throws IllegalArgumentException if the name is empty or contains an invalid character.
     * @see Character#isJavaIdentifierPart(char)
     */
    static String validate(final String option) throws IllegalArgumentException {
        if (option == null) {
            return null;
        }
        if (option.isEmpty()) {
            throw new IllegalArgumentException("Empty option name.");
        }
        for (int i = 0; i < option.length(); i++) {
            final char ch = option.charAt(i);
            final char[] extras = i == 0 ? ADDITIONAL_OPTION_CHARS : ADDITIONAL_LONG_CHARS;
            final boolean allowed = Character.isJavaIdentifierPart(ch) || search(extras, ch);
            if (!allowed || isControlOrFormat(ch)) {
                throw invalidCharacter("short", option, i);
            }
        }
        return option;
    }

    /**
     * Validates a long option name.
     *
     * @param longOption The long option name, or {@code null}.
     * @return The validated name, or {@code null}.
     * @throws IllegalArgumentException if the name contains an ISO control or Unicode format character.
     */
    static String validateLongOption(final String longOption) {
        if (longOption != null) {
            for (int i = 0; i < longOption.length();) {
                final int codePoint = longOption.codePointAt(i);
                if (isControlOrFormat(codePoint)) {
                    throw invalidCharacter("long", longOption, i);
                }
                i += Character.charCount(codePoint);
            }
        }
        return longOption;
    }
}
