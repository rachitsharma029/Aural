package app.aural.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aural.music.ui.components.AmbientArtworkBackground
import app.aural.music.ui.components.AuralDotBadge
import app.aural.music.ui.components.GlassCard
import app.aural.music.ui.theme.LocalAuralColors

@Composable
fun PermissionScreen(
    needsNotificationPermission: Boolean,
    onGrantClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAuralColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientArtworkBackground(artworkUri = null, intensity = 1.2f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AuralDotBadge(text = "Aural", isLive = true)

            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                GlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tinted = true,
                    padding = PaddingValues(18.dp),
                    modifier = Modifier.size(74.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = app.aural.music.ui.components.AuralIcons.AuralWaveMark,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Text(
                    text = "Your music.\nPurely minimal.",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "Aural plays audio stored right on your device — no accounts, no ads, no tracking.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary
                )

                GlassCard(shape = RoundedCornerShape(24.dp), padding = PaddingValues(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PermissionRow(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Audio Library Access",
                            desc = "Reads MP3, FLAC, WAV, AAC, OGG, Opus & M4A files locally."
                        )
                        if (needsNotificationPermission) {
                            PermissionRow(
                                icon = Icons.Rounded.Notifications,
                                title = "Playback Notifications",
                                desc = "Shows lock-screen controls and artwork while playing."
                            )
                        }
                        PermissionRow(
                            icon = Icons.Rounded.Lock,
                            title = "Private by Design",
                            desc = "100% local Room database. Nothing ever leaves your phone."
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGrantClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Allow Audio Access",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Open System App Settings",
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    val colors = LocalAuralColors.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.padding(top = 2.dp).size(20.dp)
        )
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
}
