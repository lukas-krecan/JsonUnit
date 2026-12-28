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

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.javacrumbs.jsonunit.core.Configuration;
import net.javacrumbs.jsonunit.core.Option;

/** Document-bound matching state. The original, reusable configuration is never rewritten. */
final class ComparisonPlan {
    private final PathMatcher ignoredPaths;
    private final Map<Option, List<PathOptionMatcher>> options;

    ComparisonPlan(Configuration configuration, Node actualDocument) {
        ignoredPaths = PathMatcher.create(configuration.getPathsToBeIgnored(), actualDocument);
        options = configuration.getPathOptions().stream()
                .flatMap(option -> PathOptionMatcher.createMatchersFromPathOption(option, actualDocument))
                .collect(Collectors.groupingBy(PathOptionMatcher::getOption));
    }

    boolean ignores(Path path) {
        return ignoredPaths.matches(path);
    }

    boolean hasOption(Path path, Option option, Configuration configuration) {
        boolean enabled = configuration.getOptions().contains(option);
        for (PathOptionMatcher matcher : options.getOrDefault(option, List.of())) {
            if (matcher.matches(path)) enabled = matcher.isAdded();
        }
        return enabled;
    }
}
