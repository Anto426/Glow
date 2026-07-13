package com.anto426.glo.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.anto426.glo.R
import com.anto426.glo.ui.component.card.GloCard
import com.anto426.glo.ui.component.card.GloCardAction
import com.anto426.glo.ui.component.card.GloCardActionStyle
import com.anto426.glo.ui.component.card.GloStatusCard
import com.anto426.glo.ui.component.card.GloStatusMetric
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anto426.glo.viewmodel.FindDeviceViewModel
import com.anto426.glo.sdk.model.GloDeviceLocation
import com.anto426.glo.sdk.model.GloError
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.text.DateFormat
import java.util.Date

@Composable
fun FindDeviceScreen(
    modifier: Modifier = Modifier,
    viewModel: FindDeviceViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) viewModel.refreshLocation()
    }
    LaunchedEffect(Unit) {
        if (context.hasLocationPermission()) {
            viewModel.refreshLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ),
            )
        }
    }
    val lastDetection = state.location?.capturedAtEpochMillis?.let {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
    } ?: stringResource(R.string.not_available)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GloCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp),
            contentPadding = PaddingValues(0.dp),
        ) {
            state.location?.let { DeviceLocationMap(it) } ?: LocationPlaceholder(
                isLocating = state.isLocating,
                permissionMissing = state.locationError is GloError.MissingPermission,
            )
        }

        GloStatusCard(
            title = state.deviceName ?: stringResource(R.string.device),
            statusText = stringResource(
                if (!state.isConnected) R.string.offline
                else if (state.isRinging) R.string.sound_active
                else R.string.device_nearby,
            ),
            statusColor = if (state.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            icon = if (state.isRinging) Icons.Rounded.NotificationsActive else Icons.Rounded.Bluetooth,
            metrics = listOf(
                GloStatusMetric(
                    stringResource(R.string.connection),
                    stringResource(if (state.isConnected) R.string.bluetooth_connected else R.string.offline),
                ),
                GloStatusMetric(stringResource(R.string.last_detection), lastDetection),
            ),
            primaryAction = GloCardAction(
                text = stringResource(if (state.isRinging) R.string.stop_sound else R.string.make_sound),
                style = if (state.isRinging) GloCardActionStyle.Secondary else GloCardActionStyle.Primary,
                onClick = viewModel::toggleRinging,
                enabled = state.isConnected && !state.isBusy,
            ),
            secondaryAction = GloCardAction(
                text = stringResource(R.string.refresh_location),
                icon = Icons.Rounded.MyLocation,
                style = GloCardActionStyle.Secondary,
                onClick = viewModel::refreshLocation,
                enabled = !state.isLocating,
            ),
            actionsStacked = true,
        )

        Text(
            text = stringResource(R.string.find_device_notice),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DeviceLocationMap(location: GloDeviceLocation) {
    val point = GeoPoint(location.latitude, location.longitude)
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                Configuration.getInstance().apply {
                    load(context, context.getSharedPreferences("osm_map", Context.MODE_PRIVATE))
                    userAgentValue = context.packageName
                }
                MapView(context).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    minZoomLevel = 4.0
                    maxZoomLevel = 19.0
                    controller.setZoom(16.0)
                    controller.setCenter(point)
                    overlays += Marker(this).apply {
                        position = point
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = context.getString(R.string.recent_location)
                    }
                    onResume()
                }
            },
            update = { mapView ->
                mapView.overlays.filterIsInstance<Marker>().firstOrNull()?.let { marker ->
                    if (marker.position != point) {
                        marker.position = point
                        mapView.controller.animateTo(point)
                    }
                }
                mapView.invalidate()
            },
            onRelease = { mapView ->
                mapView.onPause()
                mapView.onDetach()
            },
        )
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    Icons.Rounded.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(R.string.recent_location), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LocationPlaceholder(isLocating: Boolean, permissionMissing: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isLocating) {
            CircularProgressIndicator()
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(
                        if (permissionMissing) R.string.location_permission_required
                        else R.string.location_unavailable,
                    ),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun Context.hasLocationPermission(): Boolean =
    checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
