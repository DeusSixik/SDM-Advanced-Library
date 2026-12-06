package dev.sixik.sdmal.core.content;

import dev.sixik.sdmal.api.content.ChunkGeneratorContent;
import dev.sixik.sdmal.api.content.CommandContent;
import dev.sixik.sdmal.api.content.ContentTab;
import dev.sixik.sdmal.api.recipes.minecraft.RecipeContent;
import dev.sixik.sdmal.api.content.RegisteredEntityBlock;
import dev.sixik.sdmal.api.content.annotations.EntitySettings;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectAVLTreeSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.effect.MobEffect;
//? if >=1.20.5 {
/*import dev.sixik.sdmal.api.content.annotations.MenuOpeningData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
*///?}
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
//? if >=1.19.3
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;

import java.lang.invoke.MethodHandle;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Coordinates validated automatic entries with the loader's native registry lifecycle.
 */
@ApiStatus.Internal
public final class ContentRegistration {
    /**
     * Validated cross-mod declaration metadata.
     */
    private final ContentPlan plan;
    /**
     * Prepared factories and progressively bound native instances.
     */
    private final Map<String, Entry> entries = new it.unimi.dsi.fastutil.objects.Object2ObjectAVLTreeMap<>();
    /**
     * Native block identity to its associated block entity factory.
     */
    private final Map<Block, Entry> byBlock = new Reference2ObjectOpenHashMap<>();
    /**
     * Item identity to its ordered creative presentation.
     */
    private final Map<Item, String> itemTabs = new Reference2ObjectOpenHashMap<>();
    /**
     * Native tabs, including existing referenced vanilla tabs.
     */
    private final Map<String, CreativeModeTab> tabs = new Object2ObjectOpenHashMap<>();
    /**
     * Customization objects for owned tabs, absent for default tabs.
     */
    private final Map<String, ContentTab> tabConfigurations = new Object2ObjectOpenHashMap<>();
    /**
     * Native tabs created by this registration, as opposed to append-only references.
     */
    private final java.util.Set<String> ownedTabs = new it.unimi.dsi.fastutil.objects.ObjectOpenHashSet<>();
    /**
     * Native lifecycle bridge, set when this plan is first enlisted.
     */
    private Backend backend;
    /**
     * Validates all constructors before publishing any entry to native registries.
     *
     * @param types all indexed implementation classes
     */
    public ContentRegistration(Collection<Class<?>> types) {
        plan = new ContentPlan(types);
        for (var group : plan.groups.values()) entries.put(group.id, new Entry(group));
    }

    /**
     * @param value bound native value or null
     * @param kind  registry category
     * @param id    requested id
     * @param <T>   native type
     * @return bound non-null value
     */
    private static <T> T bound(T value, String kind, String id) {
        if (value == null) throw new IllegalStateException(kind + " registration has not completed: " + id);
        return value;
    }

