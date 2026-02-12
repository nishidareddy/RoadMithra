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

public class ManageCustomersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private CustomerAdapter adapter;
    private List<JSONObject> customerList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("Registered Customers");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CustomerAdapter();
        recyclerView.setAdapter(adapter);

        loadCustomers();
    }

    private void loadCustomers() {
        String url = AppConfig.ADMIN_API + "?action=get_customers";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("customers");
                            customerList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                customerList.add(array.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_customer, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject customer = customerList.get(position);
                holder.tvName.setText(customer.getString("name"));
                holder.tvPhone.setText(customer.getString("phone"));
                holder.tvJoinedDate.setText("Joined: " + customer.getString("created_at").split(" ")[0]);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() {
            return customerList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvPhone, tvJoinedDate;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvName);
                tvPhone = itemView.findViewById(R.id.tvPhone);
                tvJoinedDate = itemView.findViewById(R.id.tvJoinedDate);
            }
        }
    }
}
