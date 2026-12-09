package app.stringer.ui.issue

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import android.graphics.Picture
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.sqrt
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.stringer.R
import app.stringer.data.Rubric
import app.stringer.data.Shot
import app.stringer.data.Weather
import app.stringer.domain.Editor
import app.stringer.ui.Go
import app.stringer.ui.Home
import app.stringer.ui.T
import app.stringer.ui.art.Printed
import app.stringer.ui.art.press
import app.stringer.ui.components.TopBar
import app.stringer.ui.ctx
import app.stringer.ui.theme.Mono
import app.stringer.ui.theme.S
import app.stringer.ui.theme.SType
import app.stringer.ui.theme.Sans
import app.stringer.ui.theme.Serif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.takeOrElse

/** A week's issue, laid out as a newspaper page: the front, the rubrics, small ads in the gaps. */
@Composable
fun IssueScreen(week: Long, home: Home, go: Go) {
    val c = ctx()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val capture = remember { Capture() }
    val breaks = remember { Breaks() }
    val density = LocalDensity.current
    val number = home.issueNumber(week)
    /** The cards laid out for sharing, shown before they go. */
    var cards by remember { mutableStateOf<List<File>?>(null) }
    /** The page's border (1dp) in the pixels of a snapshot taken at scale [k]. */
    fun edge(k: Float) = with(density) { (1.dp.toPx() * k).roundToInt().coerceAtLeast(1) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(stringResource(R.string.issue_n, number), go::back) {
            IconButton(onClick = {
                scope.launch {
                    // A long issue is a tall picture: taken in one piece on the GPU it could fail and close the app (#8).
                    val files = withContext(Dispatchers.Default) {
                        runCatching {
                            capture.snapshot()?.let { shot ->
                                val k = shot.scale
                                Slides.save(c, shot.bitmap, number, breaks.ys().map { (it * k).roundToInt() }, edge(k))
                            }
                        }.getOrNull()
                    }
                    if (!files.isNullOrEmpty()) cards = files else Toast.makeText(c, R.string.no_capture, Toast.LENGTH_LONG).show()
                }
            }) { Icon(Icons.Rounded.Share, stringResource(R.string.share), tint = S.c.ink) }
            IconButton(onClick = {
                val a = activity ?: return@IconButton
                scope.launch {
                    val shot = withContext(Dispatchers.Default) { runCatching { capture.snapshot() }.getOrNull() }
                    val ok = shot != null && runCatching {
                        val k = shot.scale
                        Printer.print(
                            a, shot.bitmap, c.getString(R.string.issue_n, number),
                            breaks.ys().map { (it * k).roundToInt() }, edge(k),
                        )
                    }.isSuccess
                    if (!ok) Toast.makeText(c, R.string.no_capture, Toast.LENGTH_LONG).show()
                }
            }) { Icon(Icons.Rounded.Print, stringResource(R.string.print), tint = S.c.ink) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 10.dp)) {
            Box(Modifier.drawWithContent { capture.record(this) }) { Page(week, home, go, breaks) }
            Spacer(Modifier.height(24.dp))
        }
    }
    cards?.let { files -> SlidesPreview(files, { cards = null }, number) { Slides.share(c, files); cards = null } }
}

/**
 * The page as last drawn, kept as a [Picture] so it can be printed or shared (#8). It is turned into a
 * bitmap in software, scaled down when the page is long, so a tall issue fits in memory and never
 * meets the GPU's texture limit.
 */
class Capture {
    @Volatile private var picture: Picture? = null

    class Shot(val bitmap: Bitmap, val scale: Float)

    fun record(scope: ContentDrawScope) = with(scope) {
        val w = size.width.toInt()
        val h = size.height.toInt()
        if (w <= 0 || h <= 0) {
            drawContent()
            return@with
        }
        val p = Picture()
        val pc = p.beginRecording(w, h)
        draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(pc), size) { this@with.drawContent() }
        p.endRecording()
        drawIntoCanvas { it.nativeCanvas.drawPicture(p) }
        picture = p
    }

    fun snapshot(): Shot? {
        val p = picture ?: return null
        if (p.width <= 0 || p.height <= 0) return null
        val k = minOf(1f, MAX_HEIGHT / p.height, sqrt(MAX_PIXELS / (p.width.toFloat() * p.height)))
        val w = (p.width * k).roundToInt().coerceAtLeast(1)
        val h = (p.height * k).roundToInt().coerceAtLeast(1)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(b).apply {
            scale(w / p.width.toFloat(), h / p.height.toFloat())
            drawPicture(p)
        }
        return Shot(b, w / p.width.toFloat())
    }

    private companion object {
        const val MAX_HEIGHT = 12000f
        const val MAX_PIXELS = 12_000_000f
    }
}

