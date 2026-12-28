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
package net.javacrumbs.jsonunit.jsonpath;

import static com.jayway.jsonpath.JsonPath.using;

import com.jayway.jsonpath.PathNotFoundException;
import net.javacrumbs.jsonunit.core.Configuration;
import net.javacrumbs.jsonunit.core.internal.JsonUtils;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public class InternalJsonPathUtils {
    private InternalJsonPathUtils() {}

    /**
     * Compatibility entry point. Selectors are now resolved when the comparison is created.
     * The configuration remains reusable across documents.
     *
     * @deprecated Comparison prepares selectors automatically.
     */
    @Deprecated
    @SuppressWarnings("InlineMeSuggester")
    public static Configuration resolveJsonPaths(@Nullable Object json, Configuration configuration) {
        return configuration;
    }

    @SuppressWarnings("TypeParameterUnusedInFormals")
    static <T> T readValue(com.jayway.jsonpath.Configuration conf, @Nullable Object json, String path) {
        if (json instanceof String string) {
            return using(conf).parse(string).read(path);
        } else if (json == null) {
            throw new PathNotFoundException("Path not found in <null>");
        } else {
            return using(conf)
                    .parse(JsonUtils.convertToJson(json, "actual").getValue())
                    .read(path);
        }
    }

    // Display formatting only. Matching uses structured addresses.
    static String fromBracketNotation(String path) {
        return path.replace("['", ".").replace("']", "");
    }
}
