package com.busyorder.collegeeventmanager;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;

public class NotificationReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "event_reminders_alarm";
    public static MediaPlayer alarmPlayer;   // 🔥 GLOBAL PLAYER

    @Override
    public void onReceive(Context context, Intent intent) {

        String title = intent.getStringExtra("title");
        String message = intent.getStringExtra("message");

        if (title == null) title = "Event Reminder";
        if (message == null) message = "You have an upcoming event.";

        createChannel(context);

        // ------------------ START SOUND ------------------
        playAlarm(context);

        // ------------------ OPEN POPUP ACTIVITY ------------------
        Intent popupIntent = new Intent(context, AlarmPopupActivity.class);
        popupIntent.putExtra("title", title);
        popupIntent.putExtra("message", message);
        popupIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(popupIntent);

        // ------------------ NOTIFICATION ------------------
        Intent openIntent = new Intent(context, AlarmPopupActivity.class);
        openIntent.putExtra("title", title);
        openIntent.putExtra("message", message);

        PendingIntent pi = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle("🔔 " + title)
                        .setContentText(message)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(pi);

        if (Build.VERSION.SDK_INT < 26) {
            builder.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
        }

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (nm != null) {
            nm.notify((int) System.currentTimeMillis(), builder.build());
        }
    }

    // =========================
    // 🔊 PLAY ALARM
    // =========================
    private void playAlarm(Context context) {
        try {
            stopAlarm(); // stop old if running

            alarmPlayer = MediaPlayer.create(context, R.raw.alarm);
            if (alarmPlayer != null) {
                alarmPlayer.setLooping(true); // 🔁 continuous alarm
                alarmPlayer.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================
    // ⏹️ STOP ALARM (GLOBAL)
    // =========================
    public static void stopAlarm() {
        try {
            if (alarmPlayer != null) {
                if (alarmPlayer.isPlaying()) {
                    alarmPlayer.stop();
                }
                alarmPlayer.release();
                alarmPlayer = null;
            }
        } catch (Exception ignored) {}
    }

    // =========================
    // 🔔 CHANNEL WITH SOUND
    // =========================
    private void createChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Event Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );

            ch.setDescription("Event alarm reminders");

            ch.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );

            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }
}
