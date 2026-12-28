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

/** A node address, its relative navigation, and the original actual document. */
public final class Path {
    private final String path;
    private final String pathPrefix;
    private final List<PathSegment> address;
    private final List<PathSegment> navigation;
    private final @Nullable Node document;
    private final List<Path> selectedElements;

    private Path(
            String path,
            String pathPrefix,
            List<PathSegment> address,
            List<PathSegment> navigation,
            @Nullable Node document,
            List<Path> selectedElements) {
        this.path = path;
        this.pathPrefix = pathPrefix;
        this.address = List.copyOf(address);
        this.navigation = List.copyOf(navigation);
        this.document = document;
        this.selectedElements = List.copyOf(selectedElements);
    }

    public static Path root() {
        return create("");
    }

    public static Path create(String path) {
        return create(path, "");
    }

    public static Path create(String path, String pathPrefix) {
        List<PathSegment> navigation = PathParser.plain(path);
        return new Path(
                path, pathPrefix, concat(PathParser.plain(pathPrefix), navigation), navigation, null, List.of());
    }

    public Path copy(String newPath) {
        return new Path(
                newPath,
                pathPrefix,
                concat(address.subList(0, address.size() - navigation.size()), PathParser.plain(newPath)),
                PathParser.plain(newPath),
                document,
                List.of());
    }

    public Path asPrefix() {
        return new Path("", getFullPath(), address, List.of(), document, selectedElements);
    }

    public Path withDocument(Node actualDocument) {
        return document == null
                ? new Path(path, pathPrefix, address, navigation, actualDocument, selectedElements)
                : this;
    }

    Node documentOr(Node actual) {
        return document == null ? actual : document;
    }

    List<PathSegment> address() {
        return address;
    }

    /** Preserves concrete source addresses when a JsonPath produces a projected array. */
    public Path selected(String display, String expression, List<String> matches, boolean definite) {
        List<Path> selected = matches.stream()
                .map(match -> appendAddress(PathParser.address(match)))
                .toList();
        List<PathSegment> selectedAddress = address;
        if (definite) {
            if (!selected.isEmpty()) {
                selectedAddress = selected.get(0).address;
            } else {
                List<PathParser.Token> tokens = PathParser.tokens(expression);
                if (tokens.stream().allMatch(token -> token.segment() != null)) {
                    selectedAddress = concat(address, PathParser.address(expression));
                }
            }
        }
        return new Path("", display, selectedAddress, List.of(), document, definite ? List.of() : selected);
    }

    private Path appendAddress(List<PathSegment> steps) {
        Path result = this;
        for (PathSegment step : steps) {
            if (step instanceof PathSegment.Property property) result = result.toField(property.name());
            else if (step instanceof PathSegment.Index index) result = result.toElement(index.index());
        }
        return result;
    }

    String getPath() {
        return path;
    }

    String getFullPath() {
        if (pathPrefix.isEmpty()) return path;
        if (path.startsWith("[")) return pathPrefix + path;
        return path.isEmpty() ? pathPrefix : pathPrefix + "." + path;
    }

    Path toField(String name) {
        PathSegment segment = new PathSegment.Property(name);
        return new Path(
                path.isEmpty() ? name : path + "." + name,
                pathPrefix,
                concat(address, List.of(segment)),
                concat(navigation, List.of(segment)),
                document,
                List.of());
    }

    Path toElement(int i) {
        PathSegment segment = new PathSegment.Index(i);
        List<PathSegment> childAddress = i >= 0 && i < selectedElements.size()
                ? selectedElements.get(i).address
                : concat(address, List.of(segment));
        return new Path(
                path + "[" + i + "]",
                pathPrefix,
                childAddress,
                concat(navigation, List.of(segment)),
                document,
                List.of());
    }

    Path length() {
        return toField("length()");
    }

    public Path to(String name) {
        Path appended = appendAddress(PathParser.plain(name));
        String display = path.isEmpty() || name.startsWith("[") ? path + name : path + "." + name;
        return new Path(
                display, pathPrefix, appended.address, appended.navigation, document, appended.selectedElements);
    }

    @Override
    public String toString() {
        return getFullPath();
    }

    Node getNode(Node root) {
        Node node = root;
        for (PathSegment step : navigation) {
            if (step instanceof PathSegment.Property property) {
                node = node.get(property.name());
            } else if (step instanceof PathSegment.Index index) {
                node = node.element(index.index() < 0 ? node.size() + index.index() : index.index());
            }
        }
        return node;
    }

    private static <T> List<T> concat(List<T> first, List<T> second) {
        List<T> result = new ArrayList<>(first);
        result.addAll(second);
        return List.copyOf(result);
    }
}
