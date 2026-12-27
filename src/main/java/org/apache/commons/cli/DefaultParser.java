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
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.apache.commons.cli.help.OptionFormatter;

/**
 * Default parser.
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
         * Sets if partial matching of long options is supported.
         * <p>
         * By "partial matching" we mean that given the following code:
         * </p>
         *
         * <pre>{@code
         * final Options options = new Options();
         * options.addOption(new Option("d", "debug", false, "Turn on debug."));
         * options.addOption(new Option("e", "extract", false, "Turn on extract."));
         * options.addOption(new Option("o", "option", true, "Turn on option with argument."));
         * }</pre>
         * <p>
         * If "partial matching" is turned on, {@code -de} only matches the {@code "debug"} option. However, with "partial matching" disabled, {@code -de} would
         * enable both {@code debug} as well as {@code extract}.
         * </p>
         *
         * @param allowPartialMatching whether to allow partial matching of long options.
         * @return {@code this} instance.
         * @since 1.5.0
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
     * <p>
     * By "partial matching" we mean that given the following code:
     * </p>
     *
     * <pre>{@code
     * final Options options = new Options();
     * options.addOption(new Option("d", "debug", false, "Turn on debug."));
     * options.addOption(new Option("e", "extract", false, "Turn on extract."));
     * options.addOption(new Option("o", "option", true, "Turn on option with argument."));
     * }
     * </pre>
     *
     * with "partial matching" turned on, {@code -de} only matches the {@code "debug"} option. However, with "partial matching" disabled, {@code -de} would
     * enable both {@code debug} as well as {@code extract} options.
     */
    public DefaultParser() {
        this.allowPartialMatching = true;
        this.stripLeadingAndTrailingQuotes = null;
        this.deprecatedHandler = CommandLine.Builder.DEPRECATED_HANDLER;
    }

    /**
     * Create a new DefaultParser instance with the specified partial matching policy.
     * <p>
     * By "partial matching" we mean that given the following code:
     * </p>
     *
     * <pre>{@code
     * final Options options = new Options();
     * options.addOption(new Option("d", "debug", false, "Turn on debug."));
     * options.addOption(new Option("e", "extract", false, "Turn on extract."));
     * options.addOption(new Option("o", "option", true, "Turn on option with argument."));
     * }
     * </pre>
     * <p>
     * with "partial matching" turned on, {@code -de} only matches the {@code "debug"} option. However, with "partial matching" disabled, {@code -de} would
     * enable both {@code debug} as well as {@code extract} options.
     * </p>
     *
     * @param allowPartialMatching if partial matching of long options shall be enabled.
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
     * Searches for a prefix that is the long name of an option (-Xmx512m).
     *
     * @param token The command line token to test.
     */
    private String getLongPrefix(final String token) {
        final String t = Util.stripLeadingHyphens(token);
        int i;
        String opt = null;
        for (i = t.length() - 2; i > 1; i--) {
            final String prefix = t.substring(0, i);
            if (options.hasLongOption(prefix)) {
                opt = prefix;
                break;
            }
        }
        return opt;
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
        final List<String> matches = new ArrayList<>(1);
        if (options.hasLongOption(token)) {
            matches.add(options.getOption(token).getLongOpt());
        }
        return matches;
    }

    /**
     * Processes concatenated short options from left to right, starting after the leading hyphen.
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
            if (!options.hasOption(ch)) {
                handleUnknownToken(nonOptionAction == NonOptionAction.STOP && i > 1 ? token.substring(i) : token);
                break;
            }
            handleOption(options.getOption(ch));
            if (currentOption != null && token.length() != i + 1) {
                // add the trail as an argument of the option
                currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(token.substring(i + 1)));
                break;
            }
        }
    }

    /**
     * Handles the following tokens:
     *
     * <pre>
     * --L --L=V --L V --l
     * </pre>
     *
     * @param token The command line token to handle.
     */
    private void handleLongOption(final String token) throws ParseException {
        if (indexOfEqual(token) == -1) {
            handleLongOptionWithoutEqual(token);
        } else {
            handleLongOptionWithEqual(token);
        }
    }

    /**
     * Handles the following tokens:
     *
     * <pre>
     * --L=V -L=V --l=V -l=V
     * </pre>
     *
     * @param token The command line token to handle.
     */
    private void handleLongOptionWithEqual(final String token) throws ParseException {
        final int pos = indexOfEqual(token);
        final String value = token.substring(pos + 1);
        final String opt = token.substring(0, pos);
        final List<String> matchingOpts = getMatchingLongOptions(opt);
        if (matchingOpts.isEmpty()) {
            handleUnknownToken(currentToken);
        } else if (matchingOpts.size() > 1 && !options.hasLongOption(opt)) {
            throw new AmbiguousOptionException(opt, matchingOpts);
        } else {
            final String key = options.hasLongOption(opt) ? opt : matchingOpts.get(0);
            final Option option = options.getOption(key);
            if (option.acceptsArg()) {
                handleOption(option);
                handleValueAfterEqual(value);
            } else {
                handleUnknownToken(currentToken);
            }
        }
    }

    /**
     * Handles the following tokens:
     *
     * <pre>
     * --L -L --l -l
     * </pre>
     *
     * @param token The command line token to handle.
     */
    private void handleLongOptionWithoutEqual(final String token) throws ParseException {
        final List<String> matchingOpts = getMatchingLongOptions(token);
        if (matchingOpts.isEmpty()) {
            handleUnknownToken(currentToken);
        } else if (matchingOpts.size() > 1 && !options.hasLongOption(token)) {
            throw new AmbiguousOptionException(token, matchingOpts);
        } else {
            final String key = options.hasLongOption(token) ? token : matchingOpts.get(0);
            handleOption(options.getOption(key));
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
     * Sets the values of Options using the values in {@code properties}.
     *
     * @param properties The value properties to be processed.
     */
    private void handleProperties(final Properties properties) throws ParseException {
        if (properties == null) {
            return;
        }
        for (final Enumeration<?> e = properties.propertyNames(); e.hasMoreElements();) {
            final String option = e.nextElement().toString();
            final Option opt = options.getOption(option);
            if (opt == null) {
                throw new UnrecognizedOptionException("Default option wasn't defined", option);
            }
            // if the option is part of a group, check if another option of the group has been selected
            final OptionGroup optionGroup = options.getOptionGroup(opt);
            final boolean selected = optionGroup != null && optionGroup.isSelected();
            if (!cmd.hasOption(option) && !selected) {
                // get the value from the properties
                final String value = properties.getProperty(option);
                if (opt.hasArg()) {
                    // add the value to the copy of the option in the CommandLine, not to the option registered in Options,
                    // and keep a value the option already has
                    handleOption(opt);
                    if (currentOption.isValuesEmpty()) {
                        currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(value));
                    }
                } else if ("yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equalsIgnoreCase(value)) {
                    // only add the option to the CommandLine if the value is yes, true or 1
                    handleOption(opt);
                }
                currentOption = null;
            }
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
                handleLongOptionWithoutEqual(hyphenToken);
            } else {
                // look for a long prefix (-Xmx512m)
                final String opt = getLongPrefix(token);
                if (opt != null && options.getOption(opt).acceptsArg()) {
                    handleOption(options.getOption(opt));
                    currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(token.substring(opt.length())));
                    currentOption = null;
                } else if (isJavaProperty(token)) {
                    // -SV1 (-Dflag)
                    handleOption(options.getOption(token.substring(0, 1)));
                    currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(token.substring(1)));
                    currentOption = null;
                } else {
                    // -S1S2S3 or -S1S2V
                    handleConcatenatedOptions(hyphenToken);
                }
            }
        } else {
            // equal sign found (-xxx=yyy)
            final String opt = token.substring(0, pos);
            final String value = token.substring(pos + 1);
            if (opt.length() == 1) {
                // -S=V
                final Option option = options.getOption(opt);
                if (option != null && option.acceptsArg()) {
                    handleOption(option);
                    handleValueAfterEqual(value);
                } else {
                    handleUnknownToken(hyphenToken);
                }
            } else if (isJavaProperty(opt)) {
                // -SV1=V2 (-Dkey=value)
                handleOption(options.getOption(opt.substring(0, 1)));
                // Preserve quotes around the property key.
                currentOption.processValue(opt.substring(1));
                handleValueAfterEqual(value);
            } else {
                // -L=V or -l=V
                handleLongOptionWithEqual(hyphenToken);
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
     * Processes the value after an equals sign and keeps the option active only if more values are required.
     *
     * @param value The value after the equals sign.
     */
    private void handleValueAfterEqual(final String value) {
        currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(value));
        if (!currentOptionRequiresArg()) {
            currentOption = null;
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
     * Tests if the specified token is a Java-like property (-Dkey=value).
     *
     * @param token The command line token to test.
     */
    private boolean isJavaProperty(final String token) {
        final String opt = token.isEmpty() ? null : token.substring(0, 1);
        final Option option = options.getOption(opt);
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
        if (getLongPrefix(token) != null && !token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX)) {
            // -LV
            return true;
        }
        return false;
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
     * returned {@link CommandLine} without changing the values of the registered options.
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
