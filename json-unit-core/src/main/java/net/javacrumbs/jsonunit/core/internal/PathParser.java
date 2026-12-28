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

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Parses addresses and identifies simple steps without interpreting JsonPath predicates. */
public final class PathParser {
    private PathParser() {}

    public record Token(
            String expression, int start, @Nullable PathSegment segment, boolean wildcard) {
        boolean simple() {
            return segment != null || wildcard;
        }
    }

    /** The input is the original expression, not a string reconstructed by JsonPath. */
    public static List<Token> tokens(String path) {
        List<Token> result = new ArrayList<>();
        int i = path.startsWith("$") ? 1 : 0;
        while (i < path.length()) {
            int start = i;
            if (path.startsWith("..", i)) {
                result.add(new Token("..", i, null, false));
                i += 2;
                continue;
            }
            if (path.charAt(i) == '.') {
                i++;
                if (i == path.length()) break;
            }
            if (path.charAt(i) == '[') {
                int end = bracketEnd(path, i);
                String body = path.substring(i + 1, end).trim();
                PathSegment segment = bracketSegment(body);
                result.add(new Token(path.substring(start, end + 1), start, segment, body.equals("*")));
                i = end + 1;
            } else {
                int nameStart = i;
                while (i < path.length() && path.charAt(i) != '.' && path.charAt(i) != '[') {
                    if (path.charAt(i) == '\\' && i + 1 < path.length()) i++;
                    i++;
                }
                String name = path.substring(nameStart, i);
                boolean wildcard = name.equals("*");
                PathSegment segment = wildcard || name.contains("(") ? null : new PathSegment.Property(name);
                result.add(new Token(path.substring(start, i), start, segment, wildcard));
            }
        }
        return List.copyOf(result);
    }

    private static int bracketEnd(String path, int start) {
        int depth = 0;
        char quote = 0;
        boolean regex = false;
        for (int i = start; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '\\') {
                i++;
            } else if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (regex) {
                if (c == '/') regex = false;
            } else if (c == '\'' || c == '"') {
                quote = c;
            } else if (c == '/') {
                regex = true;
            } else if (c == '[') {
                depth++;
            } else if (c == ']' && --depth == 0) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unclosed bracket in path: " + path);
    }

    private static @Nullable PathSegment bracketSegment(String body) {
        if (body.matches("-?[0-9]+")) return new PathSegment.Index(Integer.parseInt(body));
        if (body.length() >= 2 && (body.charAt(0) == '\'' || body.charAt(0) == '"')) {
            char quote = body.charAt(0);
            StringBuilder name = new StringBuilder();
            for (int i = 1; i < body.length(); i++) {
                char c = body.charAt(i);
                if (c == quote) {
                    return i == body.length() - 1 ? new PathSegment.Property(name.toString()) : null;
                }
                if (c == '\\' && i + 1 < body.length()) {
                    c = body.charAt(++i);
                    switch (c) {
                        case 'n' -> c = '\n';
                        case 'r' -> c = '\r';
                        case 't' -> c = '\t';
                        case 'b' -> c = '\b';
                        case 'f' -> c = '\f';
                        case 'u' -> {
                            c = (char) Integer.parseInt(body.substring(i + 1, i + 5), 16);
                            i += 4;
                        }
                        default -> {}
                    }
                }
                name.append(c);
            }
        }
        return null;
    }

    static List<PathSegment> plain(String path) {
        List<PathSegment> result = new ArrayList<>();
        StringBuilder name = new StringBuilder();
        int start = path.startsWith("$.") ? 2 : path.startsWith("$[") || path.equals("$") ? 1 : 0;
        for (int i = start; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '\\' && i + 1 < path.length() && path.charAt(i + 1) == '.') {
                name.append('.');
                i++;
            } else if (c == '.') {
                if (!name.isEmpty()) result.add(new PathSegment.Property(name.toString()));
                name.setLength(0);
            } else if (c == '['
                    && path.indexOf(']', i) >= 0
                    && path.substring(i + 1, path.indexOf(']', i)).matches("-?[0-9]+")) {
                if (!name.isEmpty()) result.add(new PathSegment.Property(name.toString()));
                name.setLength(0);
                int end = path.indexOf(']', i);
                result.add(new PathSegment.Index(Integer.parseInt(path.substring(i + 1, end))));
                i = end;
            } else {
                name.append(c);
            }
        }
        if (!name.isEmpty()) result.add(new PathSegment.Property(name.toString()));
        return List.copyOf(result);
    }

    public static List<PathSegment> address(String expression) {
        List<PathSegment> result = new ArrayList<>();
        for (Token token : tokens(expression)) {
            PathSegment segment = token.segment();
            if (segment == null) throw new IllegalArgumentException("Not a concrete path: " + expression);
            result.add(segment);
        }
        return List.copyOf(result);
    }
}
