package net.javacrumbs.jsonunit.core.internal;

import java.util.Collection;
import java.util.stream.Stream;
import net.javacrumbs.jsonunit.core.Option;

class PathOptionMatcher {
    private final PathMatcher pathMatcher;
    private final Option option;

    /**
     *  true if this option is added, false if removed
     */
    private final boolean added;

    private PathOptionMatcher(Collection<String> paths, Option option, boolean added, Node document) {
        this.pathMatcher = PathMatcher.create(paths, document);
        this.option = option;
        this.added = added;
    }

    static Stream<PathOptionMatcher> createMatchersFromPathOption(PathOption pathOption, Node document) {
        return pathOption.getOptions().stream()
                .map(option -> new PathOptionMatcher(pathOption.getPaths(), option, pathOption.isIncluded(), document));
    }

    public boolean matches(Path path) {
        return pathMatcher.matches(path);
    }

    public Option getOption() {
        return option;
    }

    boolean isAdded() {
        return added;
    }
}