    /**
     * Enlists validated common declarations with the selected loader.
     *
     * @param backend native backend; registration order is owned by the loader
     */
    @SuppressWarnings("unchecked")
    public void enlist(Backend backend) {
        if (this.backend != null) throw new IllegalStateException("Content is already enlisted");
        this.backend = Objects.requireNonNull(backend, "backend");
        var tabIds = new ObjectAVLTreeSet<>(plan.entries.keySet());
        for (var entry : entries.values()) if (entry.group.get(ContentKind.TAB) != null) tabIds.add(entry.group.id);
        for (var id : tabIds) {
            var entry = entries.get(id);
            boolean customized = entry != null && entry.group.get(ContentKind.TAB) != null;
            var existing = backend.existingTab(id);
            if (existing != null) {
                if (customized) throw new IllegalStateException("Cannot replace existing creative tab: " + id);
                tabs.put(id, existing);
                continue;
            }
            if (id.startsWith("minecraft:")) throw new IllegalArgumentException("Unknown vanilla creative tab: " + id);
            ownedTabs.add(id);
            backend.tab(id, () -> {
                NativeContent.requireVacant(ContentKind.TAB, id);
                if (customized) {
                    try {
                        tabConfigurations.put(id, (ContentTab) entry.tabConstructor.invokeExact());
                    } catch (Throwable failure) {
                        throw ContentConstructors.failure(id, failure);
                    }
                }
                var tab = Objects.requireNonNull(backend.createTab(this, id), "Native tab");
                tabs.put(id, tab);
                return tab;
            });
        }
        for (var entry : entries.values()) {
            String id = entry.group.id;
            if (entry.group.hasBlock()) backend.block(id, () -> createBlock(entry));
            if (entry.group.hasItem()) backend.item(id, () -> createItem(entry));
            if (entry.entityConstructor != null) backend.blockEntity(id, () -> {
                NativeContent.requireVacant(ContentKind.BLOCK_ENTITY, id);
                var type = Objects.requireNonNull(backend.createBlockEntityType((position, state) -> entry.createEntity(position, state), block(id)), "Native block entity type");
                entry.entityType = type;
                return type;
            });
            if (entry.worldEntityConstructor != null) backend.entity(id, () -> {
                NativeContent.requireVacant(ContentKind.ENTITY, id);
                entry.worldEntityType = NativeContent.entityType(id, entry::createWorldEntity, entry.entitySettings);
                return entry.worldEntityType;
            });
            if (entry.menuConstructor != null) backend.menu(id, () -> {
                NativeContent.requireVacant(ContentKind.MENU, id);
                //? if >=1.20.5 {
                /*if (entry.openingData != null) {
                    entry.openingDataCodec = construct(entry.menuCodecFactory, StreamCodec.class, id);
                    entry.menuType = backend.createDataMenuType(entry::createDataMenu, entry.openingDataCodec);
                    return entry.menuType;
                }
                *///?}
                entry.menuType = backend.createMenuType(entry::createMenu);
                return entry.menuType;
            });
            enlistAdditionalContent(backend, entry);
        }
    }

    /**
     * Adds the common declarations that use the loader's general registry or command event.
     *
     * @param backend loader registration bridge
     * @param entry validated registry group
     */
    private void enlistAdditionalContent(Backend backend, Entry entry) {
        String id = entry.group.id;
        //? if >=1.19.3 {
        var recipes = BuiltInRegistries.RECIPE_TYPE;
        var serializers = BuiltInRegistries.RECIPE_SERIALIZER;
        var particles = BuiltInRegistries.PARTICLE_TYPE;
        var effects = BuiltInRegistries.MOB_EFFECT;
        var generators = BuiltInRegistries.CHUNK_GENERATOR;
        //?} else {
        /*var recipes = Registry.RECIPE_TYPE;
        var serializers = Registry.RECIPE_SERIALIZER;
        var particles = Registry.PARTICLE_TYPE;
        var effects = Registry.MOB_EFFECT;
        var generators = Registry.CHUNK_GENERATOR;
        *///?}
        if (entry.recipeConstructor != null) {
            var recipe = construct(entry.recipeConstructor, RecipeContent.class, id);
            if (recipe.registersRecipeType()) {
                enlistNative(backend, recipes, id, () -> entry.recipeType = new RecipeType<Recipe<?>>() {
                    @Override public String toString() { return id; }
                });
            }
            enlistNative(backend, serializers, id, () -> entry.recipeSerializer = recipe.serializer());
        }
        if (entry.commandConstructor != null) {
            backend.commands(construct(entry.commandConstructor, CommandContent.class, id));
        }
        if (entry.particleConstructor != null) {
            enlistNative(backend, particles, id,
                    () -> entry.particleType = construct(entry.particleConstructor, ParticleType.class, id));
        }
        if (entry.effectConstructor != null) {
            enlistNative(backend, effects, id,
                    () -> entry.mobEffect = construct(entry.effectConstructor, MobEffect.class, id));
        }
        if (entry.generatorConstructor != null) {
            enlistNative(backend, generators, id, () -> {
                var codec = construct(entry.generatorConstructor, ChunkGeneratorContent.class, id).codec();
                //? if >=1.20.5 {
                /*return codec;
                *///?} else {
                return codec.codec();
                //?}
            });
        }
    }

