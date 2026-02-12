package com.SIMATS.roadapp.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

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

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("Service Bookings");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookingAdapter();
        recyclerView.setAdapter(adapter);

        loadBookings();
    }

    private void loadBookings() {
        String url = AppConfig.ADMIN_API + "?action=get_service_bookings";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("bookings");
                            bookingList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                bookingList.add(array.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_booking, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject booking = bookingList.get(position);
                holder.tvBookingId.setText("Booking #" + booking.getString("id"));
                holder.tvServiceName.setText(booking.getString("service_name"));
                holder.tvCustomerName.setText(booking.getString("customer_name"));
                holder.tvShopName.setText(booking.getString("shop_name"));
                holder.tvTime.setText(booking.getString("booked_at"));
                
                String status = booking.getString("status").toUpperCase();
                holder.tvStatus.setText(status);
                if (status.equals("COMPLETED")) {
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorGreen));
                } else if (status.equals("CANCELLED")) {
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorRed));
                } else {
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorOrange));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() {
            return bookingList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvBookingId, tvStatus, tvServiceName, tvCustomerName, tvShopName, tvTime;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvBookingId = itemView.findViewById(R.id.tvBookingId);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                tvServiceName = itemView.findViewById(R.id.tvServiceName);
                tvCustomerName = itemView.findViewById(R.id.tvCustomerName);
                tvShopName = itemView.findViewById(R.id.tvShopName);
                tvTime = itemView.findViewById(R.id.tvTime);
            }
        }
    }
}
