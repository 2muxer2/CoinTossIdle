package com.cointoss.idle.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.cointoss.idle.MainActivity
import com.cointoss.idle.R
import com.cointoss.idle.data.GameStorage
import com.cointoss.idle.engine.WidgetArenaController
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.UpgradeCatalog
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.model.WidgetArenaState
import com.cointoss.idle.ui.pixel.PixelSpriteRenderer

class CoinTossWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_TOSS && action != ACTION_TAP_SLOT) return

        val storage = GameStorage(context)
        val progress = storage.loadProgress()
        val arena = storage.loadWidgetArena()

        val (updatedProgress, updatedArena) = when (action) {
            ACTION_TOSS -> WidgetArenaController.tossInWidget(progress, arena)
            ACTION_TAP_SLOT -> {
                val idx = intent.getIntExtra(EXTRA_SLOT_INDEX, -1)
                WidgetArenaController.tapSlotInWidget(idx, progress, arena)
            }
            else -> progress to arena
        }

        storage.saveProgress(
            updatedProgress.copy(lastSavedEpochMs = System.currentTimeMillis()),
            synchronous = true,
        )
        storage.saveWidgetArena(updatedArena, synchronous = true)
        updateAllWidgets(context)
    }

    companion object {
        const val ACTION_TOSS = "com.cointoss.idle.widget.ACTION_TOSS"
        const val ACTION_TAP_SLOT = "com.cointoss.idle.widget.ACTION_TAP_SLOT"
        const val EXTRA_SLOT_INDEX = "slot_index"

        private val slotContainerIds = intArrayOf(
            R.id.widget_slot_0,
            R.id.widget_slot_1,
            R.id.widget_slot_2,
            R.id.widget_slot_3,
            R.id.widget_slot_4,
            R.id.widget_slot_5,
        )

        private val slotImageIds = intArrayOf(
            R.id.widget_slot_img_0,
            R.id.widget_slot_img_1,
            R.id.widget_slot_img_2,
            R.id.widget_slot_img_3,
            R.id.widget_slot_img_4,
            R.id.widget_slot_img_5,
        )

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, CoinTossWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                renderWidget(appContext, manager, id)
            }
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val storage = GameStorage(context)
            val progress = storage.loadProgress()
            val arena = storage.loadWidgetArena()
            val views = RemoteViews(context.packageName, R.layout.widget_coin_toss)

            views.setTextViewText(
                R.id.widget_money_text,
                NumberFormatter.formatMoney(progress.money, progress.settings.numberFormat),
            )
            views.setTextViewText(R.id.widget_feedback_text, arena.lastMessage)

            val coinsPerThrow = UpgradeCatalog.coinsPerThrowForLevel(progress.upgradeLevel(UpgradeId.COINS_PER_THROW))
            val throwCost = WidgetArenaController.currentThrowCost(progress)
            val allEmpty = arena.slots.all { it == null }
            val tossText = if (progress.money < throwCost && allEmpty) {
                "FREE TOSS (+${NumberFormatter.formatMoney(WidgetArenaController.effectiveCoinValue(progress), progress.settings.numberFormat)})"
            } else {
                "TOSS x$coinsPerThrow (-${NumberFormatter.formatMoney(throwCost, progress.settings.numberFormat)})"
            }
            views.setTextViewText(R.id.widget_btn_toss, tossText)

            // Open full app intent
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                99,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_open, openPi)

            // Toss action intent
            val tossIntent = Intent(context, CoinTossWidgetProvider::class.java).apply {
                action = ACTION_TOSS
            }
            val tossPi = PendingIntent.getBroadcast(
                context,
                100,
                tossIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_toss, tossPi)

            // Bind each of the 6 coin slots
            for (i in 0 until WidgetArenaState.SLOT_COUNT) {
                val slot = arena.slots.getOrNull(i)
                if (slot != null) {
                    val bmp = PixelSpriteRenderer.renderCoinBitmapForWidget(slot.tier, 96)
                    views.setImageViewBitmap(slotImageIds[i], bmp)
                    views.setViewVisibility(slotImageIds[i], View.VISIBLE)
                } else {
                    views.setViewVisibility(slotImageIds[i], View.INVISIBLE)
                }

                val tapIntent = Intent(context, CoinTossWidgetProvider::class.java).apply {
                    action = ACTION_TAP_SLOT
                    putExtra(EXTRA_SLOT_INDEX, i)
                }
                val tapPi = PendingIntent.getBroadcast(
                    context,
                    200 + i,
                    tapIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(slotContainerIds[i], tapPi)
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
