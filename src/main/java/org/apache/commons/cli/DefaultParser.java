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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.apache.commons.cli.help.OptionFormatter;

/**
 * Parses command-line arguments according to the supplied {@link Options}.
 *
 * <h2 id="option-matching-and-precedence">Option matching and precedence</h2>
 *
 * <p>
 * The parser reads tokens from left to right. While processing options, it consumes the marker {@code --} and stops looking for options.
 * Once option processing stops, whether because of the marker or {@link NonOptionAction#STOP}, the parser adds all subsequent tokens,
 * including {@code --}, to the {@linkplain CommandLine#getArgList() argument list}.
 * </p>
 *
 * <p>
 * An option awaiting a value consumes the next token if it does not look like an option or if it is a negative number.
 * For example, {@code -n -1} gives {@code -n} the value {@code -1} even if {@code -1} is also a flag.
 * A lone {@code -} is an ordinary argument unless an option consumes it as a value.
 * </p>
 *
 * <p>
 * An {@linkplain Option#getKey() option key} is the short name, or the long name if the option has no short name.
 * When matching long names, the parser tries an exact match first. If none exists and {@linkplain Builder#setAllowPartialMatching(boolean) partial matching}
 * is enabled (the default), the parser accepts a unique abbreviation or throws {@link AmbiguousOptionException} if several long names match.
 * </p>
 *
 * <dl>
 * <dt><strong>Two hyphens</strong> ({@code --name} or {@code --name=value})</dt>
 * <dd>Match only long names, even if another option has the same short name. Any additional leading hyphens belong to the name.
 * For example, {@code ---mo} can abbreviate {@code ---mode} when the long name is {@code -mode}.</dd>
 * <dt><strong>One hyphen without an equals sign</strong> ({@code -name})</dt>
 * <dd>Try the exact option key first. A single character must match a key. For longer names, try a long name or abbreviation next.
 * If neither matches, try a long option with an attached value, such as {@code -Xmx512m}. Choose the longest prefix after the hyphen that names a long
 * option accepting a value. The prefix must contain at least two characters. This works even with partial matching disabled.
 * Finally, try a short option with an attached value or {@linkplain #handleConcatenatedOptions(String) concatenated short options}.
 * Read the options from left to right. The first option that takes an argument consumes the rest of the token, if any.
 * After consuming an attached value, the option takes another argument only if it still requires one.</dd>
 * <dt><strong>One hyphen with an equals sign</strong> ({@code -name=value})</dt>
 * <dd>Use the name before the first {@code =}. A single character must match an option key.
 * For longer names, try an exact short name, then an exact long name. If neither matches and the first character is the key of an option
 * that accepts two or more values, interpret the token as a Java-style property such as {@code -Dkey=value}.
 * Try abbreviations last. They require at least two characters and partial matching must be enabled.</dd>
 * </dl>
 *
 * <p>
 * If the matched option is a flag, the parser treats the entire token containing {@code =} as unrecognized.
 * If the values before the first equals sign already fill a short option's argument limit, the last value includes the equals sign and the remaining text.
 * For example, if {@code -p} takes two comma-separated values, {@code -pone,two=three} supplies {@code one} and {@code two=three}.
 * </p>
 *
 * <table class="striped">
 * <caption>Examples with partial matching enabled unless otherwise stated</caption>
 * <thead>
 * <tr><th scope="col">Options</th><th scope="col">Command line</th><th scope="col">Result</th></tr>
 * </thead>
 * <tbody>
 * <tr>
 * <td>{@code -i, --input} and {@code -input, --config} are flags.</td>
 * <td>{@code --input} or {@code -input}</td>
 * <td>{@code --input} selects {@code -i}. {@code -input} selects {@code --config}.</td>
 * </tr>
 * <tr>
 * <td>{@code -input} and {@code --input-file} both take a value.</td>
 * <td>{@code -input=data} or {@code -input data}</td>
 * <td>Both supply {@code data} to {@code -input}. Use {@code --input-file=data} to select the long option.</td>
 * </tr>
 * <tr>
 * <td>{@code -q, --e} takes a value.</td>
 * <td>{@code -e=arg}</td>
 * <td>The parser treats {@code -e=arg} as unrecognized. Use {@code -q=arg} or {@code --e=arg}. If {@code --e} has no short name, {@code -e=arg} works.</td>
 * </tr>
 * <tr>
 * <td>{@code -D} takes two values separated by {@code =}. {@code --Dkeyboard} takes one value.</td>
 * <td>{@code -Dkey=us} or {@code -Dkey us}</td>
 * <td>{@code -Dkey=us} sets the property {@code key} to {@code us}. {@code -Dkey us} supplies {@code us} to {@code --Dkeyboard}.</td>
 * </tr>
 * <tr>
 * <td>{@code -d, --debug} and {@code -e, --extract} are flags.</td>
 * <td>{@code -de}</td>
 * <td>With partial matching enabled, {@code -de} selects {@code --debug}. With it disabled, {@code -de} selects both {@code -d} and {@code -e}.</td>
 * </tr>
 * <tr>
 * <td>{@code --ab} takes a value. {@code -a}, {@code -b} and {@code -x} are flags.</td>
 * <td>{@code -abx}</td>
 * <td>{@code --ab} receives {@code x} even with partial matching disabled. Use {@code -a -b -x} to select all three flags.</td>
 * </tr>
 * <tr>
 * <td>{@code -a} is a flag. {@code -u} accepts unlimited values.</td>
 * <td>{@code -auone tail} or {@code -au one tail}</td>
 * <td>{@code -auone tail} leaves {@code tail} as a positional argument. Use {@code -au one tail} to pass both values to {@code -u}.</td>
 * </tr>
 * </tbody>
 * </table>
 *
 * <p>
 * By default, the parser throws {@link UnrecognizedOptionException} for an unrecognized option and keeps ordinary arguments.
 * {@link NonOptionAction} controls how the parser handles these tokens.
 * </p>
 *
 * <p>
 * After processing the command line, the parser applies defaults from the {@link Properties} passed to
 * {@link #parse(Options, Properties, NonOptionAction, String[])}. The parser resolves each property name with {@link Options#getOption(String)}.
 * The parser skips a default if the resolved option or another member of its group is already present.
 * For example, given {@code -i, --input} and {@code -input, --config}, the property {@code input} supplies a default for {@code --config}
 * even when {@code -i} is present.
 * A default cannot supply a missing argument to an option already on the command line.
 * </p>
 *
 * @since 1.3
 */
