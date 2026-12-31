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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Main entry-point into the library.
 * <p>
 * Options represents a collection of {@link Option} objects, which describe the possible options for a command-line.
 * </p>
 * <p>
 * It may flexibly parse long and short options, with or without values. Additionally, it may parse only a portion of a
 * command-line, allowing for flexible multi-stage parsing.
 * </p>
 *
 * @see org.apache.commons.cli.CommandLine
 */
public class Options implements Serializable {

    /** The serial version UID. */
    private static final long serialVersionUID = 1L;

    /**
     * Checks that an option key identifies only one instance.
     *
     * @param option The option to register.
     * @param existing The option already registered under the same key, or {@code null}.
     * @throws IllegalArgumentException if the key identifies a different instance.
     */
    private static void checkDuplicateKey(final Option option, final Option existing) {
        // Only the same instance may be registered again. Option.equals() compares only names and ignores settings such as the required flag.
        if (existing != null && existing != option) {
            throw new IllegalArgumentException("Duplicate key: " + option.getKey());
        }
    }

    /**
     * Gets the option key for registration.
     *
     * @param option The option to register.
     * @return The short name or, for a long-only option, the long name.
     * @throws IllegalArgumentException if the key is {@code null}.
     */
    private static String requireKey(final Option option) {
        final String key = option.getKey();
        if (key == null) {
            throw new IllegalArgumentException("An option must have a short or long name.");
        }
        return key;
    }

    /** Maps each option's {@link Option#getKey() key} to the option. */
    private final Map<String, Option> shortOpts = new LinkedHashMap<>();

    /** A map of the options with the long key */
    private final Map<String, Option> longOpts = new LinkedHashMap<>();

    /** Required option keys and option groups in registration order. */
    private final List<Object> requiredOpts = new ArrayList<>();

    /** A map of the option groups */
    private final Map<String, OptionGroup> optionGroups = new LinkedHashMap<>();

    /**
     * Constructs new instance.
     */
    public Options() {
        // empty
    }

    /**
     * Adds an option instance.
     *
     * <p>
     * If the {@link Option#getKey() key} is already registered, the new option determines whether that key is required.
     * If the replacement changes or drops the long name, this method removes the old name unless another option now owns it.
     * </p>
     *
     * @param opt The option that is to be added.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if the option has neither a short nor a long name.
     */
    public Options addOption(final Option opt) {
        final String key = requireKey(opt);
        final boolean required = opt.isRequired();
        final String longName = opt.hasLongOpt() ? opt.getLongOpt() : null;
        final Option previous = shortOpts.get(key);
        if (previous != null) {
            removeObsoleteLongName(key, previous, longName);
            requiredOpts.remove(key);
        }
        shortOpts.put(key, opt);
        if (longName != null) {
            longOpts.put(longName, opt);
        }
        if (required) {
            requiredOpts.add(key);
        }
        return this;
    }

    /**
     * Adds an option that only contains a short-name.
     * <p>
     * It may be specified as requiring an argument.
     * </p>
     *
     * @param opt Short single-character name of the option.
     * @param hasArg flag signaling if an argument is required after this option.
     * @param description Self-documenting description.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if the short name is {@code null}, empty, or contains an invalid character.
     */
    public Options addOption(final String opt, final boolean hasArg, final String description) {
        addOption(opt, null, hasArg, description);
        return this;
    }

    /**
     * Adds an option that only contains a short name.
     * <p>
     * The option does not take an argument.
     * </p>
     *
     * @param opt Short single-character name of the option.
     * @param description Self-documenting description.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if the short name is {@code null}, empty, or contains an invalid character.
     * @since 1.3
     */
    public Options addOption(final String opt, final String description) {
        addOption(opt, null, false, description);
        return this;
    }

    /**
     * Adds an option that contains a short-name and a long-name.
     * <p>
     * It may be specified as requiring an argument.
     * </p>
     *
     * @param opt Short single-character name of the option.
     * @param longOpt Long multi-character name of the option.
     * @param hasArg flag signaling if an argument is required after this option.
     * @param description Self-documenting description.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if both names are {@code null}, the short name is empty, or either name contains an invalid character.
     */
    public Options addOption(final String opt, final String longOpt, final boolean hasArg, final String description) {
        addOption(new Option(opt, longOpt, hasArg, description));
        return this;
    }

