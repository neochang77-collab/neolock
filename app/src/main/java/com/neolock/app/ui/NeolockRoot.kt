package com.neolock.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.neolock.app.AppViewModel
import com.neolock.app.Phase
import com.neolock.app.Route
import com.neolock.app.ui.screens.ChangePasswordScreen
import com.neolock.app.ui.screens.EntryEditScreen
import com.neolock.app.ui.screens.EntryScreen
import com.neolock.app.ui.screens.GeneratorScreen
import com.neolock.app.ui.screens.GroupEditScreen
import com.neolock.app.ui.screens.GroupScreen
import com.neolock.app.ui.screens.HelpScreen
import com.neolock.app.ui.screens.HomeScreen
import com.neolock.app.ui.screens.OnboardingScreen
import com.neolock.app.ui.screens.SearchScreen
import com.neolock.app.ui.screens.SettingsScreen
import com.neolock.app.ui.screens.UnlockScreen
import com.neolock.app.ui.theme.NeolockTheme

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun NeolockRoot(vm: AppViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val lightMode = vm.settings.lightMode

    // Keep screenshots/recents blocked according to the setting.
    LaunchedEffect(vm.settings.blockScreenshots) {
        val w = context.findActivity()?.window ?: return@LaunchedEffect
        if (vm.settings.blockScreenshots) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    // Match status bar and navigation bar icon contrast to light/dark mode.
    LaunchedEffect(lightMode) {
        val w = context.findActivity()?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(w, view)
        controller.isAppearanceLightStatusBars = lightMode
        controller.isAppearanceLightNavigationBars = lightMode
    }

    val touch = remember(vm) { { vm.touch() } }

    NeolockTheme(lightMode = lightMode) {
        CompositionLocalProvider(LocalInteraction provides touch) {
            AuroraBackground {
                Crossfade(targetState = vm.phase, animationSpec = tween(300), label = "phase") { phase ->
                    when (phase) {
                        Phase.Loading -> Box(Modifier.fillMaxSize())
                        Phase.Onboarding -> OnboardingScreen(vm)
                        Phase.Locked -> UnlockScreen(vm)
                        Phase.Unlocked -> UnlockedHost(vm)
                    }
                }
                com.neolock.app.ui.screens.RecoveryKeyDialog(vm)
                com.neolock.app.ui.screens.DriveStorageFullDialog()
                ToastHost(vm.toast?.text, vm.toast?.id) { vm.clearToast() }
            }
        }
    }
}

@Composable
private fun UnlockedHost(vm: AppViewModel) {
    BackHandler(enabled = vm.stack.isNotEmpty()) { vm.back() }
    val route: Route? = vm.stack.lastOrNull()
    val depth = vm.stack.size

    AnimatedContent(
        targetState = route to depth,
        transitionSpec = {
            if (targetState.second >= initialState.second)
                (slideInHorizontally(tween(260)) { it / 6 } + fadeIn(tween(260))) togetherWith fadeOut(tween(160))
            else
                fadeIn(tween(220)) togetherWith (slideOutHorizontally(tween(220)) { it / 6 } + fadeOut(tween(200)))
        },
        label = "nav",
    ) { (r, _) ->
        when (r) {
            null -> HomeScreen(vm)
            Route.Search -> SearchScreen(vm)
            Route.Generator -> GeneratorScreen(vm)
            Route.Settings -> SettingsScreen(vm)
            Route.ChangePassword -> ChangePasswordScreen(vm)
            Route.Help -> HelpScreen(vm)
            is Route.GroupView -> GroupScreen(vm, r.id)
            is Route.EntryView -> EntryScreen(vm, r.id)
            is Route.EntryEdit -> EntryEditScreen(vm, r.entryId, r.groupId)
            is Route.GroupEdit -> GroupEditScreen(vm, r.groupId)
        }
    }
}
