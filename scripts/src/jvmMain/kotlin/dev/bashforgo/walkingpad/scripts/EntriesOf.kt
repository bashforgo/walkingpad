package dev.bashforgo.walkingpad.scripts

/**
 * The entries of a script's [list] argument, split at semicolons, trimmed, blanks dropped. It takes
 * semicolons, since a variable font's file name holds commas.
 */
fun entriesOf(list: String): List<String> =
    list.split(';').map(String::trim).filter(String::isNotEmpty)