/**
 * Where the page may be cut into printed sheets: the top of every block (a rubric with its first
 * row, each further row, an article, the ads, the footer), in pixels from the top of the page.
 */
class Breaks {
    internal var page: LayoutCoordinates? = null
    internal val at = mutableMapOf<String, LayoutCoordinates>()
    /** The lines of long texts (#20): where each line after the first begins, within its text. */
    internal val lines = mutableMapOf<String, Pair<LayoutCoordinates, List<Float>>>()

    fun ys(): List<Int> {
        val p = page?.takeIf { it.isAttached } ?: return emptyList()
        val blocks = at.values.filter { it.isAttached }.map { p.localPositionOf(it, Offset.Zero).y.roundToInt() }
        val inText = lines.values.filter { it.first.isAttached }.flatMap { (c, tops) -> tops.map { p.localPositionOf(c, Offset(0f, it)).y.roundToInt() } }
        return (blocks + inText).distinct().sorted()
    }
}

/** A place the printer may cut, just above what follows it. */
@Composable
private fun Cut(breaks: Breaks?, key: String) {
    if (breaks != null) Spacer(Modifier.fillMaxWidth().onGloballyPositioned { breaks.at[key] = it })
}

/**
 * The paper's look (#17): its newsprint and ink, and the colour of the masthead and the thick rules.
 * The evening paper puts them in red; the old bound volume has yellowed paper and brown ink.
 */
private val LocalAccent = androidx.compose.runtime.staticCompositionLocalOf { androidx.compose.ui.graphics.Color.Unspecified }

/** The page itself, also what gets shared and printed. */
@Composable
fun Page(week: Long, home: Home, go: Go?, breaks: Breaks? = null) {
    val base = S.c
    val (pal, accent) = when (home.settings.design) {
        app.stringer.data.Design.CLASSIC -> base to base.print
        app.stringer.data.Design.EVENING -> base.copy(newsprint = androidx.compose.ui.graphics.Color(0xFFF7F4EE), print = androidx.compose.ui.graphics.Color(0xFF161616)) to base.red
        app.stringer.data.Design.OLD -> base.copy(newsprint = androidx.compose.ui.graphics.Color(0xFFE8DABA), print = androidx.compose.ui.graphics.Color(0xFF3B2A1B)) to androidx.compose.ui.graphics.Color(0xFF3B2A1B)
    }
    androidx.compose.runtime.CompositionLocalProvider(app.stringer.ui.theme.LocalPalette provides pal, LocalAccent provides accent) { PageBody(week, home, go, breaks) }
}

