package dev.quxomiya.powerline.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.quxomiya.powerline.data.PowerlineDefaults
import dev.quxomiya.powerline.search.BuiltIn
import dev.quxomiya.powerline.services.PowerlineAccessibilityService
import dev.quxomiya.powerline.ui.settings.AdvancedSettings
import dev.quxomiya.powerline.ui.settings.FunctionDetails
import dev.quxomiya.powerline.ui.settings.FunctionList
import dev.quxomiya.powerline.ui.theme.PowerlineIcons

// Settings, and Logo (title, icon, status) or the Details of the function opened in Settings.
// Landscape: Settings on the left, Logo or Details on the right. Portrait: Logo above, collapsing
// as the pane below scrolls; Details take the place of Settings while a function is open.
@Composable
fun StatusScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var accessibilityGranted by remember { mutableStateOf(checkAccessibilityPermission(context)) }
    var batteryUnrestricted by remember { mutableStateOf(checkBatteryOptimizationIgnored(context)) }

    // Re-check when returning from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityGranted = checkAccessibilityPermission(context)
                batteryUnrestricted = checkBatteryOptimizationIgnored(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isActive = accessibilityGranted && batteryUnrestricted

    // The function whose details are shown; Back closes them
    var openFunction by rememberSaveable { mutableStateOf<BuiltIn?>(null) }
    BackHandler(enabled = openFunction != null) { openFunction = null }

    Surface(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (maxWidth > maxHeight) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    SettingsPane(
                        accessibilityGranted,
                        batteryUnrestricted,
                        openFunction = openFunction,
                        onOpenFunction = { openFunction = it },
                        modifier = Modifier.weight(3f).fillMaxHeight()
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    val details = openFunction
                    if (details == null) {
                        LogoPane(isActive, Modifier.weight(7f).fillMaxHeight())
                    } else {
                        DetailsPane(
                            details,
                            closeIcon = PowerlineIcons.Close,
                            onClose = { openFunction = null },
                            card = false,
                            modifier = Modifier.weight(7f).fillMaxHeight()
                        )
                    }
                }
            } else {
                // Scrolling the settings up first shrinks the logo into one row; scrolling back
                // down expands it again once the settings are back at their top
                val collapseRange = with(LocalDensity.current) { LogoCollapseRange.toPx() }
                var collapsed by remember { mutableFloatStateOf(0f) }
                val connection = remember(collapseRange) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (available.y >= 0) return Offset.Zero
                            val before = collapsed
                            collapsed = (collapsed - available.y).coerceIn(0f, collapseRange)
                            return Offset(0f, before - collapsed)
                        }

                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            if (available.y <= 0) return Offset.Zero
                            val before = collapsed
                            collapsed = (collapsed - available.y).coerceIn(0f, collapseRange)
                            return Offset(0f, before - collapsed)
                        }
                    }
                }
                Column(modifier = Modifier.fillMaxSize().padding(16.dp).nestedScroll(connection)) {
                    CollapsingLogo(isActive, collapsed / collapseRange, Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    val details = openFunction
                    if (details == null) {
                        SettingsPane(
                            accessibilityGranted,
                            batteryUnrestricted,
                            openFunction = null,
                            onOpenFunction = { openFunction = it },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    } else {
                        DetailsPane(
                            details,
                            closeIcon = PowerlineIcons.ArrowBack,
                            onClose = { openFunction = null },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberAppIcon(): ImageBitmap {
    val context = LocalContext.current
    return remember { context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap() }
}

@Composable
private fun StatusText(isActive: Boolean, textAlign: TextAlign) {
    Text(
        if (isActive) "Press Alt+Space to everything!" else "Powerline is inactive.",
        style = MaterialTheme.typography.titleLarge,
        color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
        textAlign = textAlign
    )
}

// Landscape: title at the top, icon and status centered in the pane
@Composable
private fun LogoPane(isActive: Boolean, modifier: Modifier = Modifier) {
    val appIcon = rememberAppIcon()

    Box(modifier = modifier.padding(8.dp)) {
        Text(
            "Powerline",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.TopStart)
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.size(LogoIconSize)
            )
            Spacer(modifier = Modifier.height(LogoStatusGap))
            StatusText(isActive, TextAlign.Center)
        }
    }
}

// Portrait: the title, then the logo. At fraction 0 the icon sits above the status, both centered;
// at 1 a small icon has the status beside it. In between, sizes and positions are interpolated.
@Composable
private fun CollapsingLogo(isActive: Boolean, fraction: Float, modifier: Modifier = Modifier) {
    val appIcon = rememberAppIcon()

    Layout(
        content = {
            Text("Powerline", style = MaterialTheme.typography.headlineMedium)
            Image(bitmap = appIcon, contentDescription = null)
            StatusText(isActive, if (fraction < 0.5f) TextAlign.Center else TextAlign.Start)
        },
        modifier = modifier.padding(8.dp)
    ) { measurables, constraints ->
        // First half: the icon moves to the start and the status, still below it, to the column
        // beside it. Second half: the status rises beside the icon. So the two never overlap.
        val sideways = (fraction * 2).coerceAtMost(1f)
        val upwards = (fraction * 2 - 1).coerceIn(0f, 1f)
        val width = constraints.maxWidth
        val gap = 16.dp.roundToPx()
        val iconSize = lerp(LogoIconSize, CollapsedLogoIconSize, fraction).roundToPx()
        val textWidth = width - lerp(0, iconSize + gap, sideways)

        val title = measurables[0].measure(Constraints(maxWidth = width))
        val icon = measurables[1].measure(Constraints.fixed(iconSize, iconSize))
        val text = measurables[2].measure(Constraints(maxWidth = textWidth))

        val iconX = lerp((width - iconSize) / 2, 0, sideways)
        val iconY = title.height + lerp(32.dp, 16.dp, fraction).roundToPx()
        val textX = lerp((width - text.width) / 2, iconSize + gap, sideways)
        val textY = lerp(
            iconY + iconSize + LogoStatusGap.roundToPx(),
            iconY + (iconSize - text.height) / 2,
            upwards
        )
        val height = maxOf(iconY + iconSize, textY + text.height)

        layout(width, height) {
            title.place(0, 0)
            icon.place(iconX, iconY)
            text.place(textX, textY)
        }
    }
}

private val LogoIconSize = 128.dp
private val CollapsedLogoIconSize = 56.dp
private val LogoStatusGap = 24.dp
// Scroll distance over which the portrait logo collapses: about how much shorter it gets
private val LogoCollapseRange = 150.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPane(
    accessibilityGranted: Boolean,
    batteryUnrestricted: Boolean,
    openFunction: BuiltIn?,
    onOpenFunction: (BuiltIn) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var showDisclosure by remember { mutableStateOf(false) }
    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onAgree = {
                showDisclosure = false
                openAccessibilitySettings(context)
            },
            onDismiss = { showDisclosure = false }
        )
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SettingsSection(title = "Permissions") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionChip(
                        label = "Accessibility",
                        isGranted = accessibilityGranted,
                        onClick = {
                            // Turning it on needs the disclosure first (Google Play policy); turning it off does not
                            if (accessibilityGranted) openAccessibilitySettings(context) else showDisclosure = true
                        }
                    )
                    PermissionChip(
                        label = "Power option",
                        isGranted = batteryUnrestricted,
                        onClick = { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    )
                }
            }
    
            SettingsSection(title = "Functions") {
                // Highlights the open function where its details sit next to this list (landscape)
                FunctionList(selected = openFunction, onOpen = onOpenFunction)
            }

            SettingsSection(title = "Advanced") {
                AdvancedSettings()
            }
    
            SettingsSection(title = "If Alt+Space doesn't work") {
                Text(
                    "On OSs with strict task management such as Xiaomi HyperOS, even accessibility services may be automatically killed. You may need to uncheck 'Pause app activity if unused' in App Info or set battery restrictions to 'No restrictions'.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
    
            SettingsSection(title = "About") {
                Text("Powerline ${appVersionName(context)}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Powerline uses the accessibility service only to detect Alt+Space and to close its panel when you switch apps. It does not read screen content, record keystrokes or show ads. Only the search settings are backed up.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, PowerlineDefaults.PRIVACY_POLICY_URL.toUri())) },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Privacy policy")
                }
            }
        }
    }
}

