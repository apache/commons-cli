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

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import org.apache.commons.cli.DeprecatedAttributes;
import org.apache.commons.cli.Option;

/**
 * The definition of how to display Option attributes.
 *
 * @since 1.10.0
 */
public final class OptionFormatter {

    /**
     * Builds instances of {@link OptionFormatter}.
     */
    public static final class Builder implements Supplier<OptionFormatter> {

        /** The argument name delimiters */
        private final String[] argNameDelimiters;

        /** The default argument name */
        private String defaultArgName;

        /** The function to create the deprecated message for an option */
        private Function<Option, String> deprecatedFormatFunction;

        /** The long option prefix */
        private String longOptPrefix;

        /** The option prefix */
        private String optPrefix;

        /** The separator between long and short options */
        private String optSeparator;

        /** The separator between the option name and the argument name. */
        private String optArgSeparator;

        /** The delimiters for options and arguments that may be omitted. */
        private final String[] optionalDelimiters;

        /** A function to convert the {@link OptionFormatter} into an entry in the syntax description. */
        private BiFunction<OptionFormatter, Boolean, String> syntaxFormatFunction;

        /**
         * Default constructor. Uses the defaults specified in {@link OptionFormatter}.
         */
        private Builder() {
            argNameDelimiters = DEFAULT_ARG_NAME_DELIMITERS.clone();
            defaultArgName = DEFAULT_ARG_NAME;
            deprecatedFormatFunction = NO_DEPRECATED_FORMAT;
            longOptPrefix = DEFAULT_LONG_OPT_PREFIX;
            optPrefix = DEFAULT_OPT_PREFIX;
            optSeparator = DEFAULT_OPT_SEPARATOR;
            optArgSeparator = DEFAULT_OPT_ARG_SEPARATOR;
            optionalDelimiters = DEFAULT_OPTIONAL_DELIMITERS.clone();
        }

        /**
         * Constructs a builder with the formatting settings of the supplied {@link OptionFormatter}.
         *
         * <p>
         * You can override the copied settings before calling {@link #build(Option)} without changing the original formatter.
         * </p>
         *
         * @param optionFormatter The formatter that supplies the initial settings.
         * @see #setOptArgSeparator(String)
         * @see #setSyntaxFormatFunction(BiFunction)
         */
        public Builder(final OptionFormatter optionFormatter) {
            optionalDelimiters = optionFormatter.optionalDelimiters.clone();
            argNameDelimiters = optionFormatter.argNameDelimiters.clone();
            defaultArgName = optionFormatter.defaultArgName;
            optPrefix = optionFormatter.optPrefix;
            longOptPrefix = optionFormatter.longOptPrefix;
            optSeparator = optionFormatter.optSeparator;
            optArgSeparator = optionFormatter.optArgSeparator;
            deprecatedFormatFunction = optionFormatter.deprecatedFormatFunction;
            syntaxFormatFunction = optionFormatter.syntaxFormatFunction;
        }

        /**
         * Builds an {@link OptionFormatter} for the specified option.
         *
         * <p>
         * Changing this builder's delimiters after the call does not affect the returned formatter.
         * </p>
         *
         * @param option The option to format.
         * @return A formatter for the specified option.
         */
        public OptionFormatter build(final Option option) {
            return new OptionFormatter(option, this);
        }

        @Override
        public OptionFormatter get() {
            // TODO Auto-generated method stub
            return null;
        }

        /**
         * Specifies the starting and ending argument name delimiters for {@link Option} instances.
         *
         * @param begin The beginning delimiter.
         * @param end   The ending delimiter.
         * @return {@code this} instance.
         */
        public Builder setArgumentNameDelimiters(final String begin, final String end) {
            this.argNameDelimiters[0] = Util.defaultValue(begin, "");
            this.argNameDelimiters[1] = Util.defaultValue(end, "");
            return this;
        }

        /**
         * Sets the default argument name.
         *
         * @param name The new value of default argument name.
         * @return {@code this} instance.
         */
        public Builder setDefaultArgName(final String name) {
            this.defaultArgName = Util.defaultValue(name, DEFAULT_ARG_NAME);
            return this;
        }

