package eu.darken.sdmse.common.clutter

fun Marker.hasFlags(vararg flag: Marker.Flag): Boolean = flag.any { flags.contains(it) }
