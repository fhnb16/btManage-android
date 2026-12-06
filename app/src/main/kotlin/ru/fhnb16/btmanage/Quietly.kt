package ru.fhnb16.btmanage

/**
 * Runs [block] and drops anything it throws: for calls whose failure changes nothing, such as
 * closing what may already be closed or opening a page the phone may have no application for.
 * Catches what `runCatching` catches, without a result to ignore.
 */
internal inline fun quietly(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {
    }
}
