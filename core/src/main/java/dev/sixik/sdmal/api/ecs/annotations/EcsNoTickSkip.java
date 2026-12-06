package dev.sixik.sdmal.api.ecs.annotations;

import java.lang.annotation.*;

/**
 * Prevents budget deferral of scheduled systems accessing this component; does not wake sleeping
 * objects.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EcsNoTickSkip {
}
