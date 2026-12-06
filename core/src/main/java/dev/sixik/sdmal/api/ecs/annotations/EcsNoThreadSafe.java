package dev.sixik.sdmal.api.ecs.annotations;

import java.lang.annotation.*;

/**
 * Requires systems accessing this component to compute on the world's owning thread.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EcsNoThreadSafe {
}