    /**
     * Adds the specified option group.
     *
     * <p>
     * An option's {@link Option#getKey() key} is its short name, or its long name if it has no short name. The group may include an already registered
     * {@link Option} instance. This method checks the keys before modifying this collection or any group member.
     * </p>
     *
     * <p>
     * Adding the group makes each member individually optional. If the group is required, the parser requires one of its members.
     * Adding the same group instance again updates its required status without duplicating the requirement.
     * If several groups share an option instance, the last group added determines which other options are mutually exclusive with it.
     * </p>
     *
     * @param optionGroup The option group to add.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if a member has no key or shares its key with a different {@link Option} instance in the group or this collection.
     */
    public Options addOptionGroup(final OptionGroup optionGroup) {
        final Collection<Option> groupOptions = optionGroup.getOptions();
        checkGroupKeys(groupOptions, new HashMap<>());
        if (!optionGroup.isRequired()) {
            requiredOpts.removeIf(entry -> entry == optionGroup);
        } else if (requiredOpts.stream().noneMatch(entry -> entry == optionGroup)) {
            requiredOpts.add(optionGroup);
        }
        groupOptions.forEach(option -> {
            option.setRequired(false);
            final String key = option.getKey();
            requiredOpts.remove(key);
            addOption(option);
            optionGroups.put(key, optionGroup);
        });
        return this;
    }

    /**
     * Adds the options and option groups from the specified collection.
     *
     * <p>
     * Before copying any options, this method checks that every incoming option has a {@link Option#getKey() key} and that each group member's key
     * identifies a single {@link Option} instance across both collections and all incoming groups. It then adds the options one at a time, rejecting
     * keys that match an existing short or long name.
     * </p>
     *
     * <p>
     * If several groups share an option, this method preserves the group that the source associates with it.
     * If several options share a long name, copying the groups preserves the source's choice of option for that name.
     * </p>
     *
     * @param options The options to add.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if an incoming option has no key, its key already names an option in this collection, or a group member's key
     *         identifies a different {@link Option} instance.
     * @since 1.7.0
     */
    public Options addOptions(final Options options) {
        final Collection<Option> incoming = options.getOptions();
        final Collection<OptionGroup> groups = options.getOptionGroups();
        final Map<String, Option> members = new HashMap<>();
        groups.forEach(group -> checkGroupKeys(group.getOptions(), members));
        for (final Option option : incoming) {
            final String key = requireKey(option);
            checkDuplicateKey(option, members.get(key));
        }
        incoming.forEach(opt -> {
            if (hasOption(opt.getKey())) {
                throw new IllegalArgumentException("Duplicate key: " + opt.getKey());
            }
            addOption(opt);
        });
        if (!groups.isEmpty()) {
            groups.forEach(this::addOptionGroup);
            // Group iteration order can differ from the original registration order.
            incoming.forEach(option -> restoreOptionMappings(options, option));
        }
        return this;
    }

    /**
     * Adds an option that contains a short-name and a long-name.
     * <p>
     * The added option is set as required. It may be specified as requiring an argument. This method is a shortcut for:
     * </p>
     * <pre>
     * <code>
     * Options option = new Option(opt, longOpt, hasArg, description);
     * option.setRequired(true);
     * options.add(option);
     * </code>
     * </pre>
     *
     * @param opt Short single-character name of the option.
     * @param longOpt Long multi-character name of the option.
     * @param hasArg flag signaling if an argument is required after this option.
     * @param description Self-documenting description.
     * @return The resulting Options instance.
     * @throws IllegalArgumentException if both names are {@code null}, the short name is empty, or either name contains an invalid character.
     * @since 1.4
     */
    public Options addRequiredOption(final String opt, final String longOpt, final boolean hasArg, final String description) {
        final Option option = new Option(opt, longOpt, hasArg, description);
        option.setRequired(true);
        addOption(option);
        return this;
    }