    /**
     * Applies the registry collision check when the loader evaluates a deferred supplier.
     *
     * @param backend loader registration bridge
     * @param registry native target registry
     * @param id planned registry id
     * @param factory native entry constructor
     * @param <T> registry entry base type
     */
    private static <T> void enlistNative(Backend backend, Registry<T> registry, String id, Supplier<? extends T> factory) {
        backend.nativeEntry(registry, id, () -> {
            if (registry.containsKey(NativeContent.id(id))) {
                throw new IllegalStateException("Registry " + registry.key() + " already contains " + id);
            }
            return Objects.requireNonNull(factory.get(), "Content factory returned null for " + id);
        });
    }

    /**
     * @param constructor cached no-argument constructor or static factory
     * @param type expected native or declaration base type
     * @param id current registry identifier
     * @param <T> expected result type
     * @return constructed content or declaration
     */
    private static <T> T construct(MethodHandle constructor, Class<T> type, String id) {
        try {
            return Objects.requireNonNull(type.cast(constructor.invoke()), "Content factory returned null for " + id);
        } catch (Throwable failure) {
            throw ContentConstructors.failure(id, failure);
        }
    }

    /**
     * Supplies validated living-entity attributes during the loader's attribute registration phase.
     *
     * @param output native attribute registration operation
     */
    @SuppressWarnings("unchecked")
    public void appendEntityAttributes(BiConsumer<EntityType<? extends LivingEntity>, AttributeSupplier> output) {
        for (var entry : entries.values()) {
            if (entry.attributeFactory == null) {
                continue;
            }
            try {
                var builder = (AttributeSupplier.Builder) entry.attributeFactory.invokeExact();
                output.accept((EntityType<? extends LivingEntity>) entityType(entry.group.id), builder.build());
            } catch (Throwable failure) {
                throw ContentConstructors.failure(entry.group.id, failure);
            }
        }
    }

    /**
     * @param entry block group
     * @return newly created unregistered block
     */
    private Block createBlock(Entry entry) {
        String id = entry.group.id;
        NativeContent.requireVacant(ContentKind.BLOCK, id);
        var properties = NativeContent.blockProperties(id);
        try {
            Block block;
            if (entry.group.catalogFactory != null) {
                block = Objects.requireNonNull(entry.group.catalogFactory.apply(properties), "Catalog block " + id);
                if (block instanceof net.minecraft.world.level.block.EntityBlock) {
                    throw new IllegalArgumentException("A block catalog cannot create a BlockEntity host: " + id);
                }
            } else {
                block = entry.blockConstructor == null ? new RegisteredEntityBlock(properties)
                        : (Block) entry.blockConstructor.invokeExact(properties);
            }
            entry.block = block;
            byBlock.put(block, entry);
            return block;
        } catch (Throwable failure) {
            throw ContentConstructors.failure(id, failure);
        }
    }

    /**
     * @param entry item group
     * @return newly created unregistered inventory item
     */
    private Item createItem(Entry entry) {
        String id = entry.group.id;
        NativeContent.requireVacant(ContentKind.ITEM, id);
        //? if <1.19.3 {
        /*var legacyTab = entry.group.tab.isEmpty() ? null : tab(entry.group.tab);
         *///?} else {
        CreativeModeTab legacyTab = null;
        //?}
        boolean blockItem = entry.itemConstructor == null || BlockItem.class.isAssignableFrom(entry.group.get(ContentKind.ITEM).type());
        var properties = NativeContent.itemProperties(id, legacyTab, blockItem);
        try {
            Item item;
            if (entry.itemConstructor == null) item = new BlockItem(block(id), properties);
            else if (BlockItem.class.isAssignableFrom(entry.group.get(ContentKind.ITEM).type()))
                item = (Item) entry.itemConstructor.invokeExact(block(id), properties);
            else item = (Item) entry.itemConstructor.invokeExact(properties);
            entry.item = item;
            if (!entry.group.tab.isEmpty()) itemTabs.put(item, entry.group.tab);
            return item;
        } catch (Throwable failure) {
            throw ContentConstructors.failure(id, failure);
        }
    }

