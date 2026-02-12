package com.SIMATS.roadapp.customer;

import android.content.Intent;
import com.SIMATS.roadapp.R;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;

public class TrackingActivity extends AppCompatActivity {
    private TextView tvStatus, tvOrderDetails, tvShopName, tvWorkerName, tvWorkerPhone;
    private View cardWorker;
    private ProgressBar progressBar;
    private int bookingId, orderId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tracking);

        bookingId = getIntent().getIntExtra("booking_id", 0);
        orderId = getIntent().getIntExtra("order_id", 0);

        tvStatus = findViewById(R.id.tvStatus);
        tvOrderDetails = findViewById(R.id.tvOrderDetails);
        tvShopName = findViewById(R.id.tvShopName);
        tvWorkerName = findViewById(R.id.tvWorkerName);
        tvWorkerPhone = findViewById(R.id.tvWorkerPhone);
        cardWorker = findViewById(R.id.cardWorker);
        progressBar = findViewById(R.id.progressBar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        loadStatus();
    }

    private void loadStatus() {
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        String url = AppConfig.GET_ORDERS + "?customer_id=" + session.getUserId();
        progressBar.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            if (bookingId > 0) {
                                findAndDisplay(data.getJSONArray("bookings"), bookingId, true);
                            } else if (orderId > 0) {
                                findAndDisplay(data.getJSONArray("orders"), orderId, false);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void findAndDisplay(JSONArray array, int id, boolean isBooking) throws Exception {
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item.getInt("id") == id) {
                String status = item.getString("status").toUpperCase();
                tvStatus.setText("STATUS: " + status);
                tvStatus.setTextColor(getStatusColor(status));

                if (isBooking) {
                    tvOrderDetails.setText("Service: " + item.getString("service_name"));
                } else {
                    tvOrderDetails.setText("Spare Parts Order");
                }
                tvShopName.setText("Shop: " + item.getString("shop_name"));

                if (!item.isNull("worker_name")) {
                    cardWorker.setVisibility(View.VISIBLE);
                    tvWorkerName.setText(item.getString("worker_name"));
                    String phone = item.getString("worker_phone");
                    tvWorkerPhone.setText("Phone: " + phone);
                    findViewById(R.id.btnCallWorker).setOnClickListener(v -> {
                        Intent intent = new Intent(Intent.ACTION_DIAL);
                        intent.setData(Uri.parse("tel:" + phone));
                        startActivity(intent);
                    });
                }
                break;
            }
        }
    }

    private int getStatusColor(String status) {
        switch (status) {
            case "COMPLETED": case "DELIVERED": return getResources().getColor(R.color.colorGreen);
            case "CANCELLED": return getResources().getColor(R.color.colorRed);
            default: return getResources().getColor(R.color.colorOrange);
        }
    }
}

