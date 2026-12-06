package dev.sixik.sdmal.api.content.client;

import dev.sixik.sdmal.core.content.client.ClientContentRuntime;
import net.minecraft.client.KeyMapping;

/** Client access to key mappings registered through {@code @RegisterContent}. */
public final class RegisteredKeyMappings {
    /** Prevents construction of this lookup API. */
    private RegisteredKeyMappings() {}

    /**
     * Resolves the instance published by the client loader.
     * @param type indexed key mapping implementation
     * @param <T> concrete key mapping type
     * @return the same instance registered in the client's controls
     * @throws IllegalStateException if key mappings have not been registered yet
     * @throws IllegalArgumentException if the type was not indexed as a key mapping
     */
    public static <T extends KeyMapping> T get(Class<T> type) {
        return ClientContentRuntime.registration().keyMapping(type);
    }
}
