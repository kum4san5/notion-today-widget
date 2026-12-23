package com.notionwidget.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.notionwidget.MemoActivity
import com.notionwidget.data.AppJson
import com.notionwidget.data.RefreshWorker
import com.notionwidget.data.Task
import com.notionwidget.data.TaskRepository
import com.notionwidget.data.WidgetData

class TasksWidget : GlanceAppWidget() {

    /** Recompose on resize so text and ring can grow on large placements. */
    override val sizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // A newly added widget starts with whatever is in the cache.
        val prefs = getAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, id)
        if (prefs[DataKey] == null) {
            TaskRepository(context).loadRaw()?.let { raw ->
                updateAppWidgetState(context, id) { it[DataKey] = raw }
            }
        }
        provideContent {
            val state = currentState<Preferences>()
            val data = state[DataKey]?.let { runCatching { AppJson.decodeFromString<WidgetData>(it) }.getOrNull() }
            GlanceTheme { Content(data) }
        }
    }

    companion object {
        val DataKey = stringPreferencesKey("widget_data")

        suspend fun pushToAll(context: Context, raw: String) {
            val manager = GlanceAppWidgetManager(context)
            manager.getGlanceIds(TasksWidget::class.java).forEach { id ->
                updateAppWidgetState(context, id) { it[DataKey] = raw }
                TasksWidget().update(context, id)
            }
        }
    }
}

// D design: night scenery, translucent panel over the wallpaper, progress ring + streak on the left, today's tasks on the right.
private val Panel = ColorProvider(Color(0x400A1413))
private val White = ColorProvider(Color.White)
private val Faded = ColorProvider(Color(0xFFC3D3CF))
private val Accent = ColorProvider(Color(0xFFFB923C))
private val OnAccent = ColorProvider(Color(0xFF2A1503))
private val PillQuiet = ColorProvider(Color(0x33FFFFFF))
private val AccentSoft = ColorProvider(Color(0xFFFED7AA))

