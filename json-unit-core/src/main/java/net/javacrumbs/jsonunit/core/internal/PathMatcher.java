/**
 * Copyright 2009-2019 the original author or authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.javacrumbs.jsonunit.core.internal;

import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Matches paths against the paths encountered during comparison.
 * <ol>
 *     <li>SimplePathMatcher handles simple paths, including paths resolved from JsonPath
 *     expressions against the actual JSON value.</li>
 *     <li>ArrayWildcardMatcher handles legacy paths containing {@code [*]}.</li>
 * </ol>
 */
abstract sealed class PathMatcher {
    private static final PathMatcher EMPTY = new EmptyPathMatcher();

    abstract boolean matches(String pathToMatch);

    static PathMatcher create(@Nullable Collection<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return EMPTY;
        }
        List<PathMatcher> matchers = paths.stream().map(PathMatcher::create).toList();
        return new AggregatePathMatcher(matchers);
    }

    static PathMatcher create(String path) {
        if (path.contains("[*]")) {
            return new ArrayWildcardMatcher(path);
        } else {
            return new SimplePathMatcher(path);
        }
    }

    private static final class EmptyPathMatcher extends PathMatcher {
        @Override
        boolean matches(String pathToMatch) {
            return false;
        }
    }

    private static final class SimplePathMatcher extends PathMatcher {
        private final String path;

        SimplePathMatcher(String path) {
            this.path = path;
        }

        @Override
        boolean matches(String pathToMatch) {
            return path.equals(pathToMatch)
                || (path.startsWith("$.") && path.substring(2).equals(pathToMatch))
                || (path.startsWith("$[") && path.substring(1).equals(pathToMatch));
        }
    }

    /**
     * Matches {@code array[*].something} to {@code array[1].something}.
     * This class is used only for legacy {@code [*]} patterns.
     */
    private static final class ArrayWildcardMatcher extends PathMatcher {
        private final Pattern pattern;

        ArrayWildcardMatcher(String path) {
            StringBuilder regexp = new StringBuilder();
            int from = 0;
            int to;
            while ((to = path.indexOf("[*]", from)) >= 0) {
                regexp.append("\\Q").append(path, from, to).append("\\E").append("\\[\\d+\\]");
                from = to + 3; // length of the placeholder [*]
            }
            // End of the pattern if any
            if (from < path.length()) {
                regexp.append("\\Q").append(path.substring(from)).append("\\E");
            }
            pattern = Pattern.compile(regexp.toString());
        }

        @Override
        boolean matches(String pathToMatch) {
            return pattern.matcher(pathToMatch).matches();
        }
    }

    private static final class AggregatePathMatcher extends PathMatcher {
        private final Collection<PathMatcher> pathMatchers;

        private AggregatePathMatcher(Collection<PathMatcher> pathMatchers) {
            this.pathMatchers = pathMatchers;
        }

        @Override
        boolean matches(String path) {
            return pathMatchers.stream().anyMatch(pm -> pm.matches(path));
        }
    }

    record ExpectedStructuredPath(List<ExpectedPathSegment> segments) {
        boolean matches(StructuredPath structuredPath) {

        }
    }

    /** A concrete address component. Property names are never interpreted as path syntax. */
    sealed interface ExpectedPathSegment {
        record ExpectedProperty(String name) implements ExpectedPathSegment {
        }

        record ExpectedIndex(int index) implements ExpectedPathSegment {
        }

        record ExpectedAnyIndex() implements ExpectedPathSegment {}
    }
}
