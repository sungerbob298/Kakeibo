package com.kakeibo.app.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kakeibo.app.data.Account
import com.kakeibo.app.data.Category
import com.kakeibo.app.data.Goal
import com.kakeibo.app.data.Ledger
import com.kakeibo.app.data.Subscription
import com.kakeibo.app.data.Transaction
import com.kakeibo.app.data.TxType
import com.kakeibo.app.ui.theme.K

enum class Tab(val label: String, val icon: ImageVector) {
    WEALTH("Varlık", Icons.Default.Star),
    GOALS("Hedefler", Icons.Default.CheckCircle),
    ACTIVITY("İşlemler", Icons.AutoMirrored.Filled.List),
    BUDGET("Bütçe", Icons.Default.DateRange),
    KAKEIBO("Kakeibo", Icons.Default.Edit),
}

/** Hangi diyaloğun açık olduğu. */
sealed interface DialogState {
    data class AddTx(val type: TxType) : DialogState
    data class TxDetail(val tx: Transaction) : DialogState
    data object Transfer : DialogState
    data class EditSub(val sub: Subscription?) : DialogState
    data class Limit(val category: Category) : DialogState
    data class EditGoal(val goal: Goal?) : DialogState
    data class GoalActions(val goalId: Long) : DialogState
    data class EditAccount(val account: Account?) : DialogState
}

@Composable
fun KakeiboApp(vm: KakeiboViewModel = viewModel()) {
    val state by vm.state.collectAsState()

    when (state.auth) {
        AuthState.LOADING -> Box(Modifier.fillMaxSize().background(K.Cream))
        AuthState.NO_ACCOUNT -> {
            StatusBarIcons(light = K.dark)
            OnboardingScreen(vm)
        }
        AuthState.LOCKED -> {
            StatusBarIcons(light = K.dark)
            LockScreen(state, vm)
        }
        AuthState.UNLOCKED -> MainContent(state, vm)
    }
}

@Composable
private fun MainContent(state: UiState, vm: KakeiboViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.ACTIVITY) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<DialogState?>(null) }
    val ledger = remember(state.data) { Ledger(state.data) }

    // Altın/yeşil başlıklı ekranlarda ve koyu modda durum çubuğu simgeleri beyaz olsun.
    StatusBarIcons(light = K.dark || (!showProfile && (tab == Tab.WEALTH || tab == Tab.BUDGET)))

    if (showProfile) {
        ProfileScreen(state, ledger, vm, onBack = { showProfile = false })
        return
    }

    Scaffold(
        containerColor = K.Cream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = K.NavBar, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = K.Gold,
                            selectedTextColor = K.Gold,
                            indicatorColor = Color.Transparent,
                            unselectedIconColor = K.Muted.copy(alpha = 0.75f),
                            unselectedTextColor = K.Muted.copy(alpha = 0.75f),
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.WEALTH -> WealthScreen(state, ledger)
                Tab.GOALS -> GoalsScreen(
                    state,
                    onAdd = { dialog = DialogState.EditGoal(null) },
                    onOpen = { dialog = DialogState.GoalActions(it) },
                )
                Tab.ACTIVITY -> ActivityScreen(
                    state,
                    ledger,
                    onAdd = { dialog = DialogState.AddTx(it) },
                    onTransfer = { dialog = DialogState.Transfer },
                    onTxClick = { dialog = DialogState.TxDetail(it) },
                    onProfile = { showProfile = true },
                    onAccount = { dialog = DialogState.EditAccount(it) },
                )
                Tab.BUDGET -> BudgetScreen(
                    state,
                    ledger,
                    onPrev = vm::previousMonth,
                    onNext = vm::nextMonth,
                    onCategory = { dialog = DialogState.Limit(it) },
                    onAddSub = { dialog = DialogState.EditSub(null) },
                    onSub = { dialog = DialogState.EditSub(it) },
                )
                Tab.KAKEIBO -> KakeiboScreen(
                    state,
                    ledger,
                    onPrev = vm::previousMonth,
                    onNext = vm::nextMonth,
                    onSave = vm::saveKakeibo,
                )
            }
        }
    }

    AppDialogs(dialog, state, ledger, vm) { dialog = it }
}

@Composable
private fun StatusBarIcons(light: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !light
        }
    }
}
