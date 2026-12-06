package dev.sixik.sdmal.core.content;

import dev.sixik.sdmal.api.content.BlockCatalog;
import dev.sixik.sdmal.api.content.RegisteredEntityBlock;
import dev.sixik.sdmal.api.content.annotations.RegisterContent;
import it.unimi.dsi.fastutil.objects.Object2ObjectAVLTreeMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Validated deterministic startup plan; no Minecraft content instances are constructed here.
 */
final class ContentPlan {
    /**
     * Groups sharing registry ids; a block and its block entity deliberately share one group.
     */
    final Map<String, Group> groups = new Object2ObjectAVLTreeMap<>();

    /**
     * Declared classes mapped to their automatic ids.
     */
    final Map<Class<?>, String> classes = new Object2ObjectOpenHashMap<>();

    /**
     * Tab ids to ordered content groups, including implicitly requested tabs.
     */
    final Map<String, Group[]> entries;

    /**
     * Validates all classes before a loader is allowed to enlist registry entries.
     *
     * @param types indexed classes from every dependency
     */
    ContentPlan(Collection<Class<?>> types) {
        for (var type : types) {
            var annotation = type.getDeclaredAnnotation(RegisterContent.class);
            if (annotation == null)
                throw new IllegalArgumentException("Missing @RegisterContent on " + type.getName());
            checkId(annotation.id());
            if (!annotation.tab().isEmpty()) checkId(annotation.tab());
            if (type.isInterface()
                    || Modifier.isAbstract(type.getModifiers())
                    || !Modifier.isPublic(type.getModifiers())
                    || type.getTypeParameters().length != 0
                    || (type.isMemberClass() && !Modifier.isStatic(type.getModifiers())))
                throw new IllegalArgumentException(
                        "Content must be a public concrete, non-generic class: " + type.getName());
            var kind = ContentKind.of(type);
            if (!annotation.tab().isEmpty() && switch (kind) {
                case ITEM, BLOCK, BLOCK_ENTITY, CATALOG -> false;
                default -> true;
            })
                throw new IllegalArgumentException(
                        "Only item-producing content can belong to a creative tab: " + type.getName());
            var group = groups.computeIfAbsent(annotation.id(), Group::new);
            var declaration = new Declaration(type, annotation.tab(), annotation.ordinal());
            var previous = group.declarations.putIfAbsent(kind, declaration);
            if (previous != null && previous.type() != type)
                throw new IllegalArgumentException(
                        "Duplicate "
                                + kind
                                + " id "
                                + annotation.id()
                                + ": "
                                + previous.type().getName()
                                + " and "
                                + type.getName());
            classes.put(type, annotation.id());
        }
        var catalogs = groups.values().stream().filter(group -> group.get(ContentKind.CATALOG) != null).toList();
        for (var catalog : catalogs) describeCatalog(catalog);
        var byTab = new Object2ObjectAVLTreeMap<String, it.unimi.dsi.fastutil.objects.ObjectArrayList<Group>>();
        for (var group : groups.values()) {
            var entity = group.get(ContentKind.BLOCK_ENTITY);
            var block = group.get(ContentKind.BLOCK);
            var item = group.get(ContentKind.ITEM);
            if (entity == null && block != null && RegisteredEntityBlock.class.isAssignableFrom(block.type()))
                throw new IllegalArgumentException("RegisteredEntityBlock requires an annotated BlockEntity with the same id: " + group.id);
            if (entity != null
                    && block != null
                    && !EntityBlock.class.isAssignableFrom(block.type()))
                throw new IllegalArgumentException(
                        "Block sharing a BlockEntity id must implement EntityBlock or extend"
                                + " RegisteredEntityBlock: "
                                + group.id);
            if (item != null && BlockItem.class.isAssignableFrom(item.type()) && !group.hasBlock())
                throw new IllegalArgumentException(
                        "Annotated BlockItem has no block with the same id: " + group.id);
            if (entity != null
                    && block != null
                    && !entity.tab().isEmpty()
                    && !block.tab().isEmpty()
                    && (!entity.tab().equals(block.tab()) || entity.ordinal() != block.ordinal()))
                throw new IllegalArgumentException(
                        "Conflicting tab/ordinal on Block and BlockEntity sharing " + group.id);
            var presentation =
                    item != null
                            ? item
                            : block != null && !block.tab().isEmpty()
                            ? block
                            : entity != null ? entity : block;
            group.tab = presentation == null ? "" : presentation.tab();
            group.ordinal = presentation == null ? 0 : presentation.ordinal();
            if (!group.tab.isEmpty())
                byTab.computeIfAbsent(group.tab, key -> new it.unimi.dsi.fastutil.objects.ObjectArrayList<>()).add(group);
        }
        entries = new Object2ObjectAVLTreeMap<>();
        byTab.forEach(
                (tab, groups) -> {
                    groups.sort(
                            Comparator.comparingInt((Group group) -> group.ordinal)
                                    .thenComparing(group -> group.id));
                    entries.put(tab, groups.toArray(Group[]::new));
                });
    }