    /**
     * @param type annotated class
     * @return validated registry id
     */
    public String id(Class<?> type) {
        var id = plan.classes.get(type);
        if (id == null) throw new IllegalStateException("Class is not indexed as content: " + type.getName());
        return id;
    }

    /**
     * @param id automatic block id
     * @return constructed block after its registry event
     */
    public Block block(String id) {
        return bound(entry(id).block, "Block", id);
    }

    /**
     * @param id automatic item id
     * @return constructed item after its registry event
     */
    public Item item(String id) {
        return bound(entry(id).item, "Item", id);
    }

    /**
     * @param id native entity type id
     * @return constructed type after its registry event
     */
    public BlockEntityType<?> blockEntityType(String id) {
        return bound(entry(id).entityType, "BlockEntityType", id);
    }

    /**
     * @param id registered world entity id
     * @return bound native world entity type
     */
    public EntityType<?> entityType(String id) {
        return bound(entry(id).worldEntityType, "EntityType", id);
    }

    /**
     * @param id registered container menu id
     * @return bound native menu type
     */
    public MenuType<?> menuType(String id) {
        return bound(entry(id).menuType, "MenuType", id);
    }

    /**
     * @param id annotated particle id
     * @return registered ParticleType
     */
    public ParticleType<?> particleType(String id) {
        return bound(entry(id).particleType, "ParticleType", id);
    }

    /**
     * Resolves the declared particle type class before the native registry is available.
     *
     * @param id provider's matching particle id
     * @return concrete particle type implementation
     */
    public Class<?> particleClass(String id) {
        var declaration = entry(id).group.get(ContentKind.PARTICLE);
        if (declaration == null) {
            throw new IllegalArgumentException("No annotated particle type for provider id " + id);
        }
        return declaration.type();
    }

    /**
     * @param id annotated effect id
     * @return registered MobEffect
     */
    public MobEffect mobEffect(String id) {
        return bound(entry(id).mobEffect, "MobEffect", id);
    }

    /**
     * @param id annotated recipe id
     * @return registered RecipeType
     */
    public RecipeType<?> recipeType(String id) {
        return bound(entry(id).recipeType, "RecipeType", id);
    }

    /**
     * @param id annotated recipe id
     * @return registered RecipeSerializer
     */
    public RecipeSerializer<?> recipeSerializer(String id) {
        return bound(entry(id).recipeSerializer, "RecipeSerializer", id);
    }

    /**
     * Resolves the declared menu class without constructing it or loading client classes.
     *
     * @param id screen's matching menu id
     * @return concrete menu implementation
     */
    public Class<? extends AbstractContainerMenu> menuClass(String id) {
        var declaration = entry(id).group.get(ContentKind.MENU);
        if (declaration == null) {
            throw new IllegalArgumentException("No annotated menu for screen id " + id);
        }
        return declaration.type().asSubclass(AbstractContainerMenu.class);
    }

    /**
     * Resolves the declared world entity class for client renderer validation.
     *
     * @param id renderer's matching entity id
     * @return concrete world entity class
     */
    public Class<? extends Entity> entityClass(String id) {
        var declaration = entry(id).group.get(ContentKind.ENTITY);
        if (declaration == null) {
            throw new IllegalArgumentException("No annotated entity for renderer id " + id);
        }
        return declaration.type().asSubclass(Entity.class);
    }

    /**
     * Constructs a menu for a server MenuProvider or a client open-menu packet.
     *
     * @param id        registered menu id
     * @param windowId  native container synchronization id
     * @param inventory player's inventory
     * @return newly constructed matching menu
     */
    public AbstractContainerMenu newMenu(String id, int windowId, Inventory inventory) {
        return entry(id).createMenu(windowId, Objects.requireNonNull(inventory, "inventory"));
    }

