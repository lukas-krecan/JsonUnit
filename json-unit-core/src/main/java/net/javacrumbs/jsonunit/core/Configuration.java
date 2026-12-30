/**
 * Copyright 2009-2019 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.javacrumbs.jsonunit.core;

import static java.util.Arrays.asList;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.javacrumbs.jsonunit.core.ConfigurationWhen.ApplicableForPath;
import net.javacrumbs.jsonunit.core.ConfigurationWhen.PathsParam;
import net.javacrumbs.jsonunit.core.internal.DefaultNumberComparator;
import net.javacrumbs.jsonunit.core.internal.PathOption;
import net.javacrumbs.jsonunit.core.listener.DifferenceListener;
import org.hamcrest.Matcher;
import org.jspecify.annotations.Nullable;

/**
 * Comparison configuration. Immutable.
 */
public class Configuration {
    private static final DifferenceListener DUMMY_LISTENER = (difference, context) -> {};

    private static final String DEFAULT_IGNORE_PLACEHOLDER = "${json-unit.ignore}";
    private static final String ALTERNATIVE_IGNORE_PLACEHOLDER = "#{json-unit.ignore}";
    private static final DefaultNumberComparator DEFAULT_NUMBER_COMPARATOR = new DefaultNumberComparator();
    private static final Configuration EMPTY_CONFIGURATION = new Configuration(
            null,
            Options.empty(),
            DEFAULT_IGNORE_PLACEHOLDER,
            Matchers.empty(),
            Collections.emptySet(),
            DUMMY_LISTENER,
            Collections.emptyList(),
            DEFAULT_NUMBER_COMPARATOR);
    private final @Nullable BigDecimal tolerance;
    private final Options options;
    private final String ignorePlaceholder;
    private final Matchers matchers;
    private final List<PathOption> pathOptions;
    private final Set<String> pathsToBeIgnored;
    private final DifferenceListener differenceListener;
    private final NumberComparator numberComparator;

    private Configuration(
            @Nullable BigDecimal tolerance,
            Options options,
            String ignorePlaceholder,
            Matchers matchers,
            Set<String> pathsToBeIgnored,
            DifferenceListener differenceListener,
            List<PathOption> pathOptions,
            NumberComparator numberComparator) {
        this.tolerance = tolerance;
        this.options = options;
        this.ignorePlaceholder = ignorePlaceholder;
        this.matchers = matchers;
        this.pathsToBeIgnored = pathsToBeIgnored;
        this.pathOptions = pathOptions;
        this.differenceListener = differenceListener;
        this.numberComparator = numberComparator;
    }

    /**
     * Returns an empty configuration.
     */
    public static Configuration empty() {
        return EMPTY_CONFIGURATION;
    }

    /**
     * Sets numerical comparison tolerance.
     *
     */
    public Configuration withTolerance(@Nullable BigDecimal tolerance) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Sets numerical comparison tolerance.
     *
     */
    public Configuration withTolerance(double tolerance) {
        return withTolerance(BigDecimal.valueOf(tolerance));
    }

    /**
     * Adds comparison options.
     *
     */
    public Configuration when(Option first, Option... next) {
        return withOptions(first, next);
    }

