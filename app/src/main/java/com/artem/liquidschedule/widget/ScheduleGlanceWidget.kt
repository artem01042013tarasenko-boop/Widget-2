package com.artem.liquidschedule.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.artem.liquidschedule.MainActivity
import com.artem.liquidschedule.data.CustomScheduleRepository
import com.artem.liquidschedule.domain.ExactScheduleEngine
import com.artem.liquidschedule.domain.ScheduleEngine
import com.artem.liquidschedule.model.MediaBadgeType
import com.artem.liquidschedule.model.ScheduleStatus
import java.time.LocalDateTime

class ScheduleGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = CustomScheduleRepository(context)
        val store = repo.getCurrent()
        val status = ExactScheduleEngine.evaluate(store, LocalDateTime.now())
        val cfg = WidgetStyleStore.load(context)

        val theme = store.theme
        val activeVisual = when (status) {
            is ScheduleStatus.Lesson -> theme.lessonVisual
            is ScheduleStatus.Break -> theme.breakVisual
            is ScheduleStatus.Rest -> theme.restVisual
        }

        val stateAccentHex = when (status) {
            is ScheduleStatus.Lesson -> cfg.lessonAccentHex
            is ScheduleStatus.Break -> cfg.breakAccentHex
            is ScheduleStatus.Rest -> cfg.restAccentHex
        }

        val mediaBitmap = if (activeVisual.type == MediaBadgeType.IMAGE || activeVisual.type == MediaBadgeType.GIF) {
            WidgetBitmapFactory.loadVisualBitmap(
                config = activeVisual,
                targetWidthPx = 360,
                targetHeightPx = 360,
                cornerRadiusRatio = cfg.badgeCornerRatio,
                preserveAspectRatio = cfg.preserveBadgeAspect
            )
        } else null

        val progressBitmap = if (cfg.showProgressBar) {
            WidgetBitmapFactory.createProgressBitmap(
                widthPx = 560,
                heightPx = 38,
                progress = status.progress,
                styleMode = theme.progressMode,
                customColorHex = stateAccentHex,
                trackHex = theme.progressTrackHex,
                overlayMode = theme.progressOverlayMode,
                overlayImagePath = theme.progressImagePath,
                overlayAlpha = theme.progressImageAlpha
            )
        } else null

        val glassSurfaceBitmap = WidgetBitmapFactory.createRichLiquidGlassBitmap(
            widthPx = 800,
            heightPx = 800,
            cfg = cfg,
            stateAccentHex = stateAccentHex
        )

        provideContent {
            RichLiquidGlassContent(
                status = status,
                cfg = cfg,
                glassSurfaceBitmap = glassSurfaceBitmap,
                accentColor = Color(WidgetBitmapFactory.parseColorSafe(stateAccentHex, 0xFF38BDF8.toInt())),
                primaryTextColor = Color(WidgetBitmapFactory.parseColorSafe(theme.textPrimaryHex, 0xFFFFFFFF.toInt())),
                secondaryTextColor = Color(WidgetBitmapFactory.parseColorSafe(theme.textSecondaryHex, 0xFFD0D9EE.toInt())),
                emojiText = activeVisual.emoji,
                mediaBitmap = mediaBitmap,
                progressBitmap = progressBitmap
            )
        }
    }
}

@Composable
private fun RichLiquidGlassContent(
    status: ScheduleStatus,
    cfg: LiquidCustomConfig,
    glassSurfaceBitmap: Bitmap,
    accentColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    emojiText: String,
    mediaBitmap: Bitmap?,
    progressBitmap: Bitmap?
) {
    val stateTitle = when (status) {
        is ScheduleStatus.Lesson -> "УРОК ${status.lesson.number}"
        is ScheduleStatus.Break -> "ПЕРЕМЕНА"
        is ScheduleStatus.Rest -> "ВІДПОЧИНОК"
    }

    val mainTitle = when (status) {
        is ScheduleStatus.Lesson -> status.lesson.subject
        is ScheduleStatus.Break -> "Далі: ${status.nextLesson.subject}"
        is ScheduleStatus.Rest -> "Відпочинок"
    }

    val subTitle = when (status) {
        is ScheduleStatus.Lesson -> "Залишилось ${ScheduleEngine.formatMinutes(status.remainingMinutes)}"
        is ScheduleStatus.Break -> "Через ${ScheduleEngine.formatMinutes(status.remainingMinutes)}"
        is ScheduleStatus.Rest -> status.subtitle
    }

    val isCenter = cfg.alignMode == WidgetAlignMode.CENTER
    val colAlign = if (isCenter) Alignment.CenterHorizontally else Alignment.Start
    val rowAlign = if (isCenter) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (isCenter) TextAlign.Center else TextAlign.Start

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Image(
            provider = ImageProvider(glassSurfaceBitmap),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = colAlign
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = rowAlign,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cfg.showStatusTag) {
                    Text(
                        text = stateTitle,
                        style = TextStyle(
                            color = ColorProvider(accentColor),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = textAlign
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                }

                if (mediaBitmap != null) {
                    Image(
                        provider = ImageProvider(mediaBitmap),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .width(cfg.badgePhotoSizeDp.dp)
                            .height(cfg.badgePhotoSizeDp.dp)
                    )
                } else {
                    Text(
                        text = emojiText,
                        style = TextStyle(fontSize = 24.sp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            Column(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = colAlign
            ) {
                Text(
                    text = mainTitle,
                    style = TextStyle(
                        color = ColorProvider(primaryTextColor),
                        fontSize = cfg.titleSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = textAlign
                    ),
                    maxLines = 1
                )

                if (cfg.showSubtitle) {
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Text(
                        text = subTitle,
                        style = TextStyle(
                            color = ColorProvider(secondaryTextColor),
                            fontSize = cfg.subtitleSizeSp.sp,
                            textAlign = textAlign
                        ),
                        maxLines = 1
                    )
                }
            }

            if (cfg.showProgressBar && progressBitmap != null) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                Image(
                    provider = ImageProvider(progressBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(12.dp)
                )
            }
        }
    }
}

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScheduleGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ScheduleAlarmScheduler.scheduleNextBell(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ScheduleAlarmScheduler.scheduleNextBell(context)
    }
}