    /**
     * @param id annotated extended menu id
     * @param windowId native window synchronization id
     * @param inventory opening player's inventory
     * @param data declared opening payload
     * @return server or client menu constructed with the payload
     */
    //? if >=1.20.5 {
    /*public AbstractContainerMenu newMenu(String id, int windowId, Inventory inventory, Object data) {
        return entry(id).createDataMenu(windowId, Objects.requireNonNull(inventory, "inventory"), data);
    }
    *///?}

    /**
     * Opens the annotated menu on the server and passes the same payload to the client.
     *
     * @param player player receiving the menu
     * @param id annotated extended menu id
     * @param title title sent to the client
     * @param data declared opening payload
     */
    //? if >=1.20.5 {
    /*public void openMenu(ServerPlayer player, String id, Component title, Object data) {
        var entry = entry(id);
        entry.requireOpeningData(data);
        var codec = bound(entry.openingDataCodec, "Menu opening codec", id);
        var provider = new SimpleMenuProvider((windowId, inventory, viewer) -> entry.createDataMenu(windowId, inventory, data), title);
        backend.openDataMenu(player, provider, data, codec);
    }
    *///?}

    /**
     * @param id native tab id
     * @return registered/created referenced tab
     */
    public CreativeModeTab tab(String id) {
        return bound(tabs.get(id), "CreativeModeTab", id);
    }

    /**
     * @param id native tab id
     * @return whether this plan constructs the tab
     */
    public boolean ownsTab(String id) {
        return ownedTabs.contains(id);
    }

    /**
     * @return tab ids requiring ordered content append hooks
     */
    public java.util.Set<String> referencedTabs() {
        return java.util.Collections.unmodifiableSet(plan.entries.keySet());
    }

    /**
     * @param id tab id
     * @return custom or default translatable title
     */
    public Component title(String id) {
        var config = tabConfigurations.get(id);
        var title = config == null ? null : config.title();
        return title == null ? Component.translatable("itemGroup." + id.replace(':', '.')) : title;
    }

    /**
     * @param id tab id
     * @return nonempty icon stack from customization or first sorted item
     */
    public ItemStack icon(String id) {
        var config = tabConfigurations.get(id);
        var icon = config == null ? ItemStack.EMPTY : Objects.requireNonNull(config.icon(), "Tab icon");
        if (!icon.isEmpty()) return icon;
        var groups = plan.entries.get(id);
        return groups == null || groups.length == 0 ? Items.CHEST.getDefaultInstance() : item(groups[0].id).getDefaultInstance();
    }

    /**
     * Emits annotated items in ascending ordinal/id order, followed by custom tab extras.
     *
     * @param id     target tab id
     * @param output native stack consumer
     */
    public void appendTab(String id, Consumer<ItemStack> output) {
        var groups = plan.entries.get(id);
        if (groups != null) for (int index = 0; index < groups.length; index++)
            output.accept(item(groups[index].id).getDefaultInstance());
        var config = tabConfigurations.get(id);
        if (config != null) config.appendItems(output);
    }

    /**
     * @param tab   native legacy tab
     * @param stack existing native stack
     * @return whether it belongs to this automatic tab group
     */
    boolean isAutomaticEntry(CreativeModeTab tab, ItemStack stack) {
        String id = itemTabs.get(stack.getItem());
        return id != null && tabs.get(id) == tab;
    }

    /**
     * @param tab native legacy tab
     * @return referenced tab id, or null
     */
    String tabId(CreativeModeTab tab) {
        for (var entry : tabs.entrySet()) if (entry.getValue() == tab) return entry.getKey();
        return null;
    }

