package br.com.bebaagua

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Tile ("widget" do relógio): intervalo, horário do próximo lembrete e liga/desliga. */
class WaterTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<TileBuilders.Tile> = Futures.immediateFuture(
        TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout()))
            .build(),
    )

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = Futures.immediateFuture(
        ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES)
            .addIdToImageMapping(
                DROP,
                ResourceBuilders.ImageResource.Builder()
                    .setAndroidResourceByResId(
                        ResourceBuilders.AndroidImageResourceByResId.Builder()
                            .setResourceId(R.drawable.ic_drop)
                            .build(),
                    )
                    .build(),
            )
            .build(),
    )

    private fun layout(): LayoutElementBuilders.LayoutElement {
        val reminder = Reminder(this)
        val on = reminder.enabled
        val info = if (on) {
            val next = Instant.ofEpochMilli(reminder.nextAt).atZone(ZoneId.systemDefault())
            "Próximo às ${next.format(HOUR)}"
        } else {
            "Desligado"
        }

        val column = LayoutElementBuilders.Column.Builder()
            .addContent(
                LayoutElementBuilders.Image.Builder()
                    .setResourceId(DROP)
                    .setWidth(dp(32f))
                    .setHeight(dp(32f))
                    .build(),
            )
            .addContent(text("${reminder.intervalMin} min", 26f, WHITE))
            .addContent(text(info, 14f, LIGHT))
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(10f)).build())
            .addContent(button(if (on) "Parar" else "Iniciar", if (on) GRAY else BLUE))
            .build()

        return LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(open("open", MainActivity::class.java))
                    .build(),
            )
            .addContent(column)
            .build()
    }

    private fun text(value: String, size: Float, color: Int) =
        LayoutElementBuilders.Text.Builder()
            .setText(value)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(size))
                    .setColor(argb(color))
                    .build(),
            )
            .build()

    private fun button(value: String, fill: Int) =
        LayoutElementBuilders.Box.Builder()
            .setWidth(dp(104f))
            .setHeight(dp(44f))
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(open("toggle", ToggleActivity::class.java))
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(fill))
                            .setCorner(
                                ModifiersBuilders.Corner.Builder().setRadius(dp(22f)).build(),
                            )
                            .build(),
                    )
                    .build(),
            )
            .addContent(text(value, 16f, WHITE))
            .build()

    private fun open(id: String, target: Class<*>) =
        ModifiersBuilders.Clickable.Builder()
            .setId(id)
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(target.name)
                            .build(),
                    )
                    .build(),
            )
            .build()

    private companion object {
        const val RESOURCES = "1"
        const val DROP = "drop"
        val HOUR: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        const val WHITE = 0xFFFFFFFF.toInt()
        const val LIGHT = 0xFFB3D7EB.toInt()
        const val GRAY = 0xFF30343A.toInt()
        const val BLUE = 0xFF0277BD.toInt()
    }
}
