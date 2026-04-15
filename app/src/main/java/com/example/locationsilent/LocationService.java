package com.example.locationsilent;

import android.Manifest;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.media.AudioManager;
import android.os.IBinder;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.*;

public class LocationService extends Service {

    FusedLocationProviderClient client;

    @Override
    public void onCreate() {
        super.onCreate();

        client = LocationServices.getFusedLocationProviderClient(this);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return;
        }
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        check(location);
                    }
                });
    }

    private void check(Location current) {

        SharedPreferences sp = getSharedPreferences("LOC", MODE_PRIVATE);

        float homeLat = sp.getFloat("home_lat", 0);
        float homeLng = sp.getFloat("home_lng", 0);

        float[] dist = new float[1];

        Location.distanceBetween(
                current.getLatitude(),
                current.getLongitude(),
                homeLat,
                homeLng,
                dist
        );

        if (dist[0] < 200) {
            setVibrate();
        } else {
            setNormal();
        }
    }

    private void setVibrate() {

        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (nm.isNotificationPolicyAccessGranted()) {

            AudioManager am =
                    (AudioManager) getSystemService(Context.AUDIO_SERVICE);

            am.setRingerMode(AudioManager.RINGER_MODE_VIBRATE);

            Toast.makeText(getApplicationContext(),
                    "HOME DETECTED → VIBRATE",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void setNormal() {

        AudioManager am =
                (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
    }

    @Nullable
    @Override
    public IBinder onBind(android.content.Intent intent) {
        return null;
    }
}