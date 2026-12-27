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

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URL;
import java.nio.file.Path;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Maps option argument types to converters.
 *
 * <p>
 * The default converter for {@link Number} is {@link Converter#NUMBER}. It selects {@link Double} if the value contains a decimal point and {@link Long}
 * otherwise. To parse scientific notation with or without a decimal point, use {@code Double.class}. For decimal arithmetic, use {@code BigDecimal.class}.
 * </p>
 *
 * <p>
 * An {@link Option} retains its type during serialization, but its explicit converter is transient. After deserialization, {@link Option#getConverter()}
 * uses the default type handler. To restore a custom converter, call {@link Option#setConverter(Converter)} before converting argument values.
 * </p>
 *
 * <p>
 * The default converter for {@link FileInputStream} opens the named file each time it converts a value, and the caller must close the returned stream. As
 * with {@link FileInputStream#FileInputStream(String)}, opening a special file such as a named pipe can block.
 * </p>
 */
public class TypeHandler {

    /**
     * The default TypeHandler.
     */
    private static final TypeHandler DEFAULT = new TypeHandler();

    /** Value of hex conversion of strings. */
    private static final int HEX_RADIX = 16;

    /**
     * Returns the class whose name is {@code className}.
     * <p>
     * Do not pass a class name from an untrusted source, see {@link Converter#CLASS}.
     * </p>
     *
     * @param className The class name.
     * @return The class if it is found.
     * @throws ParseException if the class could not be found.
     */
    public static Class<?> createClass(final String className) throws ParseException {
        return createValue(className, Class.class);
    }

    /**
     * Converts the specified string to a date using {@link Converter#DATE}.
     *
     * @param string The date string.
     * @return The converted date.
     * @throws IllegalArgumentException if the string cannot be converted to a date.
     */
    public static Date createDate(final String string) {
        return createValueUnchecked(string, Date.class);
    }

    /**
     * Creates a default converter map.
     *
     * @return A default converter map.
     * @since 1.7.0
     */
    public static Map<Class<?>, Converter<?, ? extends Throwable>> createDefaultMap() {
        return putDefaultMap(new HashMap<>());
    }

    /**
     * Returns the File represented by {@code string}.
     *
     * @param string The File location.
     * @return The file represented by {@code string}.
     */
    public static File createFile(final String string) {
        return createValueUnchecked(string, File.class);
    }

    /**
     * Creates the File[] represented by {@code string}.
     *
     * <p>
     * This method is not yet implemented and always throws an {@link UnsupportedOperationException}.
     * </p>
     *
     * @param string The paths to the files.
     * @return The File[] represented by {@code string}.
     * @throws UnsupportedOperationException always.
     * @deprecated Without replacement.
     */
    @Deprecated // since 1.7.0
    public static File[] createFiles(final String string) {
        // to implement/port:
        // return FileW.findFiles(string);
        throw new UnsupportedOperationException("Not yet implemented");
    }

    /**
     * Converts a string to a number using {@link Converter#NUMBER}.
     *
     * @param string The string to convert.
     * @return A {@link Double} if the string contains {@code '.'}, otherwise a {@link Long}.
     * @throws ParseException if the selected conversion fails.
     * @deprecated Since 1.7.0, use {@link #createValue(String, Class) createValue(string, Number.class)}.
     */
    @Deprecated // since 1.7.0
    public static Number createNumber(final String string) throws ParseException {
        return createValue(string, Number.class);
    }

    /**
     * Creates an Object from the class name and empty constructor.
     * <p>
     * This initializes the named class and runs its public no-argument constructor. Do not pass a class name from an untrusted source, see
     * {@link Converter#OBJECT}.
     * </p>
     *
     * @param className The argument value.
     * @return The initialized object.
     * @throws ParseException if the class could not be found or the object could not be created.
     * @deprecated Use {@link #createValue(String, Class)}.
     */
    @Deprecated // since 1.7.0
    public static Object createObject(final String className) throws ParseException {
        return createValue(className, Object.class);
    }

    /**
     * Creates the URL represented by {@code string}.
     *
     * @param string The URL string.
     * @return The URL in {@code string} is well-formed.
     * @throws ParseException if the URL in {@code string} is not well-formed.
     */
    public static URL createURL(final String string) throws ParseException {
        return createValue(string, URL.class);
    }

    /**
     * Creates the {@code Object} of type {@code clazz} with the value of {@code string}.
     *
     * @param string The command line value.
     * @param clazz  The class representing the type of argument.
     * @param <T>    type of argument.
     * @return The instance of {@code clazz} initialized with the value of {@code string}.
     * @throws ParseException if the value creation for the given class threw an exception.
     */
    public static <T> T createValue(final String string, final Class<T> clazz) throws ParseException {
        try {
            return getDefault().getConverter(clazz).apply(string);
        } catch (final Exception e) {
            throw ParseException.wrap(e);
        }
    }

    /**
     * Creates the {@code Object} of type {@code obj} with the value of {@code string}.
     *
     * @param string The command line value.
     * @param obj    The type of argument.
     * @return The instance of {@code obj} initialized with the value of {@code string}.
     * @throws ParseException if the value creation for the given object type failed.
     * @deprecated Use {@link #createValue(String, Class)}.
     */
    @Deprecated // since 1.7.0
    public static Object createValue(final String string, final Object obj) throws ParseException {
        return createValue(string, (Class<?>) obj);
    }

    /**
     * Delegates to {@link #createValue(String, Class)} throwing IllegalArgumentException instead of ParseException.
     *
     * @param string The command line value.
     * @param clazz  The class representing the type of argument.
     * @param <T>    type of argument.
     * @return The instance of {@code clazz} initialized with the value of {@code string}.
     * @throws IllegalArgumentException if the value creation for the given class threw an exception.
     */
    private static <T> T createValueUnchecked(final String string, final Class<T> clazz) {
        try {
            return createValue(string, clazz);
        } catch (final ParseException e) {
            throw new IllegalArgumentException(e);
        }
    }

    /**
     * Gets the default TypeHandler.
     *
     * @return The default TypeHandler.
     * @since 1.7.0
     */
    public static TypeHandler getDefault() {
        return DEFAULT;
    }

    /**
     * Returns the opened FileInputStream represented by {@code string}.
     * <p>
     * The caller must close the returned stream.
     * </p>
     *
     * @param string The file location.
     * @return The file input stream represented by {@code string}.
     * @throws ParseException if the file is not exist or not readable.
     * @deprecated Use {@link #createValue(String, Class)}.
     */
    @Deprecated // since 1.7.0
    public static FileInputStream openFile(final String string) throws ParseException {
        return createValue(string, FileInputStream.class);
    }

    private static Map<Class<?>, Converter<?, ? extends Throwable>> putDefaultMap(final Map<Class<?>, Converter<?, ? extends Throwable>> map) {
        map.put(Object.class, Converter.OBJECT);
        map.put(Class.class, Converter.CLASS);
        map.put(Date.class, Converter.DATE);
        map.put(File.class, Converter.FILE);
        map.put(Path.class, Converter.PATH);
        map.put(Number.class, Converter.NUMBER);
        map.put(URL.class, Converter.URL);
        map.put(FileInputStream.class, (ResourceConverter<FileInputStream, FileNotFoundException>) FileInputStream::new);
        map.put(Long.class, Long::parseLong);
        map.put(Integer.class, Integer::parseInt);
        map.put(Short.class, Short::parseShort);
        map.put(Byte.class, Byte::parseByte);
        map.put(Character.class, s -> {
            if (s.startsWith("\\u")) {
                final int codePoint = Integer.parseInt(s.substring(2), HEX_RADIX);
                if (!Character.isBmpCodePoint(codePoint)) {
                    throw new IllegalArgumentException("Code point U+" + Integer.toHexString(codePoint) + " does not fit in a char");
                }
                if (Character.isSurrogate((char) codePoint)) {
                    throw new IllegalArgumentException("Code point U+" + Integer.toHexString(codePoint) + " is a UTF-16 surrogate");
                }
                return (char) codePoint;
            }
            return s.charAt(0);
        });
        map.put(Double.class, Double::parseDouble);
        map.put(Float.class, Float::parseFloat);
        map.put(BigInteger.class, BigInteger::new);
        map.put(BigDecimal.class, BigDecimal::new);
        return map;
    }

    /**
     * Map of Class to Converter.
     * <p>
     * For each entry, that Class' type must match the Converter's first type.
     * </p>
     */
    private final Map<Class<?>, Converter<?, ? extends Throwable>> converterMap;

    /**
     * Constructs a default initialized instance.
     */
    public TypeHandler() {
        this(createDefaultMap());
    }

    /**
     * Constructs a default initialized instance.
     * <p>
     * For each entry, that Class' type must match the Converter's first type.
     * </p>
     *
     * @param converterMap The converter map, not null.
     * @since 1.7.0
     */
    public TypeHandler(final Map<Class<?>, Converter<?, ? extends Throwable>> converterMap) {
        this.converterMap = Objects.requireNonNull(converterMap, "converterMap");
    }

    /**
     * Gets the registered converter for the Class, or {@link Converter#DEFAULT} if absent.
     *
     * @param <T>   The Class parameter type.
     * @param clazz The Class to get the Converter for.
     * @return The registered converter if any, {@link Converter#DEFAULT} otherwise.
     * @since 1.7.0
     */
    @SuppressWarnings("unchecked") // returned value will have type T because it is fixed by clazz
    public <T> Converter<T, ?> getConverter(final Class<T> clazz) {
        return (Converter<T, ?>) converterMap.getOrDefault(clazz, Converter.DEFAULT);
    }

}
