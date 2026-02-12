package com.SIMATS.roadapp.owner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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

public class OwnerDashboardActivity extends AppCompatActivity {
    private SessionManager session;
    private TextView tvOrdersCount, tvBookingsCount, tvProductsCount, tvWorkersCount, tvRevenue;
    private Switch switchShop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_dashboard);

        session = new SessionManager(this);

        ((TextView) findViewById(R.id.tvShopName)).setText(session.getShopName());
        ((TextView) findViewById(R.id.tvOwnerName)).setText(session.getUserName());

        tvOrdersCount = findViewById(R.id.tvOrdersCount);
        tvBookingsCount = findViewById(R.id.tvBookingsCount);
        tvProductsCount = findViewById(R.id.tvProductsCount);
        tvWorkersCount = findViewById(R.id.tvWorkersCount);
        tvRevenue = findViewById(R.id.tvRevenue);
        switchShop = findViewById(R.id.switchShop);

        switchShop.setChecked(session.isShopOpen());
        switchShop.setOnCheckedChangeListener((btn, isChecked) -> toggleShop(isChecked));

        findViewById(R.id.cardBookings).setOnClickListener(v ->
                startActivity(new Intent(this, ManageBookingsActivity.class)));
        findViewById(R.id.cardOrders).setOnClickListener(v ->
                startActivity(new Intent(this, OrdersListActivity.class)));
        findViewById(R.id.cardProducts).setOnClickListener(v ->
                startActivity(new Intent(this, AllProductsActivity.class)));
        findViewById(R.id.cardWorkers).setOnClickListener(v ->
                startActivity(new Intent(this, DeliveryStaffActivity.class)));
        findViewById(R.id.cardServices).setOnClickListener(v ->
                startActivity(new Intent(this, ManageServicesActivity.class)));

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            session.logout();
            Intent intent = new Intent(this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        loadDashboard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
    }

    private void loadDashboard() {
        String url = AppConfig.OWNER_API + "?action=get_dashboard&shop_id=" + session.getShopId();
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            tvOrdersCount.setText(String.valueOf(data.getInt("today_orders")));
                            tvBookingsCount.setText(String.valueOf(data.getInt("today_bookings")));
                            tvProductsCount.setText(String.valueOf(data.getInt("total_products")));
                            tvWorkersCount.setText(data.getInt("available_workers") + "/" + data.getInt("total_workers"));
                            tvRevenue.setText("₹" + data.getDouble("today_revenue"));
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                },
                error -> {});
        Volley.newRequestQueue(this).add(request);
    }

    private void toggleShop(boolean isOpen) {
        session.setShopOpen(isOpen);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_API,
                response -> {},
                error -> {}) {
            @Override
            protected java.util.Map<String, String> getParams() {
                java.util.Map<String, String> params = new java.util.HashMap<>();
                params.put("action", "toggle_shop");
                params.put("shop_id", String.valueOf(session.getShopId()));
                params.put("is_open", isOpen ? "1" : "0");
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }
}
