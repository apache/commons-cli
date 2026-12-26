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

import static org.apache.commons.cli.Util.EMPTY_STRING_ARRAY;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Describes a single command-line option. It maintains information regarding the short-name of the option, the long-name, if any exists, a flag indicating if
 * an argument is required for this option, and a self-documenting description of the option.
 * <p>
 * An Option is not created independently, but is created through an instance of {@link Options}. An Option is required to have at least a short or a long-name.
 * </p>
 *
 * <p>
 * Short and long names must not contain ISO control characters or {@linkplain Character#FORMAT format characters} as classified by the Java runtime.
 * The Arabic letter mark (U+061C) and bidirectional isolates (U+2066 through U+2069) are also rejected on older runtimes that do not recognize them.
 * </p>
 *
 * <p>
 * Each character in a short name must otherwise be a {@linkplain Character#isJavaIdentifierPart(char) Java identifier part}. The first character may
 * also be {@code ?} or {@code @}, and subsequent characters may also be hyphens.
 * </p>
 *
 * <p>
 * <strong>Note:</strong> once an {@link Option} has been added to an instance of {@link Options}, its required flag cannot be changed.
 * </p>
 *
 * @see org.apache.commons.cli.Options
 * @see org.apache.commons.cli.CommandLine
 */
public class Option implements Cloneable, Serializable {

    /**
     * Builds {@code Option} instances using descriptive methods.
     * <p>
     * Example usage:
     * </p>
     *
     * <pre>
     * Option option = Option.builder("a").required(true).longOpt("arg-name").build();
     * </pre>
     *
     * @since 1.3
     */
    public static final class Builder implements Supplier<Option> {

        /** The default type. */
        private static final Class<String> DEFAULT_TYPE = String.class;

        /**
         * Returns the input Class or the default type (String) if null.
         *
         * @param type The candidate Class.
         * @return The input Class or the default type (String) if null.
         */
        private static Class<?> toType(final Class<?> type) {
            return type != null ? type : DEFAULT_TYPE;
        }

        /** The number of argument values this option can have. */
        private int argCount = UNINITIALIZED;

        /** The name of the argument for this option. */
        private String argName;

        /** The converter to convert to type. **/
        private Converter<?, ?> converter;

        /** Specifies whether this option is deprecated. */
        private DeprecatedAttributes deprecated;

        /** Description of the option. */
        private String description;

        /** The long representation of the option. */
        private String longOption;

        /** The name of the option. */
        private String option;

        /** Specifies whether the argument value of this Option is optional. */
        private boolean optionalArg;

        /** Specifies whether this option is required to be present. */
        private boolean required;

        /** Specifies the version when this option was added.  May be null */
        private String since;

        /** The type of this Option. */
        private Class<?> type = DEFAULT_TYPE;

        /** The character that is the value separator. */
        private char valueSeparator;

        /**
         * Constructs a new {@code Builder} with the minimum required parameters for an {@code Option} instance.
         *
         * @param option short representation of the option.
         * @throws IllegalArgumentException if the short name is empty or contains an invalid character.
         */
        private Builder(final String option) throws IllegalArgumentException {
            option(option);
        }

        /**
         * Sets the display name for the argument value.
         *
         * @param argName The display name for the argument value.
         * @return {@code this} instance..
         */
        public Builder argName(final String argName) {
            this.argName = argName;
            return this;
        }

        /**
         * Constructs an Option with the values declared by this {@link Builder}.
         *
         * @return The new {@link Option}.
         * @throws IllegalArgumentException if neither {@code opt} or {@code longOpt} has been set.
         * @deprecated Use {@link #get()}.
         */
        @Deprecated
        public Option build() {
            return get();
        }

        /**
         * Sets the converter for the option.
         *
         * <p>
         * The built option does not serialize this converter. See {@link Option#getConverter()} for the behavior after deserialization.
         * </p>
         *
         * @param converter The converter to use, or {@code null} to use the default converter for the option's type.
         * @return {@code this} instance.
         * @since 1.7.0
         */
        public Builder converter(final Converter<?, ?> converter) {
            this.converter = converter;
            return this;
        }

        /**
         * Marks this Option as deprecated.
         *
         * @return this builder.
         * @since 1.7.0
         */
        public Builder deprecated() {
            return deprecated(DeprecatedAttributes.DEFAULT);
        }

        /**
         * Sets whether the Option is deprecated.
         *
         * @param deprecated specifies whether the Option is deprecated.
         * @return this builder.
         * @since 1.7.0
         */
        public Builder deprecated(final DeprecatedAttributes deprecated) {
            this.deprecated = deprecated;
            return this;
        }

        /**
         * Sets the description for this option.
         *
         * @param description The description of the option.
         * @return {@code this} instance..
         */
        public Builder desc(final String description) {
            this.description = description;
            return this;
        }

        /**
         * Constructs an Option with the values declared by this {@link Builder}.
         *
         * @return The new {@link Option}.
         * @throws IllegalStateException if neither {@code opt} or {@code longOpt} has been set.
         */
        @Override
        public Option get() {
            return new Option(this);
        }

        /**
         * Configures this option to take one argument.
         *
         * <p>
         * For a list supplied as a single argument, retrieve the value with {@link CommandLine#getOptionValue(Option)} and split it in the application.
         * For example, use {@code value.split(",", -1)} for a comma-separated list, after checking that the value is not {@code null}.
         * </p>
         *
         * @return This builder.
         * @see #hasArgs()
         */
        public Builder hasArg() {
            return hasArg(true);
        }

        /**
         * Sets whether this option takes one argument.
         *
         * @param hasArg Whether this option takes an argument.
         * @return This builder.
         */
        public Builder hasArg(final boolean hasArg) {
            // set to UNINITIALIZED when no arg is specified to be compatible with OptionBuilder
            argCount = hasArg ? 1 : UNINITIALIZED;
            return this;
        }

        /**
         * Configures this option to accept an unlimited number of argument values.
         *
         * <p>
         * With {@link DefaultParser}, the option can consume consecutive arguments even when a {@link #valueSeparator(char) value separator} is set.
         * To keep a following positional argument separate from a list supplied in one argument, use {@link #hasArg()} and split the value in the application.
         * </p>
         *
         * @return This builder.
         */
        public Builder hasArgs() {
            argCount = UNLIMITED_VALUES;
            return this;
        }

        /**
         * Sets the long name of the Option.
         *
         * @param longOption The long name of the option, or {@code null} for no long name.
         * @return This builder.
         * @throws IllegalArgumentException if the name contains an ISO control or Unicode format character.
         */
        public Builder longOpt(final String longOption) {
            this.longOption = OptionValidator.validateLongOption(longOption);
            return this;
        }

        /**
         * Sets the number of argument values this option can take.
         *
         * @param argCount The number of values, {@code 0} for no values, or {@link Option#UNLIMITED_VALUES} for any number of values.
         * @return This builder.
         * @see #optionalArg(boolean)
         */
        public Builder numberOfArgs(final int argCount) {
            this.argCount = argCount;
            return this;
        }

        /**
         * Sets the name of the Option.
         *
         * @param option The name of the Option.
         * @return this builder.
         * @throws IllegalArgumentException if the short name is empty or contains an invalid character.
         * @since 1.5.0
         */
        public Builder option(final String option) throws IllegalArgumentException {
            this.option = OptionValidator.validate(option);
            return this;
        }

        /**
         * Sets whether the option's argument is optional.
         *
         * <p>
         * Setting this to {@code true} sets the argument count to one if it is {@link Option#UNINITIALIZED}.
         * An explicit count is preserved, including {@code 0}, which allows no values. Setting this to {@code false} leaves the count unchanged.
         * </p>
         *
         * @param optionalArg Whether the option's argument is optional.
         * @return This builder.
         * @see #numberOfArgs(int)
         * @see Option#setOptionalArg(boolean)
         */
        public Builder optionalArg(final boolean optionalArg) {
            if (optionalArg && argCount == UNINITIALIZED) {
                argCount = 1;
            }
            this.optionalArg = optionalArg;
            return this;
        }

        /**
         * Marks this Option as required.
         *
         * @return this builder.
         */
        public Builder required() {
            return required(true);
        }

        /**
         * Sets whether the Option is required.
         *
         * @param required specifies whether the Option is required.
         * @return this builder.
         */
        public Builder required(final boolean required) {
            this.required = required;
            return this;
        }

        /** Sets the version number when this option was first defined."
         *
         * @param since The version number when this option was first defined.
         * @return this builder.
         */
        public Builder since(final String since) {
            this.since = since;
            return this;
        }

        /**
         * Sets the type of the Option.
         *
         * @param type The type of the Option.
         * @return this builder.
         */
        public Builder type(final Class<?> type) {
            this.type = toType(type);
            return this;
        }

        /**
         * Sets the value separator to {@code '='}.
         *
         * @return This builder.
         * @see #valueSeparator(char)
         */
        public Builder valueSeparator() {
            return valueSeparator(Char.EQUAL);
        }

        /**
         * Sets the character used to split an argument into values.
         *
         * <p>
         * Each resulting value counts toward the limit set by {@link #numberOfArgs(int)}. With {@link #hasArgs()}, the parser can continue
         * reading values from subsequent arguments. For example, the following option accepts multiple Java properties.
         * </p>
         *
         * <pre>
         * final Option opt = Option.builder("D").hasArgs().valueSeparator('=').get();
         * final Options options = new Options().addOption(opt);
         * final String[] args = { "-D", "color=blue", "size=large" };
         * final CommandLine line = new DefaultParser().parse(options, args);
         * final String color = line.getOptionProperties(opt).getProperty("color"); // "blue"
         * final String size = line.getOptionProperties(opt).getProperty("size"); // "large"
         * </pre>
         *
         * @param valueSeparator The value separator.
         * @return This builder.
         * @see #hasArg()
         */
        public Builder valueSeparator(final char valueSeparator) {
            this.valueSeparator = valueSeparator;
            return this;
        }

    }

    /** Empty array. */
    static final Option[] EMPTY_ARRAY = {};

    /** The serial version UID. */
    private static final long serialVersionUID = 1L;

    /** Specifies the number of argument values has not been specified. */
    public static final int UNINITIALIZED = -1;

    /** Specifies the number of argument values is infinite. */
    public static final int UNLIMITED_VALUES = -2;

    /**
     * Returns a {@link Builder} to create an {@link Option} using descriptive methods.
     *
     * @return A new {@link Builder} instance.
     * @since 1.3
     */
    public static Builder builder() {
        return builder(null);
    }

    /**
     * Returns a {@link Builder} to create an {@link Option} using descriptive methods.
     *
     * @param option short representation of the option.
     * @return A new {@link Builder} instance.
     * @throws IllegalArgumentException if the short name is empty or contains an invalid character.
     * @since 1.3
     */
    public static Builder builder(final String option) {
        return new Builder(option);
    }

    /** The number of argument values this option can have. */
    private int argCount = UNINITIALIZED;

    /** The name of the argument for this option. */
    private String argName;

    /** The explicit converter for this option. May be null. */
    private transient Converter<?, ?> converter;

    /**
     * Specifies whether this option is deprecated, may be null.
     * <p>
     * If you want to serialize this field, use a serialization proxy.
     * </p>
     */
    private final transient DeprecatedAttributes deprecated;

    /** Description of the option. */
    private String description;

    /** The long representation of the option. */
    private String longOption;

    /** The name of the option. */
    private final String option;

    /** Specifies whether the argument value of this Option is optional. */
    private boolean optionalArg;

    /** Specifies whether this option is required to be present. */
    private boolean required;

    /** Specifies the version when this option was added.  May be null */
    private String since;

    /** The type of this Option. */
    private Class<?> type = String.class;

    /** The list of argument values. **/
    private List<String> values = new ArrayList<>();

    /** The character that is the value separator. */
    private char valueSeparator;

    /**
     * Private constructor used by the nested Builder class.
     *
     * @param builder builder used to create this option.
     * @throws IllegalStateException if neither {@code opt} or {@code longOpt} has been set.
     */
    private Option(final Builder builder) {
        if (builder.option == null && builder.longOption == null) {
            throw new IllegalStateException("Either opt or longOpt must be specified");
        }
        this.argName = builder.argName;
        this.description = builder.description;
        this.longOption = builder.longOption;
        this.argCount = builder.argCount;
        this.option = builder.option;
        this.optionalArg = builder.optionalArg;
        this.deprecated = builder.deprecated;
        this.required = builder.required;
        this.since = builder.since;
        this.type = builder.type;
        this.valueSeparator = builder.valueSeparator;
        this.converter = builder.converter;
    }

    /**
     * Creates an Option using the specified parameters.
     *
     * @param option      short representation of the option.
     * @param hasArg      specifies whether the Option takes an argument or not.
     * @param description describes the function of the option.
     * @throws IllegalArgumentException if the short name is empty or contains an invalid character.
     */
    public Option(final String option, final boolean hasArg, final String description) throws IllegalArgumentException {
        this(option, null, hasArg, description);
    }

    /**
     * Creates an Option using the specified parameters. The option does not take an argument.
     *
     * @param option      short representation of the option.
     * @param description describes the function of the option.
     * @throws IllegalArgumentException if the short name is empty or contains an invalid character.
     */
    public Option(final String option, final String description) throws IllegalArgumentException {
        this(option, null, false, description);
    }

    /**
     * Creates an Option using the specified parameters.
     *
     * @param option      short representation of the option.
     * @param longOption  The long representation of the option.
     * @param hasArg      specifies whether the Option takes an argument or not.
     * @param description describes the function of the option.
     * @throws IllegalArgumentException if the short name is empty or either name contains an invalid character.
     */
    public Option(final String option, final String longOption, final boolean hasArg, final String description) throws IllegalArgumentException {
        // ensure that the option is valid
        this.deprecated = null;
        this.option = OptionValidator.validate(option);
        this.longOption = OptionValidator.validateLongOption(longOption);
        // if hasArg is set then the number of arguments is 1
        if (hasArg) {
            this.argCount = 1;
        }
        this.description = description;
    }

    /**
     * Tests whether this option can accept another argument value.
     *
     * @return {@code true} if the option takes arguments and has room for another value.
     * @since 1.3
     * @see #hasArg()
     */
    boolean acceptsArg() {
        return hasArg() && (argCount == UNLIMITED_VALUES || values.size() < argCount);
    }

    /**
     * Adds the value to this Option. If the number of arguments is greater than zero and there is enough space in the list then add the value. Otherwise, throw
     * a runtime exception.
     *
     * @param value The value to be added to this Option.
     */
    private void add(final String value) {
        if (!acceptsArg()) {
            throw new IllegalArgumentException("Cannot add value, list full.");
        }
        // store value
        values.add(value);
    }

    /**
     * This method is not intended to be used. It was a piece of internal API that was made public in 1.0. It currently throws an UnsupportedOperationException.
     *
     * @param value The value to add.
     * @return always throws an {@link UnsupportedOperationException}.
     * @throws UnsupportedOperationException always.
     * @deprecated Unused.
     */
    @Deprecated
    public boolean addValue(final String value) {
        throw new UnsupportedOperationException("The addValue method is not intended for client use. Subclasses should use the processValue method instead.");
    }

    /**
     * Clears the Option values. After a parse is complete, these are left with data in them and they need clearing if another parse is done.
     *
     * See: <a href="https://issues.apache.org/jira/browse/CLI-71">CLI-71</a>
     */
    void clearValues() {
        values.clear();
    }

    /**
     * A rather odd clone method - due to incorrect code in 1.0 it is public and in 1.1 rather than throwing a CloneNotSupportedException it throws a
     * RuntimeException so as to maintain backwards compatible at the API level.
     *
     * After calling this method, it is very likely you will want to call clearValues().
     *
     * @return A clone of this Option instance.
     * @throws RuntimeException if a {@link CloneNotSupportedException} has been thrown by {@code super.clone()}.
     */
    @Override
    public Object clone() {
        try {
            final Option option = (Option) super.clone();
            option.values = new ArrayList<>(values);
            return option;
        } catch (final CloneNotSupportedException e) {
            throw new UnsupportedOperationException(e.getMessage(), e);
        }
    }

    /**
     * Tests whether the given object is an option with the same short and long names.
     *
     * <p>
     * The argument values, type, and converter do not affect equality.
     * </p>
     *
     * @param obj The object to compare with this option.
     * @return Whether both option names match their counterparts.
     */
    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Option)) {
            return false;
        }
        final Option other = (Option) obj;
        return Objects.equals(longOption, other.longOption) && Objects.equals(option, other.option);
    }

    /**
     * Gets the display name for the argument value.
     *
     * @return The display name for the argument value.
     */
    public String getArgName() {
        return argName;
    }

    /**
     * Gets the number of argument values this option can take.
     *
     * @return The number of values, {@code 0} for no values, {@link #UNINITIALIZED} if unspecified, or {@link #UNLIMITED_VALUES} for any number of values.
     * @see #setArgs(int)
     */
    public int getArgs() {
        return argCount;
    }

    /**
     * Gets the converter for this option's argument values.
     *
     * <p>
     * An explicit converter is transient, even if it implements {@link Serializable}. After deserialization, this method returns the default converter
     * for the option's type, or {@link Converter#DEFAULT} if the default {@link TypeHandler} has no mapping for that type.
     * </p>
     *
     * @return The explicit converter, if set, or the default converter for the option's type.
     * @since 1.7.0
     */
    public Converter<?, ?> getConverter() {
        return converter == null ? TypeHandler.getDefault().getConverter(type) : converter;
    }

    /**
     * Gets deprecated attributes if any.
     *
     * @return boolean deprecated attributes or null.
     * @since 1.7.0
     */
    public DeprecatedAttributes getDeprecated() {
        return deprecated;
    }

    /**
     * Gets the self-documenting description of this Option.
     *
     * @return The string description of this option.
     */
    public String getDescription() {
        return description;
    }

    /**
     * Gets the id of this Option. This is only set when the Option shortOpt is a single character. This is used for switch statements.
     *
     * @return The id of this Option.
     */
    public int getId() {
        return getKey().charAt(0);
    }

    /**
     * Gets the 'unique' Option identifier. This is the option value if set or the long value if the options value is not set.
     *
     * @return The 'unique' Option identifier.
     * @since 1.7.0
     */
    public String getKey() {
        // if 'opt' is null, then it is a 'long' option
        return option == null ? longOption : option;
    }

    /**
     * Gets the long name of this Option.
     *
     * @return Long name of this option, or null, if there is no long name.
     */
    public String getLongOpt() {
        return longOption;
    }

    /**
     * Gets the name of this Option.
     *
     * It is this String which can be used with {@link CommandLine#hasOption(String opt)} and {@link CommandLine#getOptionValue(String opt)} to check for
     * existence and argument.
     *
     * @return The name of this option.
     */
    public String getOpt() {
        return option;
    }

    /**
     * Gets the version when this option was added.
     *
     * @return The version when this option was added, or {@code null} if not set.
     */
    public String getSince() {
        return since;
    }

    /**
     * Gets the type of this Option.
     *
     * @return The type of this option.
     */
    public Object getType() {
        return type;
    }

    /**
     * Gets the specified value of this Option or {@code null} if there is no value.
     *
     * @return The value/first value of this Option or {@code null} if there is no value.
     */
    public String getValue() {
        return isValuesEmpty() ? null : values.get(0);
    }

    /**
     * Gets the value at the specified zero-based index.
     *
     * @param index The zero-based index of the value to return.
     * @return The specified value, or {@code null} if this option has no values.
     * @throws IndexOutOfBoundsException if this option has values and the index is negative or greater than or equal to the number of values.
     */
    public String getValue(final int index) throws IndexOutOfBoundsException {
        return isValuesEmpty() ? null : values.get(index);
    }

    /**
     * Gets the value/first value of this Option or the {@code defaultValue} if there is no value.
     *
     * @param defaultValue The value to be returned if there is no value.
     * @return The value/first value of this Option or the {@code defaultValue} if there are no values.
     */
    public String getValue(final String defaultValue) {
        final String value = getValue();
        return value != null ? value : defaultValue;
    }

    /**
     * Gets the values of this Option as a String array or an empty array if there are no values.
     *
     * @return The values of this Option as a String array or an empty array if there are no values.
     */
    public String[] getValues() {
        return isValuesEmpty() ? null : values.toArray(EMPTY_STRING_ARRAY);
    }

    /**
     * Gets the value separator character.
     *
     * @return The value separator character.
     */
    public char getValueSeparator() {
        return valueSeparator;
    }

    /**
     * Gets the values of this Option as a List.  Will return an empty list if there are no values.
     *
     * @return The values of this Option as a List or an empty List if there are no values.
     */
    public List<String> getValuesList() {
        return values;
    }

    /**
     * Tests whether this option takes a required or optional argument.
     *
     * @return Whether this option takes an argument.
     * @see #hasOptionalArg()
     */
    public boolean hasArg() {
        return argCount > 0 || argCount == UNLIMITED_VALUES;
    }

    /**
     * Tests whether the display name for the argument value has been set.
     *
     * @return if the display name for the argument value has been set.
     */
    public boolean hasArgName() {
        return argName != null && !argName.isEmpty();
    }

    /**
     * Tests whether this Option can take many values.
     *
     * @return boolean flag indicating if multiple values are allowed.
     */
    public boolean hasArgs() {
        return argCount > 1 || argCount == UNLIMITED_VALUES;
    }

    @Override
    public int hashCode() {
        return Objects.hash(longOption, option);
    }

    /**
     * Tests whether this Option has a long name.
     *
     * @return boolean flag indicating existence of a long name.
     */
    public boolean hasLongOpt() {
        return longOption != null;
    }

    /**
     * Tests whether this option's argument is marked as optional.
     *
     * @return Whether the argument is marked as optional, even if the argument count is {@code 0}.
     * @see #hasArg()
     */
    public boolean hasOptionalArg() {
        return optionalArg;
    }

    /**
     * Tests whether this Option has specified a value separator.
     *
     * @return whether this Option has specified a value separator.
     * @since 1.1
     */
    public boolean hasValueSeparator() {
        return valueSeparator > 0;
    }

    /**
     * Tests whether this Option is deprecated.
     *
     * @return boolean flag indicating whether this Option is deprecated.
     * @since 1.7.0
     */
    public boolean isDeprecated() {
        return deprecated != null;
    }

    /**
     * Tests whether this Option is required.
     *
     * @return boolean flag indicating whether this Option is required.
     */
    public boolean isRequired() {
        return required;
    }

    /**
     * Tests whether this Option has any values.
     *
     * @return whether this Option has any values.
     */
    boolean isValuesEmpty() {
        return values.isEmpty();
    }

    /**
     * Processes the value. If this Option has a value separator the value will have to be parsed into individual tokens. When n-1 tokens have been processed
     * and there are more value separators in the value, parsing is ceased and the remaining characters are added as a single token.
     *
     * @param value The String to be processed.
     */
    void processValue(final String value) {
        if (argCount == UNINITIALIZED) {
            throw new IllegalStateException("NO_ARGS_ALLOWED");
        }
        String add = Objects.requireNonNull(value, "value");
        // this Option has a separator character
        if (hasValueSeparator()) {
            // get the separator character
            final char sep = getValueSeparator();
            // store the index for the value separator
            int index = add.indexOf(sep);
            // while there are more value separators
            while (index != -1) {
                // next value to be added
                if (values.size() == argCount - 1) {
                    break;
                }
                // store
                add(add.substring(0, index));
                // parse
                add = add.substring(index + 1);
                // get new index
                index = add.indexOf(sep);
            }
        }
        // store the actual value or the last value that has been parsed
        add(add);
    }

    /**
     * Tests whether the option requires more arguments to be valid.
     *
     * @return false if the option doesn't require more arguments.
     */
    boolean requiresArg() {
        if (optionalArg) {
            return false;
        }
        return argCount == UNLIMITED_VALUES ? values.isEmpty() : acceptsArg();
    }

    /**
     * Sets the display name for the argument value.
     *
     * @param argName The display name for the argument value.
     */
    public void setArgName(final String argName) {
        this.argName = argName;
    }

    /**
     * Sets the number of argument values this option can take.
     *
     * @param num The number of values, {@code 0} for no values, or {@link #UNLIMITED_VALUES} for any number of values.
     * @see #setOptionalArg(boolean)
     */
    public void setArgs(final int num) {
        this.argCount = num;
    }

    /**
     * Sets the converter for this option's argument values.
     *
     * <p>
     * This option does not serialize the converter. To use a custom converter after deserialization, call this method again before converting values.
     * </p>
     *
     * @param converter The converter to use, or {@code null} to use the default converter for the option's type.
     * @since 1.7.0
     */
    public void setConverter(final Converter<?, ?> converter) {
        this.converter = converter;
    }

    /**
     * Sets the self-documenting description of this Option.
     *
     * @param description The description of this option.
     * @since 1.1
     */
    public void setDescription(final String description) {
        this.description = description;
    }

    /**
     * Sets the long name of this Option.
     *
     * @param longOpt The long name of this option, or {@code null} for no long name.
     * @throws IllegalArgumentException if the name contains an ISO control or Unicode format character.
     */
    public void setLongOpt(final String longOpt) {
        this.longOption = OptionValidator.validateLongOption(longOpt);
    }

    /**
     * Sets whether this option's argument is optional.
     *
     * <p>
     * Setting this to {@code true} sets the argument count to one if it is {@link #UNINITIALIZED}.
     * An explicit count is preserved, including {@code 0}, which allows no values. Setting this to {@code false} leaves the count unchanged.
     * </p>
     *
     * @param optionalArg Whether this option's argument is optional.
     * @see #setArgs(int)
     * @see Builder#optionalArg(boolean)
     */
    public void setOptionalArg(final boolean optionalArg) {
        if (optionalArg && argCount == UNINITIALIZED) {
            argCount = 1;
        }
        this.optionalArg = optionalArg;
    }

    /**
     * Sets whether this Option is mandatory.
     *
     * @param required specifies whether this Option is mandatory.
     */
    public void setRequired(final boolean required) {
        this.required = required;
    }

    /**
     * Sets the type of this Option.
     *
     * <p>
     * Changing the type leaves any explicitly assigned converter in place. If no converter is assigned, {@link #getConverter()} returns the default
     * converter for the new type. To clear an explicitly assigned converter, pass {@code null} to {@link #setConverter(Converter)}.
     * </p>
     *
     * @param type The type of this Option.
     * @since 1.3
     */
    public void setType(final Class<?> type) {
        this.type = Builder.toType(type);
    }

    /**
     * Sets the type of this Option.
     * <p>
     * <strong>Note:</strong> this method is kept for binary compatibility and the input type is supposed to be a {@link Class} object.
     * </p>
     *
     * @param type The type of this Option.
     * @deprecated Since 1.3, use {@link #setType(Class)} instead.
     */
    @Deprecated
    public void setType(final Object type) {
        setType((Class<?>) type);
    }

    /**
     * Sets the value separator. For example if the argument value was a Java property, the value separator would be '='.
     *
     * @param valueSeparator The value separator.
     */
    public void setValueSeparator(final char valueSeparator) {
        this.valueSeparator = valueSeparator;
    }

    String toDeprecatedString() {
        if (!isDeprecated()) {
            return "";
        }
        // @formatter:off
        final StringBuilder buf = new StringBuilder()
                .append("Option '")
                .append(option)
                .append(Char.APOS);
        // @formatter:on
        if (longOption != null) {
            buf.append(Char.APOS).append(longOption).append(Char.APOS);
        }
        buf.append(": ").append(deprecated);
        return buf.toString();
    }

    /**
     * Creates a String suitable for debugging.
     *
     * @return A String suitable for debugging.
     */
    @Override
    public String toString() {
        final StringBuilder buf = new StringBuilder().append("[ ");
        buf.append("Option ");
        buf.append(option);
        if (longOption != null) {
            buf.append(Char.SP).append(longOption);
        }
        if (isDeprecated()) {
            buf.append(Char.SP);
            buf.append(deprecated.toString());
        }
        if (hasArgs()) {
            buf.append("[ARG...]");
        } else if (hasArg()) {
            buf.append(" [ARG]");
        }
        // @formatter:off
        return buf.append(" :: ")
            .append(description)
            .append(" :: ")
            .append(type)
            .append(" ]")
            .toString();
        // @formatter:on
    }
}
