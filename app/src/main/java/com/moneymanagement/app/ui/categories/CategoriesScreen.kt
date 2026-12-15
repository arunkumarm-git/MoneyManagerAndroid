package com.moneymanagement.app.ui.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.ui.pro.ProChipBadge
import com.moneymanagement.app.ui.common.CategoriesGridIllustration
import com.moneymanagement.app.ui.common.CategoryAvatar
import com.moneymanagement.app.ui.common.ConfirmDeleteDialog
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.EmptyState
import com.moneymanagement.app.ui.common.GenericViewModelFactory
import com.moneymanagement.app.ui.common.formatMoney
import com.moneymanagement.app.ui.common.localizedBucketName
import com.moneymanagement.app.ui.common.localizedCategoryName
import com.moneymanagement.app.ui.common.localizedFrameworkName
import com.moneymanagement.app.ui.common.parseHexColor
import com.moneymanagement.app.ui.common.soundClick
import com.moneymanagement.app.ui.theme.ExpenseRed

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CategoriesScreen(
    repository: MoneyRepository,
    onBack: (() -> Unit)? = null,
    onNavigateToFramework: (() -> Unit)? = null,
) {
    val viewModel: CategoriesViewModel = viewModel(factory = GenericViewModelFactory { CategoriesViewModel(repository) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currencySymbol by AppSettings.currencySymbol.collectAsStateWithLifecycle()
    val entitlement by EntitlementManager.status.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }
    var tabIndex by remember { mutableStateOf(0) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    // null = All, -1L = Unassigned, >0 = specific bucket ID
    var selectedBucketFilterId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.categories_title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = soundClick(onBack)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = soundClick {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.txns_search_cd),
                            tint = if (showSearchBar || searchQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = soundClick { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.categories_add_cta)) },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
            ) {
                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = soundClick { tabIndex = 0 }, text = { Text(stringResource(R.string.type_expense)) })
                    Tab(selected = tabIndex == 1, onClick = soundClick { tabIndex = 1 }, text = { Text(stringResource(R.string.type_income)) })
                }
                AnimatedVisibility(visible = showSearchBar || searchQuery.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.categories_search_placeholder)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = soundClick { searchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.common_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                val baseList = if (tabIndex == 0) state.expenseCategories else state.incomeCategories
                val activeFw = state.activeFramework
                if (tabIndex == 0 && activeFw != null && state.activeFrameworkBuckets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedBucketFilterId == null,
                            onClick = soundClick { selectedBucketFilterId = null },
                            label = { Text(stringResource(R.string.categories_filter_all)) },
                        )
                        state.activeFrameworkBuckets.forEach { bucket ->
                            FilterChip(
                                selected = selectedBucketFilterId == bucket.id,
                                onClick = soundClick {
                                    selectedBucketFilterId = if (selectedBucketFilterId == bucket.id) null else bucket.id
                                },
                                label = { Text(localizedBucketName(bucket)) },
                            )
                        }
                        if (baseList.any { state.bucketByCategoryId[it.id] == null }) {
                            FilterChip(
                                selected = selectedBucketFilterId == -1L,
                                onClick = soundClick {
                                    selectedBucketFilterId = if (selectedBucketFilterId == -1L) null else -1L
                                },
                                label = { Text(stringResource(R.string.categories_filter_unassigned)) },
                            )
                        }
                    }
                }
                val list = remember(baseList, tabIndex, searchQuery, selectedBucketFilterId, state.bucketByCategoryId, context) {
                    val q = searchQuery.trim()
                    baseList.filter { cat ->
                        val matchesBucket = if (tabIndex != 0 || selectedBucketFilterId == null) {
                            true
                        } else if (selectedBucketFilterId == -1L) {
                            state.bucketByCategoryId[cat.id] == null
                        } else {
                            state.bucketByCategoryId[cat.id]?.id == selectedBucketFilterId
                        }
                        val matchesQuery = q.isEmpty() ||
                            cat.name.contains(q, ignoreCase = true) ||
                            DisplayNameMapper.categoryName(context, cat.name).contains(q, ignoreCase = true)
                        matchesBucket && matchesQuery
                    }
                }
                if (tabIndex == 0 && activeFw != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.categories_active_framework, localizedFrameworkName(activeFw)),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (onNavigateToFramework != null) {
                                TextButton(onClick = soundClick(onNavigateToFramework)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(stringResource(R.string.categories_planner_link))
                                        if (!entitlement.hasProAccess) {
                                            ProChipBadge()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (list.isEmpty()) {
                    val isFiltering = baseList.isNotEmpty()
                    EmptyState(
                        icon = Icons.Filled.Category,
                        title = stringResource(
                            when {
                                isFiltering -> R.string.categories_search_empty
                                tabIndex == 0 -> R.string.categories_empty_expense
                                else -> R.string.categories_empty_income
                            }
                        ),
                        subtitle = if (isFiltering) null else stringResource(R.string.categories_empty_subtitle),
                        actionLabel = if (isFiltering) stringResource(R.string.common_reset) else stringResource(R.string.categories_add_cta),
                        onAction = {
                            if (isFiltering) {
                                searchQuery = ""
                                selectedBucketFilterId = null
                            } else {
                                showAddDialog = true
                            }
                        },
                        illustration = if (isFiltering) null else ({ CategoriesGridIllustration() }),
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(list, key = { it.id }) { cat ->
                            CategoryRow(
                                category = cat,
                                spent = if (tabIndex == 0) state.spendByCategory[cat.id] ?: 0.0 else 0.0,
                                bucket = if (tabIndex == 0) state.bucketByCategoryId[cat.id] else null,
                                currencySymbol = currencySymbol,
                                onEdit = { editingCategory = cat },
                                onDelete = { deletingCategory = cat },
                                modifier = Modifier.animateItem(),
                            )
                        }
                        item(key = "fab_spacer") { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CategoryDialog(
            category = null,
            frameworkBuckets = state.activeFrameworkBuckets,
            activeFrameworkId = state.activeFrameworkId,
            initialBucketId = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, budget, bucketId -> viewModel.addCategory(name, type, budget, bucketId) },
        )
    }
    editingCategory?.let { cat ->
        CategoryDialog(
            category = cat,
            frameworkBuckets = state.activeFrameworkBuckets,
            activeFrameworkId = state.activeFrameworkId,
            initialBucketId = state.bucketByCategoryId[cat.id]?.id,
            onDismiss = { editingCategory = null },
            onSave = { name, type, budget, bucketId -> viewModel.updateCategory(cat.id, name, type, budget, bucketId) },
        )
    }
    deletingCategory?.let { cat ->
        ConfirmDeleteDialog(
            message = stringResource(R.string.categories_delete_message, localizedCategoryName(cat.name)),
            onConfirm = { viewModel.deleteCategory(cat.id) },
            onDismiss = { deletingCategory = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryRow(
    category: Category,
    spent: Double,
    bucket: FrameworkBucket?,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val displayName = localizedCategoryName(category.name)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(category.id, displayName, canonicalName = category.name)
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            displayName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        if (bucket != null) {
                            val pillColor = parseHexColor(bucket.colorHex, MaterialTheme.colorScheme.primary)
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = pillColor.copy(alpha = 0.14f),
                                modifier = Modifier.align(Alignment.CenterVertically),
                            ) {
                                Text(
                                    text = localizedBucketName(bucket),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillColor,
                                    maxLines = 2,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    val budgetText = category.monthlyBudget?.let {
                        stringResource(R.string.categories_budget_per_month, currencySymbol, formatMoney(it, 0))
                    } ?: bucket?.let {
                        stringResource(R.string.categories_tracked_in_pillar, localizedBucketName(it))
                    } ?: stringResource(R.string.categories_no_budget)
                    Text(budgetText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = soundClick { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = soundClick { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
            val budget = category.monthlyBudget
            if (category.type == "expense" && budget != null && budget > 0) {
                val pct = (spent / budget).coerceIn(0.0, 1.0)
                LinearProgressIndicator(
                    progress = { pct.toFloat() },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    color = if (pct >= 1.0) ExpenseRed else MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(R.string.categories_spent_this_month, currencySymbol, formatMoney(spent, 0)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
