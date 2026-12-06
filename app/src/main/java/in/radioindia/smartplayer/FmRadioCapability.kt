package `in`.radioindia.smartplayer

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import `in`.radioindia.smartplayer.ui.StudioIcons
import `in`.radioindia.smartplayer.ui.StudioRadii
import `in`.radioindia.smartplayer.ui.StudioSpacing
import `in`.radioindia.smartplayer.ui.pressScale

/**
 * Android has no universal public API for controlling FM tuner hardware.
 * These feature flags are hints only; they do not prove that a vendor driver,
 * antenna path, or audio route is available to third-party applications.
 */
@Immutable
internal data class FmRadioCapability(
    val advertisedFeatures: List<String>,
    val systemFmAppInstalled: Boolean
) {
    val hardwareHintPresent: Boolean
        get() = advertisedFeatures.isNotEmpty()
}

internal object FmRadioCapabilityDetector {
    private val candidateFeatures = listOf(
        "android.hardware.radio.fm",
        "android.hardware.fm"
    )

    fun detect(context: Context): FmRadioCapability {
        val packageManager = context.packageManager
        val fmAppInstalled = try {
            val appInfo = packageManager.getApplicationInfo("com.android.fmradio", 0)
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        return FmRadioCapability(
            advertisedFeatures = candidateFeatures.filter { feature ->
                packageManager.hasSystemFeature(feature)
            },
            systemFmAppInstalled = fmAppInstalled
        )
    }
}

@Composable
internal fun FmRadioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val capability = remember(context) { FmRadioCapabilityDetector.detect(context) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = StudioSpacing.screenHorizontal,
                end = StudioSpacing.screenHorizontal,
                top = 14.dp,
                bottom = 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "FM Radio",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Device hardware capability",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = StudioRadii.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(StudioSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = StudioRadii.thumbnailShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = StudioIcons.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = if (capability.hardwareHintPresent) {
                            "FM hardware feature advertised"
                        } else {
                            "No standard FM feature advertised"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = if (capability.hardwareHintPresent) {
                        "Android reports: ${capability.advertisedFeatures.joinToString()}"
                    } else {
                        "This device does not advertise a recognized Android FM feature. Some manufacturers omit this flag, so this check alone cannot rule out an FM tuner."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )

                Surface(
                    shape = StudioRadii.thumbnailShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(StudioSpacing.cardPaddingCompact),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = StudioIcons.SettingsInputAntenna,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "FM tuner driver not connected",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "FM tuning, scanning, RDS, recording, and antenna audio routing require a compatible device-specific vendor interface. Android does not expose one universal public FM control API.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                            )
                        }
                    }
                }
            }
        }

        if (capability.systemFmAppInstalled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val launchIntent =
                            context.packageManager.getLaunchIntentForPackage("com.android.fmradio")
                        if (launchIntent != null) {
                            runCatching { context.startActivity(launchIntent) }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = StudioSpacing.minTouchTarget)
                        .pressScale()
                ) {
                    Icon(
                        imageVector = StudioIcons.Launch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Open device FM Radio")
                }
                Text(
                    text = "A system FM radio app is installed. Hardware FM controls are handled by the device firmware app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = StudioRadii.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(StudioSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = StudioIcons.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "How device support works",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Text(
                    text = "The app keeps internet radio independent. A compatible FM backend can be added for supported vendor implementations without changing the internet-radio player. Devices without an accessible tuner continue to use internet radio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = StudioSpacing.maxReadableWidth)
                )
            }
        }
    }
}
