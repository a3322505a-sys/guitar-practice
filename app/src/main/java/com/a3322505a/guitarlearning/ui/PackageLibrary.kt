package com.a3322505a.guitarlearning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.a3322505a.guitarlearning.assets.song.LibraryPractice
import com.a3322505a.guitarlearning.assets.song.LibrarySnapshot
import kotlinx.coroutines.launch

internal data class PackageCardUiModel(
    val id: String,
    val title: String,
    val practices: List<LibraryPractice>,
    val isTeaching: Boolean,
    val author: String = "",
    val practiceTier: String? = null,
)

internal data class PracticeTabBuckets(
    val daily: List<PackageCardUiModel>,
    val extra: List<PackageCardUiModel>,
)

internal fun effectiveDailyPracticeIds(
    packages: List<PackageCardUiModel>,
    savedDailyIds: Set<String>?,
): Set<String> = savedDailyIds ?: packages.filter { it.practiceTier == "daily" }.map { it.id }.toSet()

internal fun practiceTabBuckets(
    packages: List<PackageCardUiModel>,
    dailyIds: Set<String>,
): PracticeTabBuckets = PracticeTabBuckets(
    daily = packages.filter { it.id in dailyIds },
    extra = packages.filter { it.isTeaching && it.id !in dailyIds },
)

internal fun songTabPackages(packages: List<PackageCardUiModel>): List<PackageCardUiModel> =
    packages.filter { !it.isTeaching }

/** Keep variants and source arrangements selectable; only explicitly hidden practices are omitted. */
internal fun packageCards(snapshot: LibrarySnapshot): List<PackageCardUiModel> = snapshot.packages.distinctBy { it.identity.packageId }.map { pkg ->
    val practices = snapshot.packagePractices[pkg.identity.packageId].orEmpty().filter { it.visibility != "hidden" }
    val isTeaching = when (pkg.libraryCategory) {
        "teaching" -> true
        "song" -> false
        else -> practices.any { p ->
            p.lesson != null || p.teaching?.let { t ->
                listOf(t.category, t.technique, t.use, t.explanation).any(String::isNotBlank)
            } == true
        }
    }
    PackageCardUiModel(pkg.identity.packageId, pkg.title, practices, isTeaching, pkg.author, pkg.practiceTier)
}

private fun recentPractice(pkg: PackageCardUiModel, recent: List<String>): LibraryPractice? =
    recent.firstNotNullOfOrNull { id -> pkg.practices.firstOrNull { it.key.encoded == id } } ?: pkg.practices.firstOrNull()

private fun orderedPackages(packages: List<PackageCardUiModel>, recent: List<String>): List<PackageCardUiModel> =
    packages.sortedBy { pkg -> recent.indexOfFirst { id -> pkg.practices.any { it.key.encoded == id } }.takeIf { it >= 0 } ?: Int.MAX_VALUE }

