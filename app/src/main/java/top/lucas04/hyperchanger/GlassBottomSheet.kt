// SPDX-License-Identifier: AGPL-3.0-or-later

package top.lucas04.hyperchanger

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.basic.MochiSheetScaffold
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListColors
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.navigation.MochiNavDefaults
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.MochiNavigator
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.theme.LocalContentColor
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

internal val LocalAppSheetBackground = staticCompositionLocalOf { Color.Unspecified }
internal val LocalAppSheetBottomInset = staticCompositionLocalOf { 0.dp }
private const val AppSheetRootRoute = "app.sheet.root"
private const val AppSheetMenuRoute = "app.sheet.menu"

internal object AppSheetSystemBars {
    private class Entry(val lightNavigationBars: Boolean)

    private val entries = mutableStateListOf<Entry>()

    val lightNavigationBars: Boolean?
        get() = entries.lastOrNull()?.lightNavigationBars

    fun push(lightNavigationBars: Boolean): Any = Entry(lightNavigationBars).also { entries.add(it) }

    fun remove(token: Any) {
        entries.remove(token)
    }
}

@Composable
internal fun PaddingValues.withSheetBottomInset(): PaddingValues {
    val bottom = LocalAppSheetBottomInset.current
    if (bottom <= 0.dp) return this
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding(),
        end = calculateEndPadding(layoutDirection),
        bottom = calculateBottomPadding() + bottom,
    )
}

@Composable
internal fun AppMochiSheetContent(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    // Keep the same scroll state and content when the IME changes the bottom inset.
    MochiSheetContent(
        modifier = modifier,
        verticalArrangement = Arrangement.Top,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = LocalAppSheetBottomInset.current),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

@Composable
internal fun AppMochiSheetScaffold(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues? = null,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val bottomInset = LocalAppSheetBottomInset.current
    if (contentPadding != null) {
        MochiSheetScaffold(
            header = header,
            modifier = modifier,
            scrollState = scrollState,
            contentPadding = contentPadding.withSheetBottomInset(),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    } else {
        MochiSheetScaffold(
            header = header,
            modifier = modifier,
            scrollState = scrollState,
            contentPadding = null,
            verticalArrangement = Arrangement.Top,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = bottomInset),
                verticalArrangement = verticalArrangement,
                content = content,
            )
        }
    }
}

private class AppSheetPage(
    val title: String,
    val content: @Composable ColumnScope.(onBack: () -> Unit) -> Unit,
)

private val LocalAppSheetPageOpen = staticCompositionLocalOf<((AppSheetPage) -> Unit)?> { null }

@Composable
internal fun MochiSheetListRow(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    checked: Boolean = false,
    loading: Boolean = false,
    enabled: Boolean = true,
    destructive: Boolean = false,
    titleTrailing: (@Composable () -> Unit)? = null,
    status: (@Composable () -> Unit)? = null,
    leadingStyle: MochiListLeadingStyle = MochiListLeadingStyle.Tile,
    leadingSize: Dp = MochiListDefaults.LeadingSize,
    colors: MochiListColors? = null,
) {
    val rowColors = colors ?: MochiListDefaults.colors(accent = MochiTheme.colorScheme.onSurfaceVariant)
    MochiListRow(
        title = title,
        modifier = modifier,
        onClick = onClick,
        subtitle = subtitle,
        value = value,
        leading = leading,
        trailing = trailing,
        chevron = chevron,
        checked = checked,
        loading = loading,
        enabled = enabled,
        destructive = destructive,
        colors = rowColors,
        titleTrailing = titleTrailing,
        status = status,
        leadingStyle = leadingStyle,
        leadingSize = leadingSize,
    )
}

