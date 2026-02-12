package com.SIMATS.roadapp.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.RoleSelectionActivity;
import com.SIMATS.roadapp.SessionManager;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONObject;

public class AdminDashboardActivity extends AppCompatActivity {
    private TextView tvOwners, tvPending, tvCustomers, tvOrders, tvBookings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        SessionManager session = new SessionManager(this);
        ((TextView) findViewById(R.id.tvAdminName)).setText("Admin: " + session.getUserName());

        tvOwners = findViewById(R.id.tvOwners);
        tvPending = findViewById(R.id.tvPending);
        tvCustomers = findViewById(R.id.tvCustomers);
        tvOrders = findViewById(R.id.tvOrders);
        tvBookings = findViewById(R.id.tvBookings);

        findViewById(R.id.cardOwners).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageOwnersActivity.class);
            intent.putExtra("filter", "all");
            startActivity(intent);
        });

        findViewById(R.id.cardPending).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageOwnersActivity.class);
            intent.putExtra("filter", "pending");
            startActivity(intent);
        });

        findViewById(R.id.cardCustomers).setOnClickListener(v ->
                startActivity(new Intent(this, ManageCustomersActivity.class)));

        findViewById(R.id.cardOrders).setOnClickListener(v ->
                startActivity(new Intent(this, ManageOrdersActivity.class)));

        findViewById(R.id.cardBookings).setOnClickListener(v ->
                startActivity(new Intent(this, ManageBookingsActivity.class)));

        findViewById(R.id.cardManageOwners).setOnClickListener(v ->
                startActivity(new Intent(this, ManageOwnersActivity.class)));

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            session.logout();
            Intent intent = new Intent(this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        loadStats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        String url = AppConfig.ADMIN_API + "?action=get_stats";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            tvOwners.setText(String.valueOf(data.getInt("total_owners")));
                            tvPending.setText(String.valueOf(data.getInt("pending_approvals")));
                            tvCustomers.setText(String.valueOf(data.getInt("total_customers")));
                            tvOrders.setText(String.valueOf(data.getInt("total_orders")));
                            tvBookings.setText(String.valueOf(data.getInt("total_bookings")));
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "JSON Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Toast.makeText(this, "Network Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                });
        com.SIMATS.roadapp.network.VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
