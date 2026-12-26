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

import java.util.Collection;
import java.util.Iterator;

/**
 * Signals that a partial option name matches more than one option.
 *
 * @since 1.3
 */
public class AmbiguousOptionException extends UnrecognizedOptionException {

    /**
     * This exception {@code serialVersionUID}.
     */
    private static final long serialVersionUID = 5829816121277947229L;

    /**
     * Builds the detail message for an ambiguous option.
     *
     * @param option The partial option name.
     * @param matchingOptions The option names matching the partial name.
     * @return The detail message listing the matching option names.
     */
    private static String createMessage(final String option, final Collection<String> matchingOptions) {
        final StringBuilder buf = new StringBuilder("Ambiguous option: '");
        buf.append(option);
        buf.append("'  (could be: ");
        final Iterator<String> it = matchingOptions.iterator();
        while (it.hasNext()) {
            buf.append(Char.APOS);
            buf.append(it.next());
            buf.append(Char.APOS);
            if (it.hasNext()) {
                buf.append(", ");
            }
        }
        buf.append(")");
        return buf.toString();
    }

    /** The option names matching the partial name. */
    private final Collection<String> matchingOptions;

    /**
     * Constructs a new {@code AmbiguousOptionException} with the partial name and the matching option names.
     *
     * @param option The partial option name.
     * @param matchingOptions The option names matching the partial name.
     */
    public AmbiguousOptionException(final String option, final Collection<String> matchingOptions) {
        super(createMessage(option, matchingOptions), option);
        this.matchingOptions = matchingOptions;
    }

    /**
     * Gets the option names matching the partial name.
     *
     * @return The matching option names.
     */
    public Collection<String> getMatchingOptions() {
        return matchingOptions;
    }
}
