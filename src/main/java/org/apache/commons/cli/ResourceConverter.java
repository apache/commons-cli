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

/**
 * Converts each argument to a new resource owned by the caller.
 *
 * <p>
 * When converting multiple values, a {@link ConversionBatch} owns the resources until the entire conversion succeeds.
 * Converters that return shared resources must use {@link Converter} directly.
 * </p>
 *
 * @param <T> The resource type.
 * @param <E> The exception type thrown during conversion.
 */
@FunctionalInterface
interface ResourceConverter<T extends AutoCloseable, E extends Exception> extends Converter<T, E> {
}
