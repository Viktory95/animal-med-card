package com.vi.animalmedcard.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vi.animalmedcard.data.DatabaseHelper

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val db = DatabaseHelper(context)
        val now = System.currentTimeMillis()

        db.getFutureScheduleItems().forEach { item ->
            if (item.date > now) {
                ReminderScheduler.schedule(
                    context,
                    ReminderScheduler.idFor("schedule", item.id),
                    "${item.kind}: ${item.title}",
                    item.date
                )
            }
        }

        db.getFutureMedications().forEach { med ->
            val title = "Лекарство: ${med.name}${if (med.dose.isNotBlank()) " (${med.dose})" else ""}"
            if (med.repeatDaily) {
                ReminderScheduler.scheduleDaily(
                    context,
                    ReminderScheduler.idFor("medication", med.id),
                    title,
                    med.scheduleAt
                )
            } else if (med.scheduleAt > now) {
                ReminderScheduler.schedule(
                    context,
                    ReminderScheduler.idFor("medication", med.id),
                    title,
                    med.scheduleAt
                )
            }
        }
    }
}
