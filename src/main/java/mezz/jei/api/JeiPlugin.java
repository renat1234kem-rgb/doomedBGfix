package mezz.jei.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Compile-time stub of the real JEI annotation. NOT shipped in the jar (see build.gradle). */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface JeiPlugin {
}
