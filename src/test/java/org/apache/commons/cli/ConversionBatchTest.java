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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

class ConversionBatchTest {

    private static ResourceConverter<AutoCloseable, IOException> failingCloseConverter(final IOException failure) {
        return value -> () -> {
            throw failure;
        };
    }

    @Test
    void testCloseOnlyOwnedResources() throws Exception {
        final List<String> closed = new ArrayList<>();
        final ResourceConverter<AutoCloseable, IOException> owned = name -> () -> closed.add(name);
        final Converter<AutoCloseable, IOException> shared = name -> () -> closed.add(name);
        final ResourceConverter<AutoCloseable, IOException> absent = name -> null;
        try (ConversionBatch batch = new ConversionBatch()) {
            batch.convert(owned, "first");
            batch.convert(shared, "shared");
            assertNull(batch.convert(absent, "absent"));
            batch.convert(owned, "second");
        }
        assertEquals(Arrays.asList("second", "first"), closed);
    }

    @Test
    void testCloseWithoutConversionFailure() throws Exception {
        final IOException first = new IOException("First");
        final IOException second = new IOException("Second");
        final ConversionBatch batch = new ConversionBatch();
        batch.convert(failingCloseConverter(first), "first");
        batch.convert(failingCloseConverter(second), "second");
        assertSame(second, assertThrows(IOException.class, batch::close));
        assertArrayEquals(new Throwable[] { first }, second.getSuppressed());
        batch.close();
    }

    @Test
    void testCommitTransfersOwnership() throws Exception {
        final List<String> closed = new ArrayList<>();
        final ResourceConverter<AutoCloseable, IOException> converter = name -> () -> closed.add(name);
        final AutoCloseable result;
        try (ConversionBatch batch = new ConversionBatch()) {
            result = batch.convert(converter, "resource");
            batch.commit();
        }
        assertTrue(closed.isEmpty());
        result.close();
        assertEquals(Collections.singletonList("resource"), closed);
    }

    @Test
    void testSuppressCloseFailuresOnConversionFailure() {
        final IOException failure = new IOException("Conversion");
        final IOException first = new IOException("First");
        final IOException second = new IOException("Second");
        final Converter<String, IOException> converter = value -> {
            throw failure;
        };
        final IOException thrown = assertThrows(IOException.class, () -> {
            try (ConversionBatch batch = new ConversionBatch()) {
                batch.convert(failingCloseConverter(first), "first");
                batch.convert(failingCloseConverter(failure), "same");
                batch.convert(failingCloseConverter(second), "second");
                batch.convert(converter, "fail");
            }
        });
        assertSame(failure, thrown);
        assertArrayEquals(new Throwable[] { second, first }, thrown.getSuppressed());
    }
}
