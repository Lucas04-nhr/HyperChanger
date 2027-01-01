// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright 2026 btm_m
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger

internal fun systemProperty(key: String): String = OsCompatibility.systemProperty(key)

internal fun isHyperOs(): Boolean = OsCompatibility.isHyperOs4()

internal fun hookMessages(context: android.content.Context): String? = runCatching {
    val repo = ModuleLogRepository(context)
    val refreshed = runCatching { repo.refresh() }.getOrDefault(false)
    val messages = repo.read(0).asReversed().mapNotNull { entry ->
        entry.text.lineSequence().first().takeIf { it.startsWith("[HyperChanger][") }
    }
    if (!refreshed && messages.isEmpty()) null else messages.joinToString("\n")
}.getOrNull()