    /**
     * Checks group members against registered options and other incoming members. A long-only option's key can change after it joins a group.
     *
     * @param groupOptions The members of the group to check.
     * @param members The incoming group members indexed by key, updated as each member is checked.
     * @throws IllegalArgumentException if a group member has no key or a key identifies different option instances.
     */
    private void checkGroupKeys(final Collection<Option> groupOptions, final Map<String, Option> members) {
        for (final Option member : groupOptions) {
            final String key = requireKey(member);
            checkDuplicateKey(member, shortOpts.get(key));
            checkDuplicateKey(member, members.putIfAbsent(key, member));
        }
    }

    /**
     * Gets the option for a previously matched long name, even when another option has the same short name.
     *
     * @param opt The matched long name, optionally prefixed with one or two hyphens.
     * @param matches The long names already found by the parser, or an empty list for an attached value.
     * @return The matching option.
     */
    Option getMatchedLongOption(final String opt, final List<String> matches) {
        final Option option = getOption(opt);
        // A subclass may already have resolved the long name. Do not follow its short name to another option.
        final String name = matches.size() == 1 ? matches.get(0) : Util.stripLeadingHyphens(opt);
        if (option == null || option.getOpt() == null || name.equals(option.getLongOpt())) {
            return option;
        }
        // A case-insensitive lookup can change the spelling, but the short name must still match the requested name.
        final String shortName = option.getOpt();
        if (shortName.equals(name) || shortName.equalsIgnoreCase(name) && hasShortOption(opt)) {
            final Option byLongName = longOpts.get(shortName);
            if (byLongName != null && byLongName != shortOpts.get(shortName)) {
                return byLongName;
            }
        }
        return option;
    }

    /**
     * Gets the options with a long name starting with the name specified.
     *
     * @param opt The partial name of the option, may be {@code null}.
     * @return A list of matching long option names, or an empty list if no matches were found.
     * @since 1.3
     */
    public List<String> getMatchingOptions(final String opt) {
        final String clean = Util.stripLeadingHyphens(opt);
        final List<String> matchingOpts = new ArrayList<>();
        // a null or empty name is not a partial name; empty would match every long option
        if (Util.isEmpty(clean)) {
            return matchingOpts;
        }
        // for a perfect match return the single option only
        if (longOpts.containsKey(clean)) {
            return Collections.singletonList(clean);
        }
        return longOpts.keySet().stream().filter(s -> s.startsWith(clean)).collect(Collectors.toList());
    }

    /**
     * Gets the {@link Option} matching the long or short name specified.
     * <p>
     * The leading hyphens in the name are ignored (up to 2).
     * </p>
     *
     * @param opt short or long name of the {@link Option}.
     * @return The option represented by opt.
     */
    public Option getOption(final String opt) {
        final String clean = Util.stripLeadingHyphens(opt);
        final Option option = shortOpts.get(clean);
        return option != null ? option : longOpts.get(clean);
    }

    /**
     * Gets the OptionGroup the {@code opt} belongs to.
     *
     * @param option The option whose OptionGroup is being queried.
     * @return The OptionGroup if {@code opt} is part of an OptionGroup, otherwise return null.
     */
    public OptionGroup getOptionGroup(final Option option) {
        return optionGroups.get(option.getKey());
    }

    /**
     * Gets the OptionGroups that are members of this Options instance.
     *
     * @return A Collection of OptionGroup instances.
     */
    Collection<OptionGroup> getOptionGroups() {

        // The optionGroups map will have duplicates in the values() results. We
        // use the HashSet to filter out duplicates and return a collection of
        // OpitonGroup. The decision to return a Collection rather than a set
        // was probably to keep symmetry with the getOptions() method.
        return new HashSet<>(optionGroups.values());
    }

    /**
     * Gets a read-only list of options in this set.
     *
     * @return read-only Collection of {@link Option} objects in this descriptor.
     */
    public Collection<Option> getOptions() {
        return Collections.unmodifiableCollection(helpOptions());
    }

    /**
     * Gets the required options.
     *
     * @return read-only List of required options.
     */
    public List<?> getRequiredOptions() {
        return Collections.unmodifiableList(requiredOpts);
    }