@Composable
internal fun PackageLibraryScreen(
    packages: List<PackageCardUiModel>,
    ready: Boolean,
    selectedPracticeId: String?,
    onPractice: (LibraryPractice) -> Unit,
    onManage: () -> Unit,
    recent: List<String> = emptyList(),
    favorites: Set<String> = emptySet(),
    onFavorite: (String) -> Unit = {},
    focusedPackageId: String? = null,
    dailyIds: Set<String> = emptySet(),
    onToggleDaily: (String, Boolean) -> Unit = { _, _ -> },
    initialPage: Int = 0,
    onPageChange: (Int) -> Unit = {},
) {
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, 1), pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val practiceListState = rememberLazyListState()
    val songListState = rememberLazyListState()

    val buckets = remember(packages, dailyIds) { practiceTabBuckets(packages, dailyIds) }
    val songPackages = remember(packages, recent) { orderedPackages(songTabPackages(packages), recent) }
    val filteredSongs = remember(songPackages, query, category, recent, favorites) {
        songPackages.filter { pkg ->
            val matches = query.isBlank() || listOf(pkg.title, pkg.author).plus(pkg.practices.map { it.title })
                .any { it.contains(query.trim(), ignoreCase = true) }
            matches && when (category) {
                1 -> pkg.practices.any { it.key.encoded in recent }
                2 -> pkg.id in favorites
                else -> true
            }
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onPageChange(pagerState.currentPage)
    }
    LaunchedEffect(focusedPackageId, packages) {
        val id = focusedPackageId ?: return@LaunchedEffect
        val focusedPkg = packages.firstOrNull { it.id == id } ?: return@LaunchedEffect
        query = ""
        category = 0
        expandedId = id
        val targetPage = if (focusedPkg.isTeaching) 0 else 1
        if (pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
    }
    LaunchedEffect(focusedPackageId, buckets.daily.map { it.id }, buckets.extra.map { it.id }) {
        val id = focusedPackageId ?: return@LaunchedEffect
        val dailyIndex = buckets.daily.indexOfFirst { it.id == id }
        if (dailyIndex >= 0) {
            practiceListState.scrollToItem(1 + dailyIndex)
            return@LaunchedEffect
        }
        val extraIndex = buckets.extra.indexOfFirst { it.id == id }
        if (extraIndex >= 0) {
            val dailyBlockCount = maxOf(1, buckets.daily.size)
            practiceListState.scrollToItem(1 + dailyBlockCount + 1 + extraIndex)
        }
    }
    LaunchedEffect(focusedPackageId, filteredSongs.map { it.id }) {
        val id = focusedPackageId ?: return@LaunchedEffect
        val index = filteredSongs.indexOfFirst { it.id == id }
        if (index >= 0) songListState.scrollToItem(index + 3) // search, continuation, filters
    }

    val songAvailablePractices = remember(songPackages) { songPackages.flatMap { it.practices } }
    val continuation = recent.firstNotNullOfOrNull { id -> songAvailablePractices.firstOrNull { it.key.encoded == id } }
        ?: songAvailablePractices.firstOrNull { it.key.encoded == selectedPracticeId }
    val importedSong = songPackages.firstOrNull { it.id == focusedPackageId }
    val bannerPractice = importedSong?.let { recentPractice(it, recent) } ?: continuation
    val bannerPackage = songPackages.firstOrNull { pkg -> pkg.practices.any { it.key == bannerPractice?.key } }
    val colors = PracticeSkin.colors

    Surface(color = colors.background, modifier = Modifier.fillMaxSize().testTag("package-library")) {
        Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
            AppTopBar("曲包库") {
                AppButton(
                    "管理 · 外观",
                    onManage,
                    Modifier.testTag("library-settings"),
                    size = AppButtonSize.Sm,
                    style = AppButtonStyle.Quiet,
                )
            }
            SecondaryBar(
                labels = listOf("练习", "曲目"),
                selectedIndex = pagerState.currentPage,
                onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                modifier = Modifier.testTag("library-tabs"),
            )
            if (!ready) LinearProgressIndicator(Modifier.fillMaxWidth())
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                if (page == 0) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            Modifier
                                .widthIn(max = 1080.dp)
                                .fillMaxSize()
                                .padding(horizontal = 12.dp)
                                .testTag("practice-library-list"),
                            state = practiceListState,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item("daily-header") {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("每日必练", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text("保底热身 · 随心开练", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                }
                            }
                            if (buckets.daily.isEmpty()) {
                                item("daily-empty") {
                                    AppCard(modifier = Modifier.testTag("daily-empty-hint")) {
                                        Text(
                                            "当前没有每日必练曲包，可在下方加练右侧菜单随时加入。",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            } else {
                                items(buckets.daily, key = { "daily-${it.id}" }) { pkg ->
                                    DailyPracticeCard(
                                        pkg = pkg,
                                        recent = recent,
                                        expanded = expandedId == pkg.id,
                                        selectedPracticeId = selectedPracticeId,
                                        onToggleExpand = { expandedId = if (expandedId == pkg.id) null else pkg.id },
                                        onPractice = onPractice,
                                        onRemoveDaily = { onToggleDaily(pkg.id, false) },
                                    )
                                }
                            }
                            if (buckets.extra.isNotEmpty()) {
                                item("extra-header") {
                                    Text(
                                        "加练",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                    )
                                }
                                items(buckets.extra, key = { "extra-${it.id}" }) { pkg ->
                                    ExtraPracticeCard(
                                        pkg = pkg,
                                        expanded = expandedId == pkg.id,
                                        selectedPracticeId = selectedPracticeId,
                                        onToggleExpand = { expandedId = if (expandedId == pkg.id) null else pkg.id },
                                        onPractice = onPractice,
                                        onAddDaily = { onToggleDaily(pkg.id, true) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            Modifier
                                .widthIn(max = 1080.dp)
                                .fillMaxSize()
                                .padding(horizontal = 12.dp)
                                .testTag("library-list"),
                            state = songListState,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item("search") {
                                OutlinedTextField(
                                    query,
                                    { query = it },
                                    singleLine = true,
                                    label = { Text("搜索曲名、作者、段落") },
                                    modifier = Modifier.fillMaxWidth().testTag("library-search"),
                                )
                            }
                            item("continuation") {
                                if (bannerPractice != null) AppCard(
                                    variant = AppCardVariant.Banner,
                                    modifier = Modifier.testTag("continue-banner"),
                                ) {
                                    Text(
                                        if (importedSong != null) "已导入" else "继续练习",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        bannerPackage?.title.orEmpty(),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        bannerPractice.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = colors.textSecondary,
                                    )
                                    AppButton(
                                        if (importedSong != null) "开始练习" else "继续练习",
                                        { onPractice(bannerPractice) },
                                        Modifier.fillMaxWidth().testTag("continue-practice"),
                                        symbol = AppSymbol.Play,
                                    )
                                }
                            }
                            item("filters") {
                                FilterChips(listOf("全部", "最近", "收藏"), category, { category = it })
                            }
                            if (ready && filteredSongs.isEmpty()) item("empty") {
                                AppCard {
                                    Text(if (songPackages.isEmpty()) "还没有曲包，点击“管理 · 外观”导入。" else "没有匹配曲包")
                                }
                            }
                            items(filteredSongs, key = { it.id }) { pkg ->
                                val expanded = expandedId == pkg.id
                                AppCard(contentPadding = PaddingValues(0.dp), contentSpacing = 0.dp) {
                                    AppListRow(
                                        pkg.title,
                                        onClick = {
                                            if (pkg.practices.size == 1) onPractice(pkg.practices.single())
                                            else expandedId = if (expanded) null else pkg.id
                                        },
                                        modifier = Modifier.testTag("package-${pkg.id}"),
                                        enabled = pkg.practices.isNotEmpty(),
                                        subtitle = listOf(pkg.author, "${pkg.practices.size} 段")
                                            .filter(String::isNotBlank)
                                            .joinToString(" · "),
                                        trailing = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val favorite = pkg.id in favorites
                                                AppIconButton(
                                                    if (favorite) AppSymbol.Star else AppSymbol.StarBorder,
                                                    if (favorite) "取消收藏 ${pkg.title}" else "收藏 ${pkg.title}",
                                                    { onFavorite(pkg.id) },
                                                    Modifier.testTag("favorite-${pkg.id}").semantics { selected = favorite },
                                                )
                                                Box {
                                                    var menuOpen by remember { mutableStateOf(false) }
                                                    val inDaily = pkg.id in dailyIds
                                                    AppIconButton(
                                                        AppSymbol.More,
                                                        "更多操作 ${pkg.title}",
                                                        { menuOpen = true },
                                                        Modifier.testTag("song-menu-${pkg.id}"),
                                                    )
                                                    AppChoiceMenu(
                                                        expanded = menuOpen,
                                                        labels = listOf(if (inDaily) "移出每日必练" else "加入每日必练"),
                                                        selectedIndex = -1,
                                                        onSelect = { onToggleDaily(pkg.id, !inDaily) },
                                                        onDismiss = { menuOpen = false },
                                                    )
                                                }
                                            }
                                        },
                                    )
                                    if (expanded) PracticeRows(pkg, selectedPracticeId, onPractice)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyPracticeCard(
    pkg: PackageCardUiModel,
    recent: List<String>,
    expanded: Boolean,
    selectedPracticeId: String?,
    onToggleExpand: () -> Unit,
    onPractice: (LibraryPractice) -> Unit,
    onRemoveDaily: () -> Unit,
) {
    val colors = PracticeSkin.colors
    val matchedRecent = recent.firstNotNullOfOrNull { id -> pkg.practices.firstOrNull { it.key.encoded == id } }
    val hasRecent = matchedRecent != null
    val targetPractice = matchedRecent ?: pkg.practices.firstOrNull()
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth().testTag("daily-card-${pkg.id}"),
        shape = RoundedCornerShape(PracticeSkin.metrics.cornerMedium),
        color = colors.surfaceSelected,
        contentColor = colors.textPrimary,
        border = BorderStroke(PracticeSkin.metrics.borderWidth, colors.borderSubtle),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clickable(enabled = pkg.practices.isNotEmpty()) {
                        if (pkg.practices.size == 1) onPractice(pkg.practices.single())
                        else onToggleExpand()
                    },
            ) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(colors.primary))
                Column(
                    Modifier.weight(1f).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                pkg.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (targetPractice != null) {
                                Text(
                                    if (hasRecent) "上次练到：${targetPractice.title}" else targetPractice.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box {
                            AppIconButton(
                                AppSymbol.More,
                                "更多操作 ${pkg.title}",
                                { menuOpen = true },
                                Modifier.testTag("daily-menu-${pkg.id}"),
                            )
                            AppChoiceMenu(
                                expanded = menuOpen,
                                labels = listOf(if (pkg.isTeaching) "移至加练" else "移出每日必练"),
                                selectedIndex = -1,
                                onSelect = { onRemoveDaily() },
                                onDismiss = { menuOpen = false },
                            )
                        }
                    }
                    if (targetPractice != null) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppButton(
                                text = if (hasRecent) "继续" else "开练",
                                onClick = { onPractice(targetPractice) },
                                modifier = Modifier.testTag("daily-start-${pkg.id}"),
                                size = AppButtonSize.Md,
                                style = AppButtonStyle.Primary,
                                symbol = AppSymbol.Play,
                            )
                            Spacer(Modifier.weight(1f))
                            if (pkg.practices.size > 1) {
                                Text(
                                    "${pkg.practices.size} 段",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primaryText,
                                )
                                AppIcon(
                                    if (expanded) AppSymbol.Collapse else AppSymbol.Expand,
                                    contentDescription = if (expanded) "收起段落" else "展开段落",
                                    size = 16.dp,
                                    tint = colors.primaryText,
                                )
                            }
                        }
                    }
                }
            }
            if (expanded) PracticeRows(pkg, selectedPracticeId, onPractice, tagPrefix = "daily-practice-")
        }
    }
}

@Composable
private fun ExtraPracticeCard(
    pkg: PackageCardUiModel,
    expanded: Boolean,
    selectedPracticeId: String?,
    onToggleExpand: () -> Unit,
    onPractice: (LibraryPractice) -> Unit,
    onAddDaily: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    AppCard(
        modifier = Modifier.testTag("extra-card-${pkg.id}"),
        contentPadding = PaddingValues(0.dp),
        contentSpacing = 0.dp,
    ) {
        AppListRow(
            pkg.title,
            onClick = {
                if (pkg.practices.size == 1) onPractice(pkg.practices.single())
                else onToggleExpand()
            },
            modifier = Modifier.testTag("package-${pkg.id}"),
            enabled = pkg.practices.isNotEmpty(),
            subtitle = listOf(pkg.author, "${pkg.practices.size} 段")
                .filter(String::isNotBlank)
                .joinToString(" · "),
            trailing = {
                Box {
                    AppIconButton(
                        AppSymbol.More,
                        "更多操作 ${pkg.title}",
                        { menuOpen = true },
                        Modifier.testTag("extra-menu-${pkg.id}"),
                    )
                    AppChoiceMenu(
                        expanded = menuOpen,
                        labels = listOf("设为每日必练"),
                        selectedIndex = -1,
                        onSelect = { onAddDaily() },
                        onDismiss = { menuOpen = false },
                    )
                }
            },
        )
        if (expanded) PracticeRows(pkg, selectedPracticeId, onPractice)
    }
}

@Composable
private fun PracticeRows(
    pkg: PackageCardUiModel,
    selectedPracticeId: String?,
    onPractice: (LibraryPractice) -> Unit,
    tagPrefix: String = "practice-",
) {
    val colors = PracticeSkin.colors
    pkg.practices.forEachIndexed { index, practice ->
        HorizontalDivider(color = colors.borderSubtle)
        AppListRow(
            practice.title,
            { onPractice(practice) },
            Modifier.testTag("$tagPrefix${practice.key.encoded}"),
            subtitle = "${practice.suggestedTempo} BPM",
            selected = selectedPracticeId == practice.key.encoded,
            leading = { Text("${index + 1}", color = colors.primaryText, style = MaterialTheme.typography.labelLarge) },
        )
    }
}

@Composable
internal fun QuickPackageSheet(
    packages: List<PackageCardUiModel>,
    recent: List<String>,
    favorites: Set<String>,
    onPractice: (LibraryPractice) -> Unit,
    onAll: () -> Unit,
    onClose: () -> Unit,
) {
    val choices = orderedPackages(packages, recent).filter { it.id in favorites || it.practices.any { p -> p.key.encoded in recent } }
    AppBottomSheet("换曲包 · 最近与收藏", onClose) {
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 360.dp)) {
            if (choices.isEmpty()) item { Text("还没有最近或收藏的曲包", modifier = Modifier.padding(16.dp)) }
            items(choices, key = { it.id }) { pkg ->
                recentPractice(pkg, recent)?.let { practice ->
                    AppListRow(pkg.title, { onPractice(practice); onClose() }, Modifier.testTag("quick-${pkg.id}"), subtitle = practice.title)
                }
            }
        }
        AppButton("查看全部曲包", onAll, Modifier.fillMaxWidth().padding(horizontal = 16.dp), style = AppButtonStyle.Quiet)
    }
}
