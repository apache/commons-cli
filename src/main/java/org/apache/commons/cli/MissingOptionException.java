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

import java.util.List;

/**
 * Signals that a required option is missing or that no option in a required group was selected.
 */
public class MissingOptionException extends ParseException {

    /** This exception {@code serialVersionUID}. */
    private static final long serialVersionUID = 8161889051578563249L;

    /**
     * Builds the detail message for missing options and option groups.
     *
     * @param missingOptions The missing options and option groups.
     * @return The detail message.
     */
    private static String createMessage(final List<?> missingOptions) {
        final StringBuilder buf = new StringBuilder("Missing required option");
        buf.append(missingOptions.size() == 1 ? "" : "s").append(": ");
        final String string = missingOptions.toString();
        return buf.append(string.substring(1, string.length() - 1)).toString();
    }

    /** The list of missing options and groups. */
    private List missingOptions;

    /**
     * Constructs a new {@code MissingOptionException} with the specified list of missing options and option groups.
     *
     * @param missingOptions The missing options and option groups.
     * @since 1.2
     */
    public MissingOptionException(final List missingOptions) {
        this(createMessage(missingOptions));
        this.missingOptions = missingOptions;
    }

    /**
     * Constructs a new {@code MissingOptionException} with the specified detail message.
     *
     * @param message The detail message.
     */
    public MissingOptionException(final String message) {
        super(message);
    }

    /**
     * Gets the missing options and option groups.
     *
     * @return A list of option names as {@link String} instances and required groups as {@link OptionGroup} instances, or {@code null} if the constructor
     *         received only a detail message.
     * @since 1.2
     */
    public List getMissingOptions() {
        return missingOptions;
    }
}
