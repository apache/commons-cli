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

import java.io.Serializable;
import java.lang.invoke.MethodType;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Represents list of arguments parsed against a {@link Options} descriptor.
 * <p>
 * It allows querying of a boolean {@link #hasOption(String optionName)}, in addition to retrieving the {@link #getOptionValue(String optionName)} for options
 * requiring arguments.
 * </p>
 * <p>
 * Additionally, any left-over or unrecognized arguments, are available for further processing.
 * </p>
 *
 * <p>
 * {@link #getParsedOptionValue(Option)} and {@link #getParsedOptionValues(Option)} use the supplied option's converter. The latter also uses the option's
 * declared type as the component type of the converted array, using the corresponding wrapper class for primitive types. The overloads that take a name
 * or character obtain the converter and type from the first processed option matching that name.
 * </p>
 *
 * <p>
 * The {@link OptionGroup} overloads use the first processed option whose {@linkplain Option#getKey() key} matches the group's selection at the end of
 * this parse. Reusing the same {@link Options} for another parse can change {@link OptionGroup#getSelected()} without affecting these lookups. For groups
 * outside the parse, or for manually built or deserialized command lines, these overloads look up the group's current selection by name.
 * </p>
 *
 * <p>
 * The {@code getParsedOptionValue} and {@code getParsedOptionValues} methods apply the option's {@link Converter} each time stored option values are retrieved
 * and do not cache the result, so a converter with side effects repeats them on each call. For example, the default converter for {@code FileInputStream}
 * options opens a new stream for each value. The caller must close the returned streams. If array conversion fails, {@code getParsedOptionValues} closes
 * the streams this converter opened during that call. Custom converters remain responsible for their own cleanup on failure.
 * </p>
 */
public class CommandLine implements Serializable {

    /**
     * A nested builder class to create {@code CommandLine} instance using descriptive methods.
     *
     * @since 1.4
     */
    public static final class Builder implements Supplier<CommandLine> {

        /**
         * Prints an Option to {@link System#out}.
         */
        static final Consumer<Option> DEPRECATED_HANDLER = o -> System.out.println(o.toDeprecatedString());

        /** The unrecognized options/arguments */
        private final List<String> args = new LinkedList<>();

        /** The processed options */
        private final List<Option> options = new ArrayList<>();

        /**
         * Deprecated Option handler.
         */
        private Consumer<Option> deprecatedHandler = DEPRECATED_HANDLER;

        /**
         * Constructs a new instance.
         *
         * @deprecated Use {@link #builder()}.
         */
        @Deprecated
        public Builder() {
            // empty
        }

        /**
         * Adds left-over unrecognized option/argument.
         *
         * @param arg The unrecognized option/argument.
         * @return this Builder instance for method chaining.
         */
        public Builder addArg(final String arg) {
            if (arg != null) {
                args.add(arg);
            }
            return this;
        }

        /**
         * Adds an option to the command line. The values of the option are stored.
         *
         * @param option The processed option.
         * @return this Builder instance for method chaining.
         */
        public Builder addOption(final Option option) {
            if (option != null) {
                options.add(option);
            }
            return this;
        }

        /**
         * Creates a new instance.
         *
         * @return A new instance.
         * @deprecated Use {@link #get()}.
         */
        @Deprecated
        public CommandLine build() {
            return get();
        }

        /**
         * Creates a command line with its own argument and option lists.
         *
         * <p>
         * The builder retains its contents for subsequent calls. Each command line uses the original {@link Option} instances.
         * </p>
         *
         * @return A new command line.
         * @since 1.10.0
         */
        @Override
        public CommandLine get() {
            // Parsers start with an empty command line and populate it as they parse.
            final List<String> argsCopy = args.isEmpty() ? new LinkedList<>() : new LinkedList<>(args);
            final List<Option> optionsCopy = options.isEmpty() ? new ArrayList<>() : new ArrayList<>(options);
            return new CommandLine(argsCopy, optionsCopy, deprecatedHandler);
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
    }

    /** The serial version UID. */
    private static final long serialVersionUID = 1L;

    /**
     * Creates a new builder.
     *
     * @return A new builder.
     * @since 1.7.0
     */
    public static Builder builder() {
        return new Builder();
    }

    /** The unrecognized options/arguments */
    private final List<String> args;

    /** The processed options */
    private final List<Option> options;

    /**
     * The deprecated option handler.
     * <p>
     * If you want to serialize this field, use a serialization proxy.
     * </p>
     */
    private final transient Consumer<Option> deprecatedHandler;

    /** Maps each group in this parse to its selected key, or null if unselected. Group identities are not serialized. */
    private transient Map<OptionGroup, String> groupSelections;

    /**
     * Creates a command line.
     */
    protected CommandLine() {
        this(new LinkedList<>(), new ArrayList<>(), Builder.DEPRECATED_HANDLER);
    }

    /**
     * Creates a command line.
     */
    private CommandLine(final List<String> args, final List<Option> options, final Consumer<Option> deprecatedHandler) {
        this.args = Objects.requireNonNull(args, "args");
        this.options = Objects.requireNonNull(options, "options");
        this.deprecatedHandler = deprecatedHandler;
    }

    /**
     * Adds left-over unrecognized option/argument.
     *
     * @param arg The unrecognized option/argument.
     */
    protected void addArg(final String arg) {
        if (arg != null) {
            args.add(arg);
        }
    }

    /**
     * Adds an option to the command line. The values of the option are stored.
     *
     * @param option The processed option.
     */
    protected void addOption(final Option option) {
        if (option != null) {
            options.add(option);
        }
    }

    /**
     * Gets the first element or null if values is null.
     *
     * @param values The array to query.
     * @return The first element or null if values is null.
     */
    private String first(final String[] values) {
        return values == null ? null : values[0];
    }

    private <T> T get(final Supplier<T> supplier) {
        return supplier == null ? null : supplier.get();
    }

    /**
     * Gets any left-over non-recognized options and arguments.
     *
     * @return remaining items passed in but not parsed as a {@code List}.
     */
    public List<String> getArgList() {
        return args;
    }

    /**
     * Gets any left-over non-recognized options and arguments.
     *
     * @return remaining items passed in but not parsed as an array.
     */
    public String[] getArgs() {
        return args.toArray(Util.EMPTY_STRING_ARRAY);
    }

    /**
     * Gets the number of times this option appears in the command line
     *
     * @param optionChar The character name of the option.
     * @return Number of times the option is present.
     * @since 1.11.0
     */
    public int getOptionCount(final char optionChar) {
        return getOptionCount(String.valueOf(optionChar));
    }

    /**
     * Gets the number of times this option appears in the command line.
     *
     * @param option The option.
     * @return Number of times the option is present.
     * @since 1.11.0
     */
    public int getOptionCount(final Option option) {
        return (int) options.stream().filter(opt -> Objects.equals(opt, option)).count();
    }

    /**
     * Gets the number of times this option appears in the command line
     *
     * @param optionName The name of the option.
     * @return Number of times the option is present.
     * @since 1.11.0
     */
    public int getOptionCount(final String optionName) {
        return getOptionCount(resolveOption(optionName));
    }

    /**
     * Gets the {@code Object} type of this {@code Option}.
     *
     * @param optionChar The name of the option.
     * @return The type of opt.
     * @deprecated due to System.err message; use {@link #getParsedOptionValue(char)} instead.
     */
    @Deprecated
    public Object getOptionObject(final char optionChar) {
        return getOptionObject(String.valueOf(optionChar));
    }

    /**
     * Gets the {@code Object} type of this {@code Option}.
     *
     * @param optionName The name of the option.
     * @return The type of this {@code Option}.
     * @deprecated due to System.err message; use {@link #getParsedOptionValue(String)} instead.
     */
    @Deprecated
    public Object getOptionObject(final String optionName) {
        try {
            return getParsedOptionValue(optionName);
        } catch (final ParseException pe) {
            System.err.println("Exception found converting " + optionName + " to desired type: " + pe.getMessage());
            return null;
        }
    }

    /**
     * Gets the map of values associated to the option. This is convenient for options specifying Java properties like
     * <code>-Dparam1=value1
     * -Dparam2=value2</code>. All odd numbered values are property keys
     * and even numbered values are property values.  If there are an odd number of values
     * the last value is assumed to be a boolean flag and the value is "true".
     *
     * @param option name of the option.
     * @return The Properties mapped by the option, never {@code null} even if the option doesn't exists.
     * @since 1.5.0
     */
    public Properties getOptionProperties(final Option option) {
        final Properties props = new Properties();
        options.forEach(processedOption -> {
            if (processedOption.equals(option)) {
                processPropertiesFromValues(props, processedOption.getValuesList());
            }
        });
        return props;
    }

    /**
     * Gets the properties from all occurrences matching the given short or long option name.
     *
     * <p>
     * The lookup ignores up to two leading hyphens. For example, if {@code -D} has the long name {@code define}, then {@code D}, {@code -D},
     * {@code define}, and {@code --define} all match the same option.
     * </p>
     *
     * <p>
     * Each occurrence supplies key-value pairs such as {@code -Dfoo=bar}. An unpaired final key such as {@code -Dverbose} has the value {@code "true"}.
     * If a key occurs more than once, the last value wins.
     * </p>
     *
     * @param optionName The short or long name of the option, or {@code null}.
     * @return The collected properties, empty if the name is {@code null} or no properties match.
     * @since 1.2
     */
    public Properties getOptionProperties(final String optionName) {
        final Properties props = new Properties();
        matchingOptions(optionName).forEachOrdered(option -> processPropertiesFromValues(props, option.getValuesList()));
        return props;
    }

    /**
     * Gets an array of the processed {@link Option}s.
     *
     * @return An array of the processed {@link Option}s.
     */
    public Option[] getOptions() {
        return options.toArray(Option.EMPTY_ARRAY);
    }

    /**
     * Gets the first argument, if any, of this option.
     *
     * @param optionChar The character name of the option.
     * @return Value of the argument if option is set, and has an argument, otherwise null.
     */
    public String getOptionValue(final char optionChar) {
        return getOptionValue(String.valueOf(optionChar));
    }

    /**
     * Gets the argument, if any, of an option.
     *
     * @param optionChar character name of the option
     * @param defaultValue is the default value to be returned if the option is not specified.
     * @return Value of the argument if option is set, and has an argument, otherwise {@code defaultValue}.
     */
    public String getOptionValue(final char optionChar, final String defaultValue) {
        return getOptionValue(String.valueOf(optionChar), () -> defaultValue);
    }

    /**
     * Gets the argument, if any, of an option.
     *
     * @param optionChar character name of the option.
     * @param defaultValue is a supplier for the default value to be returned if the option is not specified.
     * @return Value of the argument if option is set, and has an argument, otherwise {@code defaultValue}.
     * @since 1.7.0
     */
    public String getOptionValue(final char optionChar, final Supplier<String> defaultValue) {
        return getOptionValue(String.valueOf(optionChar), defaultValue);
    }

    /**
     * Gets the first argument, if any, of this option.
     *
     * @param option The option.
     * @return Value of the argument if option is set, and has an argument, otherwise null.
     * @since 1.5.0
     */
    public String getOptionValue(final Option option) {
        return first(getOptionValues(option));
    }

    /**
     * Gets the first argument, if any, of an option.
     *
     * @param option The option.
     * @param defaultValue is the default value to be returned if the option is not specified.
     * @return Value of the argument if option is set, and has an argument, otherwise {@code defaultValue}.
     * @since 1.5.0
     */
    public String getOptionValue(final Option option, final String defaultValue) {
        return getOptionValue(option, () -> defaultValue);
    }

    /**
     * Gets the first argument, if any, of an option.
     *
     * @param option The option.
     * @param defaultValue is a supplier for the default value to be returned if the option is not specified.
     * @return Value of the argument if option is set, and has an argument, otherwise {@code defaultValue}.
     * @since 1.7.0
     */
    public String getOptionValue(final Option option, final Supplier<String> defaultValue) {
        final String answer = getOptionValue(option);
        return answer != null ? answer : get(defaultValue);
    }

    /**
     * Gets the first argument, if any, of this option group.
     *
     * @param optionGroup The option group.
     * @return Value of the argument if option group is selected, and has an argument, otherwise null.
     * @since 1.9.0
     */
    public String getOptionValue(final OptionGroup optionGroup) {
        return first(getOptionValues(optionGroup));
    }

    /**
     * Gets the first argument, if any, of an option group.
     *
     * @param optionGroup The option group.
     * @param defaultValue is the default value to be returned if the option group is not selected.
     * @return Value of the argument if option group is selected, and has an argument, otherwise {@code defaultValue}.
     * @since 1.9.0
     */
    public String getOptionValue(final OptionGroup optionGroup, final String defaultValue) {
        return getOptionValue(optionGroup, () -> defaultValue);
    }

    /**
     * Gets the first argument, if any, of an option group.
     *
     * @param optionGroup The option group.
     * @param defaultValue is a supplier for the default value to be returned if the option group is not selected.
     * @return Value of the argument if option group is selected, and has an argument, otherwise {@code defaultValue}.
     * @since 1.9.0
     */
    public String getOptionValue(final OptionGroup optionGroup, final Supplier<String> defaultValue) {
        final String answer = getOptionValue(optionGroup);
        return answer != null ? answer : get(defaultValue);
    }

    /**
     * Gets the first argument, if any, of this option.
     *
     * @param optionName The name of the option.
     * @return Value of the argument if option is set, and has an argument, otherwise null.
     */
    public String getOptionValue(final String optionName) {
        return getOptionValue(resolveOption(optionName));
    }

    /**
     * Gets the first argument, if any, of an option.
     *
     * @param optionName name of the option.
     * @param defaultValue is the default value to be returned if the option is not specified.
     * @return Value of the argument if option is set, and has an argument, otherwise {@code defaultValue}.
     */
    public String getOptionValue(final String optionName, final String defaultValue) {
        return getOptionValue(resolveOption(optionName), () -> defaultValue);
    }

    /**
     * Gets the first argument, if any, of an option.
     *
     * @param optionName name of the option.
     * @param defaultValue is a supplier for the default value to be returned if the option is not specified.
     * @return Value of the argument if option is set, and has an argument, otherwise {@code defaultValue}.
     * @since 1.7.0
     */
    public String getOptionValue(final String optionName, final Supplier<String> defaultValue) {
        return getOptionValue(resolveOption(optionName), defaultValue);
    }

    /**
     * Gets the array of values, if any, of an option.
     *
     * @param optionChar character name of the option.
     * @return Values of the argument if option is set, and has an argument, otherwise null.
     */
    public String[] getOptionValues(final char optionChar) {
        return getOptionValues(String.valueOf(optionChar));
    }

    /**
     * Gets the array of values, if any, of an option.
     *
     * @param option The option.
     * @return Values of the argument if option is set, and has an argument, otherwise null.
     * @since 1.5.0
     */
    public String[] getOptionValues(final Option option) {
        if (option == null) {
            return null;
        }
        final List<String> values = new ArrayList<>();
        options.forEach(processedOption -> {
            if (processedOption.equals(option)) {
                if (option.isDeprecated()) {
                    handleDeprecated(option);
                }
                values.addAll(processedOption.getValuesList());
            }
        });
        return values.isEmpty() ? null : values.toArray(Util.EMPTY_STRING_ARRAY);
    }

    /**
     * Gets the array of values, if any, of an option group.
     *
     * @param optionGroup The option group.
     * @return Values of the argument if option group is selected, and has an argument, otherwise null.
     * @since 1.9.0
     */
    public String[] getOptionValues(final OptionGroup optionGroup) {
        return getOptionValues(resolveOption(optionGroup));
    }

    /**
     * Gets the array of values, if any, of an option.
     *
     * @param optionName string name of the option.
     * @return Values of the argument if option is set, and has an argument, otherwise null.
     */
    public String[] getOptionValues(final String optionName) {
        return getOptionValues(resolveOption(optionName));
    }

    /**
     * Gets a version of this {@code Option} converted to a particular type.
     *
     * @param optionChar The name of the option.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or null if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.5.0
     */
    public <T> T getParsedOptionValue(final char optionChar) throws ParseException {
        return getParsedOptionValue(String.valueOf(optionChar));
    }

    /**
     * Gets a version of this {@code Option} converted to a particular type.
     *
     * @param optionChar The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or the defaultValue if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.7.0
     */
    public <T> T getParsedOptionValue(final char optionChar, final Supplier<T> defaultValue) throws ParseException {
        return getParsedOptionValue(String.valueOf(optionChar), defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to a particular type.
     *
     * @param optionChar The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or the defaultValue if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.7.0
     */
    public <T> T getParsedOptionValue(final char optionChar, final T defaultValue) throws ParseException {
        return getParsedOptionValue(String.valueOf(optionChar), defaultValue);
    }

    /**
     * Gets the first argument value converted using the supplied option's converter.
     *
     * <p>
     * This method takes the first available value from processed options that are {@linkplain Option#equals(Object) equal} to the supplied option.
     * To use the processed option's converter, call {@link #getParsedOptionValue(String)}.
     * </p>
     *
     * @param option The option that identifies the values and supplies the converter.
     * @param <T> The type of the converted value.
     * @return The converted value, or {@code null} if no argument value is available.
     * @throws ParseException if conversion fails.
     * @see PatternOptionBuilder
     * @since 1.5.0
     */
    public <T> T getParsedOptionValue(final Option option) throws ParseException {
        return getParsedOptionValue(option, () -> null);
    }

    /**
     * Gets the first argument value converted using the supplied option's converter.
     *
     * @param option The option that identifies the values and supplies the converter.
     * @param defaultValue The supplier of the default value to use if no argument value is available.
     * @param <T> The type of the converted value.
     * @return The converted value, or the supplied default if no argument value is available.
     * @throws ParseException if conversion fails.
     * @see #getParsedOptionValue(Option)
     * @see PatternOptionBuilder
     * @since 1.7.0
     */
    @SuppressWarnings("unchecked")
    public <T> T getParsedOptionValue(final Option option, final Supplier<T> defaultValue) throws ParseException {
        if (option == null) {
            return get(defaultValue);
        }
        final String res = getOptionValue(option);
        try {
            if (res == null) {
                return get(defaultValue);
            }
            return (T) option.getConverter().apply(res);
        } catch (final Exception e) {
            throw ParseException.wrap(e);
        }
    }

    /**
     * Gets the first argument value converted using the supplied option's converter.
     *
     * @param option The option that identifies the values and supplies the converter.
     * @param defaultValue The default value to use if no argument value is available.
     * @param <T> The type of the converted value.
     * @return The converted value, or {@code defaultValue} if no argument value is available.
     * @throws ParseException if conversion fails.
     * @see #getParsedOptionValue(Option)
     * @see PatternOptionBuilder
     * @since 1.7.0
     */
    public <T> T getParsedOptionValue(final Option option, final T defaultValue) throws ParseException {
        return getParsedOptionValue(option, () -> defaultValue);
    }

    /**
     * Gets a version of this {@code OptionGroup} converted to a particular type.
     *
     * @param optionGroup The option group.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or null if no option in the OptionGroup is set.
     * @throws ParseException if there are problems turning the selected option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.9.0
     */
    public <T> T getParsedOptionValue(final OptionGroup optionGroup) throws ParseException {
        return getParsedOptionValue(optionGroup, () -> null);
    }

    /**
     * Gets a version of this {@code OptionGroup} converted to a particular type.
     *
     * @param optionGroup The option group.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or the defaultValue if no option in the OptionGroup is set.
     * @throws ParseException if there are problems turning the selected option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.9.0
     */
    public <T> T getParsedOptionValue(final OptionGroup optionGroup, final Supplier<T> defaultValue) throws ParseException {
        return getParsedOptionValue(resolveOption(optionGroup), defaultValue);
    }

    /**
     * Gets a version of this {@code OptionGroup} converted to a particular type.
     *
     * @param optionGroup The option group.
     * @param defaultValue The default value to return if an option is not selected.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or the defaultValue if no option in the OptionGroup is set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.9.0
     */
    public <T> T getParsedOptionValue(final OptionGroup optionGroup, final T defaultValue) throws ParseException {
        return getParsedOptionValue(optionGroup, () -> defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to a particular type.
     *
     * @param optionName The name of the option.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or null if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.2
     */
    public <T> T getParsedOptionValue(final String optionName) throws ParseException {
        return getParsedOptionValue(resolveOption(optionName));
    }

    /**
     * Gets a version of this {@code Option} converted to a particular type.
     *
     * @param optionName The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or the defaultValue if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.7.0
     */
    public <T> T getParsedOptionValue(final String optionName, final Supplier<T> defaultValue) throws ParseException {
        return getParsedOptionValue(resolveOption(optionName), defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to a particular type.
     *
     * @param optionName The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The return type for the method.
     * @return The value parsed into a particular object or the defaultValue if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.7.0
     */
    public <T> T getParsedOptionValue(final String optionName, final T defaultValue) throws ParseException {
        return getParsedOptionValue(resolveOption(optionName), defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to an array of a particular type.
     *
     * @param optionChar The name of the option.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or null if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final char optionChar) throws ParseException {
        return getParsedOptionValues(String.valueOf(optionChar));
    }

    /**
     * Gets a version of this {@code Option} converted to an array of a particular type.
     *
     * @param optionChar The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or the defaultValue if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final char optionChar, final Supplier<T[]> defaultValue) throws ParseException {
        return getParsedOptionValues(String.valueOf(optionChar), defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to an array of a particular type.
     *
     * @param optionChar The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or the defaultValue if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final char optionChar, final T[] defaultValue) throws ParseException {
        return getParsedOptionValues(String.valueOf(optionChar), defaultValue);
    }

    /**
     * Gets the argument values converted using the supplied option's converter.
     *
     * <p>
     * This method collects all values from processed options that are {@linkplain Option#equals(Object) equal} to the supplied option.
     * The supplied option determines the {@linkplain Option#getType() component type} of the array.
     * To use the processed option's converter and type, call {@link #getParsedOptionValues(String)}.
     * </p>
     *
     * <p>
     * For a primitive type, the array uses the corresponding wrapper class. The option's converter must return values compatible with that class.
     * For example, an option configured with {@code type(int.class).converter(Integer::valueOf)} produces an {@code Integer[]}.
     * </p>
     *
     * @param option The option that identifies the values and supplies the converter and array component type.
     * @param <T> The component type of the returned array.
     * @return The converted values, or {@code null} if no argument value is available.
     * @throws ParseException if conversion fails.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final Option option) throws ParseException {
        return getParsedOptionValues(option, () -> null);
    }

    /**
     * Gets the argument values converted using the supplied option's converter.
     *
     * @param option The option that identifies the values and supplies the converter and array component type.
     * @param defaultValue The supplier of the default value to use if no argument value is available.
     * @param <T> The component type of the returned array.
     * @return The converted values, or the supplied default if no argument value is available.
     * @throws ParseException if conversion fails.
     * @see #getParsedOptionValues(Option)
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    @SuppressWarnings("unchecked")
    public <T> T[] getParsedOptionValues(final Option option, final Supplier<T[]> defaultValue) throws ParseException {
        if (option == null) {
            return get(defaultValue);
        }
        // Capture the type before getOptionValues can invoke the deprecation handler.
        final Class<?> type = (Class<?>) option.getType();
        final String[] values = getOptionValues(option);
        if (values == null) {
            return get(defaultValue);
        }
        try (ConversionBatch batch = new ConversionBatch()) {
            final Class<?> componentType = type.isPrimitive() ? MethodType.methodType(type).wrap().returnType() : type;
            final Object[] result = (Object[]) Array.newInstance(componentType, values.length);
            for (int i = 0; i < values.length; i++) {
                result[i] = componentType.cast(batch.convert(option.getConverter(), values[i]));
            }
            batch.commit();
            return (T[]) result;
        } catch (final Exception e) {
            throw ParseException.wrap(e);
        }
    }

    /**
     * Gets the argument values converted using the supplied option's converter.
     *
     * @param option The option that identifies the values and supplies the converter and array component type.
     * @param defaultValue The default value to use if no argument value is available.
     * @param <T> The component type of the returned array.
     * @return The converted values, or {@code defaultValue} if no argument value is available.
     * @throws ParseException if conversion fails.
     * @see #getParsedOptionValues(Option)
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final Option option, final T[] defaultValue) throws ParseException {
        return getParsedOptionValues(option, () -> defaultValue);
    }

    /**
     * Gets a version of this {@code OptionGroup} converted to an array of a particular type.
     *
     * @param optionGroup The option group.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or null if no option in the OptionGroup is set.
     * @throws ParseException if there are problems turning the selected option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final OptionGroup optionGroup) throws ParseException {
        return getParsedOptionValues(optionGroup, () -> null);
    }

    /**
     * Gets a version of this {@code OptionGroup} converted to an array of a particular type.
     *
     * @param optionGroup The option group.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or null if no option in the OptionGroup is set.
     * @throws ParseException if there are problems turning the selected option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final OptionGroup optionGroup, final Supplier<T[]> defaultValue) throws ParseException {
        return getParsedOptionValues(resolveOption(optionGroup), defaultValue);
    }

    /**
     * Gets a version of this {@code OptionGroup} converted to an array of a particular type.
     *
     * @param optionGroup The option group.
     * @param defaultValue The default value to return if an option is not selected.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or null if no option in the OptionGroup is set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final OptionGroup optionGroup, final T[] defaultValue) throws ParseException {
        return getParsedOptionValues(optionGroup, () -> defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to an array of a particular type.
     *
     * @param optionName The name of the option.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or null if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final String optionName) throws ParseException {
        return getParsedOptionValues(resolveOption(optionName));
    }

    /**
     * Gets a version of this {@code Option} converted to an array of a particular type.
     *
     * @param optionName The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or defaultValues if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final String optionName, final Supplier<T[]> defaultValue) throws ParseException {
        return getParsedOptionValues(resolveOption(optionName), defaultValue);
    }

    /**
     * Gets a version of this {@code Option} converted to an array of a particular type.
     *
     * @param optionName The name of the option.
     * @param defaultValue The default value to return if opt is not set.
     * @param <T> The array type for the return value.
     * @return The values parsed into an array of objects or defaultValues if the option is not set.
     * @throws ParseException if there are problems turning the option value into the desired type.
     * @see PatternOptionBuilder
     * @since 1.10.0
     */
    public <T> T[] getParsedOptionValues(final String optionName, final T[] defaultValue) throws ParseException {
        return getParsedOptionValues(resolveOption(optionName), defaultValue);
    }

    /**
     * Handles deprecated options.
     *
     * @param option A deprecated option.
     */
    private void handleDeprecated(final Option option) {
        if (deprecatedHandler != null) {
            deprecatedHandler.accept(option);
        }
    }

    /**
     * jkeyes - commented out until it is implemented properly
     * <p>
     * Dump state, suitable for debugging.
     * </p>
     *
     * @return Stringified form of this object.
     */

    /*
     * public String toString() { StringBuilder buf = new StringBuilder();
     *
     * buf.append("[ CommandLine: [ options: "); buf.append(options.toString()); buf.append(" ] [ args: ");
     * buf.append(args.toString()); buf.append(" ] ]");
     *
     * return buf.toString(); }
     */

    /**
     * Tests to see if an option has been set.
     *
     * @param optionChar character name of the option.
     * @return true if set, false if not.
     */
    public boolean hasOption(final char optionChar) {
        return hasOption(String.valueOf(optionChar));
    }

    /**
     * Tests to see if an option has been set.
     *
     * @param option The option to check.
     * @return true if set, false if not.
     * @since 1.5.0
     */
    public boolean hasOption(final Option option) {
        final boolean result = options.contains(option);
        if (result && option.isDeprecated()) {
            handleDeprecated(option);
        }
        return result;
    }

    /**
     * Tests to see if an option has been set.
     *
     * @param optionGroup The option group to check.
     * @return true if set, false if not.
     * @since 1.9.0
     */
    public boolean hasOption(final OptionGroup optionGroup) {
        return hasOption(resolveOption(optionGroup));
    }

    /**
     * Tests to see if an option has been set.
     *
     * @param optionName Short name of the option.
     * @return true if set, false if not.
     */
    public boolean hasOption(final String optionName) {
        return hasOption(resolveOption(optionName));
    }

    /**
     * Tests whether the resolved option is present, passing the first parsed copy to the deprecation handler when applicable.
     *
     * @param option The option resolved from a property name.
     * @return Whether the command line contains the option.
     */
    boolean hasParsedOption(final Option option) {
        final int index = options.indexOf(option);
        if (index < 0) {
            return false;
        }
        final Option parsed = options.get(index);
        if (parsed.isDeprecated()) {
            handleDeprecated(parsed);
        }
        return true;
    }

    /**
     * Returns an iterator over the Option members of CommandLine.
     *
     * @return An {@code Iterator} over the processed {@link Option} members of this {@link CommandLine}.
     */
    public Iterator<Option> iterator() {
        return options.iterator();
    }

    /**
     * Finds all processed options matching a short or long name in command-line order.
     *
     * @param optionName The option name, optionally prefixed with one or two hyphens, or {@code null}.
     * @return The matching options, or an empty stream for a {@code null} name.
     */
    private Stream<Option> matchingOptions(final String optionName) {
        final String name = Util.stripLeadingHyphens(optionName);
        if (name == null) {
            return Stream.empty();
        }
        return options.stream().filter(option -> name.equals(option.getOpt()) || name.equals(option.getLongOpt()));
    }

    /**
     * Parses a list of values as properties.  All odd numbered values are property keys
     * and even numbered values are property values.  If there are an odd number of values
     * the last value is assumed to be a boolean with a value of "true".
     *
     * @param props The properties to update.
     * @param values The list of values to parse.
     */
    private void processPropertiesFromValues(final Properties props, final List<String> values) {
        for (int i = 0; i < values.size(); i += 2) {
            props.put(values.get(i), i + 1 < values.size() ? values.get(i + 1) : "true");
        }
    }

    /**
     * Finds the option selected for this group during parsing.
     *
     * @param optionGroup The option group, may be null.
     * @return The first occurrence of the selected option, or {@code null} if none was selected.
     */
    private Option resolveOption(final OptionGroup optionGroup) {
        if (optionGroup == null) {
            return null;
        }
        if (groupSelections != null && groupSelections.containsKey(optionGroup)) {
            final String key = groupSelections.get(optionGroup);
            return key == null ? null : options.stream().filter(option -> key.equals(option.getKey())).findFirst().orElse(null);
        }
        return optionGroup.isSelected() ? resolveOption(optionGroup.getSelected()) : null;
    }

    /**
     * Finds the first processed option matching a short or long name.
     *
     * @param optionName The option name, optionally prefixed with one or two hyphens, or {@code null}.
     * @return The first matching option, or {@code null} if none matches.
     */
    private Option resolveOption(final String optionName) {
        return matchingOptions(optionName).findFirst().orElse(null);
    }

    /**
     * Records the selections for this parse, including groups for which no option was selected.
     *
     * @param optionGroups The groups registered for this parse.
     */
    void saveOptionGroupSelections(final Collection<OptionGroup> optionGroups) {
        if (!optionGroups.isEmpty()) {
            groupSelections = new IdentityHashMap<>(optionGroups.size());
            optionGroups.forEach(group -> groupSelections.put(group, group.getSelected()));
        }
    }
}
