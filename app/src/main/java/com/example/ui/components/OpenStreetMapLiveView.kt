package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.*
import org.json.JSONObject

/**
 * Interactive free OpenStreetMap (Leaflet.js) live route & truck tracking map
 * with automatic crisp Canvas fallback when offline or if tiles fail to load.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OpenStreetMapLiveView(
    originLabel: String,
    originLat: Double,
    originLng: Double,
    destLabel: String,
    destLat: Double,
    destLng: Double,
    truckLat: Double,
    truckLng: Double,
    speedKmh: Int,
    isOffline: Boolean,
    isDark: Boolean,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var tileError by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mapHtml = remember(
        originLabel,
        originLat,
        originLng,
        destLabel,
        destLat,
        destLng,
        truckLat,
        truckLng,
        speedKmh,
        isDark,
    ) {
        buildLeafletOsmHtml(
            originLabel = originLabel,
            originLat = originLat,
            originLng = originLng,
            destLabel = destLabel,
            destLat = destLat,
            destLng = destLng,
            truckLat = truckLat,
            truckLng = truckLng,
            speedKmh = speedKmh,
            isDark = isDark,
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .testTag("osm_live_map"),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isOffline && !tileError) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            webViewClient = object : WebViewClient() {
                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        tileError = true
                                    }
                                }
                            }
                            webViewRef = this
                            loadDataWithBaseURL("https://openstreetmap.org/", mapHtml, "text/html", "UTF-8", null)
                        }
                    },
                    update = { view ->
                        val js = """
                            if (window.updateTruckPosition) {
                                window.updateTruckPosition($truckLat, $truckLng, $speedKmh);
                            }
                        """.trimIndent()
                        view.evaluateJavascript(js, null)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                OfflineMapCanvasFallback(
                    originLabel = originLabel,
                    destLabel = destLabel,
                    speedKmh = speedKmh,
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Top overlay: Destination warehouse pill + OpenStreetMap attribution pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surfaceContainerLowest.copy(alpha = 0.94f),
                    border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Warehouse,
                            contentDescription = null,
                            tint = SecondaryAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = destLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surfaceContainerLowest.copy(alpha = 0.92f),
                    border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = if (isOffline || tileError) "خريطة محلية" else "OpenStreetMap",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Bottom overlay: Farm origin pill + Recenter / Sync GPS button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surfaceContainerLowest.copy(alpha = 0.94f),
                    border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Agriculture,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = originLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            webViewRef?.evaluateJavascript("if (window.recenterRoute) window.recenterRoute();", null)
                            onRecenter()
                        }
                        .testTag("osm_recenter_button"),
                    shape = CircleShape,
                    color = cs.surfaceContainerLowest.copy(alpha = 0.96f),
                    border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 3.dp,
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "توسيط المسار وتحديث الموقع",
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineMapCanvasFallback(
    originLabel: String,
    destLabel: String,
    speedKmh: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val gridColor = cs.outlineVariant.copy(alpha = 0.35f)
    val routeColor = cs.primary
    val destDotColor = SecondaryAmber

    Box(modifier = modifier.background(cs.surfaceContainerLow)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 1..3) {
                drawLine(gridColor, Offset(0f, h * i / 4f), Offset(w, h * i / 4f), strokeWidth = 1.5f)
                drawLine(gridColor, Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), strokeWidth = 1.5f)
            }
            val start = Offset(w * 0.18f, h * 0.78f)
            val end = Offset(w * 0.82f, h * 0.22f)
            val path = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(w * 0.34f, h * 0.62f, w * 0.56f, h * 0.45f, end.x, end.y)
            }
            drawPath(
                path = path,
                color = routeColor,
                style = Stroke(
                    width = 8f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
                ),
            )
            drawCircle(color = routeColor, radius = 14f, center = start)
            drawCircle(color = destDotColor, radius = 14f, center = end)
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
                    .padding(2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.LocalShipping,
                    contentDescription = "موقع الشاحنة",
                    tint = cs.onPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = "$speedKmh كم/س",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}

private fun buildLeafletOsmHtml(
    originLabel: String,
    originLat: Double,
    originLng: Double,
    destLabel: String,
    destLat: Double,
    destLng: Double,
    truckLat: Double,
    truckLng: Double,
    speedKmh: Int,
    isDark: Boolean,
): String {
    val safeOrigin = JSONObject.quote(originLabel)
    val safeDest = JSONObject.quote(destLabel)
    val filterCss = if (isDark) "filter: brightness(0.86) contrast(1.06) invert(0.92) hue-rotate(180deg);" else ""
    return """
        <!DOCTYPE html>
        <html lang="ar" dir="rtl">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #ECEFEC; font-family: sans-serif; }
            .leaflet-tile-pane { $filterCss }
            .truck-badge {
              background: #0E6E2B;
              color: #FFFFFF;
              border: 3px solid #FFFFFF;
              border-radius: 999px;
              width: 36px;
              height: 36px;
              display: flex;
              align-items: center;
              justify-content: center;
              font-weight: 700;
              font-size: 16px;
              box-shadow: 0 3px 8px rgba(0,0,0,0.28);
            }
            .speed-pill {
              background: #FFFFFF;
              color: #181C1B;
              border: 1px solid #BFCABB;
              border-radius: 999px;
              padding: 1px 7px;
              font-size: 11px;
              font-weight: 700;
              margin-top: 2px;
              white-space: nowrap;
              box-shadow: 0 2px 5px rgba(0,0,0,0.16);
            }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var origin = [$originLat, $originLng];
            var dest = [$destLat, $destLng];
            var truck = [$truckLat, $truckLng];
            var map = L.map('map', { zoomControl: false, attributionControl: false }).setView(truck, 7);
            L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
              maxZoom: 18
            }).addTo(map);

            L.circleMarker(origin, { radius: 8, color: '#FFFFFF', weight: 3, fillColor: '#0E6E2B', fillOpacity: 1 })
              .addTo(map).bindPopup($safeOrigin);
            L.circleMarker(dest, { radius: 8, color: '#FFFFFF', weight: 3, fillColor: '#904D00', fillOpacity: 1 })
              .addTo(map).bindPopup($safeDest);

            var routeLine = L.polyline([origin, truck, dest], {
              color: '#0E6E2B',
              weight: 4,
              dashArray: '8, 8',
              opacity: 0.9
            }).addTo(map);

            function makeTruckIcon(spd) {
              return L.divIcon({
                className: '',
                html: '<div style="display:flex;flex-direction:column;align-items:center;">' +
                      '<div class="truck-badge">🚚</div>' +
                      '<div class="speed-pill">' + spd + ' كم/س</div></div>',
                iconSize: [74, 58],
                iconAnchor: [37, 22]
              });
            }

            var truckMarker = L.marker(truck, { icon: makeTruckIcon($speedKmh) }).addTo(map);
            var bounds = L.latLngBounds([origin, dest, truck]);
            map.fitBounds(bounds, { padding: [38, 38] });

            window.updateTruckPosition = function(lat, lng, spd) {
              var pos = [lat, lng];
              truckMarker.setLatLng(pos);
              truckMarker.setIcon(makeTruckIcon(spd));
              routeLine.setLatLngs([origin, pos, dest]);
            };
            window.recenterRoute = function() {
              map.fitBounds(L.latLngBounds([origin, dest, truckMarker.getLatLng()]), { padding: [38, 38] });
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
