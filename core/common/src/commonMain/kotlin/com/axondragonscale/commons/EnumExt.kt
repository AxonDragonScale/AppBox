package com.axondragonscale.commons

/**
 * Created by Ronak Harkhani on 22 November 2026.
 *
 * Reads an enum by name, answering null for anything unknown: a constant removed in a later
 * version, a value written by a newer build, or a hand-edited database row. Storage layers use
 * this so one bad value never stops the app from opening its data.
 */
inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
    name?.let { runCatching { enumValueOf<E>(it) }.getOrNull() }