    /**
     * Adds comparison options.
     *
     */
    public Configuration withOptions(Option first, Option... next) {
        return new Configuration(
                tolerance,
                options.with(first, next),
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Adds comparison options.
     */
    public Configuration withOptions(Collection<Option> optionsToAdd) {
        return new Configuration(
                tolerance,
                options.with(optionsToAdd),
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    public Configuration resetOptions() {
        return new Configuration(
                tolerance,
                Options.empty(),
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Defines general comparison options. See {@link ConfigurationWhen#path} for some examples.
     *
     * @param object an object to apply actions, e.g. {@link ConfigurationWhen#path}, {@link ConfigurationWhen#rootPath}.
     * @param actions actions to be applied on the object.
     *
     * @see ConfigurationWhen#path
     */
    public final Configuration when(PathsParam object, ApplicableForPath... actions) {
        Configuration configuration = this;
        for (ApplicableForPath action : actions) {
            configuration = object.apply(configuration, action);
        }
        return configuration;
    }

    Configuration addPathOption(PathOption pathOption) {
        List<PathOption> newOptions = new ArrayList<>(this.pathOptions);
        newOptions.add(pathOption);
        return withPathOptions(newOptions);
    }

    public Configuration withPathOptions(List<PathOption> pathOptions) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                List.copyOf(pathOptions),
                numberComparator);
    }

    /**
     * Makes JsonUnit ignore the specified paths in the actual value. If a path matches,
     * it is completely ignored. It may be missing, null, or have any value.
     * <p>
     * APIs that support JsonPath evaluate paths starting with {@code $} against the
     * actual value only. The expression is never evaluated against the expected value.
     * All matching paths are ignored.
     * <p>
     * For example, {@code $.store.book[0]} is evaluated against the actual document.
     * If the element at the path is absent from the actual JSON, the path is not ignored,
     * even if it is present in the expected JSON.
     * <p>
     * The reason is that more complex JSON paths, such as
     * {@code $.store.book[?(@.price < 10)]}, only make sense when evaluated against the
     * actual document. Otherwise, we would have to evaluate some JsonPaths only against
     * the actual document and some against both documents.
     * <p>
     * To ignore the path regardless of its presence in the actual value, use the
     * legacy path {@code store.book[0]}.
     * <p>
     * Other paths are treated as legacy paths and ignored even if they do not match
     * anything in the actual value. The {@code [*]} placeholder matches any array index.
     */
    public Configuration whenIgnoringPaths(Collection<String> pathsToBeIgnored) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers,
                Set.copyOf(pathsToBeIgnored),
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Makes JsonUnit ignore the specified paths in the actual value. If a path matches,
     * it is completely ignored. It may be missing, null, or have any value.
     * <p>
     * APIs that support JsonPath evaluate paths starting with {@code $} against the
     * actual value only. The expression is never evaluated against the expected value.
     * All matching paths are ignored.
     * <p>
     * For example, {@code $.store.book[0]} is evaluated against the actual document.
     * If the element at the path is absent from the actual JSON, the path is not ignored,
     * even if it is present in the expected JSON.
     * <p>
     * The reason is that more complex JSON paths, such as
     * {@code $.store.book[?(@.price < 10)]}, only make sense when evaluated against the
     * actual document. Otherwise, we would have to evaluate some JsonPaths only against
     * the actual document and some against both documents.
     * <p>
     * Other paths are treated as legacy paths and ignored even if they do not match
     * anything in the actual value. The {@code [*]} placeholder matches any array index.
     */
    public Configuration whenIgnoringPaths(String... pathsToBeIgnored) {
        return whenIgnoringPaths(asList(pathsToBeIgnored));
    }

    /**
     * Sets ignore placeholder.
     *
     */
    public Configuration withIgnorePlaceholder(String ignorePlaceholder) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Adds a matcher to be used in ${json-unit.matches:matcherName} macro.
     *
     */
    public Configuration withMatcher(String matcherName, Matcher<?> matcher) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers.with(matcherName, matcher),
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Sets difference listener
     */
    public Configuration withDifferenceListener(DifferenceListener differenceListener) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    /**
     * Sets Number comparator
     */
    public Configuration withNumberComparator(NumberComparator numberComparator) {
        return new Configuration(
                tolerance,
                options,
                ignorePlaceholder,
                matchers,
                pathsToBeIgnored,
                differenceListener,
                pathOptions,
                numberComparator);
    }

    public static DifferenceListener dummyDifferenceListener() {
        return DUMMY_LISTENER;
    }

    public @Nullable Matcher<?> getMatcher(String matcherName) {
        return matchers.getMatcher(matcherName);
    }

    public @Nullable BigDecimal getTolerance() {
        return tolerance;
    }

    public Set<Option> getOptions() {
        return options.values();
    }

    public String getIgnorePlaceholder() {
        return ignorePlaceholder;
    }

    public List<PathOption> getPathOptions() {
        return pathOptions;
    }

    public Set<String> getPathsToBeIgnored() {
        return pathsToBeIgnored;
    }

    public DifferenceListener getDifferenceListener() {
        return differenceListener;
    }

    public NumberComparator getNumberComparator() {
        return numberComparator;
    }

    public boolean shouldIgnore(String expectedValue) {
        if (DEFAULT_IGNORE_PLACEHOLDER.equals(ignorePlaceholder)) {
            // special handling of default state. We want to support both # and $ before {json-unit.ignore} but do not
            // want to
            // override user specified value if any
            return DEFAULT_IGNORE_PLACEHOLDER.equals(expectedValue)
                    || ALTERNATIVE_IGNORE_PLACEHOLDER.equals(expectedValue);
        } else {
            return ignorePlaceholder.equals(expectedValue);
        }
    }
}