    /**
     * @param block    registered host
     * @param position world coordinate
     * @param state    current state
     * @return new associated native entity
     */
    public BlockEntity newBlockEntity(Block block, BlockPos position, BlockState state) {
        var entry = byBlock.get(block);
        if (entry == null || entry.entityConstructor == null)
            throw new IllegalStateException("No annotated BlockEntity associated with " + block);
        return entry.createEntity(position, state);
    }

    /**
     * @param id indexed group identifier
     * @return known declaration group
     */
    private Entry entry(String id) {
        var entry = entries.get(id);
        if (entry == null) throw new IllegalStateException("Unknown automatic content: " + id);
        return entry;
    }

    /**
     * Native client menu factory without boxed window identifiers or loader-specific buffer types.
     */
    @FunctionalInterface
    public interface MenuFactory {
        /**
         * @param windowId  native synchronization id
         * @param inventory local player inventory
         * @return newly constructed menu
         */
        AbstractContainerMenu create(int windowId, Inventory inventory);
    }

    /**
     * Constructor for an extended menu with a server-selected payload.
     */
    @FunctionalInterface
    public interface DataMenuFactory {
        /**
         * @param windowId connection-local menu id
         * @param inventory player's inventory
         * @param data decoded opening payload
         * @return newly constructed menu
         */
        AbstractContainerMenu create(int windowId, Inventory inventory, Object data);
    }

    /**
     * Loader-owned native registry operations.
     */
    public interface Backend {
        /**
         * @param factory constructor accepting decoded opening data
         * @param codec native opening codec
         * @return unregistered menu type
         */
        //? if >=1.20.5 {
        /*default MenuType<?> createDataMenuType(DataMenuFactory factory, StreamCodec<RegistryFriendlyByteBuf, Object> codec) {
            throw new UnsupportedOperationException("Backend does not support menu opening data");
        }
        *///?}

        /**
         * @param player recipient of the menu
         * @param provider server-side menu factory and title
         * @param data server-selected opening payload
         * @param codec opening payload codec shared with the client factory
         */
        //? if >=1.20.5 {
        /*default void openDataMenu(ServerPlayer player, MenuProvider provider, Object data, StreamCodec<RegistryFriendlyByteBuf, Object> codec) {
            throw new UnsupportedOperationException("Backend does not support menu opening data");
        }
        *///?}

        /**
         * @param registry target native registry
         * @param id native entry id
         * @param factory deferred entry constructor
         * @param <T> registry entry base type
         */
        default <T> void nativeEntry(Registry<T> registry, String id, Supplier<T> factory) {
            throw new UnsupportedOperationException("Unsupported native registry " + registry.key());
        }

        /** @param content contributor called for each new command dispatcher */
        default void commands(CommandContent content) {
            throw new UnsupportedOperationException("Backend does not support commands");
        }

        /**
         * @param id      block id
         * @param factory deferred block constructor
         */
        void block(String id, Supplier<Block> factory);

        /**
         * @param id      item id
         * @param factory deferred item constructor
         */
        void item(String id, Supplier<Item> factory);

        /**
         * @param id      native block entity type id
         * @param factory deferred type constructor
         */
        void blockEntity(String id, Supplier<BlockEntityType<?>> factory);

        /**
         * @param id      world entity type id
         * @param factory deferred native type constructor
         */
        default void entity(String id, Supplier<EntityType<?>> factory) {
            throw new UnsupportedOperationException("Backend does not support EntityType");
        }

        /**
         * @param id      container menu type id
         * @param factory deferred native type constructor
         */
        default void menu(String id, Supplier<MenuType<?>> factory) {
            throw new UnsupportedOperationException("Backend does not support MenuType");
        }

        /**
         * @param factory cached menu constructor bridge
         * @return unregistered native menu type using the loader's public extension API
         */
        default MenuType<?> createMenuType(MenuFactory factory) {
            throw new UnsupportedOperationException("Backend does not support MenuType factories");
        }

        /**
         * @param id      creative tab id
         * @param factory deferred native tab constructor
         */
        void tab(String id, Supplier<CreativeModeTab> factory);