public class DefaultParser implements CommandLineParser {

    /**
     * Builds a {@link DefaultParser}.
     *
     * <p>
     * The following example disables partial matching and preserves double quotes in option arguments.
     * </p>
     * <pre>{@code
     * DefaultParser parser = DefaultParser.builder()
     *     .setAllowPartialMatching(false)
     *     .setStripLeadingAndTrailingQuotes(false)
     *     .get();
     * }</pre>
     *
     * @since 1.5.0
     * @see <a href="DefaultParser.html#option-matching-and-precedence">Option matching and precedence</a>
     */
    public static final class Builder implements Supplier<DefaultParser> {

        /** Flag indicating if partial matching of long options is supported. */
        private boolean allowPartialMatching = true;

        /**
         * The deprecated option handler.
         * <p>
         * If you want to serialize this field, use a serialization proxy.
         * </p>
         */
        private Consumer<Option> deprecatedHandler = CommandLine.Builder.DEPRECATED_HANDLER;

        /** Flag indicating if balanced leading and trailing double quotes should be stripped from option arguments. */
        private Boolean stripLeadingAndTrailingQuotes;

        /**
         * Constructs a builder with partial matching enabled and the historical quote-handling policy.
         */
        private Builder() {
        }

        /**
         * Builds a {@link DefaultParser} with this builder's settings.
         *
         * @return The new {@link DefaultParser}.
         * @since 1.5.0
         * @deprecated Use {@link #get()}.
         */
        @Deprecated
        public DefaultParser build() {
            return get();
        }

        /**
         * Builds a {@link DefaultParser} with this builder's settings.
         *
         * @return The new {@link DefaultParser}.
         * @since 1.10.0
         */
        @Override
        public DefaultParser get() {
            return new DefaultParser(allowPartialMatching, stripLeadingAndTrailingQuotes, deprecatedHandler);
        }

        /**
         * Sets whether the parser accepts unambiguous abbreviations of long option names.
         *
         * <p>
         * Partial matching is enabled by default. Disabling it still allows a complete long name with an attached value, such as {@code -Xmx512m}.
         * </p>
         *
         * @param allowPartialMatching whether to allow partial matching of long options.
         * @return {@code this} instance.
         * @since 1.5.0
         * @see <a href="DefaultParser.html#option-matching-and-precedence">Option matching and precedence</a>
         */
        public Builder setAllowPartialMatching(final boolean allowPartialMatching) {
            this.allowPartialMatching = allowPartialMatching;
            return this;
        }

        /**
         * Sets the deprecated option handler.
         *
         * @param deprecatedHandler The deprecated option handler.
         * @return {@code this} instance.
         * @since 1.7.0
         */
        public Builder setDeprecatedHandler(final Consumer<Option> deprecatedHandler) {
            this.deprecatedHandler = deprecatedHandler;
            return this;
        }

