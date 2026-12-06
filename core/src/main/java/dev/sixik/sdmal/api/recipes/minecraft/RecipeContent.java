package dev.sixik.sdmal.api.recipes.minecraft;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Declares a recipe serializer and, by default, a custom recipe type under one {@code @RegisterContent} id.
 * Implementations have a public zero-argument constructor. Recipes can resolve the registered
 * handles through {@code RegisteredContent} using the declaration class.
 *
 * @param <R> recipe implementation encoded by this serializer
 */
public interface RecipeContent<R extends Recipe<?>> {
    /**
     * Creates the native serializer during registration. Codec construction should not require
     * registered items, tags or recipes from a loaded world.
     *
     * @return serializer for the declared recipe implementation
     */
    RecipeSerializer<R> serializer();

    /**
     * Controls whether this declaration creates a type alongside its serializer.
     * A recipe with a shared type returns that existing type from its own {@code getType()} method.
     *
     * @return true to register a new type, or false to register only the serializer
     */
    default boolean registersRecipeType() {
        return true;
    }
}