    /**
     * Adds the catalog's blocks to the regular registration plan before native registration.
     *
     * @param catalogGroup sorted catalog declaration with its namespace and creative tab
     */
    private void describeCatalog(Group catalogGroup) {
        var declaration = catalogGroup.get(ContentKind.CATALOG);
        BlockCatalog catalog;
        try {
            catalog = (BlockCatalog) ContentConstructors.resolve(catalogGroup, ContentKind.CATALOG).invokeExact();
        } catch (Throwable failure) {
            throw ContentConstructors.failure(catalogGroup.id, failure);
        }
        String prefix = catalogGroup.id.substring(0, catalogGroup.id.indexOf(':') + 1);
        catalog.describe((path, ordinal, factory) -> {
            String id = prefix + Objects.requireNonNull(path, "Block catalog path");
            checkId(id);
            var group = groups.computeIfAbsent(id, Group::new);
            if (group.get(ContentKind.BLOCK_ENTITY) != null || group.declarations.putIfAbsent(ContentKind.BLOCK,
                    new Declaration(Block.class, declaration.tab(), ordinal)) != null) {
                throw new IllegalArgumentException("Duplicate block id " + id + " in catalog " + catalogGroup.id);
            }
            group.catalogFactory = Objects.requireNonNull(factory, "Block factory for " + id);
        });
    }

    /**
     * @param id registry identifier
     * @throws IllegalArgumentException if it is not lowercase and namespaced
     */
    private static void checkId(String id) {
        if (id.length() > 256 || !id.matches("[a-z0-9_.-]+:[a-z0-9/._-]+"))
            throw new IllegalArgumentException("Expected lowercase namespaced content id: " + id);
    }

    /**
     * Immutable declaration metadata.
     *
     * @param type    user implementation class
     * @param tab     selected creative tab, or empty
     * @param ordinal ascending position
     */
    record Declaration(Class<?> type, String tab, int ordinal) {
    }

    /**
     * Corresponding native entries plus presentation metadata for their one inventory item.
     */
    static final class Group {
        /**
         * Shared native registry identifier.
         */
        final String id;

        /**
         * At most one implementation of each native kind.
         */
        final Map<ContentKind, Declaration> declarations =
                new java.util.EnumMap<>(ContentKind.class);

        /**
         * Effective item tab, empty if unlisted.
         */
        String tab;

        /** Factory for a block declared by a catalog, when present. */
        Function<BlockBehaviour.Properties, ? extends Block> catalogFactory;

        /**
         * Effective item position in its tab.
         */
        int ordinal;

        /**
         * @param id shared native identifier
         */
        Group(String id) {
            this.id = id;
        }

        /**
         * @param kind native category
         * @return declared implementation or null
         */
        Declaration get(ContentKind kind) {
            return declarations.get(kind);
        }

        /**
         * @return whether an explicit or generated block exists
         */
        boolean hasBlock() {
            return get(ContentKind.BLOCK) != null || get(ContentKind.BLOCK_ENTITY) != null;
        }

        /**
         * @return whether an explicit or generated inventory item exists
         */
        boolean hasItem() {
            return get(ContentKind.ITEM) != null || hasBlock();
        }
    }
}
