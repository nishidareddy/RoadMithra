package com.SIMATS.roadapp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.customer.CustomerDashboardActivity;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class OtpVerifyActivity extends AppCompatActivity {
    private EditText etOtp, etName;
    private Button btnVerify;
    private ProgressBar progressBar;
    private String phone;
    private int expectedOtp;
    private boolean isNew;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verify);

        phone = getIntent().getStringExtra("phone");
        expectedOtp = getIntent().getIntExtra("otp", 0);
        isNew = getIntent().getBooleanExtra("is_new", false);

        etOtp = findViewById(R.id.etOtp);
        etName = findViewById(R.id.etName);
        btnVerify = findViewById(R.id.btnVerify);
        progressBar = findViewById(R.id.progressBar);

        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        tvSubtitle.setText("Enter the code sent to " + phone);

        if (isNew) {
            etName.setVisibility(View.VISIBLE);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Show OTP in toast for development
        Toast.makeText(this, "OTP: " + expectedOtp, Toast.LENGTH_LONG).show();

        btnVerify.setOnClickListener(v -> {
            String otp = etOtp.getText().toString().trim();
            if (otp.length() != 4) {
                etOtp.setError("Enter 4 digit OTP");
                return;
            }
            if (Integer.parseInt(otp) != expectedOtp) {
                etOtp.setError("Invalid OTP");
                return;
            }
            if (isNew && etName.getText().toString().trim().isEmpty()) {
                etName.setError("Enter your name");
                return;
            }
            verifyAndLogin();
        });

        findViewById(R.id.tvResend).setOnClickListener(v ->
                Toast.makeText(this, "OTP resent: " + expectedOtp, Toast.LENGTH_SHORT).show());
    }

    private void verifyAndLogin() {
        progressBar.setVisibility(View.VISIBLE);
        btnVerify.setEnabled(false);

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.VERIFY_OTP,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject customer = json.getJSONObject("data").getJSONObject("customer");
                            SessionManager session = new SessionManager(this);
                            session.saveCustomerSession(
                                    customer.getInt("id"),
                                    customer.getString("name"),
                                    customer.getString("phone"),
                                    customer.optString("email", "")
                            );
                            Intent intent = new Intent(this, CustomerDashboardActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                            btnVerify.setEnabled(true);
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        btnVerify.setEnabled(true);
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    btnVerify.setEnabled(true);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", phone);
                params.put("is_new", isNew ? "true" : "false");
                if (isNew) {
                    params.put("name", etName.getText().toString().trim());
                }
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
