package com.standby.ios.service

import android.content.Intent
import android.service.dreams.DreamService
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.standby.ios.SettingsActivity
import com.standby.ios.ui.StandByRootScreen
import com.standby.ios.ui.theme.StandByTheme
import com.standby.ios.viewmodel.StandByViewModel

class StandByDreamService : DreamService() {

    private val dreamOwner = DreamLifecycleOwner()
    private var viewModel: StandByViewModel? = null

    override fun onCreate() {
        super.onCreate()
        dreamOwner.onCreate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true

        window?.let { win ->
            WindowCompat.setDecorFitsSystemWindows(win, false)
            val controller = WindowInsetsControllerCompat(win, win.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            win.decorView.setViewTreeLifecycleOwner(dreamOwner)
            win.decorView.setViewTreeViewModelStoreOwner(dreamOwner)
            win.decorView.setViewTreeSavedStateRegistryOwner(dreamOwner)
        }

        val vm = ViewModelProvider(
            dreamOwner.viewModelStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(application)
        )[StandByViewModel::class.java]
        viewModel = vm

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(dreamOwner)
            setViewTreeViewModelStoreOwner(dreamOwner)
            setViewTreeSavedStateRegistryOwner(dreamOwner)
            setContent {
                StandByTheme {
                    StandByRootScreen(
                        viewModel = vm,
                        onOpenSettings = {
                            startActivity(
                                Intent(this@StandByDreamService, SettingsActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        onRequestLocationPermission = {},
                        onRequestCalendarPermission = {}
                    )
                }
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        dreamOwner.onStart()
        dreamOwner.onResume()
        viewModel?.refreshWeather()
        viewModel?.refreshCalendar()
    }

    override fun onDreamingStopped() {
        dreamOwner.onPause()
        dreamOwner.onStop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        dreamOwner.onDestroy()
        super.onDetachedFromWindow()
    }
}
