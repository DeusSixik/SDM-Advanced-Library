package dev.sixik.sdmal.api.content;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

/**
 * Declares a family of ordinary blocks from one public, no-argument
 * {@link dev.sixik.sdmal.api.content.annotations.RegisterContent} class.
 * The annotation supplies the namespace and default creative tab. Each entry
 * gets a keyed block and a matching block item through the normal content lifecycle.
 */
public interface BlockCatalog {
    /**
     * Describes the entries before any block factories are invoked.
     * @param blocks receiver for this catalog's entries
     */
    void describe(Entries blocks);

    /** Receives individual block declarations within the catalog's namespace. */
    @FunctionalInterface
    interface Entries {
        /**
         * Adds an ordinary block factory. The supplied properties already carry the block's registry key.
         * @param path registry path relative to the catalog namespace
         * @param ordinal ascending position in the catalog's creative tab
         * @param factory constructor of a new block without a BlockEntity
         */
        void add(String path, int ordinal, Function<BlockBehaviour.Properties, ? extends Block> factory);
    }
}