@Composable
internal fun AppInputSheet(
    show: Boolean,
    title: String?,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    summary: String? = null,
    confirmEnabled: Boolean = true,
    confirmLabel: String = tr("确定", "确定"),
    dismissEnabled: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    showHeaderActions: Boolean = true,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    AppMochiSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        dismissEnabled = dismissEnabled,
        onDismissFinished = onDismissFinished,
        initiallyExpanded = initiallyExpanded,
    ) {
        if (showHeaderActions) {
            AppMochiSheetHeader(
                title = title.orEmpty(),
                onClose = onDismissRequest,
                onConfirm = onConfirm,
                closeEnabled = dismissEnabled,
                confirmEnabled = confirmEnabled,
                confirmLabel = confirmLabel,
            )
        } else {
            MochiSheetHeader(title.orEmpty())
        }
        AppMochiSheetContent(
            modifier = Modifier.align(Alignment.CenterHorizontally)
                .widthIn(max = DialogDefaults.MaxWidth)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            summary?.let {
                Text(it, color = MochiTheme.colorScheme.onSurfaceVariant, style = MochiTheme.textStyles.bodyMedium)
            }
            content()
            if (!showHeaderActions) {
                MochiButton(onConfirm, Modifier.fillMaxWidth(), enabled = confirmEnabled) { Text(confirmLabel) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppMochiSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    dismissEnabled: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
    initiallyExpanded: Boolean = false,
    navigator: MochiNavigator? = null,
    expandForChild: Boolean = false,
    expandedOnly: Boolean = false,
    extendContentBehindNavigationBar: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val background = if (containerColor == Color.Unspecified) MiuixTheme.colorScheme.surface else containerColor
    val childOpen = navigator?.canPop == true
    WindowBottomSheet(
        show = show,
        backgroundColor = background,
        allowDismiss = dismissEnabled && !childOpen,
        onDismissRequest = { if (dismissEnabled && navigator?.canPop != true) onDismissRequest() },
        onDismissFinished = onDismissFinished,
        insideMargin = DpSize(0.dp, 0.dp),
        enableNestedScroll = true,
    ) {
        DisposableEffect(background) {
            val entry = AppSheetSystemBars.push(background.luminance() >= .5f)
            onDispose { AppSheetSystemBars.remove(entry) }
        }
        val density = LocalDensity.current
        val nav = WindowInsets.navigationBarsIgnoringVisibility.getBottom(density)
        val ime = WindowInsets.ime.getBottom(density)
        val inset = if (extendContentBehindNavigationBar) with(density) { (nav - ime).coerceAtLeast(0).toDp() } else 0.dp
        val expanded = initiallyExpanded || expandedOnly || expandForChild || ime > 0
        AppMochiTheme {
            CompositionLocalProvider(
                LocalAppSheetBackground provides background,
                LocalAppSheetBottomInset provides inset,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(if (expanded) 1f else .68f)
                        .then(if (extendContentBehindNavigationBar) Modifier else Modifier.navigationBarsPadding()),
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun Modifier.appSheetPageBackground(): Modifier = background(LocalAppSheetBackground.current)

@Composable
internal fun sheetCardColor(preferred: Color): Color {
    val background = LocalAppSheetBackground.current
    return if (background != Color.Unspecified && background.alpha == 1f && background.luminance() >= .5f) {
        Color.White
    } else {
        preferred
    }
}

@Composable
internal fun AppSheetListCard(
    animateHeight: Boolean = true,
    content: @Composable () -> Unit,
) {
    MochiListCard(
        colors = MochiListDefaults.colors(container = sheetCardColor(MochiDefaults.groupedContainer())),
        showDividers = false,
        animateHeight = animateHeight,
        content = content,
    )
}

@Composable
internal fun AppActionSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    dismissEnabled: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
    initiallyExpanded: Boolean = false,
    contentPadding: PaddingValues? = null,
    spaceShortContent: Boolean = false,
    summary: String? = null,
    showCloseButton: Boolean = false,
    enableDropdownNavigation: Boolean = false,
    compactControls: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!enableDropdownNavigation) {
        AppMochiSheet(show, onDismissRequest, dismissEnabled, onDismissFinished, containerColor, initiallyExpanded) {
            AppActionSheetBody(
                title = title,
                dismissEnabled = dismissEnabled,
                contentPadding = contentPadding,
                spaceShortContent = spaceShortContent,
                summary = summary,
                showCloseButton = showCloseButton,
                onDismissRequest = onDismissRequest,
                content = content,
            )
        }
        return
    }

    val navigator = rememberMochiNavigator(AppSheetRootRoute)
    var page by remember { mutableStateOf<AppSheetPage?>(null) }
    LaunchedEffect(show) {
        if (!show) page = null
        if (page == null) navigator.popTo(0)
    }
    val openPage: (AppSheetPage) -> Unit = { requested ->
        if (navigator.current == AppSheetRootRoute) {
            page = requested
            navigator.push(AppSheetMenuRoute)
        }
    }
    AppMochiSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        dismissEnabled = dismissEnabled,
        onDismissFinished = onDismissFinished,
        containerColor = containerColor,
        initiallyExpanded = initiallyExpanded,
        navigator = navigator,
        expandForChild = navigator.canPop,
    ) {
        val surface = LocalAppSheetBackground.current
        val styles = MochiTheme.textStyles
        val controlStyles = if (compactControls) {
            styles.copy(
                body = styles.body.copy(fontSize = 15.sp, lineHeight = 20.sp),
                bodyLarge = styles.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                subhead = styles.subhead.copy(fontSize = 13.sp, lineHeight = 18.sp),
            )
        } else {
            styles
        }
        CompositionLocalProvider(
            LocalAppSheetPageOpen provides openPage,
        ) {
            MochiTheme(colors = MochiTheme.colorScheme, textStyles = controlStyles, systemBarAppearance = false) {
                MochiNavHost(
                    navigator = navigator,
                    modifier = Modifier.fillMaxSize(),
                    spec = MochiNavDefaults.spec(pushBackdrop = surface),
                    windowGlass = false,
                ) { route ->
                    if (route == AppSheetMenuRoute) {
                        page?.let { activePage ->
                            key(activePage) {
                                MochiSheetSubpage(activePage) {
                                    if (page === activePage && navigator.current == AppSheetMenuRoute) {
                                        navigator.pop()
                                    }
                                }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                            AppActionSheetBody(
                                title = title,
                                dismissEnabled = dismissEnabled,
                                contentPadding = contentPadding,
                                spaceShortContent = spaceShortContent,
                                summary = summary,
                                showCloseButton = showCloseButton,
                                onDismissRequest = onDismissRequest,
                                content = content,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.AppActionSheetBody(
    title: String?,
    dismissEnabled: Boolean,
    contentPadding: PaddingValues?,
    spaceShortContent: Boolean,
    summary: String?,
    showCloseButton: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (showCloseButton) {
        AppMochiSheetHeader(title.orEmpty(), onDismissRequest, onConfirm = null, closeEnabled = dismissEnabled)
    } else if (title != null) {
        MochiSheetHeader(title, Modifier.semantics { paneTitle = title })
    }
    val contentModifier = Modifier.align(Alignment.CenterHorizontally)
        .widthIn(max = DialogDefaults.MaxWidth)
        .padding(top = if (title == null) 6.dp else 0.dp)
    if (contentPadding == null) {
        AppMochiSheetContent(
            modifier = contentModifier,
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            summary?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = MochiTheme.colorScheme.onSurfaceVariant,
                    style = MochiTheme.textStyles.bodyMedium,
                )
            }
            content()
        }
    } else {
        val spacingModifier = if (spaceShortContent) {
            Modifier.layout { measurable, constraints ->
                val body = measurable.measure(constraints)
                val topSpace = if (constraints.hasBoundedHeight) {
                    ((constraints.maxHeight - body.height) / 4).coerceIn(0, 64.dp.roundToPx())
                } else {
                    0
                }
                layout(body.width, body.height + topSpace) { body.placeRelative(0, topSpace) }
            }
        } else {
            Modifier
        }
        Column(
            modifier = contentModifier.fillMaxWidth()
                .then(spacingModifier)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding.withSheetBottomInset()),
            content = content,
        )
    }
}

@Composable
private fun MochiSheetSubpage(
    page: AppSheetPage,
    onBack: () -> Unit,
) {
    AppMochiSheetScaffold(
        modifier = Modifier.fillMaxSize().appSheetPageBackground(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        header = {
            AppMochiSheetHeader(
                title = page.title,
                onClose = onBack,
                onBack = onBack,
                onConfirm = null,
            )
        },
    ) {
        page.content(this, onBack)
    }
}

@Composable
private fun MochiSheetMenuRows(items: List<DropdownItem>, onSelection: () -> Unit) {
    AppSheetListCard {
        for (item in items) {
            MochiSheetListRow(
                title = item.text,
                checked = item.selected,
                enabled = item.enabled,
                leading = item.icon?.let { icon -> { icon(Modifier.size(28.dp)) } },
                onClick = {
                    item.onClick?.invoke()
                    onSelection()
                },
            )
        }
    }
}

@Composable
internal fun MochiSheetDropdown(
    items: List<DropdownItem>,
    title: String,
    enabled: Boolean = true,
    dismissOnSelection: Boolean = true,
    anchor: @Composable (onClick: () -> Unit, enabled: Boolean) -> Unit,
) {
    MochiSheetPageLink(title, enabled && items.isNotEmpty(), anchor) { onBack ->
        MochiSheetMenuRows(items) { if (dismissOnSelection) onBack() }
    }
}

@Composable
internal fun MochiSheetPageLink(
    title: String,
    enabled: Boolean,
    anchor: @Composable (onClick: () -> Unit, enabled: Boolean) -> Unit,
    content: @Composable ColumnScope.(onBack: () -> Unit) -> Unit,
) {
    var fallbackOpen by remember { mutableStateOf(false) }
    val openInParent = LocalAppSheetPageOpen.current
    val latestContent by rememberUpdatedState(content)
    anchor(
        {
            if (enabled) {
                if (openInParent != null) {
                    openInParent(AppSheetPage(title) { onBack -> latestContent(this, onBack) })
                } else {
                    fallbackOpen = true
                }
            }
        },
        enabled,
    )
    if (openInParent == null) {
        AppMochiSheet(
            show = fallbackOpen,
            onDismissRequest = { fallbackOpen = false },
            initiallyExpanded = true,
        ) {
            MochiSheetSubpage(AppSheetPage(title, content)) { fallbackOpen = false }
        }
    }
}

@Composable
internal fun MochiSheetChoice(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    showValueAsSubtitle: Boolean = false,
    onSelect: (Int) -> Unit,
) {
    MochiSheetDropdown(
        items = items.mapIndexed { index, item ->
            DropdownItem(item, selected = index == selectedIndex, onClick = { onSelect(index) })
        },
        title = title,
        enabled = enabled,
    ) { toggle, available ->
        val selected = items.getOrNull(selectedIndex)
        MochiSheetListRow(
            title = title,
            subtitle = selected.takeIf { showValueAsSubtitle },
            value = selected.takeUnless { showValueAsSubtitle },
            chevron = true,
            enabled = available,
            onClick = toggle,
        )
    }
}

@Composable
internal fun AppMochiSheetHeader(
    title: String,
    onClose: () -> Unit,
    onConfirm: (() -> Unit)?,
    closeEnabled: Boolean = true,
    confirmEnabled: Boolean = true,
    confirmLabel: String = tr("确定", "确定"),
    navigationIcon: (@Composable () -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
    trailingActions: (@Composable () -> Unit)? = null,
) {
    val navigationLabel = if (onBack == null) tr("app_material_close", "关闭") else tr("app_material_back", "返回上一级")
    val barColors = MochiButtonDefaults.barColors()
    MochiSheetHeader(
        title = title,
        modifier = Modifier.semantics { if (title.isNotEmpty()) paneTitle = title },
        navigationIcon = navigationIcon ?: {
            MochiBarIconButton(
                onClick = onBack ?: onClose,
                enabled = closeEnabled,
                colors = barColors,
                modifier = Modifier.semantics { contentDescription = navigationLabel },
                navId = "sheet.leading",
                contentKey = if (onBack == null) "close" else "back",
            ) { SheetActionIcon(check = false, back = onBack != null) }
        },
        actions = trailingActions ?: onConfirm?.let { confirm ->
            {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onSelectAll != null) {
                        MochiBarIconButton(
                            onClick = onSelectAll,
                            enabled = true,
                            colors = barColors,
                            navId = "sheet.selectAll",
                            contentKey = "selectAll",
                        ) {
                            Icon(rememberSymbolPainter(MiuixIcons.Symbol.SelectAll), tr("全选", "全选"),
                                Modifier.size(22.dp), tint = LocalContentColor.current)
                        }
                    }
                    MochiBarIconButton(
                        onClick = confirm,
                        enabled = confirmEnabled,
                        colors = MochiButtonDefaults.colors(MochiButtonStyle.Filled),
                        modifier = Modifier.semantics { contentDescription = confirmLabel },
                        navId = "sheet.trailing",
                        contentKey = "confirm",
                    ) { SheetActionIcon(check = true) }
                }
            }
        },
    )
}

@Composable
private fun SheetActionIcon(check: Boolean, back: Boolean = false) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        fun segment(x1: Float, y1: Float, x2: Float, y2: Float) {
            fun x(fraction: Float) = size.width * if (back && layoutDirection == LayoutDirection.Rtl) 1f - fraction else fraction
            drawLine(
                color,
                Offset(x(x1), size.height * y1),
                Offset(x(x2), size.height * y2),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        if (check) {
            segment(.20f, .50f, .42f, .72f)
            segment(.42f, .72f, .81f, .30f)
        } else if (back) {
            segment(.61f, .24f, .35f, .50f)
            segment(.35f, .50f, .61f, .76f)
        } else {
            segment(.25f, .25f, .75f, .75f)
            segment(.25f, .75f, .75f, .25f)
        }
    }
}

@Composable
internal fun MochiFormField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else 6,
    secure: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotEmpty() && !useLabelAsPlaceholder) {
            Text(label, style = MochiTheme.textStyles.bodyMedium, color = MochiTheme.colorScheme.onSurfaceVariant)
        }
        MochiTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth(),
            placeholder = label,
            enabled = enabled,
            singleLine = singleLine,
            maxLines = maxLines,
            secure = secure,
            clearButton = false,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
        )
    }
}

@Composable
private fun glassSheetForeground(): Color =
    if (MiuixTheme.colorScheme.surface.luminance() > .5f) Color(0xFF191919) else Color.White

@Composable
internal fun GlassBottomSheet(
    show: Boolean,
    title: String? = null,
    subtitle: String? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    headerEndAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val foreground = glassSheetForeground()
    AppMochiSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) {
        if (title != null && subtitle == null && headerEndAction == null) {
            AppMochiSheetHeader(
                title = title,
                onClose = onDismissRequest,
                onConfirm = null,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp + LocalAppSheetBottomInset.current),
                content = content,
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalAppSheetBottomInset.current),
            ) {
                if (title != null || subtitle != null || headerEndAction != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            title?.let {
                                MiuixText(
                                    text = it,
                                    style = MiuixTheme.textStyles.title3,
                                    fontWeight = FontWeight.SemiBold,
                                    color = foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            subtitle?.let {
                                MiuixText(
                                    text = it,
                                    style = MiuixTheme.textStyles.body2,
                                    color = foreground.copy(alpha = .68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        headerEndAction?.invoke()
                    }
                }
                content()
            }
        }
    }
}

private const val SHEET_PROGRESSIVE_BLUR_RADIUS = 6.0f
private const val SHEET_PROGRESSIVE_BLUR_FADE_START = 0.20f
private const val SHEET_PROGRESSIVE_OVERLAY_ALPHA = 0.88f
private val SHEET_PROGRESSIVE_BLUR_EXTRA_HEIGHT = 28.dp

/**
 * Full-bleed scrollable sheet where scrolling content passes behind
 * top header and bottom edge regions softened by MIUIX progressiveTextureBlur.
 */
@Composable
internal fun GlassProgressiveBlurBottomSheet(
    show: Boolean,
    title: String? = null,
    subtitle: String? = null,
    maxHeight: Dp = 560.dp,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    headerEndAction: (@Composable () -> Unit)? = null,
    headerExtra: (@Composable ColumnScope.() -> Unit)? = null,
    bottomBar: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.(contentPadding: PaddingValues) -> Unit,
) {
    val foreground = glassSheetForeground()
    val sheetBaseColor = MiuixTheme.colorScheme.surface
    val density = LocalDensity.current
    // miuix 0.9.5-rc06 removed the content-drawing lambda: backgroundColor is painted before
    // the captured content, which the backdrop records itself (see LayerBackdropModifier).
    val progressiveBackdrop = rememberMiuixLayerBackdrop(backgroundColor = sheetBaseColor)
    val glassBottomBackdrop = rememberLayerBackdrop {
        drawRect(sheetBaseColor)
        drawContent()
    }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }

    AppMochiSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        initiallyExpanded = true,
    ) {
        val navBottom = LocalAppSheetBottomInset.current
        val bottomContentPadding = if (bottomBar != null) {
            maxOf(navBottom + 16.dp, bottomBarHeightDp + 8.dp)
        } else {
            navBottom + 16.dp
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(glassBottomBackdrop)
                    .miuixLayerBackdrop(progressiveBackdrop),
            ) {
                content(
                    PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = headerHeightDp + 6.dp,
                        bottom = bottomContentPadding,
                    ),
                )
            }

            val blurHeight = headerHeightDp + SHEET_PROGRESSIVE_BLUR_EXTRA_HEIGHT
            if (headerHeightPx > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(blurHeight)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.White,
                                    0.58f to Color.White,
                                    0.85f to Color.White.copy(alpha = 0.35f),
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .progressiveTextureBlur(
                                backdrop = progressiveBackdrop,
                                shape = RectangleShape,
                                blurRadius = SHEET_PROGRESSIVE_BLUR_RADIUS,
                                gradient = ProgressiveBlur.Top.copy(startFraction = SHEET_PROGRESSIVE_BLUR_FADE_START),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to sheetBaseColor.copy(alpha = SHEET_PROGRESSIVE_OVERLAY_ALPHA),
                                    0.55f to sheetBaseColor.copy(alpha = SHEET_PROGRESSIVE_OVERLAY_ALPHA * 0.55f),
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { headerHeightPx = it.height },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (title != null || subtitle != null || headerEndAction != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                title?.let {
                                    MiuixText(
                                        text = it,
                                        style = MiuixTheme.textStyles.title3,
                                        fontWeight = FontWeight.SemiBold,
                                        color = foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                subtitle?.let {
                                    MiuixText(
                                        text = it,
                                        style = MiuixTheme.textStyles.body2,
                                        color = foreground.copy(alpha = .68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            headerEndAction?.invoke()
                        }
                    }
                    headerExtra?.invoke(this)
                }
            }

            if (bottomBar != null) {
                CompositionLocalProvider(
                    LocalMiuixBackdrop provides progressiveBackdrop,
                    LocalToolbarBackdrop provides glassBottomBackdrop,
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = navBottom)
                            .onSizeChanged { bottomBarHeightPx = it.height },
                        content = bottomBar,
                    )
                }
            }
        }
    }
}
