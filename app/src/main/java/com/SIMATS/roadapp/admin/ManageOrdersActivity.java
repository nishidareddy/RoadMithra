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

public class ManageOrdersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private OrderAdapter adapter;
    private List<JSONObject> orderList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("Spare Parts Orders");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderAdapter();
        recyclerView.setAdapter(adapter);

        loadOrders();
    }

    private void loadOrders() {
        String url = AppConfig.ADMIN_API + "?action=get_spare_orders";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("orders");
                            orderList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                orderList.add(array.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_order, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject order = orderList.get(position);
                holder.tvOrderId.setText("Order #" + order.getString("id"));
                holder.tvCustomerName.setText(order.getString("customer_name"));
                holder.tvShopName.setText(order.getString("shop_name"));
                holder.tvAmount.setText("₹" + order.getString("total_amount"));
                
                String status = order.getString("status").toUpperCase();
                holder.tvStatus.setText(status);
                if (status.equals("DELIVERED")) {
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
            return orderList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvOrderId, tvStatus, tvCustomerName, tvShopName, tvAmount;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvOrderId = itemView.findViewById(R.id.tvOrderId);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                tvCustomerName = itemView.findViewById(R.id.tvCustomerName);
                tvShopName = itemView.findViewById(R.id.tvShopName);
                tvAmount = itemView.findViewById(R.id.tvAmount);
            }
        }
    }
}