// What the accessibility service is used for, shown before sending the user to turn it on.
// Google Play requires this in-app disclosure and an explicit agreement for apps that are not
// accessibility tools. Shown every time instead of remembering the answer, so nothing is stored.
@Composable
private fun AccessibilityDisclosureDialog(onAgree: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Use of the accessibility service") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Powerline uses the Android accessibility service only to:")
                Text(
                    "• Detect Alt+Space on a physical keyboard and open the search panel. Every other key " +
                        "passes straight through. No key is recorded, stored or sent anywhere."
                )
                Text(
                    "• Close the panel when you switch apps. For this it sees only the package name of the " +
                        "app that comes to the front."
                )
                Text(
                    "Powerline cannot read what is on your screen, has no internet permission and sends no " +
                        "data anywhere."
                )
                Text(
                    "On the next screen, turn on Powerline under Downloaded apps (or Installed apps).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onAgree) { Text("Agree and continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } }
    )
}

private fun openAccessibilitySettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

@Composable
private fun PermissionChip(
    label: String,
    isGranted: Boolean,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                if (isGranted) PowerlineIcons.Check else PowerlineIcons.Close,
                contentDescription = if (isGranted) "Granted" else "Not granted",
                tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(AssistChipDefaults.IconSize)
            )
        }
    )
}

// The opened function's settings. In landscape they replace the logo: Close, and no card, like
// the logo. In portrait they replace Settings: ArrowBack, in the same card.
@Composable
private fun DetailsPane(
    function: BuiltIn,
    closeIcon: ImageVector,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    card: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = if (card) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(closeIcon, contentDescription = "Back to settings")
                }
                Text(function.title, style = MaterialTheme.typography.titleLarge)
            }
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FunctionDetails(function)
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

private fun appVersionName(context: Context): String {
    return try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
}

fun checkBatteryOptimizationIgnored(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

fun checkAccessibilityPermission(context: Context): Boolean {
    val expectedComponentName = ComponentName(context, PowerlineAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    val colonSplitter = android.text.TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServices)
    while (colonSplitter.hasNext()) {
        val componentNameString = colonSplitter.next()
        val enabledComponent = ComponentName.unflattenFromString(componentNameString)
        if (enabledComponent != null && enabledComponent == expectedComponentName) {
            return true
        }
    }
    return false
}
