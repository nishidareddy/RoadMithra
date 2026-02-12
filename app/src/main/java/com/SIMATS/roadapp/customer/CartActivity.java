package com.SIMATS.roadapp.customer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class CartActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private PartAdapter adapter;
    private List<JSONObject> partList = new ArrayList<>();
    private int shopId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        shopId = getIntent().getIntExtra("shop_id", 0);
        String shopName = getIntent().getStringExtra("shop_name");
        
        ((TextView) findViewById(R.id.tvTitle)).setText(shopName != null ? shopName : "Spare Parts");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PartAdapter();
        recyclerView.setAdapter(adapter);

        loadParts();
    }

    private void loadParts() {
        String url = AppConfig.GET_PARTS + "?shop_id=" + shopId;
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("parts");
                            partList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                partList.add(array.getJSONObject(i));
                            }

                            if (partList.isEmpty()) {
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

    class PartAdapter extends RecyclerView.Adapter<PartAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_part, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject part = partList.get(position);
                h.tvName.setText(part.getString("name"));
                h.tvCategory.setText(part.getString("category"));
                h.tvPrice.setText("₹" + part.getString("price"));
                
                h.btnAdd.setOnClickListener(v -> {
                    Toast.makeText(CartActivity.this, "Feature coming soon: Checkout implementation needed", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return partList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvPrice;
            Button btnAdd;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvPartName);
                tvCategory = v.findViewById(R.id.tvCategory);
                tvPrice = v.findViewById(R.id.tvPrice);
                btnAdd = v.findViewById(R.id.btnAdd);
            }
        }
    }
}