@Composable
private fun Content(data: WidgetData?) {
    val pending = data?.views?.firstOrNull()?.tasks.orEmpty()
    val done = data?.doneToday.orEmpty()
    val size = LocalSize.current
    val context = LocalContext.current
    // Large placements (tablet) get bigger text and ring.
    val scale = if (size.width >= 480.dp && size.height >= 280.dp) 1.3f else 1f
    val total = done.size + pending.size
    // Flat shapes, so 1.5x is sharp enough and keeps the RemoteViews bitmap small.
    val density = context.resources.displayMetrics.density.coerceAtMost(1.5f)
    val scenery = sceneryBitmap(
        (size.width.value * density).toInt().coerceAtLeast(1),
        (size.height.value * density).toInt().coerceAtLeast(1),
        progress = if (total == 0) 0f else done.size.toFloat() / total,
    )
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(scenery), ContentScale.Crop)
            .cornerRadius(22.dp)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Panel)
            .cornerRadius(18.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = GlanceModifier.width((84 * scale).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                provider = ImageProvider(ringBitmap(context, done.size, total, (76 * scale).toInt())),
                contentDescription = "今日の進み ${total}件中${done.size}件",
                modifier = GlanceModifier.size((76 * scale).dp),
            )
            val streak = data?.streak ?: 0
            if (streak > 0) {
                Spacer(GlanceModifier.height(6.dp))
                Text("連続 ${streak}日", style = TextStyle(color = AccentSoft, fontSize = (12 * scale).sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(GlanceModifier.width(14.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "今日の3つ",
                    style = TextStyle(color = White, fontSize = (20 * scale).sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Pill("メモ", PillQuiet, White, scale, GlanceModifier.clickable(actionStartActivity<MemoActivity>()))
                Spacer(GlanceModifier.width(4.dp))
                Text(
                    "↻",
                    style = TextStyle(color = Faded, fontSize = 20.sp),
                    modifier = GlanceModifier.padding(horizontal = 6.dp)
                        .clickable(actionRunCallback<RefreshAction>()),
                )
            }
            data?.error?.let {
                Text(it, maxLines = 2, style = TextStyle(color = AccentSoft, fontSize = 11.sp))
            }
            when {
                data == null -> Message("読み込み中…")
                pending.isEmpty() && done.isEmpty() -> Message("今日の分はまだありません")
                else -> LazyColumn(GlanceModifier.fillMaxSize()) {
                    items(pending, itemId = { it.id.hashCode().toLong() }) { TaskRow(it, done = false, scale) }
                    items(done, itemId = { it.id.hashCode().toLong() }) { TaskRow(it, done = true, scale) }
                }
            }
        }
      }
    }
}

@Composable
private fun TaskRow(task: Task, done: Boolean, scale: Float) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(
            checked = done,
            // Done tasks can't be unchecked from the widget.
            onCheckedChange = if (done) null else actionRunCallback<CompleteTaskAction>(
                actionParametersOf(CompleteTaskAction.PageIdKey to task.id)
            ),
            colors = CheckboxDefaults.colors(checkedColor = Accent, uncheckedColor = White),
        )
        Spacer(GlanceModifier.width(4.dp))
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(actionStartActivity(Intent(Intent.ACTION_VIEW, Uri.parse(task.url)))),
        ) {
            Text(
                text = task.title,
                maxLines = 2,
                style = TextStyle(
                    color = if (done) Faded else White,
                    fontSize = (15 * scale).sp,
                    fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                ),
            )
            val detail = listOfNotNull(
                task.minutes?.let { "${it}分" },
                task.carried?.takeIf { it > 0 && !done }?.let { "持ち越し${it}日目" },
            ).joinToString(" ・ ")
            if (detail.isNotEmpty()) {
                Text(detail, style = TextStyle(color = if (done) Faded else AccentSoft, fontSize = (11 * scale).sp))
            }
        }
        // Straight to where the task is done, without going through Notion.
        task.startUrl?.takeIf { !done }?.let { url ->
            Spacer(GlanceModifier.width(8.dp))
            Pill(
                "始める", Accent, OnAccent, scale,
                GlanceModifier.clickable(actionStartActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))),
            )
        }
    }
}

/** Rounded text button. The tap area is taller than the visible pill, for thumbs. */
@Composable
private fun Pill(text: String, fill: ColorProvider, ink: ColorProvider, scale: Float, tap: GlanceModifier) {
    Box(modifier = tap.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            maxLines = 1,
            style = TextStyle(color = ink, fontSize = (13 * scale).sp, fontWeight = FontWeight.Bold),
            modifier = GlanceModifier.background(fill).cornerRadius(16.dp).padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

/** Glance has no progress ring with a custom stroke, so it is drawn into an image. */
private fun ringBitmap(context: Context, done: Int, total: Int, sizeDp: Int): Bitmap {
    val px = (sizeDp * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val stroke = px * 7f / 76f
    val oval = RectF(stroke / 2, stroke / 2, px - stroke / 2, px - stroke / 2)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = 0x38FFFFFF
    }
    canvas.drawArc(oval, 0f, 360f, false, paint)
    if (done > 0) {
        paint.color = 0xFFFB923C.toInt()
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(oval, -90f, 360f * done / total, false, paint)
    }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = px * 18f / 76f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("$done/$total", px / 2f, px / 2f - (text.ascent() + text.descent()) / 2, text)
    return bitmap
}

@Composable
private fun Message(text: String) {
    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = TextStyle(color = Faded, fontSize = 13.sp))
    }
}

class CompleteTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val pageId = parameters[PageIdKey] ?: return
        TaskRepository(context).complete(pageId)
    }

    companion object {
        val PageIdKey = ActionParameters.Key<String>("pageId")
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        RefreshWorker.refreshNow(context)
    }
}
