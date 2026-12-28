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
package net.javacrumbs.jsonunit.core.internal;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** Compiled selectors match structured addresses; expressions never become configuration paths. */
abstract class PathMatcher {
    abstract boolean matches(Path path);

    final boolean matches(String path) {
        return matches(Path.create(path));
    }

    static PathMatcher create(@Nullable Collection<String> paths) {
        return create(paths, Node.MISSING_NODE);
    }

    static PathMatcher create(@Nullable Collection<String> paths, Node document) {
        List<PathMatcher> matchers = paths == null
                ? List.of()
                : paths.stream().map(path -> compile(path, document)).toList();
        return new PathMatcher() {
            @Override
            boolean matches(Path path) {
                return matchers.stream().anyMatch(matcher -> matcher.matches(path));
            }
        };
    }

    static PathMatcher create(String path) {
        return compile(path, Node.MISSING_NODE);
    }

    private static PathMatcher compile(String expression, Node document) {
        if (!expression.startsWith("$")) return legacy(expression);
        JsonPath.compile(expression); // Validate the complete expression, including opaque predicates.
        List<PathParser.Token> tokens = PathParser.tokens(expression);
        int lastComplex = -1;
        for (int i = 0; i < tokens.size(); i++) {
            PathParser.Token token = tokens.get(i);
            if (!token.simple() || (token.segment() instanceof PathSegment.Index index && index.index() < 0)) {
                lastComplex = i;
                if (token.expression().equals("..") && i + 1 < tokens.size()) lastComplex = ++i;
            }
        }
        if (lastComplex < 0) {
            // Plain paths historically also accept a literal root property named "$".
            List<List<PathSegment>> prefixes =
                    tokens.isEmpty() ? List.of(List.of()) : List.of(List.of(), List.of(new PathSegment.Property("$")));
            return new PatternMatcher(prefixes, tokens, false);
        }

        // Resolve only the selecting prefix against actual. The trailing path can match a missing child.
        int suffixStart = lastComplex + 1;
        String prefix = suffixStart == tokens.size()
                ? expression
                : expression.substring(0, tokens.get(suffixStart).start());
        List<List<PathSegment>> parents = resolve(prefix, document);
        return new PatternMatcher(parents, tokens.subList(suffixStart, tokens.size()), false);
    }

    private static PathMatcher legacy(String expression) {
        String regex = java.util.Arrays.stream(expression.split(java.util.regex.Pattern.quote("[*]"), -1))
                .map(java.util.regex.Pattern::quote)
                .collect(Collectors.joining("\\[\\d+\\]"));
        var pattern = java.util.regex.Pattern.compile(regex);
        return new PathMatcher() {
            @Override
            boolean matches(Path path) {
                return pattern.matcher(path.getFullPath()).matches();
            }
        };
    }

    private static List<List<PathSegment>> resolve(String expression, Node document) {
        if (document.isMissingNode() || document.isNull()) return List.of();
        var configuration = com.jayway.jsonpath.Configuration.builder()
                .options(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS)
                .build();
        List<String> matches =
                JsonPath.using(configuration).parse(document.getValue()).read(expression);
        return matches.stream().map(PathParser::address).toList();
    }

    private static final class PatternMatcher extends PathMatcher {
        private final Set<List<PathSegment>> prefixes;
        private final List<PathParser.Token> steps;
        private final boolean arrayWildcardsOnly;

        private PatternMatcher(
                List<List<PathSegment>> prefixes, List<PathParser.Token> steps, boolean arrayWildcardsOnly) {
            this.prefixes = prefixes.stream().map(List::copyOf).collect(Collectors.toUnmodifiableSet());
            this.steps = List.copyOf(steps);
            this.arrayWildcardsOnly = arrayWildcardsOnly;
        }

        @Override
        boolean matches(Path path) {
            List<PathSegment> address = path.address();
            int prefixLength = address.size() - steps.size();
            if (prefixLength < 0 || !prefixes.contains(address.subList(0, prefixLength))) return false;
            for (int i = 0; i < steps.size(); i++) {
                PathParser.Token step = steps.get(i);
                PathSegment actual = address.get(prefixLength + i);
                if (step.wildcard()) {
                    if (arrayWildcardsOnly && !(actual instanceof PathSegment.Index)) return false;
                } else if (!actual.equals(step.segment())) return false;
            }
            return true;
        }
    }
}
