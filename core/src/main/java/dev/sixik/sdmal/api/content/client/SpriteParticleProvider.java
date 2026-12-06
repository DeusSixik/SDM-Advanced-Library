package dev.sixik.sdmal.api.content.client;

import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Client particle provider bound to a common particle type by an identical
 * {@link dev.sixik.sdmal.api.content.annotations.RegisterContent} id.
 * An annotated implementation must expose a public constructor taking a
 * {@link net.minecraft.client.particle.SpriteSet}.
 *
 * @param <T> particle options accepted by the provider
 */
public abstract class SpriteParticleProvider<T extends SimpleParticleType> implements ParticleProvider<T> {
    /** Allows subclass construction from the particle atlas binding. */
    protected SpriteParticleProvider() { }
}
