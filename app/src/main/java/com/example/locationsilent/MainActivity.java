package com.example.locationsilent;

import android.Manifest;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.*;

public class MainActivity extends AppCompatActivity {

    Button btnHome, btnStatus;
    FusedLocationProviderClient client;
    GeofencingClient geofencingClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnHome = findViewById(R.id.btnHome);
        btnStatus = findViewById(R.id.btnStatus);

        client = LocationServices.getFusedLocationProviderClient(this);
        geofencingClient = LocationServices.getGeofencingClient(this);

        // Location permission
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);

        // Notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
        }

        // DND permission
        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (!nm.isNotificationPolicyAccessGranted()) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        }

        btnStatus.setOnClickListener(v -> checkCurrentZone());
        btnHome.setOnClickListener(v -> createGeofence());
    }

    private void checkCurrentZone() {

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(current -> {

                    if (current == null) return;

                    // Get saved HOME
                    SharedPreferences sp = getSharedPreferences("LOC", MODE_PRIVATE);

                    float homeLat = sp.getFloat("HOME_lat", 0);
                    float homeLng = sp.getFloat("HOME_lng", 0);

                    if (homeLat == 0 && homeLng == 0) {
                        Toast.makeText(this, "Home not set", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    float[] dist = new float[1];

                    android.location.Location.distanceBetween(
                            current.getLatitude(),
                            current.getLongitude(),
                            homeLat,
                            homeLng,
                            dist
                    );

                    if (dist[0] <= 150) {
                        Toast.makeText(this,
                                "📍 INSIDE HOME (" + (int) dist[0] + "m)",
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this,
                                "🚶 OUTSIDE HOME (" + (int) dist[0] + "m away)",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
    private void createGeofence() {

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {

                    SharedPreferences sp = getSharedPreferences("LOC", MODE_PRIVATE);
                    sp.edit()
                            .putFloat("HOME_lat", (float) location.getLatitude())
                            .putFloat("HOME_lng", (float) location.getLongitude())
                            .apply();

                    if (location == null) {
                        Toast.makeText(this, "Turn ON GPS", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Geofence geofence = new Geofence.Builder()
                            .setRequestId("HOME")
                            .setCircularRegion(
                                    location.getLatitude(),
                                    location.getLongitude(),
                                    10
                            )
                            .setTransitionTypes(
                                    Geofence.GEOFENCE_TRANSITION_ENTER |
                                            Geofence.GEOFENCE_TRANSITION_EXIT
                            )
                            .setExpirationDuration(Geofence.NEVER_EXPIRE)
                            .build();

                    GeofencingRequest request = new GeofencingRequest.Builder()
                            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                            .addGeofence(geofence)
                            .build();

                    Intent intent = new Intent(this, GeofenceReceiver.class);

                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            this, 0, intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE
                    );

                    geofencingClient.addGeofences(request, pendingIntent);

                    Toast.makeText(this,
                            "HOME GEOFENCE SET",
                            Toast.LENGTH_SHORT).show();
                });
    }
}