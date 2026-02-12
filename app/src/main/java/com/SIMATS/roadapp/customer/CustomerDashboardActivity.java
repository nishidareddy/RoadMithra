package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.RoleSelectionActivity;
import com.SIMATS.roadapp.SessionManager;

public class CustomerDashboardActivity extends AppCompatActivity {
    private SessionManager session;
    private LocationHelper locationHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_dashboard);

        session = new SessionManager(this);
        locationHelper = new LocationHelper(this);

        // Greeting
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        tvGreeting.setText("Hello, " + session.getUserName() + " \uD83D\uDC4B");

        // Get location
        TextView tvLocation = findViewById(R.id.tvLocation);
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double latitude, double longitude, String address) {
                    tvLocation.setText(address);
                }

                @Override
                public void onLocationError(String error) {
                    tvLocation.setText("Location unavailable");
                }
            });
        } else {
            locationHelper.requestPermission(this);
        }

        // Emergency button
        findViewById(R.id.btnEmergency).setOnClickListener(v -> {
            Intent intent = new Intent(this, NearbyShopsActivity.class);
            intent.putExtra("shop_type", "mechanic");
            intent.putExtra("is_emergency", true);
            startActivity(intent);
        });

        // Service cards
        findViewById(R.id.cardMechanic).setOnClickListener(v -> {
            Intent intent = new Intent(this, NearbyShopsActivity.class);
            intent.putExtra("shop_type", "mechanic");
            startActivity(intent);
        });

        findViewById(R.id.cardSpares).setOnClickListener(v -> {
            Intent intent = new Intent(this, NearbyShopsActivity.class);
            intent.putExtra("shop_type", "spare_parts");
            startActivity(intent);
        });

        // Common problems
        findViewById(R.id.btnPuncture).setOnClickListener(v -> openCommonProblem("puncture"));
        findViewById(R.id.btnPetrol).setOnClickListener(v -> openCommonProblem("petrol"));
        findViewById(R.id.btnBattery).setOnClickListener(v -> openCommonProblem("battery"));
        findViewById(R.id.btnTowing).setOnClickListener(v -> openCommonProblem("towing"));

        // View all bookings
        findViewById(R.id.tvViewAll).setOnClickListener(v ->
                startActivity(new Intent(this, OrderHistoryActivity.class)));

        // Profile
        findViewById(R.id.btnProfile).setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Profile")
                    .setMessage("Name: " + session.getUserName() + "\nPhone: " + session.getUserPhone())
                    .setPositiveButton("OK", null)
                    .setNegativeButton("Logout", (d, w) -> {
                        session.logout();
                        Intent intent = new Intent(this, RoleSelectionActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .show();
        });
    }

    private void openCommonProblem(String type) {
        if ("towing".equals(type)) {
            Intent intent = new Intent(this, NearbyShopsActivity.class);
            intent.putExtra("shop_type", "towing");
            startActivity(intent);
        } else {
            Intent intent = new Intent(this, CommonProblemActivity.class);
            intent.putExtra("problem_type", type);
            startActivity(intent);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                recreate();
            }
        }
    }
}
