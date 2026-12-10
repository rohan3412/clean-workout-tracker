package clean.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import clean.app.ios.IosHost
import clean.app.platform.Platform
import clean.app.ui.theme.THEMES
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectBase.OverrideInit
import platform.Foundation.NSBundle
import platform.darwin.NSObject
import platform.UIKit.UITraitCollection
import platform.UIKit.NSLayoutConstraint
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIColor
import platform.UIKit.UIScrollView
import platform.UIKit.UIScrollViewDelegateProtocol
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.didMoveToParentViewController

/**
 * The iPhone's one screen: the same root the Android activity shows. [platform] is `IosHost.platform`. The model lives as long as the root;
 * after a restore or a wipe (which restart the process on Android) the host raises its generation and the root builds a new one. The page
 * stack is read from the file the host wrote when the app last went to the background, as Android's saved state is.
 */
fun MainViewController(platform: Platform): UIViewController {
    val host = HostController(null, null)
    val compose = ComposeUIViewController { IosRoot(platform, host.view) }
    host.addChildViewController(compose)
    host.view.addSubview(compose.view)
    compose.view.translatesAutoresizingMaskIntoConstraints = false
    val fill = compose.view.widthAnchor.constraintEqualToAnchor(host.view.widthAnchor)
    val edges = listOf(
        compose.view.topAnchor.constraintEqualToAnchor(host.view.topAnchor),
        compose.view.bottomAnchor.constraintEqualToAnchor(host.view.bottomAnchor),
        compose.view.centerXAnchor.constraintEqualToAnchor(host.view.centerXAnchor),
    )
    if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
        // Every screen is laid out for a phone, so on an iPad the app keeps a phone's width, centred, with the theme's page either side.
        // The cap is the only rule that can stretch: a full-screen chart lifts it while the iPad is turned (IosHost.setLandscape).
        fill.priority = 750f
        val cap = compose.view.widthAnchor.constraintLessThanOrEqualToConstant(IPAD_WIDTH)
        IosHost.widthCap = cap
        NSLayoutConstraint.activateConstraints(edges + fill + cap)
    } else NSLayoutConstraint.activateConstraints(edges + fill)
    compose.didMoveToParentViewController(host)
    host.view.addSubview(statusBarTapScrollView())
    return host
}

/** Kotlin/Native cannot make an `object` of an Objective-C class, so the delegate is one instance kept here for the app's life (a scroll view holds its delegate weakly). */
@OptIn(ExperimentalForeignApi::class)
private val statusBarTap = StatusBarTap()

/** Tells the model to scroll up when the system's status-bar tap reaches the scroll view below; the view itself never moves (audit round 11, P-11). */
@OptIn(ExperimentalForeignApi::class)
private class StatusBarTap : NSObject(), UIScrollViewDelegateProtocol {
    override fun scrollViewShouldScrollToTop(scrollView: UIScrollView): Boolean {
        IosHost.scrollToTop()
        return false
    }
}

/**
 * Compose's lists are not UIScrollViews, so the system's "tap the status bar to go to the top" finds nothing. This is the one scroll view it can find: 1 pt square in the corner,
 * taller inside than itself and scrolled down a point, with `scrollsToTop` on. Its delegate says no (nothing moves) and asks the model to scroll its top list instead.
 */
@OptIn(ExperimentalForeignApi::class)
private fun statusBarTapScrollView(): UIScrollView = UIScrollView(frame = CGRectMake(0.0, 0.0, 1.0, 1.0)).apply {
    scrollsToTop = true
    setContentSize(CGSizeMake(1.0, 3.0))
    setContentOffset(CGPointMake(0.0, 1.0))
    showsVerticalScrollIndicator = false
    backgroundColor = UIColor.clearColor
    delegate = statusBarTap
}

/**
 * The page colour of the default theme (Graphite) in the phone's style: what the launch screen (`LaunchBackground` in the asset catalog, the same two
 * colours) and the first frame show until the profile's own theme is known, so nothing flashes white or black (audit round 10, P-10).
 */
private fun launchBackground(dark: Boolean): Color = THEMES.getValue("Graphite").let { if (dark) it.dark.page else it.light.page }

/** The host's view controller: the phone's Light or Dark is read again whenever its style changes while the app is open (the "phone" theme follows it live). */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class HostController @OverrideInit constructor(nibName: String?, bundle: NSBundle?) : UIViewController(nibName, bundle) {

    override fun traitCollectionDidChange(previousTraitCollection: UITraitCollection?) {
        super.traitCollectionDidChange(previousTraitCollection)
        IosHost.readSystemDark()
    }
}

/** The widest the app is drawn on an iPad, in points: about a large phone's width and a half, so the cards keep their proportions. */
private const val IPAD_WIDTH = 600.0

@OptIn(androidx.compose.ui.InternalComposeUiApi::class)
@Composable
private fun IosRoot(platform: Platform, host: UIView) {
    val generation = IosHost.generation.intValue
    val store = remember(generation) { ViewModelStore() }
    DisposableEffect(store) { onDispose { store.clear() } }
    val model = remember(store) {
        val saved = IosHost.newSavedState()
        ViewModelProvider.create(store, viewModelFactory { initializer { AppModel(platform, saved) } })[AppModel::class]
    }
    DisposableEffect(model) {
        IosHost.attach(model)
        onDispose { IosHost.detach(model) }
    }
    val theme by model.theme.collectAsState()
    val look by model.look.collectAsState()
    // The status bar's icons follow the app's theme, not the phone's (Android's enableEdgeToEdge in MainActivity).
    LaunchedEffect(theme, look.dark) { IosHost.applyAppearance(followSystem = theme == "phone", dark = look.dark) }
    // Seen only on an iPad, either side of the app.
    LaunchedEffect(look.page) { look.page.let { host.backgroundColor = UIColor(red = it.red.toDouble(), green = it.green.toDouble(), blue = it.blue.toDouble(), alpha = 1.0) } }
    val systemDark = IosHost.systemDark.value
    CompositionLocalProvider(LocalSystemTheme provides if (systemDark) SystemTheme.Dark else SystemTheme.Light) {
        // Nothing is drawn until the profile's data has been read, so the first picture is a filled page and not an empty one.
        if (model.loaded) CleanRoot(model, platform, phoneStill = false, reduceMotion = IosHost.reduceMotion.value)
        else Box(Modifier.fillMaxSize().background(launchBackground(systemDark)))
    }
}