        /**
         * @param id tab identifier
         * @return existing native tab or null
         */
        CreativeModeTab existingTab(String id);

        /**
         * @param registration source metadata
         * @param id           owned tab id
         * @return unregistered native tab
         */
        CreativeModeTab createTab(ContentRegistration registration, String id);

        /**
         * @param factory native block entity factory
         * @param block   valid host block
         * @return unregistered type
         */
        BlockEntityType<?> createBlockEntityType(BiFunction<BlockPos, BlockState, BlockEntity> factory, Block block);
    }

    /**
     * Prepared startup handles and native values for one registry id.
     */
    private static final class Entry {
        /**
         * Effective declaration metadata.
         */
        private final ContentPlan.Group group;
        /** Constructor for a recipe declaration, if present. */
        private final MethodHandle recipeConstructor;
        /** Constructor for a command contributor, if present. */
        private final MethodHandle commandConstructor;
        /** Constructor for a particle type, if present. */
        private final MethodHandle particleConstructor;
        /** Constructor for a mob effect, if present. */
        private final MethodHandle effectConstructor;
        /** Constructor for a chunk generator declaration, if present. */
        private final MethodHandle generatorConstructor;
        /** Published recipe type for declarations that provide one. */
        private RecipeType<?> recipeType;
        /** Published recipe serializer. */
        private RecipeSerializer<?> recipeSerializer;
        /** Published particle type. */
        private ParticleType<?> particleType;
        /** Published mob effect. */
        private MobEffect mobEffect;
        /**
         * Explicit block properties constructor, or null for generated blocks.
         */
        private final MethodHandle blockConstructor;
        /**
         * Explicit item constructor, or null for generated block items.
         */
        private final MethodHandle itemConstructor;
        /**
         * Uniform type/position/state entity factory, or null.
         */
        private final MethodHandle entityConstructor;
        /**
         * Noarg custom tab configuration constructor, or null.
         */
        private final MethodHandle tabConstructor;
        /**
         * Cached EntityType/Level world entity constructor, or null.
         */
        private final MethodHandle worldEntityConstructor;
        /**
         * Cached MenuType/window id/inventory constructor, or null.
         */
        private final MethodHandle menuConstructor;
        /** Opening payload contract, present only for extended menus. */
        //? if >=1.20.5 {
        /*private final MenuOpeningData openingData;
        *///?}
        /** Static codec factory resolved during validation. */
        //? if >=1.20.5 {
        /*private final MethodHandle menuCodecFactory;
        *///?}
        /** Codec shared by the registered menu type and its server opener. */
        //? if >=1.20.5 {
        /*private StreamCodec<RegistryFriendlyByteBuf, Object> openingDataCodec;
        *///?}
        /**
         * Conventional living-entity attributes builder, or null for nonliving content.
         */
        private final MethodHandle attributeFactory;
        /**
         * Validated optional native world entity configuration.
         */
        private final EntitySettings entitySettings;
        /**
         * Bound native block after block registration.
         */
        private Block block;
        /**
         * Bound native item after item registration.
         */
        private Item item;
        /**
         * Bound native type after its registry event.
         */
        private BlockEntityType<?> entityType;
        /**
         * Bound world entity type after the native registry event.
         */
        private EntityType<?> worldEntityType;
        /**
         * Bound menu type used by both server and client factories.
         */
        private MenuType<?> menuType;