    /**
     * Tests whether the named {@link Option} is a member of this {@link Options}.
     *
     * @param opt long name of the {@link Option}.
     * @return true if the named {@link Option} is a member of this {@link Options}.
     * @since 1.3
     */
    public boolean hasLongOption(final String opt) {
        return longOpts.containsKey(Util.stripLeadingHyphens(opt));
    }

    /**
     * Tests whether the named {@link Option} is a member of this {@link Options}.
     *
     * @param opt short or long name of the {@link Option}.
     * @return true if the named {@link Option} is a member of this {@link Options}.
     */
    public boolean hasOption(final String opt) {
        final String clean = Util.stripLeadingHyphens(opt);
        return shortOpts.containsKey(clean) || longOpts.containsKey(clean);
    }

    /**
     * Tests whether the specified name matches an option key.
     *
     * @param opt The option name, optionally prefixed with one or two hyphens.
     * @return {@code true} if the name matches a short name or the long name of a long-only option.
     * @see Option#getKey()
     */
    boolean hasOptionKey(final String opt) {
        // Use the public lookup methods to honor overrides in subclasses.
        if (hasShortOption(opt)) {
            return true;
        }
        final Option option = getOption(opt);
        return option != null && option.getOpt() == null;
    }

    /**
     * Tests whether an option has the specified short name.
     *
     * <p>
     * For example, if {@code --import} has no short name, {@code hasShortOption("import")} returns {@code false} even though
     * {@link Option#getKey()} returns {@code "import"}.
     * </p>
     *
     * @param opt The short name, optionally prefixed with one or two hyphens.
     * @return {@code true} if an option has the specified short name.
     * @since 1.3
     * @see #hasLongOption(String)
     * @see #hasOption(String)
     */
    public boolean hasShortOption(final String opt) {
        final Option option = shortOpts.get(Util.stripLeadingHyphens(opt));
        return option != null && option.getOpt() != null;
    }

    /**
     * Returns the Options for use by the HelpFormatter.
     *
     * @return The List of Options.
     */
    List<Option> helpOptions() {
        return new ArrayList<>(shortOpts.values());
    }

    /**
     * Removes the previous option's long name while preserving the position of an unchanged name.
     *
     * @param key The registered option key.
     * @param previous The option registered under the key.
     * @param longName The replacement's long name, or {@code null} if it has none.
     */
    private void removeObsoleteLongName(final String key, final Option previous, final String longName) {
        // For a long-only option, the key records the original name even if the option was renamed.
        final boolean longOnly = previous.getOpt() == null;
        final String oldName = longOnly ? key : previous.getLongOpt();
        if (longOpts.get(oldName) == previous) {
            if (!oldName.equals(longName)) {
                longOpts.remove(oldName);
            }
        } else if (!longOnly && longOpts.get(longName) != previous) {
            // A short option's long name may have changed since registration. Find the old mapping by identity.
            longOpts.values().removeIf(option -> option == previous);
        }
    }

    /**
     * Restores the group and long name mappings that registering the copied groups may have overwritten.
     *
     * @param source The collection being copied.
     * @param option The copied option.
     */
    private void restoreOptionMappings(final Options source, final Option option) {
        final String key = option.getKey();
        // A long-only option may have been renamed since registration. Its current key may have belonged to a different option.
        if (source.shortOpts.get(key) == option) {
            final OptionGroup group = source.getOptionGroup(option);
            if (group != null) {
                optionGroups.replace(key, group);
            }
        }
        final String longName = option.hasLongOpt() ? option.getLongOpt() : null;
        if (longName != null && source.longOpts.get(longName) == option) {
            longOpts.replace(longName, option);
        }
    }

    /**
     * Dump state, suitable for debugging.
     *
     * @return Stringified form of this object.
     */
    @Override
    public String toString() {
        final StringBuilder buf = new StringBuilder();
        buf.append("[ Options: [ short ");
        buf.append(shortOpts.toString());
        buf.append(" ] [ long ");
        buf.append(longOpts);
        buf.append(" ]");
        return buf.toString();
    }
}
