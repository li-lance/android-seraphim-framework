package com.seraphim.android.pokemon

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.seraphim.android.pokemon.ui.label
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.daily_answer_25
import com.seraphim.shared.i18n.daily_generation_answer
import com.seraphim.shared.i18n.daily_generation_question
import com.seraphim.shared.i18n.daily_measurements
import com.seraphim.shared.i18n.daily_next
import com.seraphim.shared.i18n.daily_question
import com.seraphim.shared.i18n.daily_question_1
import com.seraphim.shared.i18n.daily_question_25
import com.seraphim.shared.i18n.daily_question_4
import com.seraphim.shared.i18n.daily_question_7
import com.seraphim.shared.i18n.daily_saved
import com.seraphim.shared.i18n.daily_stats_answer
import com.seraphim.shared.i18n.daily_stats_question
import com.seraphim.shared.i18n.daily_type
import com.seraphim.shared.i18n.home_add
import com.seraphim.shared.i18n.home_tip_1
import com.seraphim.shared.i18n.home_tip_4
import com.seraphim.shared.i18n.home_tip_7
import com.seraphim.shared.i18n.home_today
import com.seraphim.shared.i18n.pokemon_brand_logo

private fun Context.action(item: Pokemon, key: String, label: Int): Notification.Action {
    val intent =
        Intent(this, DailyPokemonReceiver::class.java)
            .setAction(key)
            .putExtra(EXTRA_SPECIES, item.id)
    val pending = PendingIntent.getBroadcast(this, item.id, intent, PendingIntent.FLAG_IMMUTABLE)
    return Notification.Action.Builder(null, getString(label), pending).build()
}

internal fun Context.dailyNotification(
    item: Pokemon,
    image: Bitmap?,
    saved: Boolean,
    silent: Boolean,
): Notification {
    val name =
        if (resources.configuration.locales[0].language == "zh") item.chinese else item.english
    val title = getString(MR.strings.home_today.resourceId) + " · " + name
    val types = item.types.joinToString(" / ") { getString(it.label()) }
    val header = item.number + " · " + getString(MR.strings.daily_type.resourceId, types)
    val (question, answer) =
        when (item.id) {
            25 -> MR.strings.daily_question_25 to getString(MR.strings.daily_answer_25.resourceId)

            1 -> MR.strings.daily_question_1 to getString(MR.strings.home_tip_1.resourceId)

            4 -> MR.strings.daily_question_4 to getString(MR.strings.home_tip_4.resourceId)

            7 -> MR.strings.daily_question_7 to getString(MR.strings.home_tip_7.resourceId)

            else -> when (item.id % 3) {
                0 -> MR.strings.daily_generation_question to getString(
                    MR.strings.daily_generation_answer.resourceId,
                    name,
                    item.generation.toString(),
                )

                2 -> MR.strings.daily_stats_question to getString(
                    MR.strings.daily_stats_answer.resourceId,
                    name,
                    item.baseTotal.toString(),
                )

                else -> MR.strings.daily_question to getString(
                    MR.strings.daily_measurements.resourceId,
                    name,
                    (item.heightDm / 10.0).toString(),
                    (item.weightHg / 10.0).toString(),
                )
            }
        }
    val open =
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_SPECIES, item.id)
    val builder =
        Notification.Builder(this, DAILY_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_pokedex)
            .setLargeIcon(image)
            .setColor(MR.colors.pokemon_brand_logo.getColor(this))
            .setContentTitle(title)
            .setContentText(getString(question.resourceId))
            .setStyle(Notification.BigTextStyle().bigText("$header\n$answer"))
            .setContentIntent(
                PendingIntent.getActivity(this, item.id, open, PendingIntent.FLAG_IMMUTABLE),
            )
            .setAutoCancel(true)
            .setOnlyAlertOnce(silent)
    if (saved) {
        builder.setSubText(getString(MR.strings.daily_saved.resourceId))
    } else {
        builder.addAction(action(item, ACTION_SAVE, MR.strings.home_add.resourceId))
    }
    return builder.addAction(action(item, ACTION_NEXT, MR.strings.daily_next.resourceId)).build()
}

// Retain the rendered art and strip the save action without fetching anything again.
internal fun Context.savedNotification(current: Notification): Notification =
    Notification.Builder.recoverBuilder(this, current)
        .setSubText(getString(MR.strings.daily_saved.resourceId))
        .setActions(current.actions.last())
        .setOnlyAlertOnce(true)
        .build()