        /**
         * @param group validated metadata
         */
        private Entry(ContentPlan.Group group) {
            this.group = group;
            blockConstructor = group.catalogFactory == null ? ContentConstructors.resolve(group, ContentKind.BLOCK) : null;
            recipeConstructor = ContentConstructors.resolve(group, ContentKind.RECIPE);
            commandConstructor = ContentConstructors.resolve(group, ContentKind.COMMAND);
            particleConstructor = ContentConstructors.resolve(group, ContentKind.PARTICLE);
            effectConstructor = ContentConstructors.resolve(group, ContentKind.EFFECT);
            generatorConstructor = ContentConstructors.resolve(group, ContentKind.CHUNK_GENERATOR);
            itemConstructor = ContentConstructors.resolve(group, ContentKind.ITEM);
            entityConstructor = ContentConstructors.resolve(group, ContentKind.BLOCK_ENTITY);
            tabConstructor = ContentConstructors.resolve(group, ContentKind.TAB);
            worldEntityConstructor = ContentConstructors.resolve(group, ContentKind.ENTITY);
            menuConstructor = ContentConstructors.resolve(group, ContentKind.MENU);
            //? if >=1.20.5 {
            /*var menu = group.get(ContentKind.MENU);
            openingData = menu == null ? null : menu.type().getDeclaredAnnotation(MenuOpeningData.class);
            menuCodecFactory = openingData == null ? null : ContentConstructors.menuCodec(menu.type());
            *///?}
            var worldEntity = group.get(ContentKind.ENTITY);
            attributeFactory = worldEntity == null ? null : ContentConstructors.attributes(worldEntity.type());
            entitySettings = worldEntity == null ? null : worldEntity.type().getDeclaredAnnotation(EntitySettings.class);
            NativeContent.validateEntitySettings(entitySettings);
        }

        /**
         * @param position world coordinate
         * @param state    block state
         * @return a new native entity
         */
        private BlockEntity createEntity(BlockPos position, BlockState state) {
            if (entityType == null) throw new IllegalStateException("Block entity type is not registered: " + group.id);
            try {
                return (BlockEntity) entityConstructor.invokeExact((BlockEntityType) entityType, position, state);
            } catch (Throwable failure) {
                throw ContentConstructors.failure(group.id, failure);
            }
        }

        /**
         * Invokes the cached world entity constructor when Minecraft spawns or loads an instance.
         *
         * @param type  exact registered native type
         * @param level world receiving the instance
         * @return newly created world entity
         */
        private Entity createWorldEntity(EntityType<Entity> type, Level level) {
            try {
                return (Entity) worldEntityConstructor.invokeExact((EntityType) type, level);
            } catch (Throwable failure) {
                throw ContentConstructors.failure(group.id, failure);
            }
        }

        /**
         * Invokes either supported menu constructor through the same injected factory shape.
         *
         * @param windowId  native synchronization id
         * @param inventory player's inventory
         * @return newly constructed menu
         */
        private AbstractContainerMenu createMenu(int windowId, Inventory inventory) {
            //? if >=1.20.5 {
            /*if (openingData != null) {
                throw new IllegalArgumentException("Menu requires opening data: " + group.id);
            }
            *///?}
            if (menuType == null) {
                throw new IllegalStateException("Menu type is not registered: " + group.id);
            }
            try {
                return (AbstractContainerMenu) menuConstructor.invokeExact((MenuType) menuType, windowId, inventory);
            } catch (Throwable failure) {
                throw ContentConstructors.failure(group.id, failure);
            }
        }

        /**
         * @param data server-selected or client-decoded payload
         * @throws IllegalArgumentException if the payload type differs from the menu declaration
         */
        //? if >=1.20.5 {
        /*private void requireOpeningData(Object data) {
            if (openingData == null || !openingData.value().isInstance(data)) {
                throw new IllegalArgumentException("Unexpected opening data for menu " + group.id);
            }
        }
        *///?}

        /**
         * @param windowId native synchronization id
         * @param inventory player's inventory
         * @param data declared opening payload
         * @return initialized extended menu
         */
        //? if >=1.20.5 {
        /*private AbstractContainerMenu createDataMenu(int windowId, Inventory inventory, Object data) {
            requireOpeningData(data);
            if (menuType == null) throw new IllegalStateException("Menu type is not registered: " + group.id);
            try {
                return (AbstractContainerMenu) menuConstructor.invokeExact((MenuType) menuType, windowId, inventory, data);
            } catch (Throwable failure) {
                throw ContentConstructors.failure(group.id, failure);
            }
        }
        *///?}
    }
}
