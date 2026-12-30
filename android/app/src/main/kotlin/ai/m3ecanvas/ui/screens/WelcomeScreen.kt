package ai.m3ecanvas.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import ai.m3ecanvas.ui.components.AppField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.components.Capsule
import ai.m3ecanvas.ui.components.IconBtn
import ai.m3ecanvas.ui.components.Logo
import ai.m3ecanvas.ui.components.M3Icons
import ai.m3ecanvas.ui.components.PrimaryCapsule
import ai.m3ecanvas.ui.theme.toColor

/** the welcome: the three doors into a project, in the theme's own colours */
@Composable
fun WelcomeScreen(model: AppModel) {
    val s = model.strings
    val configuration = LocalConfiguration.current
    val wide = configuration.screenWidthDp >= 700
    Box(
        Modifier.fillMaxSize()
            
            .background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.background,
                ),
            ),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Logo(size = 96.dp, showName = false)
            Spacer(Modifier.height(12.dp))
            Text("Bannaa Studio", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                s.tagline,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                s.welcomeTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (wide) {
                    DoorCard(s.codeEditor, s.codeEditorBody, "code", Modifier.weight(1f)) { model.openCode() }
                    DoorCard(s.visualDesigner, s.visualDesignerBody, "layers", Modifier.weight(1f)) { model.openDesigner() }
                    DoorCard(s.settings, s.settingsBody, "settings", Modifier.weight(1f)) { model.go(Route.Settings) }
                }
            }
            if (!wide) {
                DoorCard(s.codeEditor, s.codeEditorBody, "code", Modifier.fillMaxWidth()) { model.openCode() }
                Spacer(Modifier.height(10.dp))
                DoorCard(s.visualDesigner, s.visualDesignerBody, "layers", Modifier.fillMaxWidth()) { model.openDesigner() }
                Spacer(Modifier.height(10.dp))
                DoorCard(s.settings, s.settingsBody, "settings", Modifier.fillMaxWidth()) { model.go(Route.Settings) }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                s.welcomeBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryCapsule(s.getStarted, { model.finishWelcome() }, icon = M3Icons.of("arrow_forward"))
            Capsule(s.skip, { model.finishWelcome() }, tonal = true, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DoorCard(title: String, body: String, icon: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ai.m3ecanvas.ui.theme.Radii.card,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ai.m3ecanvas.ui.theme.Lift.card,
        modifier = modifier,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(M3Icons.of(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
