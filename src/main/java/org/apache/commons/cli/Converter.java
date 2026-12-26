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
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The definition of the functional interface to call when doing a conversion. Like {@code Function<String,T>} but can throw an Exception.
 *
 * @param <T> The return type for the function.
 * @param <E> The kind of thrown exception or error.
 * @since 1.7.0
 */
@FunctionalInterface
public interface Converter<T, E extends Exception> {
    // See also Apache Commons Lang FailableFunction

    /**
     * The default converter does nothing.
     */
    Converter<?, RuntimeException> DEFAULT = s -> s;

    /**
     * Converts a String to a {@link Class}. Calls {@link Class#forName(String, boolean, ClassLoader)} with {@code initialize} set to {@code false} so that
     * resolving the name does not by itself trigger the class's static initializer.
     * <p>
     * The value can name any class visible to the class loader of this library. Do not apply this converter, the default for options of type {@link Class},
     * to values from an untrusted source.
     * </p>
     */
    Converter<Class<?>, ClassNotFoundException> CLASS = s -> Class.forName(s, false, Converter.class.getClassLoader());

    /**
     * Converts a String to a {@link File}. Calls {@link File#File(String)}.
     */
    Converter<File, NullPointerException> FILE = File::new;

    /**
     * Converts a String to a {@link Path}. Calls {@link Paths#get(String, String...)}.
     */
    Converter<Path, InvalidPathException> PATH = Paths::get;

    /**
     * Converts a string to a {@link Number}.
     *
     * <p>
     * If the string contains a decimal point ({@code '.'}), this converter calls {@link Double#valueOf(String)}.
     * Otherwise, it calls {@link Long#valueOf(String)}. The selected method determines which input formats are accepted.
     * </p>
     *
     * <p>
     * For example, {@code "1.2e3"} yields a {@link Double} with the value {@code 1200.0}, while {@code "1e3"} has no decimal point,
     * so {@code Long.valueOf("1e3")} throws a {@link NumberFormatException}.
     * </p>
     */
    Converter<Number, NumberFormatException> NUMBER = s -> s.indexOf('.') != -1 ? (Number) Double.valueOf(s) : (Number) Long.valueOf(s);

    /**
     * Converts a class name to an instance of the class. Uses the Class converter to find the class and then call the default constructor.
     * <p>
     * Creating the instance initializes the named class and runs its public no-argument constructor, so the value decides which code runs. Do not apply this
     * converter, the default for options of type {@link Object}, to values from an untrusted source.
     * </p>
     *
     * @see #CLASS
     */
    Converter<Object, ReflectiveOperationException> OBJECT = s -> CLASS.apply(s).getConstructor().newInstance();

    /**
     * Converts a String to a {@link URL}. Calls {@link URL#URL(String)}.
     */
    Converter<URL, MalformedURLException> URL = URL::new;

    /**
     * Converts a String to a {@link Date} using the format string Form "EEE MMM dd HH:mm:ss zzz yyyy".
     */
    Converter<Date, java.text.ParseException> DATE = s -> {
        final String pattern = "EEE MMM dd HH:mm:ss zzz yyyy";
        final SimpleDateFormat format = new SimpleDateFormat(pattern);
        // reject out-of-range fields (for example "Feb 30") instead of silently rolling them over.
        format.setLenient(false);
        // SimpleDateFormat.parse(String) stops at the first character it cannot use and ignores any
        // trailing text, so "<valid date> garbage" would be accepted. Parse from an explicit position
        // and reject the value unless the whole string is consumed.
        final ParsePosition pos = new ParsePosition(0);
        Date date = format.parse(s, pos);
        if (date == null) {
            // Date.toString() always emits English month/day names, so fall back to Locale.ENGLISH
            // when the default locale rejects the documented format. Only retry when the default
            // locale matched nothing; a partial match is a trailing-text failure, handled below.
            final SimpleDateFormat englishFormat = new SimpleDateFormat(pattern, Locale.ENGLISH);
            englishFormat.setLenient(false);
            pos.setIndex(0);
            pos.setErrorIndex(-1);
            date = englishFormat.parse(s, pos);
        }
        if (date == null || pos.getIndex() != s.length()) {
            final int errorIndex = pos.getErrorIndex() >= 0 ? pos.getErrorIndex() : pos.getIndex();
            throw new java.text.ParseException(String.format("Unparseable date: \"%s\"", s), errorIndex);
        }
        return date;
    };

    /**
     * Applies the conversion function to the String argument.
     *
     * @param string The String to convert.
     * @return The Object from the conversion.
     * @throws E on error.
     */
    T apply(String string) throws E;
}
