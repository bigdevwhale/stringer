package app.stringer.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.stringer.BuildConfig
import app.stringer.R
import app.stringer.container
import app.stringer.data.Press
import app.stringer.data.Design
import app.stringer.data.Gallery
import app.stringer.ui.components.Chip
import app.stringer.ui.components.Toggle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import app.stringer.ui.Go
import app.stringer.ui.Home
import app.stringer.ui.Language
import app.stringer.ui.components.CommunityLinks
import app.stringer.ui.components.Field
import app.stringer.ui.components.SectionTitle
import app.stringer.ui.components.Segmented
import app.stringer.ui.components.TopBar
import app.stringer.ui.ctx
import app.stringer.ui.onboarding.PaperChoice
import app.stringer.ui.theme.SType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(home: Home, go: Go) {
    val c = ctx()
    var paper by remember { mutableStateOf(home.settings.paper) }
    var name by remember { mutableStateOf(home.settings.name) }
    var lang by remember { mutableStateOf(Language.current()) }
    // Android 9 asks before frames go into the gallery (#9)
    val askStorage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) c.container.write { settings.update { it.copy(gallery = true) } }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(stringResource(R.string.settings), go::back)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp)) {
            SectionTitle(stringResource(R.string.paper_name))
            Field(paper, { v -> paper = v.take(40); c.container.write { settings.update { it.copy(paper = v.take(40).trim()) } } }, stringResource(R.string.paper_default))
            SectionTitle(stringResource(R.string.your_name))
            Field(name, { v -> name = v.take(40); c.container.write { settings.update { it.copy(name = v.take(40).trim()) } } }, stringResource(R.string.your_name_hint))
            if (home.ru) {
                SectionTitle(stringResource(R.string.address))
                Segmented(listOf(false, true), home.settings.feminine, { stringResource(if (it) R.string.address_f else R.string.address_m) }, { f -> c.container.write { settings.update { it.copy(feminine = f) } } })
            }
            SectionTitle(stringResource(R.string.paper_kind))
            PaperChoice(home.settings.daily) { d -> c.container.write { settings.update { it.copy(daily = d) } } }
            SectionTitle(stringResource(R.string.press))
            // five presses, from the coarse dots to the photo as shot (#17)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Press.entries.forEach { p ->
                    Chip(stringResource(pressName(p)), home.settings.press == p) { c.container.write { settings.update { it.copy(press = p) } } }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(pressHint(home.settings.press)), style = SType.Small)
            // the dots' size, for the presses that print with dots (#15)
            if (home.settings.press.dots) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.screen), style = SType.Small)
                Spacer(Modifier.height(4.dp))
                Segmented(
                    listOf(0, 1, 2), home.settings.screen,
                    { stringResource(when (it) { 0 -> R.string.screen_coarse; 1 -> R.string.screen_medium; else -> R.string.screen_fine }) },
                    { n -> c.container.write { settings.update { it.copy(screen = n) } } },
                )
            }
            SectionTitle(stringResource(R.string.design))
            Segmented(
                Design.entries.toList(), home.settings.design,
                { stringResource(when (it) { Design.CLASSIC -> R.string.design_classic; Design.EVENING -> R.string.design_evening; Design.OLD -> R.string.design_old }) },
                { d -> c.container.write { settings.update { it.copy(design = d) } } },
            )
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.design_hint), style = SType.Small)
            SectionTitle(stringResource(R.string.photos))
            Toggle(stringResource(R.string.gallery_on), stringResource(R.string.gallery_on_sub), home.settings.gallery) { on ->
                if (on && Gallery.needsPermission && !granted(c)) askStorage.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                else c.container.write { settings.update { it.copy(gallery = on) } }
            }
            SectionTitle(stringResource(R.string.language))
            Segmented(
                listOf(Language.SYSTEM, Language.EN, Language.RU), lang,
                { stringResource(when (it) { Language.EN -> R.string.lang_en; Language.RU -> R.string.lang_ru; else -> R.string.lang_system }) },
                { lang = it; Language.set(it) },
            )
            SectionTitle(stringResource(R.string.community))
            CommunityLinks()
            SectionTitle(stringResource(R.string.about))
            Text(stringResource(R.string.about_text), style = SType.Body)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.privacy), style = SType.Muted)
            Spacer(Modifier.height(16.dp))
            Text("Stringer ${BuildConfig.VERSION_NAME} · Stillcraft", style = SType.Small)
            Spacer(Modifier.height(32.dp))
        }
    }
}

private fun pressName(p: Press) = when (p) {
    Press.MONO -> R.string.press_mono
    Press.COLOUR -> R.string.press_colour
    Press.TONE -> R.string.press_tone
    Press.FADED -> R.string.press_faded
    Press.PHOTO -> R.string.press_photo
}

private fun pressHint(p: Press) = when (p) {
    Press.MONO -> R.string.press_mono_hint
    Press.COLOUR -> R.string.press_colour_hint
    Press.TONE -> R.string.press_tone_hint
    Press.FADED -> R.string.press_faded_hint
    Press.PHOTO -> R.string.press_photo_hint
}

/** Storage written to freely (Android 10 on), or the permission already given. */
internal fun granted(c: android.content.Context) = !Gallery.needsPermission ||
    androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
