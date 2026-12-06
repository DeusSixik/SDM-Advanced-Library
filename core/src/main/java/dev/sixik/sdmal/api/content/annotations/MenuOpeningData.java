package dev.sixik.sdmal.api.content.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a server-supplied opening payload for an annotated menu.
 * On Minecraft 1.21.1 and newer, the menu provides a public static {@code openingDataCodec()}
 * and a public constructor accepting {@code (MenuType, int, Inventory, payload)}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface MenuOpeningData {
    /**
     * @return class of the opening payload
     */
    Class<?> value();
}
