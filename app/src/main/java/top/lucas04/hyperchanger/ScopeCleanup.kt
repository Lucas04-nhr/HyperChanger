// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

internal fun obsoleteScopePackages(current: List<String>, hookScope: String): List<String> {
    val allowed = hookScope.split(',').toHashSet()
    return current.distinct().filterNot { it in allowed }
}
