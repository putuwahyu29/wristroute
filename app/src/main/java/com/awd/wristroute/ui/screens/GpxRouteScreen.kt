package com.awd.wristroute.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.gpx.RouteProfile
import com.awd.wristroute.gpx.RouteService
import com.awd.wristroute.ui.components.MapPinTarget
import com.awd.wristroute.ui.components.OsmRouteMapCard
import com.awd.wristroute.ui.i18n.AppStrings

@Composable
fun GpxRouteScreen(
    strings: AppStrings,
    isDarkTheme: Boolean,
    pinTarget: MapPinTarget,
    startPoint: GeoPoint?,
    endPoint: GeoPoint?,
    startInput: String,
    endInput: String,
    routeNameInput: String,
    selectedProfile: RouteProfile,
    isLoading: Boolean,
    isLocating: Boolean,
    errorMessage: String?,
    generatedRoute: GpxRoute?,
    routeService: RouteService,
    onPinTargetChange: (MapPinTarget) -> Unit,
    onMapTap: (GeoPoint) -> Unit,
    onRequestMyLocation: () -> Unit,
    onStartInputChange: (String) -> Unit,
    onEndInputChange: (String) -> Unit,
    onRouteNameChange: (String) -> Unit,
    onSelectProfile: (RouteProfile) -> Unit,
    onFillExample: () -> Unit,
    onGenerateRoute: () -> Unit,
    onShareGpx: (GpxRoute) -> Unit,
    onSaveGpx: (GpxRoute) -> Unit,
    isLiveNavigating: Boolean = false,
    onStopNavigation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Keep OsmRouteMapCard OUTSIDE the scrollable container so MapView is never
    // detached/reattached during scroll (root cause of osmdroid crash & ANR).
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OsmRouteMapCard(
            strings = strings,
            isDarkTheme = isDarkTheme,
            pinTarget = pinTarget,
            startPoint = startPoint,
            endPoint = endPoint,
            route = generatedRoute,
            onPinTargetChange = onPinTargetChange,
            onMapTap = onMapTap,
            onRequestMyLocation = onRequestMyLocation
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (generatedRoute != null) {
                RouteSummaryCard(
                    strings = strings,
                    route = generatedRoute,
                    distanceText = routeService.formatDistance(generatedRoute.distanceMeters),
                    durationText = routeService.formatDuration(generatedRoute.durationSeconds),
                    onShareGpx = { onShareGpx(generatedRoute) },
                    onSaveGpx = { onSaveGpx(generatedRoute) },
                    isLiveNavigating = isLiveNavigating,
                    onStopNavigation = onStopNavigation
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.gpxCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = onRequestMyLocation,
                            enabled = !isLocating,
                            label = { Text(if (isLocating) strings.gpxLocating else strings.gpxMyLocation) },
                            leadingIcon = {
                                if (isLocating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                        AssistChip(
                            onClick = onFillExample,
                            label = { Text(strings.gpxExampleChip) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = startInput,
                        onValueChange = onStartInputChange,
                        label = { Text(strings.gpxStartLabel) },
                        placeholder = { Text(strings.gpxStartPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.TripOrigin, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = onRequestMyLocation, enabled = !isLocating) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = strings.gpxMyLocation,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = endInput,
                        onValueChange = onEndInputChange,
                        label = { Text(strings.gpxEndLabel) },
                        placeholder = { Text(strings.gpxEndPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = routeNameInput,
                        onValueChange = onRouteNameChange,
                        label = { Text(strings.gpxNameLabel) },
                        placeholder = { Text(strings.gpxNamePlaceholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.gpxModeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        RouteProfile.entries.forEachIndexed { index, profile ->
                            val label = when (profile) {
                                RouteProfile.CYCLING -> strings.gpxModeCycling
                                RouteProfile.WALKING -> strings.gpxModeWalking
                                RouteProfile.DRIVING -> strings.gpxModeDriving
                            }
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = RouteProfile.entries.size
                                ),
                                onClick = { onSelectProfile(profile) },
                                selected = selectedProfile == profile
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.gpxSearchNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onGenerateRoute,
                        enabled = !isLoading && startInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.gpxGeneratingBtn)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Route,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.gpxGenerateBtn)
                        }
                    }
                }
            }

            GpxImportGuideCard(strings = strings)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RouteSummaryCard(
    strings: AppStrings,
    route: GpxRoute,
    distanceText: String,
    durationText: String,
    onShareGpx: () -> Unit,
    onSaveGpx: () -> Unit,
    isLiveNavigating: Boolean = false,
    onStopNavigation: () -> Unit = {}
) {
    val modeLabel = when (route.profile) {
        RouteProfile.CYCLING -> strings.gpxModeCycling
        RouteProfile.WALKING -> strings.gpxModeWalking
        RouteProfile.DRIVING -> strings.gpxModeDriving
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = route.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$modeLabel • $distanceText • ±$durationText • ${route.trackPoints.size} ${strings.gpxPointsLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onShareGpx,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.gpxShareBtn)
                }
                OutlinedButton(
                    onClick = onSaveGpx,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.gpxSaveBtn)
                }
            }

            if (isLiveNavigating) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onStopNavigation,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (strings.isEnglish) "Stop Live Navigation" else "Berhenti Navigasi",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (route.turnSummaries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.gpxStepsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                route.turnSummaries.forEach { step ->
                    Text(
                        text = "• $step",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GpxImportGuideCard(strings: AppStrings) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = strings.gpxGuideTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            strings.gpxGuideSteps.forEachIndexed { index, stepText ->
                GpxStep("${index + 1}", stepText)
                if (index < strings.gpxGuideSteps.lastIndex) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun GpxStep(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
