package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.net.Uri;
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
import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

public class NearbyShopsActivity extends AppCompatActivity {
    private RecyclerView rvShops;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private String shopType;
    private double myLat, myLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_shops);

        shopType = getIntent().getStringExtra("shop_type");
        rvShops = findViewById(R.id.rvShops);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        TextView tvTitle = findViewById(R.id.tvTitle);
        if ("mechanic".equals(shopType)) tvTitle.setText("Nearby Mechanics");
        else if ("spare_parts".equals(shopType)) tvTitle.setText("Nearby Spare Parts");
        else if ("towing".equals(shopType)) tvTitle.setText("Nearby Towing Services");
        else tvTitle.setText("Nearby Shops");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        rvShops.setLayoutManager(new LinearLayoutManager(this));

        LocationHelper loc = new LocationHelper(this);
        if (loc.hasLocationPermission()) {
            loc.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String addr) {
                    myLat = lat;
                    myLng = lng;
                    loadShops();
                }
                @Override
                public void onLocationError(String err) {
                    Toast.makeText(NearbyShopsActivity.this, "Location error", Toast.LENGTH_SHORT).show();
                    loadShops();
                }
            });
        } else {
            loc.requestPermission(this);
        }
    }

    private void loadShops() {
        progressBar.setVisibility(View.VISIBLE);
        String url = AppConfig.GET_NEARBY_SHOPS + "?latitude=" + myLat + "&longitude=" + myLng + "&shop_type=" + shopType + "&radius=10";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray shops = json.getJSONObject("data").getJSONArray("shops");
                            if (shops.length() == 0) {
                                tvEmpty.setVisibility(View.VISIBLE);
                            } else {
                                List<JSONObject> list = new ArrayList<>();
                                for (int i = 0; i < shops.length(); i++) list.add(shops.getJSONObject(i));
                                rvShops.setAdapter(new ShopAdapter(list));
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class ShopAdapter extends RecyclerView.Adapter<ShopAdapter.VH> {
        List<JSONObject> shops;
        ShopAdapter(List<JSONObject> shops) { this.shops = shops; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_shop, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            try {
                JSONObject shop = shops.get(pos);
                h.tvName.setText(shop.getString("shop_name"));
                h.tvAddress.setText(shop.optString("address", "No address"));
                double dist = shop.optDouble("distance", 0);
                h.tvDistance.setText(String.format("%.1f km", dist));
                h.tvStatus.setText(shop.getInt("is_open") == 1 ? "Open" : "Closed");
                h.tvStatus.setTextColor(shop.getInt("is_open") == 1 ?
                        getColor(R.color.colorGreen) : getColor(R.color.colorRed));

                h.itemView.setOnClickListener(v -> {
                    try {
                        if ("spare_parts".equals(shopType)) {
                            // Go to parts list for this shop
                            Intent intent = new Intent(NearbyShopsActivity.this, CartActivity.class);
                            intent.putExtra("shop_id", shop.getInt("id"));
                            intent.putExtra("shop_name", shop.getString("shop_name"));
                            startActivity(intent);
                        } else {
                            Intent intent = new Intent(NearbyShopsActivity.this, BookServiceActivity.class);
                            intent.putExtra("shop_id", shop.getInt("id"));
                            intent.putExtra("shop_name", shop.getString("shop_name"));
                            intent.putExtra("shop_type", shopType);
                            intent.putExtra("latitude", myLat);
                            intent.putExtra("longitude", myLng);
                            startActivity(intent);
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                });
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return shops.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvAddress, tvDistance, tvStatus;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvAddress = v.findViewById(R.id.tvAddress);
                tvDistance = v.findViewById(R.id.tvDistance);
                tvStatus = v.findViewById(R.id.tvStatus);
            }
        }
    }
}
