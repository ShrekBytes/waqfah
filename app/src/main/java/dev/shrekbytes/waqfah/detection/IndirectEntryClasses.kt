package dev.shrekbytes.waqfah.detection

// One activity as the package manager declares it. For an <activity-alias>,
// [targetActivity] names the real class behind it; otherwise it is null.
internal data class DeclaredActivity(val name: String, val targetActivity: String?)

// The classes whose resume means an indirect entry (see CONTEXT.md): the
// package's share and view [handlers], minus the way a normal open happens.
//
// Usage events report the class that actually ran, never the alias it was
// launched through, so a launcher exempts its target as well as its own name.
// Many apps launch through an alias (switchable icons are built that way);
// exempting only the alias left an app whose launcher target also accepts
// shares permanently suppressed.
//
// Handlers are matched by declared name only. Resolving their aliases too would
// newly suppress classes some apps may pass through on a normal launch.
internal fun indirectEntryClassNames(
    handlers: List<DeclaredActivity>,
    launchers: List<DeclaredActivity>,
): Set<String> =
    handlers.map { it.name }.toSet() - launchers.flatMap { listOfNotNull(it.name, it.targetActivity) }.toSet()
