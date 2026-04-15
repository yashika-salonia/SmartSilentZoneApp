package com.example.locationsilent;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Build;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

public class GeofenceReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        Toast.makeText(context, "GEOFENCE TRIGGERED", Toast.LENGTH_LONG).show();
        GeofencingEvent event = GeofencingEvent.fromIntent(intent);
        if (event == null || event.hasError()) return;

        int transition = event.getGeofenceTransition();

        AudioManager am =
                (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        createChannel(nm);

        if (!nm.isNotificationPolicyAccessGranted()){
            Toast.makeText(context, "DND NOT GRANTED", Toast.LENGTH_LONG).show();
            return;
        };

        if (transition == Geofence.GEOFENCE_TRANSITION_ENTER) {

            am.setRingerMode(AudioManager.RINGER_MODE_VIBRATE);
            sendNotification(context, "🔕 Silent Mode Activated (Home)");

        } else if (transition == Geofence.GEOFENCE_TRANSITION_EXIT) {

            am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
            sendNotification(context, "🔔 Normal Mode Activated (Outside)");
        }
    }

    private void sendNotification(Context context, String msg) {

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (android.os.Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                "geo",
                "Geo Alerts",
                NotificationManager.IMPORTANCE_HIGH
        );

        nm.createNotificationChannel(channel);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, "geo")
                        .setContentTitle("Smart Zone")
                        .setContentText(msg)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert)
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setAutoCancel(true);

        nm.notify(1, builder.build());
    }

    private void createChannel(NotificationManager nm) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            "geo_channel",
                            "Geofence Alerts",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.enableVibration(true);
            nm.createNotificationChannel(channel);
        }
    }
}