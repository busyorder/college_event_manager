package com.busyorder.collegeeventmanager;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class NotificationPopupActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_popup);

        TextView titleTv = findViewById(R.id.popup_title);
        TextView msgTv = findViewById(R.id.popup_message);
        Button dismiss = findViewById(R.id.popup_dismiss);

        String title = getIntent().getStringExtra("title");
        String message = getIntent().getStringExtra("message");

        titleTv.setText(title != null ? title : "Event Reminder");
        msgTv.setText(message != null ? message : "");

        dismiss.setOnClickListener(v -> finish());
    }
}