        /**
         * Sets the function that formats the deprecation message for an option.
         *
         * @param deprecatedFormatFunction The function to format the message, including the option description if desired.
         * @return {@code this} instance.
         */
        public Builder setDeprecatedFormatFunction(final Function<Option, String> deprecatedFormatFunction) {
            this.deprecatedFormatFunction = deprecatedFormatFunction;
            return this;
        }

        /**
         * Sets the long option prefix.
         *
         * @param prefix prefix for long options.
         * @return {@code this} instance.
         */
        public Builder setLongOptPrefix(final String prefix) {
            this.longOptPrefix = Util.defaultValue(prefix, "");
            return this;
        }

        /**
         * Sets the separator between the option name and the argument name in the default syntax format.
         *
         * <p>
         * The default separator is a space ({@link OptionFormatter#DEFAULT_OPT_ARG_SEPARATOR}). For example, setting the separator to {@code "="}
         * changes {@code [-o <arg>]} to {@code [-o=<arg>]}. For an optional argument, the equals sign is also optional, as in {@code -o[=<arg>]}.
         * </p>
         *
         * @param optArgSeparator The separator, or {@code null} or an empty string to omit it.
         * @return {@code this} instance.
         * @since 1.10.0
         * @see #setSyntaxFormatFunction(BiFunction)
         */
        public Builder setOptArgSeparator(final String optArgSeparator) {
            this.optArgSeparator = Util.defaultValue(optArgSeparator, "");
            return this;
        }

        /**
         * Sets the delimiters for options and arguments that may be omitted.
         *
         * <p>
         * The default syntax marks these independently. For example, a required option with an optional argument appears as {@code -v [<LEVEL>]}.
         * If the option is also optional, it appears as {@code [-v [<LEVEL>]]}.
         * </p>
         *
         * @param begin The beginning delimiter.
         * @param end   The ending delimiter.
         * @return {@code this} instance.
         */
        public Builder setOptionalDelimiters(final String begin, final String end) {
            this.optionalDelimiters[0] = Util.defaultValue(begin, "");
            this.optionalDelimiters[1] = Util.defaultValue(end, "");
            return this;
        }

        /**
         * Specifies the short option prefix.
         *
         * @param optPrefix The prefix for short options.
         * @return {@code this} instance.
         */
        public Builder setOptPrefix(final String optPrefix) {
            this.optPrefix = Util.defaultValue(optPrefix, "");
            return this;
        }

        /**
         * Sets the separator between the short and long option names in {@link OptionFormatter#getBothOpt()}.
         *
         * @param optSeparator The separator, or {@code null} or an empty string to omit it.
         * @return {@code this} instance.
         * @since 1.10.0
         */
        public Builder setOptSeparator(final String optSeparator) {
            this.optSeparator = Util.defaultValue(optSeparator, "");
            return this;
        }

        /**
         * Sets the function that formats an option in the usage syntax.
         *
         * <p>
         * The function receives the formatter and a flag indicating whether to display the option as required.
         * Passing {@code null} restores the default syntax function, which uses this builder's option argument separator.
         * </p>
         *
         * @param syntaxFormatFunction The syntax function, or {@code null} to use the default.
         * @return {@code this} instance.
         * @see #setOptArgSeparator(String)
         * @see OptionFormatter#toSyntaxOption(boolean)
         */
        public Builder setSyntaxFormatFunction(final BiFunction<OptionFormatter, Boolean, String> syntaxFormatFunction) {
            this.syntaxFormatFunction = syntaxFormatFunction;
            return this;
        }

        /**
         * A helper method to format any string as an argument name based on this builder.
         *
         * @param argName The name of the argument.
         * @return The formatted argument.
         */
        public String toArgName(final String argName) {
            return argNameDelimiters[0] + Util.defaultValue(argName, "") + argNameDelimiters[1];
        }
    }

    /** The default delimiters for options and arguments that may be omitted. */
    private static final String[] DEFAULT_OPTIONAL_DELIMITERS = { "[", "]" };

    /** The default delimiters for an argument name */
    private static final String[] DEFAULT_ARG_NAME_DELIMITERS = { "<", ">" };

    /**
     * The default argument name: {@value}.
     */
    public static final String DEFAULT_ARG_NAME = "arg";

    /**
     * A function to display a deprecated option with the "[Deprecated]" prefix.
     */
    public static final Function<Option, String> SIMPLE_DEPRECATED_FORMAT = o -> "[Deprecated] " + Util.defaultValue(o.getDescription(), "");