@Composable
private fun PageBody(week: Long, home: Home, go: Go?, breaks: Breaks? = null) {
    val c = ctx()
    val frames = home.inWeek(week)
    val lead = home.lead(frames)
    val rest = frames.filter { it.id != lead?.id && !it.article }
    val articles = frames.filter { it.id != lead?.id && it.article }
    val sunday = Editor.monday(week).plusDays(6)

    val root = if (breaks != null) Modifier.onGloballyPositioned { breaks.page = it } else Modifier
    Column(root.fillMaxWidth().background(S.c.newsprint).border(1.dp, S.c.line).padding(horizontal = 14.dp, vertical = 12.dp)) {
        // The ears above the masthead.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.issue_ear_n, home.issueNumber(week)), style = Ear, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.issue_ear_price), style = Ear, textAlign = TextAlign.End)
        }
        Spacer(Modifier.height(6.dp))
        Text(T.paper(c, home.settings.paper), style = SType.Mast.copy(fontSize = 36.sp, lineHeight = 40.sp, textAlign = TextAlign.Center, color = LocalAccent.current), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        Thick()
        Ears(T.dateline(c, sunday), stringResource(R.string.issue_weekly), Modifier.padding(vertical = 3.dp))
        Thin()

        if (lead == null) {
            Spacer(Modifier.height(40.dp))
            Text(stringResource(R.string.issue_blank), style = SType.Caption.copy(fontSize = 16.sp, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(40.dp))
        } else {
            Spacer(Modifier.height(10.dp))
            Text(lead.caption, style = Headline, modifier = Modifier.fillMaxWidth().then(open(go, lead)))
            Spacer(Modifier.height(8.dp))
            if (lead.hasPhoto) {
                Printed(lead.photo, Modifier.fillMaxWidth().aspectRatio(frame(lead.photo, 1.25f)).then(open(go, lead)), width = 1000, cells = 120, press = lead.press)
                Spacer(Modifier.height(4.dp))
            }
            Byline(home, lead)
            if (lead.article) Body(lead.body, Modifier.padding(top = 8.dp).then(open(go, lead)), breaks, "lead")
            Cut(breaks, "weather")
            WeatherBox(home, frames)
        }

        // The correspondent's own articles, each across the page.
        if (articles.isNotEmpty()) {
            Cut(breaks, "articles")
            RubricHead(stringResource(R.string.r_articles))
            articles.forEachIndexed { i, a ->
                if (i > 0) {
                    Cut(breaks, "article-${a.id}")
                    Spacer(Modifier.height(4.dp))
                    Thin()
                    Spacer(Modifier.height(10.dp))
                }
                Article(home, a, go, breaks)
            }
        }

        // The rubrics, in the paper's order, two frames to a row.
        Rubric.entries.forEach { r ->
            val inR = rest.filter { it.rubricOf == r }
            if (inR.isEmpty()) return@forEach
            // A rubric's head never ends a sheet: the cut goes above it, so it keeps its first row.
            Cut(breaks, "rubric-${r.name}")
            RubricHead(T.rubric(c, r))
            inR.chunked(2).forEachIndexed { i, row ->
                if (i > 0) Cut(breaks, "row-${row[0].id}")
                // a frame alone in its row takes the row: the photo on one side, its words on the other (#16)
                if (row.size == 1) Single(home, row[0], go)
                else Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { s -> Item(home, s, go, Modifier.weight(1f)) }
                }
            }
        }

        // Rubrics still empty this week get small ads, as a district paper would.
        val missing = Editor.missing(home.shots, week)
        if (lead != null && missing.size >= 3) {
            Cut(breaks, "ads")
            RubricHead(stringResource(R.string.r_ads))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Ad(T.ads(c), week.toInt(), Modifier.weight(1f))
                Ad(T.ads(c), week.toInt() + 7, Modifier.weight(1f))
            }
        }

        Cut(breaks, "footer")
        Spacer(Modifier.height(12.dp))
        Thin()
        Spacer(Modifier.height(4.dp))
        val who = home.settings.name.ifBlank { stringResource(R.string.correspondent) }
        Text(
            stringResource(R.string.issue_footer, who, T.plural(c, R.plurals.frames, frames.size), T.span(c, week)),
            style = Ear.copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The frame a photo prints in: the place's own, or the photo's when the correspondent cropped it (#12). */
@Composable
private fun frame(photo: String, own: Float): Float = app.stringer.data.Photos.frame(ctx(), photo, own)

private fun open(go: Go?, s: Shot): Modifier = if (go != null) Modifier.clickable { go.shot(s.id) } else Modifier

@Composable
private fun Item(home: Home, s: Shot, go: Go?, modifier: Modifier) {
    Column(modifier.then(open(go, s))) {
        Printed(s.photo, Modifier.fillMaxWidth().aspectRatio(frame(s.photo, 0.85f)), width = 520, cells = 70, press = s.press)
        Spacer(Modifier.height(4.dp))
        Text(s.caption, style = SType.Caption.copy(fontSize = 12.5.sp, lineHeight = 16.sp), maxLines = 4)
        val task = home.task(s)
        if (task.isNotEmpty() && !same(task, s.caption)) Text(task, style = SType.Column.copy(fontSize = 10.sp, lineHeight = 13.sp, color = S.c.muted), maxLines = 2)
    }
}

/** A frame alone in its rubric's row (#16): across the page, the photo left and the caption beside it. */
@Composable
private fun Single(home: Home, s: Shot, go: Go?) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).then(open(go, s)), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Printed(s.photo, Modifier.weight(1f).aspectRatio(frame(s.photo, 0.85f)), width = 520, cells = 70, press = s.press)
        Column(Modifier.weight(1f)) {
            Text(s.caption, style = SType.Caption.copy(fontSize = 14.sp, lineHeight = 18.sp))
            val task = home.task(s)
            if (task.isNotEmpty() && !same(task, s.caption)) {
                Spacer(Modifier.height(4.dp))
                Text(task, style = SType.Column.copy(fontSize = 10.5.sp, lineHeight = 14.sp, color = S.c.muted))
            }
        }
    }
}

/** An article as set in the paper: headline, photo if any, byline, the text. */
@Composable
private fun Article(home: Home, s: Shot, go: Go?, breaks: Breaks? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).then(open(go, s))) {
        Text(s.caption, style = Headline.copy(fontSize = 19.sp, lineHeight = 23.sp))
        Spacer(Modifier.height(6.dp))
        if (s.hasPhoto) {
            Printed(s.photo, Modifier.fillMaxWidth().aspectRatio(frame(s.photo, 1.5f)), width = 1000, cells = 110, press = s.press)
            Spacer(Modifier.height(4.dp))
        }
        Byline(home, s)
        Body(s.body, Modifier.padding(top = 6.dp), breaks, "a${s.id}")
    }
}

/** A caption left «as in the task» (#19): the task line under it would only say the same again. */
private fun same(task: String, caption: String): Boolean {
    fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    return norm(task) == norm(caption)
}

/**
 * An article's text. With [breaks], the top of every line is a place a sheet or a card may be cut (#20), so a
 * long article goes on to the next card between lines instead of through one.
 */