        /**
         * Sets whether to strip surrounding double quotes from option arguments.
         *
         * <p>
         * The parser strips quotes only when the value starts and ends with a double quote and contains no other double quotes.
         * </p>
         * <ul>
         * <li>{@code null} (default) strips quotes from values passed as separate arguments and preserves them in attached values.</li>
         * <li>{@code true} also strips quotes from property defaults and attached values such as {@code -o"x"}, {@code -o="x"}, {@code --output="x"},
         * and {@code -Dkey="x"}.</li>
         * <li>{@code false} preserves quotes.</li>
         * </ul>
         *
         * <p>
         * In Java-style property assignments, the parser preserves quotes around the key in all three modes.
         * For example, with quote stripping enabled, {@code -D"key"="x"} produces the key {@code "key"} (including the quotes) and the value {@code x}.
         * These examples assume the quote characters are present in the strings passed to the parser.
         * </p>
         *
         * @param stripLeadingAndTrailingQuotes The quote-handling policy, or {@code null} for the historical behavior.
         * @return {@code this} instance.
         * @since 1.5.0
         */
        public Builder setStripLeadingAndTrailingQuotes(final Boolean stripLeadingAndTrailingQuotes) {
            this.stripLeadingAndTrailingQuotes = stripLeadingAndTrailingQuotes;
            return this;
        }
    }

    /**
     * Specifies how the parser handles unrecognized options and arguments that are not option values.
     *
     * <p>
     * A lone {@code -} is an ordinary argument unless an option consumes it as a value. The parser consumes the end-of-options marker {@code --}
     * and stops processing options. Once option processing stops, the parser adds all subsequent tokens, including {@code --}, to the argument list.
     * </p>
     *
     * <p>
     * While option processing is active, the parser tries to match a standalone negative number as an option.
     * For example, with no options defined, {@code -1} is an unrecognized option. Use {@code -- -1} to pass it as a positional argument.
     * </p>
     *
     * @since 1.10.0
     */
    public enum NonOptionAction {

        /**
         * Ignores unrecognized options, retains ordinary arguments, and continues parsing.
         */
        IGNORE,
        /**
         * Adds unrecognized options and ordinary arguments to the argument list and continues parsing.
         */
        SKIP,
        /**
         * Stops option processing at the first unrecognized option or ordinary argument. Adds it and all subsequent tokens to the argument list.
         * Equivalent to {@code stopAtNonOption = true}.
         */
        STOP,
        /**
         * Throws {@link UnrecognizedOptionException} for an unrecognized option. Adds ordinary arguments to the argument list and continues parsing.
         * Equivalent to {@code stopAtNonOption = false}.
         */
        THROW;
    }

    /**
     * Creates a builder with partial matching enabled and the historical {@linkplain Builder#setStripLeadingAndTrailingQuotes(Boolean) quote-handling policy}.
     *
     * @return A new {@link Builder} instance.
     * @since 1.5.0
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Tests whether splitting the property key at value separators leaves room for the value after the equals sign.
     *
     * @param option The option receiving the property.
     * @param key The text between the short option name and the equals sign.
     * @return Whether the key and value fit as separate arguments.
     */
    private static boolean canSplitProperty(final Option option, final String key) {
        if (option.getArgs() == Option.UNLIMITED_VALUES) {
            return true;
        }
        // The key takes one argument plus one for each separator it contains.
        int remaining = option.getArgs() - option.getValuesList().size() - 1;
        if (option.hasValueSeparator() && option.getValueSeparator() != Char.EQUAL) {
            final char separator = option.getValueSeparator();
            for (int i = 0; remaining > 0 && i < key.length(); i++) {
                if (key.charAt(i) == separator) {
                    remaining--;
                }
            }
        }
        return remaining > 0;
    }

    static int indexOfEqual(final String token) {
        return token.indexOf(Char.EQUAL);
    }

    /**
     * Tests whether a Java-style property option received only a key, as in {@code -D verbose}.
     *
     * @param option The parsed option.
     * @return Whether the key alone represents a boolean property.
     */
    private static boolean isJavaPropertyFlag(final Option option) {
        return option.getKey().length() == 1 && option.getArgs() == 2 && option.getValueSeparator() == Char.EQUAL && option.getValuesList().size() == 1;
    }

    /** The command-line instance. */
    protected CommandLine cmd;

    /** The current options. */
    protected Options options;

    /**
     * Flag indicating how unrecognized tokens are handled. {@code true} to stop the parsing and add the remaining tokens to the args list. {@code false} to
     * throw an exception.
     *
     * @deprecated Use {@link #nonOptionAction} instead. This field is unused, and left for binary compatibility reasons.
     */
    @Deprecated
    protected boolean stopAtNonOption;

    /**
     * Action to happen when "non option" token is discovered.
     *
     * @since 1.10.0
     */
    protected NonOptionAction nonOptionAction;

    /** The token currently processed. */
    protected String currentToken;

    /** The last option parsed. */
    protected Option currentOption;

    /** Flag indicating if tokens should no longer be analyzed and simply added as arguments of the command line. */
    protected boolean skipParsing;

    /** The required options and groups expected to be found when parsing the command line. */
    // This can contain either a String (addOption) or an OptionGroup (addOptionGroup)
    // TODO this seems wrong
    protected List expectedOpts;