    /**
     * A function to display a deprecated option with a "Deprecated" prefix that displays all deprecation information.
     */
    public static final Function<Option, String> COMPLEX_DEPRECATED_FORMAT = o -> {
        final StringBuilder sb = new StringBuilder("[Deprecated");
        final DeprecatedAttributes attr = o.getDeprecated();
        if (attr.isForRemoval()) {
            sb.append(" for removal");
        }
        if (!Util.isEmpty(attr.getSince())) {
            sb.append(" since ").append(attr.getSince());
        }
        if (!Util.isEmpty(attr.getDescription())) {
            sb.append(". ").append(attr.getDescription());
        }
        sb.append("]");
        if (!Util.isEmpty(o.getDescription())) {
            sb.append(" ").append(o.getDescription());
        }
        return sb.toString();
    };

    /**
     * A function that displays the option description without a deprecation notice.
     */
    public static final Function<Option, String> NO_DEPRECATED_FORMAT = o -> Util.defaultValue(o.getDescription(), "");

    /**
     * The string to display at the beginning of the usage statement: {@value}.
     */
    public static final String DEFAULT_SYNTAX_PREFIX = "usage: ";

    /**
     * Default prefix for short options: {@value}.
     */
    public static final String DEFAULT_OPT_PREFIX = "-";

    /**
     * Default prefix for long options: {@value}.
     */
    public static final String DEFAULT_LONG_OPT_PREFIX = "--";

    /**
     * The default separator between options: {@value}.
     */
    public static final String DEFAULT_OPT_SEPARATOR = ", ";

    /**
     * The default separator between the option name and the argument name is a space.
     */
    public static final String DEFAULT_OPT_ARG_SEPARATOR = " ";

    /**
     * Creates a new builder.
     *
     * @return A new builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates an {@link OptionFormatter} for the specified option using the default settings.
     *
     * @param option The option to format.
     * @return An {@link OptionFormatter} for the specified {@code option}.
     */
    public static OptionFormatter from(final Option option) {
        return new Builder().build(option);
    }

    /**
     * The delimiters around argument names.
     */
    private final String[] argNameDelimiters;

    /** The default argument name. */
    private final String defaultArgName;

    /** The function to display the deprecated option message. */
    private final Function<Option, String> deprecatedFormatFunction;

    /** The prefix for the long option text. */
    private final String longOptPrefix;

    /** The prefix for the short option text. */
    private final String optPrefix;

    /** The separator between the options. */
    private final String optSeparator;

    /** The separator between the option name and the argument name. */
    private final String optArgSeparator;

    /** The delimiters for options and arguments that may be omitted. */
    private final String[] optionalDelimiters;

    /** The method to convert an Option formatter into a syntax notation. */
    private final BiFunction<OptionFormatter, Boolean, String> syntaxFormatFunction;

    /** The {@link Option} being formatted. */
    private final Option option;

    /**
     * An OptionFormatter applies formatting options to various {@link Option} attributes for textual display.
     *
     * @param option  The Option to apply formatting to.
     * @param builder The Builder that specifies the various formatting options.
     */
    private OptionFormatter(final Option option, final Builder builder) {
        this.optionalDelimiters = builder.optionalDelimiters.clone();
        this.argNameDelimiters = builder.argNameDelimiters.clone();
        this.defaultArgName = builder.defaultArgName;
        this.optPrefix = builder.optPrefix;
        this.longOptPrefix = builder.longOptPrefix;
        this.optSeparator = builder.optSeparator;
        this.optArgSeparator = builder.optArgSeparator;
        this.deprecatedFormatFunction = builder.deprecatedFormatFunction;
        this.option = option;
        this.syntaxFormatFunction = builder.syntaxFormatFunction != null ? builder.syntaxFormatFunction : (o, required) -> {
            final String syntax = Util.defaultValue(o.getOpt(), o.getLongOpt()) + o.formatArgument(o.optArgSeparator);
            final boolean requiredFlg = required == null ? o.isRequired() : required;
            return requiredFlg ? syntax : o.toOptional(syntax);
        };
    }

