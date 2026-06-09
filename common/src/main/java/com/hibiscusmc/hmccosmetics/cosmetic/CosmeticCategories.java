package com.hibiscusmc.hmccosmetics.cosmetic;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * A tree of cosmetic categories, mirroring the folder structure of the cosmetics
 * directory (or explicit {@code category:} overrides). Rebuilt after every
 * {@link Cosmetics#setup()}.
 */
public class CosmeticCategories {

    /** Category used for cosmetics with no source path and no explicit category (API-registered). */
    public static final String DEFAULT_CATEGORY = "other";

    private static CategoryNode root = new CategoryNode("", "");

    public static void rebuild() {
        CategoryNode newRoot = new CategoryNode("", "");
        for (Cosmetic cosmetic : Cosmetics.values()) {
            String category = cosmetic.getCategory();
            if (category == null) category = DEFAULT_CATEGORY;
            newRoot.insert(normalize(category), cosmetic);
        }
        root = newRoot;
    }

    @NotNull
    public static CategoryNode getRoot() {
        return root;
    }

    /**
     * Resolves a node by category path ("hats/event"). The empty path is the root.
     */
    @Nullable
    public static CategoryNode getNode(@NotNull String path) {
        String normalized = normalize(path);
        if (normalized.isEmpty()) return root;
        CategoryNode node = root;
        for (String segment : normalized.split("/")) {
            node = node.getChildren().get(segment);
            if (node == null) return null;
        }
        return node;
    }

    /**
     * Normalizes a category path: lowercase, forward slashes, no leading/trailing
     * slashes, no yml extension.
     */
    @NotNull
    public static String normalize(@NotNull String path) {
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        if (normalized.endsWith(".yml")) normalized = normalized.substring(0, normalized.length() - 4);
        else if (normalized.endsWith(".yaml")) normalized = normalized.substring(0, normalized.length() - 5);
        while (normalized.startsWith("/")) normalized = normalized.substring(1);
        while (normalized.endsWith("/")) normalized = normalized.substring(0, normalized.length() - 1);
        return normalized;
    }

    public static class CategoryNode {

        private final String path;
        private final String name;
        private final Map<String, CategoryNode> children = new TreeMap<>();
        private final List<Cosmetic> cosmetics = new ArrayList<>();

        private CategoryNode(@NotNull String path, @NotNull String name) {
            this.path = path;
            this.name = name;
        }

        /** Full category path of this node ("hats/event"); empty for the root. */
        @NotNull
        public String getPath() {
            return path;
        }

        /** The last path segment ("event"); empty for the root. */
        @NotNull
        public String getName() {
            return name;
        }

        @NotNull
        public Map<String, CategoryNode> getChildren() {
            return Collections.unmodifiableMap(children);
        }

        /** Cosmetics directly in this category (not in descendants). */
        @NotNull
        public List<Cosmetic> getCosmetics() {
            return Collections.unmodifiableList(cosmetics);
        }

        /** All cosmetics in this category and every descendant, depth-first. */
        @NotNull
        public List<Cosmetic> getAllCosmetics() {
            List<Cosmetic> all = new ArrayList<>(cosmetics);
            for (CategoryNode child : children.values()) all.addAll(child.getAllCosmetics());
            return all;
        }

        private void insert(@NotNull String categoryPath, @NotNull Cosmetic cosmetic) {
            if (categoryPath.isEmpty()) {
                cosmetics.add(cosmetic);
                return;
            }
            int split = categoryPath.indexOf('/');
            String head = split == -1 ? categoryPath : categoryPath.substring(0, split);
            String rest = split == -1 ? "" : categoryPath.substring(split + 1);
            CategoryNode child = children.computeIfAbsent(head, key -> new CategoryNode(path.isEmpty() ? key : path + "/" + key, key));
            child.insert(rest, cosmetic);
        }
    }

    private CosmeticCategories() {
    }
}