    /** Flag indicating if partial matching of long options is supported. */
    private final boolean allowPartialMatching;

    /**
     * The quote-handling policy, or {@code null} for the historical behavior.
     */
    private final Boolean stripLeadingAndTrailingQuotes;

    /**
     * The deprecated option handler.
     * <p>
     * If you want to serialize this field, use a serialization proxy.
     * </p>
     */
    private final Consumer<Option> deprecatedHandler;

    /**
     * Creates a new DefaultParser instance with partial matching enabled.
     *
     * @see <a href="#option-matching-and-precedence">Option matching and precedence</a>
     */
    public DefaultParser() {
        this.allowPartialMatching = true;
        this.stripLeadingAndTrailingQuotes = null;
        this.deprecatedHandler = CommandLine.Builder.DEPRECATED_HANDLER;
    }

    /**
     * Creates a new DefaultParser instance with the specified partial matching policy.
     *
     * @param allowPartialMatching whether to accept unambiguous abbreviations of long option names.
     * @see <a href="#option-matching-and-precedence">Option matching and precedence</a>
     */
    public DefaultParser(final boolean allowPartialMatching) {
        this.allowPartialMatching = allowPartialMatching;
        this.stripLeadingAndTrailingQuotes = null;
        this.deprecatedHandler = CommandLine.Builder.DEPRECATED_HANDLER;
    }

    /**
     * Creates a new DefaultParser instance with the specified partial matching and quote stripping policy.
     *
     * @param allowPartialMatching          if partial matching of long options shall be enabled.
     * @param stripLeadingAndTrailingQuotes The quote-handling policy, or {@code null} for the historical behavior.
     * @param deprecatedHandler             The handler for deprecated options.
     */
    private DefaultParser(final boolean allowPartialMatching, final Boolean stripLeadingAndTrailingQuotes, final Consumer<Option> deprecatedHandler) {
        this.allowPartialMatching = allowPartialMatching;
        this.stripLeadingAndTrailingQuotes = stripLeadingAndTrailingQuotes;
        this.deprecatedHandler = deprecatedHandler;
    }

    /**
     * Adds token to command line {@link CommandLine#addArg(String)}.
     *
     * @param token The unrecognized option/argument.
     * @since 1.10.0
     */
    protected void addArg(final String token) {
        cmd.addArg(token);
    }

    /**
     * Throws a {@link MissingArgumentException} if the current option didn't receive the number of arguments expected.
     */
    private void checkRequiredArgs() throws ParseException {
        if (currentOptionRequiresArg()) {
            throw new MissingArgumentException(currentOption);
        }
    }

    /**
     * Throws a {@link MissingOptionException} if all of the required options are not present.
     *
     * @throws MissingOptionException if any of the required Options are not present.
     */
    protected void checkRequiredOptions() throws MissingOptionException {
        // if there are required options that have not been processed
        if (!expectedOpts.isEmpty()) {
            throw new MissingOptionException(expectedOpts);
        }
    }

    /**
     * Tests whether the current option still requires an argument.
     *
     * @return Whether another value is required.
     */
    private boolean currentOptionRequiresArg() {
        return currentOption != null && currentOption.requiresArg() && !isJavaPropertyFlag(currentOption);
    }

    /**
     * Finds the longest prefix that names a long option accepting an attached value, as in {@code -Xmx512m}.
     *
     * @param token The command line token to test.
     * @return The matching prefix, or {@code null} if none matches.
     */
    private String getLongPrefix(final String token) {
        final String t = Util.stripLeadingHyphens(token);
        for (int i = t.length() - 1; i > 1; i--) {
            final String prefix = t.substring(0, i);
            if (options.hasLongOption(prefix) && options.getMatchedLongOption(prefix, Collections.emptyList()).acceptsArg()) {
                return prefix;
            }
        }
        return null;
    }

    /**
     * Gets a list of matching option strings for the given token, depending on the selected partial matching policy.
     *
     * @param token The token (may contain leading dashes).
     * @return The list of matching option strings or an empty list if no matching option could be found.
     */
    private List<String> getMatchingLongOptions(final String token) {
        if (allowPartialMatching) {
            return options.getMatchingOptions(token);
        }
        return options.hasLongOption(token) ? Collections.singletonList(Util.stripLeadingHyphens(token)) : Collections.emptyList();
    }

    /**
     * Gets the short option for a property name such as {@code Dcolor} when there is no exact match.
     *
     * @param name The property name.
     * @return The option accepting key-value pairs.
     * @throws UnrecognizedOptionException if the name does not identify a Java-style property.
     */
    private Option getPropertyOption(final String name) throws UnrecognizedOptionException {
        if (name.length() > 1) {
            final String prefix = name.substring(0, 1);
            final Option option = options.getOption(prefix);
            if (option != null && options.hasShortOption(prefix) && option.getValueSeparator() == Char.EQUAL
                    && (option.getArgs() == 2 || option.getArgs() == Option.UNLIMITED_VALUES)) {
                return option;
            }
        }
        throw new UnrecognizedOptionException("Default option wasn't defined", name);
    }

