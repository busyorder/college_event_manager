package com.busyorder.collegeeventmanager;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AlarmPopupActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_popup);

        TextView titleTv = findViewById(R.id.tvTitle);
        TextView msgTv   = findViewById(R.id.tvMessage);
        Button stopBtn   = findViewById(R.id.btnStop);

        String title = getIntent().getStringExtra("title");
        String msg   = getIntent().getStringExtra("message");

        titleTv.setText(title);
        msgTv.setText(msg);

        // ⏹️ STOP ALARM
        stopBtn.setOnClickListener(v -> {
            NotificationReceiver.stopAlarm();
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        NotificationReceiver.stopAlarm();
    }
}
