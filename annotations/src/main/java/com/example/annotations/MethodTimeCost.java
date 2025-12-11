package com.example.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Create by ChenYiRan on 2025/12/10.
 * Description:
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.CLASS)
public @interface MethodTimeCost {
}
