package com.busyorder.collegeeventmanager;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class MyFirebaseService extends FirebaseMessagingService {

    private static final String CHANNEL_ID = "event_alerts_v2"; // 🔥 NEW CHANNEL

    @Override
    public void onNewToken(String token) {
        Log.d("FCM", "NEW TOKEN = " + token);
        FirebaseMessaging.getInstance().subscribeToTopic("events");
    }

    @Override
    public void onMessageReceived(RemoteMessage msg) {

        String title = "📅 Event Alert";
        String body  = "New Event Added";

        if (msg.getNotification() != null) {
            title = msg.getNotification().getTitle();
            body  = msg.getNotification().getBody();
        }

        showNotification(title, body);
        Log.d("FCM", "MESSAGE RECEIVED");
    }

    private void showNotification(String title, String body) {

        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        // ======================
        // Create channel WITH SOUND
        // ======================
        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Event Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );

            ch.setDescription("Alerts for new events");

            ch.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );

            nm.createNotificationChannel(ch);
        }

        NotificationCompat.Builder b =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH);

        // Android < 26
        if (Build.VERSION.SDK_INT < 26) {
            b.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
        }

        nm.notify((int) System.currentTimeMillis(), b.build());

        // 🔊 EXTRA GUARANTEE SOUND
        playAlertSound();
    }

    private void playAlertSound() {
        try {
            MediaPlayer mp = MediaPlayer.create(this, R.raw.alarm);
            if (mp != null) {
                mp.setOnCompletionListener(MediaPlayer::release);
                mp.start();
            }
        } catch (Exception e) {
            Log.e("FCM", "Sound error", e);
        }
    }
}
