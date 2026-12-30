package net.javacrumbs.jsonunit.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.javacrumbs.jsonunit.core.internal.PathOption;

/**
 * Everything for {@link Configuration#when(PathsParam, ApplicableForPath...)}
 */
public class ConfigurationWhen {
    private ConfigurationWhen() {}

    /**
     * Selects a path for actions such as {@link #then}, {@link #thenNot}, or {@link #thenIgnore}.
     * See {@link PathsParam} for path syntax and JsonPath evaluation.
     *
     * @see #paths
     */
    public static PathsParam path(String path) {
        return new PathsParam(path);
    }

    /**
     * Selects multiple paths for the same actions.
     * See {@link PathsParam} for path syntax and JsonPath evaluation.
     */
    public static PathsParam paths(String... paths) {
        return new PathsParam(paths);
    }

    /**
     * Selects the root of the JSON value.
     */
    public static PathsParam rootPath() {
        return path("");
    }

    /**
     * Applies specified options to the object. Use {@link #thenNot} to explicitly remove options from the path.
     * <br/>
     * When passing a path, options {@link Option#TREATING_NULL_AS_ABSENT} and {@link Option#IGNORING_VALUES} expect
     * paths to the fields that should be treated as absent or have their values ignored.
     * Example: {@code when(path("a.b"), then(TREATING_NULL_AS_ABSENT))} for JSON
     * {@code {"a": {"b": null}}}.
     * <br/>
     * For other options, specify the path to the object or array the option applies to.
     * For example, {@code when(path("a.array"), then(IGNORING_ARRAY_ORDER))} applies to
     * {@code {"a": {"array": [1, 2, 3]}}}.
     *
     */
    public static ApplicableForPath then(Option first, Option... next) {
        return new OptionsParam(true, first, next);
    }

    /**
     * Explicitly remove options from the objects.
     * @see #then
     */
    public static ApplicableForPath thenNot(Option first, Option... next) {
        return new OptionsParam(false, first, next);
    }

    /**
     * Ignores the selected paths completely, as in
     * {@code when(paths("[*].b", "[*].c"), thenIgnore())}.
     * See {@link PathsParam} for path syntax and JsonPath evaluation.
     */
    public static ApplicableForPath thenIgnore() {
        return new IgnoredParam();
    }

    /**
     * Paths to which actions are applied. Create an instance with {@link ConfigurationWhen#path(String)},
     * {@link ConfigurationWhen#paths(String...)} or {@link ConfigurationWhen#rootPath()}.
     * <p>
     * Legacy paths can use {@code [*]} to match any array index. In APIs that support
     * JsonPath, paths starting with {@code $} are evaluated against the actual value only.
     * They are never evaluated against the expected value. The resulting paths determine
     * where the actions apply.
     * <p>
     * For example, {@code $.store.book[0]} selects no path if the first book is absent
     * from the actual value, even if it is present in the expected value.
     * <p>
     * More complex JSON paths, such as {@code $.store.book[?(@.price < 10)]}, only make
     * sense when evaluated against the actual document. Otherwise, some JsonPaths would
     * have to be evaluated against the actual document only and some against both documents.
     * <p>
     * To ignore a path regardless of its presence in the actual value, use a legacy path
     * such as {@code store.book[0]} with {@link ConfigurationWhen#thenIgnore()}.
     */
    public static class PathsParam {
        private final List<String> paths;

        private PathsParam(String path) {
            this.paths = Collections.singletonList(path);
        }

        private PathsParam(String... paths) {
            this.paths = Arrays.asList(paths);
        }

        List<String> getPaths() {
            return paths;
        }

        Configuration apply(Configuration configuration, ApplicableForPath action) {
            return action.applyForPaths(configuration, this);
        }
    }

    public interface ApplicableForPath {

        Configuration applyForPaths(Configuration configuration, PathsParam pathsParam);
    }

    static class OptionsParam implements ApplicableForPath {
        private final EnumSet<Option> options;
        private final boolean included;

        private OptionsParam(boolean included, Option first, Option... next) {
            this.options = EnumSet.of(first, next);
            this.included = included;
        }

        @Override
        public Configuration applyForPaths(Configuration configuration, PathsParam pathsParam) {
            return configuration.addPathOption(new PathOption(pathsParam.getPaths(), options, included));
        }
    }

    static class IgnoredParam implements ApplicableForPath {
        private IgnoredParam() {}

        @Override
        public Configuration applyForPaths(Configuration configuration, PathsParam pathsParam) {
            Set<String> ignoredPaths = new HashSet<>(configuration.getPathsToBeIgnored());
            ignoredPaths.addAll(pathsParam.paths);
            return configuration.whenIgnoringPaths(ignoredPaths);
        }
    }
}
