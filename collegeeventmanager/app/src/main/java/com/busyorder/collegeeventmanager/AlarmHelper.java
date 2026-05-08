package com.busyorder.collegeeventmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

public class AlarmHelper {

    // Schedules an exact alarm
    public static void scheduleAlarm(Context context, long triggerAtMillis, long eventId, String title, String message) {
        try {
            if (triggerAtMillis <= System.currentTimeMillis()) return;

            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) return;

            Intent intent = new Intent(context, NotificationReceiver.class);
            intent.putExtra("title", title);
            intent.putExtra("message", message);

            int requestCode = (int) (eventId & 0x7FFFFFFF);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(i);
                    Toast.makeText(context, "Please allow exact alarms.", Toast.LENGTH_LONG).show();
                    return;
                }
            }

            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            Log.d("AlarmHelper", "✅ Alarm scheduled for event " + eventId + " at " + triggerAtMillis);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ✅ Updated method: now accepts alarmSuffix as third argument
    public static void cancelAlarm(Context context, long eventId, int alarmSuffix) {
        try {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) return;

            Intent intent = new Intent(context, NotificationReceiver.class);
            int requestCode = (int) ((eventId & 0x7FFFFFFF) + alarmSuffix);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );

            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent);
                pendingIntent.cancel();
                Log.d("AlarmHelper", "⛔ Alarm cancelled for event " + eventId + " (suffix " + alarmSuffix + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Overload (still keep 2-arg version for compatibility)
    public static void cancelAlarm(Context context, long eventId) {
        cancelAlarm(context, eventId, 0);
    }
}
