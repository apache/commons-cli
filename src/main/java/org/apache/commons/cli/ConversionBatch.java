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

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tracks resources created while converting a single array of option values.
 *
 * <p>
 * Use in a try-with-resources statement and call {@link #commit()} only after storing all converted values in the result array.
 * Closing an uncommitted batch releases its resources in reverse order.
 * </p>
 */
final class ConversionBatch implements AutoCloseable {

    /** The conversion failure, if any. Each close failure is suppressed directly on it. */
    private Throwable conversionFailure;

    /** Resources awaiting transfer to the caller, allocated only for resource converters. */
    private Deque<AutoCloseable> resources;

    /**
     * Closes all resources still owned by the batch.
     *
     * @throws Exception if closing a resource fails and there was no conversion failure.
     */
    @Override
    public void close() throws Exception {
        if (resources == null) {
            return;
        }
        Throwable failure = conversionFailure;
        while (!resources.isEmpty()) {
            try {
                resources.pop().close();
            } catch (final Exception | Error e) {
                if (failure == null) {
                    failure = e;
                } else if (failure != e) {
                    failure.addSuppressed(e);
                }
            }
        }
        if (conversionFailure == null && failure != null) {
            if (failure instanceof Error) {
                throw (Error) failure;
            }
            throw (Exception) failure;
        }
    }

    /**
     * Transfers ownership of all converted resources to the caller.
     */
    void commit() {
        resources = null;
    }

    /**
     * Converts a value and records any resource owned by this batch before returning it to the caller.
     *
     * @param <T> The converted type.
     * @param <E> The exception type thrown by the converter.
     * @param converter The converter for this value.
     * @param value The argument to convert.
     * @return The converted value.
     * @throws E if conversion fails.
     */
    <T, E extends Exception> T convert(final Converter<T, E> converter, final String value) throws E {
        try {
            final T result = converter.apply(value);
            if (converter instanceof ResourceConverter<?, ?> && result != null) {
                if (resources == null) {
                    resources = new ArrayDeque<>();
                }
                resources.push((AutoCloseable) result);
            }
            return result;
        } catch (final Exception | Error e) {
            // Remember the primary failure so close() never rethrows it into try-with-resources for self-suppression.
            conversionFailure = e;
            throw e;
        }
    }
}
