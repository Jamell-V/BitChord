package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.vpn.AudiomixVpn
import com.music.bitchord.vpn.VpnStatus

/** The VPN menu: one big switch, the server in use and its live speed. */
@Composable
internal fun VpnPanel() {
    val context = LocalContext.current
    val st by AudiomixVpn.state.collectAsStateWithLifecycle()
    val on = st.status == VpnStatus.ON
    val busy = st.status == VpnStatus.SEARCHING || st.status == VpnStatus.CONNECTING
    val colors = when (st.status) {
        VpnStatus.ON -> listOf(Color(0xFF16A34A), Color(0xFF22C55E))
        VpnStatus.SEARCHING, VpnStatus.CONNECTING -> listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
        VpnStatus.ERROR -> listOf(Color(0xFFDC2626), Color(0xFFF97316))
        VpnStatus.OFF -> listOf(Color(0xFF374151), Color(0xFF6B7280))
    }
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(com.music.bitchord.ui.appCorner(24))
                .background(Brush.linearGradient(colors))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                when (st.status) {
                    VpnStatus.ON -> "VPN is on"
                    VpnStatus.SEARCHING -> "Finding the fastest server"
                    VpnStatus.CONNECTING -> "Connecting"
                    VpnStatus.ERROR -> "Couldn’t connect"
                    VpnStatus.OFF -> "VPN is off"
                },
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                when {
                    on -> st.server.ifEmpty { "Connected" }
                    busy && st.tested > 0 -> "Tested ${st.tested} servers, ${st.working} work"
                    else -> st.message
                },
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
            )
            if (on) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Stat("Speed", String.format("%.1f Mbps", st.mbps))
                    Stat("Delay", "${st.latencyMs} ms")
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(com.music.bitchord.ui.appCorner(18))
                .background(MaterialTheme.colorScheme.primary)
                .clickable {
                    if (st.status == VpnStatus.OFF || st.status == VpnStatus.ERROR) AudiomixVpn.connect(context)
                    else AudiomixVpn.disconnect(context)
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (st.status == VpnStatus.OFF || st.status == VpnStatus.ERROR) "Turn on VPN" else "Turn off VPN",
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
        if (on) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(com.music.bitchord.ui.appCorner(18))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { AudiomixVpn.connect(context) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Find a faster server", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Text(
            "Only Audiomix’s own traffic goes through the VPN (songs, covers, lyrics, search), not other apps. " +
                "Servers are free public ones from open-source lists on GitHub, tested each time so the fastest working one is used. " +
                "Free servers vary in speed and can go offline.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}
