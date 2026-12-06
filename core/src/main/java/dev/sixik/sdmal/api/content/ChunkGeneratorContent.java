package dev.sixik.sdmal.api.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.chunk.ChunkGenerator;

/** Declares a chunk generator codec through an annotated class with a public no-argument constructor. */
@FunctionalInterface
public interface ChunkGeneratorContent {
    /** @return codec registered under the annotation's identifier */
    MapCodec<? extends ChunkGenerator> codec();
}
