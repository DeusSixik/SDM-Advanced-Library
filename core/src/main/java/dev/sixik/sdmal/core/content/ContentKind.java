package dev.sixik.sdmal.core.content;

import dev.sixik.sdmal.api.content.BlockCatalog;
import dev.sixik.sdmal.api.content.ChunkGeneratorContent;
import dev.sixik.sdmal.api.content.CommandContent;
import dev.sixik.sdmal.api.content.ContentTab;
import dev.sixik.sdmal.api.recipes.minecraft.RecipeContent;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Native registry category inferred from a declared Java type.
 */
enum ContentKind {
    /**
     * Item or explicit block item.
     */
    ITEM,
    /**
     * Explicit block implementation.
     */
    BLOCK,
    /**
     * Native block entity implementation.
     */
    BLOCK_ENTITY,
    /**
     * Version-independent creative tab customization.
     */
    TAB,
    /**
     * World entity type, separate from native block entities.
     */
    ENTITY,
    /**
     * Server/client container menu type.
     */
    MENU,
    /** Family of generated blocks and matching items. */
    CATALOG,
    /** Recipe serializer and optional recipe type. */
    RECIPE,
    /** Server command contributor. */
    COMMAND,
    /** Common particle type. */
    PARTICLE,
    /** Common mob effect. */
    EFFECT,
    /** Chunk generator codec. */
    CHUNK_GENERATOR;

    /**
     * @param type annotated Java class
     * @return inferred registry kind
     * @throws IllegalArgumentException if the class has no supported base type
     */
    static ContentKind of(Class<?> type) {
        if (Item.class.isAssignableFrom(type)) return ITEM;
        if (Block.class.isAssignableFrom(type)) return BLOCK;
        if (BlockEntity.class.isAssignableFrom(type)) return BLOCK_ENTITY;
        if (ContentTab.class.isAssignableFrom(type)) return TAB;
        if (Entity.class.isAssignableFrom(type)) return ENTITY;
        if (AbstractContainerMenu.class.isAssignableFrom(type)) return MENU;
        if (BlockCatalog.class.isAssignableFrom(type)) return CATALOG;
        if (RecipeContent.class.isAssignableFrom(type)) return RECIPE;
        if (CommandContent.class.isAssignableFrom(type)) return COMMAND;
        if (ParticleType.class.isAssignableFrom(type)) return PARTICLE;
        if (MobEffect.class.isAssignableFrom(type)) return EFFECT;
        if (ChunkGeneratorContent.class.isAssignableFrom(type)) return CHUNK_GENERATOR;
        throw new IllegalArgumentException(
                "Unsupported @RegisterContent class: "
                        + type.getName());
    }
}
