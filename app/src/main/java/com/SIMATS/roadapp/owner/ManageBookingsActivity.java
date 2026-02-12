package com.SIMATS.roadapp.owner;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ManageBookingsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private BookingAdapter adapter;
    private List<JSONObject> bookingList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        ((TextView) findViewById(R.id.tvTitle)).setText("Service Bookings");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookingAdapter();
        recyclerView.setAdapter(adapter);

        loadBookings();
    }

    private void loadBookings() {
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        String url = AppConfig.OWNER_API + "?action=get_shop_bookings&shop_id=" + session.getShopId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("bookings");
                            bookingList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                bookingList.add(array.getJSONObject(i));
                            }

                            if (bookingList.isEmpty()) {
                                findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
                            } else {
                                findViewById(R.id.tvEmpty).setVisibility(View.GONE);
                                adapter.notifyDataSetChanged();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_owner_booking, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject booking = bookingList.get(position);
                h.tvId.setText("Booking #" + booking.getString("id"));
                h.tvService.setText("Service: " + booking.getString("service_name"));
                h.tvCustomer.setText("Customer: " + booking.getString("customer_name"));
                h.tvTime.setText("For: " + booking.getString("booked_at"));
                
                String status = booking.getString("status").toUpperCase();
                h.tvStatus.setText(status);
                h.tvStatus.setTextColor(getStatusColor(status));

                if ("PENDING".equals(status)) {
                    h.btnAssign.setVisibility(View.VISIBLE);
                    h.btnAssign.setOnClickListener(v -> {
                        Intent intent = new Intent(ManageBookingsActivity.this, AssignDeliveryActivity.class); // Reusing for assigning worker
                        try {
                            intent.putExtra("booking_id", booking.getInt("id"));
                            startActivity(intent);
                        } catch (Exception e) {}
                    });
                } else {
                    h.btnAssign.setVisibility(View.GONE);
                }
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return bookingList.size(); }

        private int getStatusColor(String status) {
            switch (status) {
                case "COMPLETED": return getResources().getColor(R.color.colorGreen);
                case "CANCELLED": return getResources().getColor(R.color.colorRed);
                case "ASSIGNED": return getResources().getColor(R.color.colorBlue);
                default: return getResources().getColor(R.color.colorOrange);
            }
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvId, tvStatus, tvService, tvCustomer, tvTime;
            Button btnAssign;
            VH(View v) {
                super(v);
                tvId = v.findViewById(R.id.tvBookingId);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvService = v.findViewById(R.id.tvServiceName);
                tvCustomer = v.findViewById(R.id.tvCustomerName);
                tvTime = v.findViewById(R.id.tvTime);
                btnAssign = v.findViewById(R.id.btnAssign);
            }
        }
    }
}