@Composable
private fun Body(text: String, modifier: Modifier = Modifier, breaks: Breaks? = null, key: String = "") {
    var lines by remember { mutableStateOf<List<Float>>(emptyList()) }
    val at = if (breaks != null) Modifier.onGloballyPositioned { breaks.lines[key] = it to lines } else Modifier
    Text(
        text, modifier = modifier.then(at),
        onTextLayout = { r -> lines = (1 until r.lineCount).map { r.getLineTop(it) }; breaks?.lines?.get(key)?.let { (c, _) -> breaks.lines[key] = c to lines } },
        style = androidx.compose.ui.text.TextStyle(fontFamily = Serif, fontSize = 13.sp, lineHeight = 18.sp, color = S.c.print, textAlign = TextAlign.Justify),
    )
}

@Composable
private fun Byline(home: Home, s: Shot) {
    val c = ctx()
    val who = home.settings.name.ifBlank { stringResource(R.string.correspondent) }
    val task = home.task(s)
    val by = stringResource(if (s.article) R.string.text_by else R.string.photo_by, who)
    Text(
        listOfNotNull(by, task.takeIf { it.isNotEmpty() && !same(it, s.caption) }, T.rubric(c, s.rubricOf).takeIf { !s.article }).joinToString(" · "),
        style = SType.Column.copy(fontSize = 10.5.sp, lineHeight = 14.sp, color = S.c.muted),
    )
}

/** The week's weather as reported by the correspondent on the way out. */
@Composable
private fun WeatherBox(home: Home, frames: List<Shot>) {
    val c = ctx()
    val seen = frames.mapNotNull { Weather.code(it.weather) }.distinct()
    if (seen.isEmpty()) return
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth().border(1.dp, S.c.print).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.weather_box).uppercase(), style = Ear.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.width(8.dp))
        Text(seen.joinToString(", ") { T.weather(c, it).lowercase() }, style = SType.Column)
    }
}

@Composable
private fun RubricHead(text: String) {
    Spacer(Modifier.height(10.dp))
    Thick()
    Text(
        text.uppercase(),
        style = androidx.compose.ui.text.TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.2.em, color = S.c.print, textAlign = TextAlign.Center),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
    Thin()
    Spacer(Modifier.height(8.dp))
}

/** A small ad in a ruled box, from the paper's stock of them. */
@Composable
private fun Ad(ads: List<String>, seed: Int, modifier: Modifier) {
    if (ads.isEmpty()) return
    val text = ads[Math.floorMod(seed * 7 + 3, ads.size)]
    Box(modifier.border(1.dp, S.c.print).padding(8.dp), contentAlignment = Alignment.Center) {
        Text(text, style = SType.Column.copy(fontSize = 11.5.sp, lineHeight = 15.sp, textAlign = TextAlign.Center))
    }
}

/**
 * Two lines of small print across the page: one at each edge when they fit side by side, else one
 * above the other, both centred, so neither breaks raggedly against the other.
 */
@Composable
private fun Ears(left: String, right: String, modifier: Modifier = Modifier) {
    Layout(
        {
            Text(left, style = Ear.copy(textAlign = TextAlign.Center))
            Text(right, style = Ear.copy(textAlign = TextAlign.Center))
        },
        modifier.fillMaxWidth(),
    ) { (a, b), c ->
        val gap = 12.dp.roundToPx()
        val loose = c.copy(minWidth = 0)
        if (a.maxIntrinsicWidth(c.maxHeight) + gap + b.maxIntrinsicWidth(c.maxHeight) <= c.maxWidth) {
            val pa = a.measure(loose)
            val pb = b.measure(loose)
            val h = maxOf(pa.height, pb.height)
            layout(c.maxWidth, h) {
                pa.place(0, (h - pa.height) / 2)
                pb.place(c.maxWidth - pb.width, (h - pb.height) / 2)
            }
        } else {
            val pa = a.measure(loose)
            val pb = b.measure(loose)
            layout(c.maxWidth, pa.height + pb.height) {
                pa.place((c.maxWidth - pa.width) / 2, 0)
                pb.place((c.maxWidth - pb.width) / 2, pa.height)
            }
        }
    }
}

@Composable
private fun Thick() = Box(Modifier.fillMaxWidth().height(2.5.dp).background(LocalAccent.current.takeOrElse { S.c.print }))

@Composable
private fun Thin() = Box(Modifier.fillMaxWidth().height(1.dp).background(S.c.print))

private val Ear @Composable get() = androidx.compose.ui.text.TextStyle(fontFamily = Mono, fontSize = 10.sp, lineHeight = 13.sp, color = S.c.print)
private val Headline @Composable get() = androidx.compose.ui.text.TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 29.sp, color = S.c.print)
