package dev.sixik.sdmal.api.content;

import dev.sixik.sdmal.api.recipes.minecraft.RecipeContent;
import dev.sixik.sdmal.core.content.ContentRuntime;
import net.minecraft.core.particles.ParticleType;
//? if >=1.20.5 {
/*import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
*///?}
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Resolves automatically registered content after its native registry event. No generated Java
 * references are needed. Use lazy lookups from gameplay methods; registry dependencies may not be
 * available inside another constructor.
 */
public final class RegisteredContent {
    /**
     * Prevents utility construction.
     */
    private RegisteredContent() {
    }

    /**
     * @param id automatic block id, including a generated block for a block entity
     * @return registered block
     * @throws IllegalStateException if its registration has not completed
     */
    public static Block block(String id) {
        return ContentRuntime.registration().block(id);
    }

    /**
     * @param type annotated block class
     * @param <T>  block type
     * @return registered instance of the exact class
     */
    public static <T extends Block> T block(Class<T> type) {
        return type.cast(block(ContentRuntime.registration().id(type)));
    }

    /**
     * @param id automatic item id, including a generated block item
     * @return registered item
     * @throws IllegalStateException if its registration has not completed
     */
    public static Item item(String id) {
        return ContentRuntime.registration().item(id);
    }

    /**
     * @param type annotated item class
     * @param <T>  item type
     * @return registered instance of the exact class
     */
    public static <T extends Item> T item(Class<T> type) {
        return type.cast(item(ContentRuntime.registration().id(type)));
    }

    /**
     * @param type annotated concrete block entity class
     * @param <T>  block entity type
     * @return its registered native factory type
     */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(Class<T> type) {
        return (BlockEntityType<T>)
                ContentRuntime.registration()
                        .blockEntityType(ContentRuntime.registration().id(type));
    }

    /**
     * @param id creative tab id owned or referenced by annotated content
     * @return native tab after its registration
     */
    public static CreativeModeTab tab(String id) {
        return ContentRuntime.registration().tab(id);
    }

    /**
     * @param type annotated world entity class
     * @param <T>  exact entity implementation
     * @return registered native world entity type
     */
    @SuppressWarnings("unchecked")
    public static <T extends Entity> EntityType<T> entityType(Class<T> type) {
        var registration = ContentRuntime.registration();
        registration.entityClass(registration.id(type));
        return (EntityType<T>) registration.entityType(registration.id(type));
    }

    /**
     * @param type annotated container menu class
     * @param <T>  exact menu implementation
     * @return registered native menu type
     */
    @SuppressWarnings("unchecked")
    public static <T extends AbstractContainerMenu> MenuType<T> menuType(Class<T> type) {
        var registration = ContentRuntime.registration();
        registration.menuClass(registration.id(type));
        return (MenuType<T>) registration.menuType(registration.id(type));
    }

    /**
     * Creates a menu using the same constructor as the client's registered MenuType.
     *
     * @param type      annotated menu implementation
     * @param windowId  native window synchronization id
     * @param inventory player inventory
     * @param <T>       exact menu class
     * @return new menu for a native MenuProvider
     */
    public static <T extends AbstractContainerMenu> T menu(Class<T> type, int windowId, Inventory inventory) {
        var registration = ContentRuntime.registration();
        return type.cast(registration.newMenu(registration.id(type), windowId, inventory));
    }

    /**
     * @param type annotated extended menu class
     * @param windowId native synchronization id
     * @param inventory player's inventory
     * @param data declared opening payload
     * @param <T> exact menu implementation
     * @return initialized menu
     */
    //? if >=1.20.5 {
    /*public static <T extends AbstractContainerMenu> T menu(Class<T> type, int windowId, Inventory inventory, Object data) {
        var registration = ContentRuntime.registration();
        return type.cast(registration.newMenu(registration.id(type), windowId, inventory, data));
    }
    *///?}

    /**
     * Opens a data-driven menu after the caller has validated player access to its contents.
     *
     * @param player player receiving the menu
     * @param type annotated extended menu class
     * @param title menu title
     * @param data server-selected opening payload
     */
    //? if >=1.20.5 {
    /*public static void openMenu(ServerPlayer player, Class<? extends AbstractContainerMenu> type, Component title, Object data) {
        var registration = ContentRuntime.registration();
        registration.openMenu(player, registration.id(type), title, data);
    }
    *///?}

    /**
     * @param type annotated particle type class
     * @param <T> exact particle type
     * @return registered native particle type
     */
    public static <T extends ParticleType<?>> T particleType(Class<T> type) {
        var registration = ContentRuntime.registration();
        return type.cast(registration.particleType(registration.id(type)));
    }

    /**
     * @param type annotated mob effect class
     * @param <T> exact effect type
     * @return registered native effect
     */
    public static <T extends MobEffect> T mobEffect(Class<T> type) {
        var registration = ContentRuntime.registration();
        return type.cast(registration.mobEffect(registration.id(type)));
    }

    /**
     * @param type annotated recipe declaration with a custom type
     * @param <R> recipe implementation
     * @return registered native recipe type
     */
    @SuppressWarnings("unchecked")
    public static <R extends Recipe<?>> RecipeType<R> recipeType(Class<? extends RecipeContent<R>> type) {
        var registration = ContentRuntime.registration();
        return (RecipeType<R>) registration.recipeType(registration.id(type));
    }

    /**
     * @param type annotated recipe declaration
     * @param <R> recipe implementation
     * @return registered native recipe serializer
     */
    @SuppressWarnings("unchecked")
    public static <R extends Recipe<?>> RecipeSerializer<R> recipeSerializer(Class<? extends RecipeContent<R>> type) {
        var registration = ContentRuntime.registration();
        return (RecipeSerializer<R>) registration.recipeSerializer(registration.id(type));
    }
}
