package dev.sixik.sdmal.api.content.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Registers Item, Block, BlockEntity, Entity, AbstractContainerMenu, or ContentTab from the
 * compiler-produced common index. The index also supports block catalogs, recipes, commands,
 * chunk generators, particle types and mob effects. Screen bindings, entity renderers, key mappings
 * and sprite particle providers are listed in the client index. A block entity gets a default block
 * and block item unless explicit classes share its id.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RegisterContent {
    /**
     * @return stable lowercase namespaced registry id
     */
    String id();

    /**
     * @return target creative tab id, or empty to omit the item from creative tabs
     */
    String tab() default "";

    /**
     * @return whether this declaration is enabled only when launched from IntelliJ IDEA
     */
    boolean debug() default false;

    /**
     * @return ascending position among automatically added entries; equal positions sort by id
     */
    int ordinal() default 0;
}
