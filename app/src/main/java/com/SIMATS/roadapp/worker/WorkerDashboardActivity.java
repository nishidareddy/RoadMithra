package com.SIMATS.roadapp.worker;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.RoleSelectionActivity;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.LocationHelper;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONObject;
import java.util.*;

public class WorkerDashboardActivity extends AppCompatActivity {
    private SessionManager session;
    private LocationHelper locationHelper;
    private TextView tvPending, tvActive, tvCompleted, tvName, tvType;
    private Switch switchOnline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worker_dashboard);

        session = new SessionManager(this);
        locationHelper = new LocationHelper(this);

        tvName = findViewById(R.id.tvWorkerName);
        tvType = findViewById(R.id.tvWorkerType);
        tvPending = findViewById(R.id.tvPending);
        tvActive = findViewById(R.id.tvActive);
        tvCompleted = findViewById(R.id.tvCompleted);
        switchOnline = findViewById(R.id.switchOnline);

        tvName.setText(session.getUserName());
        tvType.setText(session.getShopType().equals("mechanic") ? "Mechanic" : "Delivery Staff");

        switchOnline.setChecked(session.isWorkerAvailable());
        switchOnline.setOnCheckedChangeListener((btn, isChecked) -> toggleAvailability(isChecked));

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            session.logout();
            Intent intent = new Intent(this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        loadDashboard();
        startLocationUpdates();
    }

    private void loadDashboard() {
        String url = AppConfig.WORKER_API + "?action=get_dashboard&worker_id=" + session.getUserId();
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            tvPending.setText(String.valueOf(data.getInt("pending_jobs")));
                            tvActive.setText(String.valueOf(data.getInt("active_jobs")));
                            tvCompleted.setText(String.valueOf(data.getInt("today_completed")));
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }, error -> {});
        Volley.newRequestQueue(this).add(request);
    }

    private void toggleAvailability(boolean available) {
        session.setWorkerAvailable(available);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_API,
                response -> {}, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "toggle_availability");
                params.put("worker_id", String.valueOf(session.getUserId()));
                params.put("is_available", available ? "1" : "0");
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    private void startLocationUpdates() {
        if (locationHelper.hasLocationPermission()) {
            locationHelper.startContinuousUpdates(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String address) {
                    updateLocationOnServer(lat, lng);
                }
                @Override
                public void onLocationError(String error) {}
            }, 30000);
        }
    }

    private void updateLocationOnServer(double lat, double lng) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_API,
                response -> {}, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "update_location");
                params.put("worker_id", String.valueOf(session.getUserId()));
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lng));
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        locationHelper.stopLocationUpdates();
    }
}
