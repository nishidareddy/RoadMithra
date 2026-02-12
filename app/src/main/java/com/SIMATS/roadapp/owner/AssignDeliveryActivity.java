package com.SIMATS.roadapp.owner;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class AssignDeliveryActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);
        ((android.widget.TextView) findViewById(R.id.tvTitle)).setText("Assign Delivery");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
}