    /**
     * Processes an attached value and keeps the option active only if more values are required.
     *
     * @param value The attached value.
     */
    private void handleAttachedValue(final String value) {
        currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(value));
        if (!currentOptionRequiresArg()) {
            currentOption = null;
        }
    }

    /**
     * Processes concatenated short options from left to right, starting after the leading hyphen.
     * Each option must match a single-character {@link Option#getKey() key}, which can be the name of a long-only option.
     * If an option accepts an argument and characters remain, the remaining characters supply its value.
     *
     * <p>
     * At the first unrecognized option, this method passes the original token to {@link #handleUnknownToken(String)}, except when
     * {@link NonOptionAction#STOP} applies and at least one option in the token has already been recognized. In that case, it passes only the
     * unprocessed suffix. For example, if {@code a} is a flag and {@code z} is unknown, parsing {@code -azc} with {@code STOP} records
     * {@code a} and adds {@code zc} to the argument list without inserting a {@code --} marker.
     * </p>
     *
     * @param token The token containing the short options, including the leading hyphen.
     * @throws ParseException if the token cannot be parsed.
     */
    protected void handleConcatenatedOptions(final String token) throws ParseException {
        for (int i = 1; i < token.length(); i++) {
            final String ch = String.valueOf(token.charAt(i));
            if (!options.hasOptionKey(ch)) {
                handleUnknownToken(nonOptionAction == NonOptionAction.STOP && i > 1 ? token.substring(i) : token);
                break;
            }
            handleOption(options.getOption(ch));
            if (currentOption != null && token.length() != i + 1) {
                handleAttachedValue(token.substring(i + 1));
                break;
            }
        }
    }

    /**
     * Handles an exact or abbreviated long option, with or without an equals sign.
     *
     * @param token The command line token to handle.
     * @throws ParseException if the option cannot be parsed.
     */
    private void handleLongOption(final String token) throws ParseException {
        final int pos = indexOfEqual(token);
        final String name = pos == -1 ? token : token.substring(0, pos);
        final List<String> matches = getMatchingLongOptions(name);
        if (matches.isEmpty()) {
            handleUnknownToken(currentToken);
            return;
        }
        final Option option;
        if (options.hasLongOption(name)) {
            // An exact single-dash name retains short-key precedence, including with an equals sign.
            option = name.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX) ? options.getMatchedLongOption(name, matches) : options.getOption(name);
        } else if (matches.size() > 1) {
            throw new AmbiguousOptionException(name, matches);
        } else {
            final String match = matches.get(0);
            // Restore the prefix only when lookup would strip a hyphen from the matched name.
            final String lookup = match.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) ? OptionFormatter.DEFAULT_LONG_OPT_PREFIX + match : match;
            option = options.getMatchedLongOption(lookup, matches);
        }
        if (pos != -1 && !option.acceptsArg()) {
            handleUnknownToken(currentToken);
            return;
        }
        handleOption(option);
        if (pos != -1) {
            handleAttachedValue(token.substring(pos + 1));
        }
    }

    private void handleOption(final Option option) throws ParseException {
        // check the previous option before handling the next one
        checkRequiredArgs();
        final Option copy = (Option) option.clone();
        updateRequiredOptions(copy);
        cmd.addOption(copy);
        currentOption = copy.hasArg() ? copy : null;
    }

    /**
     * Applies property defaults and checks each option's required arguments.
     *
     * @param properties The value properties to be processed.
     */
    private void handleProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        final Map<Option, List<String>> attachedKeys = new LinkedHashMap<>();
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String name = e.nextElement().toString();
            final Option option = options.getOption(name);
            if (option == null) {
                attachedKeys.computeIfAbsent(getPropertyOption(name), key -> new ArrayList<>()).add(name);
                continue;
            }
            // if the option is part of a group, check if another option of the group has been selected
            final OptionGroup optionGroup = options.getOptionGroup(option);
            final boolean selected = optionGroup != null && optionGroup.isSelected();
            if (!cmd.hasParsedOption(option) && !selected) {
                final String value = properties.getProperty(name);
                if (option.hasArg()) {
                    // add the value to the copy of the option in the CommandLine, not to the option registered in Options,
                    // and keep a value the option already has
                    handleOption(option);
                    if (currentOption.isValuesEmpty()) {
                        currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(value));
                    }
                    checkRequiredArgs();
                } else if ("yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value)) {
                    // only add the option to the CommandLine if the value is yes, true or 1
                    handleOption(option);
                }
                currentOption = null;
            }
        }
        // Apply attached keys together so one default does not suppress the others for the same option.
        for (final Map.Entry<Option, List<String>> entry : attachedKeys.entrySet()) {
            final Option opt = entry.getKey();
            final OptionGroup group = options.getOptionGroup(opt);
            if (cmd.hasParsedOption(opt) || group != null && group.isSelected()) {
                continue;
            }
            for (final String name : entry.getValue()) {
                handleOption(opt);
                if (!currentOption.isValuesEmpty()) {
                    break;
                }
                // The key and value are already separate. Keep any '=' characters in the value.
                Collections.addAll(currentOption.getValuesList(), name.substring(1), stripLeadingAndTrailingQuotesDefaultOff(properties.getProperty(name)));
            }
            currentOption = null;
        }
    }

    /**
     * Handles the following tokens:
     *
     * <pre>
     * -S -SV -S V -S=V -S1S2 -S1S2 V -SV1=V2
     *
     * -L -LV -L V -L=V -l
     * </pre>
     *
     * @param hyphenToken The command line token to handle.
     */
    private void handleShortAndLongOption(final String hyphenToken) throws ParseException {
        final String token = Util.stripLeadingHyphens(hyphenToken);
        final int pos = indexOfEqual(token);
        if (token.length() == 1) {
            // -S
            if (options.hasOptionKey(token)) {
                handleOption(options.getOption(token));
            } else {
                handleUnknownToken(hyphenToken);
            }
        } else if (pos == -1) {
            // no equal sign found (-xxx)
            if (options.hasOptionKey(token)) {
                handleOption(options.getOption(token));
            } else if (!getMatchingLongOptions(token).isEmpty()) {
                // -L or -l
                handleLongOption(hyphenToken);
            } else {
                // look for a long prefix (-Xmx512m)
                final String opt = getLongPrefix(token);
                if (opt != null) {
                    handleOption(options.getMatchedLongOption(opt, Collections.emptyList()));
                    handleAttachedValue(token.substring(opt.length()));
                } else if (isJavaPropertyCandidate(token) && options.hasOptionKey(token.substring(0, 1))) {
                    // A short option with an attached value, such as -pone or -Dverbose.
                    handleOption(options.getOption(token.substring(0, 1)));
                    handleAttachedValue(token.substring(1));
                } else {
                    // -S1S2S3 or -S1S2V
                    handleConcatenatedOptions(hyphenToken);
                }
            }
        } else {
            // equal sign found (-xxx=yyy)
            final String opt = token.substring(0, pos);
            final boolean propertyCandidate = opt.length() > 1 && isJavaPropertyCandidate(opt);
            if (opt.length() == 1 && !options.hasOptionKey(opt)) {
                handleUnknownToken(hyphenToken);
            } else if (opt.length() == 1 || propertyCandidate || options.hasShortOption(opt)) {
                // An exact option name takes precedence over splitting off a property key.
                final Option exact = options.getOption(opt);
                if (exact == null && propertyCandidate && !options.hasOptionKey(opt.substring(0, 1))) {
                    // A long alias cannot start a property, but the full name may abbreviate a longer option.
                    handleLongOption(hyphenToken);
                    return;
                }
                final Option option = exact == null && propertyCandidate ? options.getOption(opt.substring(0, 1)) : exact;
                if (option == null || !option.acceptsArg()) {
                    handleUnknownToken(hyphenToken);
                    return;
                }
                handleOption(option);
                if (exact == null) {
                    final String key = opt.substring(1);
                    if (!canSplitProperty(currentOption, key)) {
                        // The equals sign and the rest of the token belong to the last value.
                        handleAttachedValue(token.substring(1));
                        return;
                    }
                    // Preserve quotes around the property key in -Dkey=value.
                    currentOption.processValue(key);
                }
                handleAttachedValue(token.substring(pos + 1));
            } else {
                // -L=V or -l=V
                handleLongOption(hyphenToken);
            }
        }
    }

    /**
     * Handles any command line token.
     *
     * @param token The command line token to handle.
     * @throws ParseException
     */
    private void handleToken(final String token) throws ParseException {
        if (token != null) {
            currentToken = token;
            if (skipParsing) {
                addArg(token);
            } else if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
                skipParsing = true;
            } else if (currentOption != null && currentOption.acceptsArg() && isArgument(token)) {
                currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOn(token));
            } else if (token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX)) {
                handleLongOption(token);
            } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) && !OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
                handleShortAndLongOption(token);
            } else {
                handleUnknownToken(token);
            }
            if (currentOption != null && !currentOption.acceptsArg()) {
                currentOption = null;
            }
        }
    }

    /**
     * Handles an unrecognized option or ordinary argument according to the configured {@link NonOptionAction}.
     * This method treats a token starting with a hyphen and containing at least one more character as an unrecognized option.
     * All other tokens, including a lone {@code -}, are added to the argument list.
     *
     * @param token The command line token to handle.
     * @throws UnrecognizedOptionException if the token is an unrecognized option and the action is {@link NonOptionAction#THROW}.
     * @throws ParseException if parsing otherwise fails.
     * @since 1.10.0
     */
    protected void handleUnknownToken(final String token) throws ParseException {
        if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) && token.length() > 1 && nonOptionAction == NonOptionAction.THROW) {
            throw new UnrecognizedOptionException("Unrecognized option: " + token, token);
        }
        if (!token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) || token.equals(OptionFormatter.DEFAULT_OPT_PREFIX)
                || token.length() > 1 && nonOptionAction != NonOptionAction.IGNORE) {
            addArg(token);
        }
        if (nonOptionAction == NonOptionAction.STOP) {
            skipParsing = true;
        }
    }

    /**
     * Tests whether to treat the token as a value for an option that still accepts arguments.
     *
     * @param token The command line token to test.
     * @return {@code true} if the token does not look like an option or if {@link #isNegativeNumber(String)} recognizes it as a number.
     */
    private boolean isArgument(final String token) {
        return !isOption(token) || isNegativeNumber(token);
    }

    /**
     * Tests whether the first character names an option accepting multiple values. The caller checks that the name is an option key
     * before using it as a Java-style property prefix.
     *
     * @param token The non-empty name following the hyphen and preceding any equals sign.
     * @return Whether the first character names an option accepting multiple values.
     */
    private boolean isJavaPropertyCandidate(final String token) {
        final Option option = options.getOption(token.substring(0, 1));
        return option != null && (option.getArgs() >= 2 || option.getArgs() == Option.UNLIMITED_VALUES);
    }

    /**
     * Tests if the token looks like a long option.
     *
     * @param token The command line token to test.
     */
    private boolean isLongOption(final String token) {
        if (token == null || !token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) || token.length() == 1) {
            return false;
        }
        final int pos = indexOfEqual(token);
        final String t = pos == -1 ? token : token.substring(0, pos);
        if (!getMatchingLongOptions(t).isEmpty()) {
            // long or partial long options (--L, -L, --L=V, -L=V, --l, --l=V)
            return true;
        }
        // -LV
        return !token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX) && getLongPrefix(token) != null;
    }

    /**
     * Tests whether a token that looks like an option represents a number.
     *
     * @param token The command line token to test.
     * @return {@code true} if {@link Double#parseDouble(String)} accepts the token.
     */
    private boolean isNegativeNumber(final String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (final NumberFormatException e) {
            return false;
        }
    }

    /**
     * Tests if the token looks like an option.
     *
     * @param token The command line token to test.
     */
    private boolean isOption(final String token) {
        return isLongOption(token) || isShortOption(token);
    }

    /**
     * Tests whether a token looks like a short option.
     *
     * <p>
     * After removing the leading hyphen and any {@code =value} suffix, this method checks the name and then its first character against
     * {@link Option#getKey() option keys}. A single-character key can start a group of options or take an attached argument.
     * </p>
     *
     * @param token The command line token to test.
     * @return {@code true} if the name or its first character matches an option key.
     */
    private boolean isShortOption(final String token) {
        // short options (-S, -SV, -S=V, -SV1=V2, -S1S2)
        if (token == null || !token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX) || token.length() == 1) {
            return false;
        }
        // remove leading "-" and "=value"
        final int pos = indexOfEqual(token);
        final String optName = pos == -1 ? token.substring(1) : token.substring(1, pos);
        if (options.hasOptionKey(optName)) {
            return true;
        }
        // check for several concatenated short options
        return !optName.isEmpty() && options.hasOptionKey(String.valueOf(optName.charAt(0)));
    }

    /**
     * Parses the arguments according to the specified options and properties.
     *
     * <p>
     * If the current option still accepts a value, it consumes a negative number even if the number matches a registered option.
     * For example, if {@code -n} takes a value and {@code -1} is a flag, {@code -n -1} assigns the value {@code -1} to {@code -n} and leaves the flag unset.
     * </p>
     *
     * <p>
     * A value from {@code properties} is only used for an option that is not on the command line and has no value yet. Property values are added to the
     * returned {@link CommandLine} without changing the values of the registered options. After processing any value separator, the parser throws
     * {@link MissingArgumentException} if the option still requires an argument.
     * </p>
     *
     * <p>
     * For a short option such as {@code D} that accepts key-value pairs separated by {@code =}, a property named {@code Dcolor} supplies the key
     * {@code color} and the property's value. Exact option names take precedence over these attached keys.
     * </p>
     *
     * @param options         The specified Options.
     * @param properties      command line option name-value pairs.
     * @param nonOptionAction How to handle unrecognized options and ordinary arguments.
     * @param arguments       The command line arguments.
     * @return The list of atomic option and value tokens.
     * @throws ParseException if there are any problems encountered while parsing the command line tokens.
     * @since 1.10.0
     */
    public CommandLine parse(final Options options, final Properties properties, final NonOptionAction nonOptionAction, final String... arguments)
            throws ParseException {
        this.options = Objects.requireNonNull(options, "options");
        this.nonOptionAction = nonOptionAction;
        skipParsing = false;
        currentOption = null;
        expectedOpts = new ArrayList<>(options.getRequiredOptions());
        // clear the data from the groups
        final Collection<OptionGroup> optionGroups = options.getOptionGroups();
        for (final OptionGroup optionGroup : optionGroups) {
            optionGroup.setSelected(null);
        }
        cmd = CommandLine.builder().setDeprecatedHandler(deprecatedHandler).get();
        if (arguments != null) {
            for (final String argument : arguments) {
                handleToken(argument);
            }
        }
        // check the arguments of the last option
        checkRequiredArgs();
        // add the default options
        handleProperties(properties);
        checkRequiredOptions();
        cmd.saveOptionGroupSelections(optionGroups);
        return cmd;
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * This method uses {@link NonOptionAction#THROW}. To pass negative numbers as positional arguments, place them after the end-of-options marker {@code --}.
     * In this example, {@code -n} takes the value {@code -2} and {@link CommandLine#getArgList()} returns a list containing {@code -1} and {@code -1.5}.
     * </p>
     * <pre>{@code
     * final Options options = new Options().addOption("n", true, "Number");
     * final String[] arguments = { "-n", "-2", "--", "-1", "-1.5" };
     * final CommandLine cmd = new DefaultParser().parse(options, arguments);
     * }</pre>
     *
     * @see #parse(Options, Properties, NonOptionAction, String[])
     */
    @Override
    public CommandLine parse(final Options options, final String[] arguments) throws ParseException {
        return parse(options, arguments, null);
    }

    /**
     * Parses the arguments according to the specified options.
     *
     * @param options         The specified Options.
     * @param arguments       The command line arguments.
     * @param stopAtNonOption {@code true} to use {@link NonOptionAction#STOP}, {@code false} to use {@link NonOptionAction#THROW}.
     * @return The list of atomic option and value tokens.
     * @throws ParseException if there are any problems encountered while parsing the command line tokens.
     * @see #parse(Options, Properties, NonOptionAction, String[])
     */
    @Override
    public CommandLine parse(final Options options, final String[] arguments, final boolean stopAtNonOption) throws ParseException {
        return parse(options, arguments, null, stopAtNonOption);
    }

    /**
     * Parses the arguments according to the specified options and properties.
     *
     * @param options    The specified Options.
     * @param arguments  The command line arguments.
     * @param properties command line option name-value pairs.
     * @return The list of atomic option and value tokens.
     * @throws ParseException if there are any problems encountered while parsing the command line tokens.
     * @see #parse(Options, Properties, NonOptionAction, String[])
     */
    public CommandLine parse(final Options options, final String[] arguments, final Properties properties) throws ParseException {
        return parse(options, arguments, properties, false);
    }

    /**
     * Parses the arguments according to the specified options and properties.
     *
     * @param options         The specified Options.
     * @param arguments       The command line arguments.
     * @param properties      command line option name-value pairs.
     * @param stopAtNonOption {@code true} to use {@link NonOptionAction#STOP}, {@code false} to use {@link NonOptionAction#THROW}.
     * @return The list of atomic option and value tokens.
     * @throws ParseException if there are any problems encountered while parsing the command line tokens.
     * @see #parse(Options, Properties, NonOptionAction, String[])
     */
    public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        return parse(options, properties, stopAtNonOption ? NonOptionAction.STOP : NonOptionAction.THROW, arguments);
    }

    /**
     * Strips balanced surrounding double quotes only when quote stripping is explicitly enabled.
     *
     * @param token The token to process.
     * @return The processed token.
     */
    private String stripLeadingAndTrailingQuotesDefaultOff(final String token) {
        if (stripLeadingAndTrailingQuotes != null && stripLeadingAndTrailingQuotes) {
            return Util.stripLeadingAndTrailingQuotes(token);
        }
        return token;
    }

    /**
     * Strips balanced surrounding double quotes unless quote stripping is explicitly disabled.
     *
     * @param token The token to process.
     * @return The processed token.
     */
    private String stripLeadingAndTrailingQuotesDefaultOn(final String token) {
        if (stripLeadingAndTrailingQuotes == null || stripLeadingAndTrailingQuotes) {
            return Util.stripLeadingAndTrailingQuotes(token);
        }
        return token;
    }

    /**
     * Removes the option or its group from the list of expected elements.
     *
     * @param option The option to remove from the list of expected elements.
     */
    private void updateRequiredOptions(final Option option) throws AlreadySelectedException {
        if (option.isRequired()) {
            expectedOpts.remove(option.getKey());
        }
        // if the option is in an OptionGroup make that option the selected option of the group
        if (options.getOptionGroup(option) != null) {
            final OptionGroup optionGroup = options.getOptionGroup(option);
            if (optionGroup.isRequired()) {
                expectedOpts.remove(optionGroup);
            }
            optionGroup.setSelected(option);
        }
    }
}