    /**
     * Formats the argument for the usage syntax or help table.
     *
     * @param separator The separator between the option and its argument.
     * @return The separator and formatted argument, or an empty string if the option takes no argument.
     */
    String formatArgument(final String separator) {
        final String argName = getArgName();
        if (argName.isEmpty()) {
            return "";
        }
        if (!option.hasOptionalArg()) {
            return separator + argName;
        }
        // Keep leading spacing outside the delimiters, but include separators such as "=" in the optional text.
        final int start = Util.indexOfNonWhitespace(separator, 0);
        if (start < 0) {
            return separator + toOptional(argName);
        }
        return separator.substring(0, start) + toOptional(separator.substring(start) + argName);
    }

    /**
     * Gets the argument name wrapped in the argument name delimiters.
     * <ul>
     * <li>If option has no arguments an empty string is returned</li>
     * <li>If the argument name is not set the default argument name is used.</li>
     * </ul>
     *
     * @return The argument name wrapped in the argument name delimiters or an empty string.
     */
    public String getArgName() {
        return option.hasArg() ? argNameDelimiters[0] + Util.defaultValue(option.getArgName(), defaultArgName) + argNameDelimiters[1] : "";
    }

    /**
     * Gets the short and long option names with their prefixes.
     *
     * @return The available names, joined with the configured separator if both are present.
     * @see Builder#setOptSeparator(String)
     */
    public String getBothOpt() {
        final String lOpt = getLongOpt();

        final StringBuilder sb = new StringBuilder(getOpt());
        if (sb.length() > 0 && !Util.isEmpty(lOpt)) {
            sb.append(optSeparator);
        }
        // An Option requires a short name, a long name, or both.
        return sb.append(getLongOpt()).toString();
    }

    /**
     * Gets the description for the option. This will include any deprecation notices if the deprecated format function has been set.
     *
     * @return The formatted description, or an empty string if the option has no description and is not deprecated.
     */
    public String getDescription() {
        return option.isDeprecated() ? deprecatedFormatFunction.apply(option) : Util.defaultValue(option.getDescription(), "");
    }

    /**
     * Gets the long name of the {@link Option} with its prefix.
     *
     * @return The prefixed long name, or an empty string if the option has no long name.
     */
    public String getLongOpt() {
        return Util.isEmpty(option.getLongOpt()) ? "" : longOptPrefix + option.getLongOpt();
    }

    /**
     * Gets the short name of the {@link Option} with its prefix.
     *
     * @return The prefixed short name, or an empty string if the option has no short name.
     */
    public String getOpt() {
        return Util.isEmpty(option.getOpt()) ? "" : optPrefix + option.getOpt();
    }

    /**
     * Gets the "since" value from the Option.
     *
     * @return The "since" value of the option, or {@code "--"} if the value is {@code null} or empty.
     */
    public String getSince() {
        return Util.defaultValue(option.getSince(), DEFAULT_LONG_OPT_PREFIX);
    }

    /**
     * Gets the required flag from the enclosed {@link Option}.
     *
     * @return The required flag from the enclosed {@link Option}.
     */
    public boolean isRequired() {
        return option.isRequired();
    }

    /**
     * Wraps the provided text in the optional delimiters.
     *
     * @param text The text to wrap.
     * @return The text wrapped in the optional delimiters, or an empty string if the text is {@code null} or empty.
     */
    public String toOptional(final String text) {
        if (Util.isEmpty(text)) {
            return "";
        }
        return optionalDelimiters[0] + text + optionalDelimiters[1];
    }

    /**
     * Formats this option for the usage syntax using its {@link #isRequired() required flag}.
     *
     * @return The formatted option.
     * @see #toSyntaxOption(boolean)
     * @see Builder#setSyntaxFormatFunction(BiFunction)
     * @see Builder#setOptArgSeparator(String)
     */
    public String toSyntaxOption() {
        return toSyntaxOption(isRequired());
    }

    /**
     * Formats this option for the usage syntax using the supplied required flag.
     *
     * @param isRequired {@code true} to display the option as required, {@code false} to display it as optional.
     * @return The formatted option.
     * @see Builder#setSyntaxFormatFunction(BiFunction)
     * @see Builder#setOptArgSeparator(String)
     */
    public String toSyntaxOption(final boolean isRequired) {
        return syntaxFormatFunction.apply(this, isRequired);
    }
}
