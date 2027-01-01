// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
package top.lucas04.hyperchanger

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text

private data class Credit(val name: String, val summary: String, val repository: String)

private val sources = listOf(
    Credit("HyperBackground", "1.4.5-beta2 · MIT", "Solomonstery/HyperBackground"),
    Credit("HyperCeiler", "AGPL-3.0 / MIT", "ReChronoRain/HyperCeiler"),
    Credit("HyperIsland", "c702111 · GPL-3.0-only", "1812z/HyperIsland"),
    Credit("InstallerX Revived", "GPL-3.0-only", "wxxsfxyzm/InstallerX-Revived"),
    Credit("KernelSU", "GPL-3.0", "tiann/KernelSU"),
)

private val libraries = listOf(
    Credit("AndroidX Activity", "1.13.0 · Apache-2.0", "androidx/androidx"),
    Credit("AndroidX Compose", "1.13.0 · Apache-2.0", "androidx/androidx"),
    Credit("AndroidX Core", "1.19.0 · Apache-2.0", "androidx/androidx"),
    Credit("AndroidX Lifecycle", "2.11.0 · Apache-2.0", "androidx/androidx"),
    Credit("AndroidX RecyclerView", "1.3.2 · Apache-2.0", "androidx/androidx"),
    Credit("AVIF Coder", "2.2.0 · Apache-2.0 / BSD-3-Clause", "awxkee/avif-coder"),
    Credit("Backdrop / AndroidLiquidGlass", "2.0.0 · Apache-2.0", "Kyant0/AndroidLiquidGlass"),
    Credit("DexKit", "2.2.0 · LGPL-3.0 / Apache-2.0", "LuckyPray/DexKit"),
    Credit("libxposed API", "102.0.0 · Apache-2.0", "libxposed/api"),
    Credit("libxposed Service", "102.0.0 · Apache-2.0", "libxposed/service"),
    Credit("Material Icons Extended", "1.7.8 · Apache-2.0", "androidx/androidx"),
    Credit("MaterialKolor", "6.1.0 · MIT", "jordond/materialkolor"),
    Credit("Miuix", "0.9.5-rc06 · Apache-2.0", "compose-miuix-ui/miuix"),
    Credit("Mochi Compose", "0.3.0 · Apache-2.0", "feice11/mochi-compose"),
    Credit("Shapes", "1.2.0 · Apache-2.0", "Kyant0/Shapes"),
    Credit("Tesseract4Android", "4.9.0 · Apache-2.0", "adaptech-cz/Tesseract4Android"),
    Credit("ZXing", "3.5.3 · Apache-2.0", "zxing/zxing"),
)

private val licenseCardModifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)

@Composable
private fun LicenseList(padding: PaddingValues, scroll: ScrollBehavior, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().pageScroll(scroll),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding() + 12.dp,
        ),
        content = content,
    )
}

@Composable
private fun CreditCard(credit: Credit) {
    val context = LocalContext.current
    SeamlessCard(licenseCardModifier) {
        SharedViewArrowPreference(credit.name, credit.summary) {
            val uri = Uri.parse("https://github.com/${credit.repository}")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.snack_open_link_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
internal fun LicensesPage(back: () -> Unit, onProject: () -> Unit) =
    AppPage(stringResource(R.string.licenses_title), back) { padding, scroll ->
        LicenseList(padding, scroll) {
            item { SmallTitle(stringResource(R.string.licenses_section_project)) }
            item {
                SeamlessCard(licenseCardModifier) {
                    SharedViewArrowPreference(
                        title = stringResource(R.string.app_name),
                        summary = tr("project_license_name", "AGPL-3.0（组合分发）"),
                        onClick = onProject,
                    )
                }
            }
            item { SmallTitle(stringResource(R.string.licenses_section_original)) }
            item { CreditCard(Credit("HyperChanger", "1.2.5 · AGPL-3.0", "ColdP/HyperChanger")) }
            item { SmallTitle(stringResource(R.string.licenses_section_sources)) }
            items(sources, key = { it.name }) { CreditCard(it) }
            item {
                SeamlessCard(licenseCardModifier) {
                    SharedViewArrowPreference("HyperModifier", "GPL-3.0-only", onClick = onProject)
                }
            }
            item { SmallTitle(stringResource(R.string.licenses_section_libraries)) }
            items(libraries, key = { it.name }) { CreditCard(it) }
        }
    }

@Composable
internal fun ProjectLicensePage(back: () -> Unit) {
    val assets = LocalContext.current.assets
    val documents by produceState<List<Pair<String, String>>>(emptyList(), assets) {
        value = withContext(Dispatchers.IO) {
            val texts = assets.list("licenses").orEmpty().filterNot { it == "NOTICE.txt" }.sorted()
            (listOf("NOTICE") + texts.map { "licenses/$it" }).map { path ->
                path.substringAfterLast('/') to assets.open(path).bufferedReader().use { it.readText() }
            }
        }
    }
    AppPage(tr("license", "LICENSE"), back) { padding, scroll ->
        LicenseList(padding, scroll) {
            item {
                SeamlessCard(licenseCardModifier, insideMargin = PaddingValues(16.dp)) {
                    Text(tr("project_license_scope", "本组合分发按 GNU Affero 通用公共许可证第 3 版提供。Hyper Changer 原创代码保留 AGPL-3.0-or-later 授权；改编自 HyperModifier 的文件为 GPL-3.0-only，其他第三方组件保留各自的许可。请参阅 NOTICE 与下列许可原文，分发时提供对应源代码及修改说明。"))
                }
            }
            item { CreditCard(Credit(tr("project_license_source", "查看项目源代码"), AboutInfo.PROJECT_REPO, AboutInfo.PROJECT_REPO)) }
            items(documents, key = { it.first }) { (name, text) ->
                SmallTitle(if (name == "NOTICE") tr("thirdPartyNotices", "第三方组件声明") else name)
                SeamlessCard(licenseCardModifier, insideMargin = PaddingValues(16.dp)) {
                    Text(text, fontSize = 13.sp)
                }
            }
        }
    }
}
