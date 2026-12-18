package com.liftr.common.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Put on a ZoneId controller parameter to receive the user's time zone from the
 * "X-Timezone" header (e.g. Asia/Kolkata). Needed so "today" means the user's today,
 * not the server's. Falls back to UTC if the header is missing or invalid.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface ClientZone {
}
