package com.busyorder.collegeeventmanager;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.*;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class AddEventActivity extends AppCompatActivity {

    private EditText nameEt, descEt, locationEt;
    private TextView dateTv, timeTv;
    private ImageView imgPreview;
    private Button saveBtn, pickFileBtn;

    private long chosenMillis = -1;
    private Uri pickedUri;

    private FirebaseAuth auth;
    private FirebaseFirestore fireDb;
    private StorageReference storageRef;

    private final ActivityResultLauncher<String> requestStoragePermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) openFilePicker();
                else Toast.makeText(this, "Permission denied.", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<String[]> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    pickedUri = uri;
                    Glide.with(this).load(uri).into(imgPreview);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);

        nameEt = findViewById(R.id.input_name);
        descEt = findViewById(R.id.input_desc);
        locationEt = findViewById(R.id.input_location);
        dateTv = findViewById(R.id.tv_date);
        timeTv = findViewById(R.id.tv_time);
        imgPreview = findViewById(R.id.img_preview);
        pickFileBtn = findViewById(R.id.btn_pick_file);
        saveBtn = findViewById(R.id.btn_save);

        auth = FirebaseAuth.getInstance();
        fireDb = FirebaseFirestore.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference("event_images");

        dateTv.setOnClickListener(v -> pickDate());
        timeTv.setOnClickListener(v -> pickTime());
        pickFileBtn.setOnClickListener(v -> checkAndOpenFilePicker());
        saveBtn.setOnClickListener(v -> saveEvent());
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar sel = Calendar.getInstance();
            sel.set(year, month, day);
            chosenMillis = sel.getTimeInMillis();
            dateTv.setText(android.text.format.DateFormat.format("dd MMM yyyy", sel));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pickTime() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (view, hour, min) -> {
            Calendar sel = Calendar.getInstance();
            if (chosenMillis > 0) sel.setTimeInMillis(chosenMillis);
            sel.set(Calendar.HOUR_OF_DAY, hour);
            sel.set(Calendar.MINUTE, min);
            sel.set(Calendar.SECOND, 0);
            chosenMillis = sel.getTimeInMillis();
            timeTv.setText(android.text.format.DateFormat.format("HH:mm", sel));
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void checkAndOpenFilePicker() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.READ_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {

            requestStoragePermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
            return;
        }
        openFilePicker();
    }

    private void openFilePicker() {
        filePickerLauncher.launch(new String[]{"image/*"});
    }

    private void saveEvent() {

        String name = nameEt.getText().toString().trim();
        String desc = descEt.getText().toString().trim();
        String location = locationEt.getText().toString().trim();

        if (name.isEmpty()) {
            nameEt.setError("Enter event name");
            return;
        }

        if (chosenMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, "Please select a future time.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        if (pickedUri != null) {
            uploadImageAndSaveEvent(uid, name, desc, location);
        } else {
            saveEventToFirestore(uid, name, desc, location, "", chosenMillis);
        }
    }

    private void uploadImageAndSaveEvent(String uid, String name,
                                         String desc, String location) {

        String fileName = System.currentTimeMillis() + ".jpg";
        StorageReference imgRef = storageRef.child(fileName);

        imgRef.putFile(pickedUri)
                .addOnSuccessListener(t ->
                        imgRef.getDownloadUrl().addOnSuccessListener(url ->
                                saveEventToFirestore(uid, name, desc, location,
                                        url.toString(), chosenMillis)
                        )
                )
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Image upload failed", Toast.LENGTH_LONG).show()
                );
    }

    // =================== FIXED SAVE PATH ===================
    private void saveEventToFirestore(String uid, String name,
                                      String desc, String location,
                                      String imageUrl, long time) {

        Map<String, Object> map = new HashMap<>();
        map.put("userId", uid);
        map.put("name", name);
        map.put("description", desc);
        map.put("location", location);
        map.put("dateTimeMillis", time);
        map.put("imageUrl", imageUrl);
        map.put("finished", false);
        map.put("createdAt", System.currentTimeMillis());
        map.put("reminder5Sent", false);
        map.put("startSent", false);


        // 🔥 MATCHES RULE: /users/{uid}/events/{eventId}
        fireDb.collection("users")
                .document(uid)
                .collection("events")
                .add(map)
                .addOnSuccessListener(doc -> {
                    Log.d("ADD_EVENT", "Saved with ID: " + doc.getId());
                    scheduleRealAlarms(doc.getId().hashCode(), name, time);
                    Toast.makeText(this, "✅ Event saved successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e("ADD_EVENT", "Save failed", e);
                    Toast.makeText(this,
                            "❌ Failed to save event: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // ------------------ Alarms ------------------
    private void scheduleRealAlarms(long eventId, String eventName, long eventTime) {

        ensureExactAlarmPermission();

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        long now = System.currentTimeMillis();
        long oneDayBefore = eventTime - 24L * 60 * 60 * 1000;
        long tenMinBefore = eventTime - 10L * 60 * 1000;

        if (oneDayBefore > now)
            setExactAlarm(alarmManager, oneDayBefore, eventId + 1,
                    "Event Tomorrow", eventName + " is tomorrow");

        if (tenMinBefore > now)
            setExactAlarm(alarmManager, tenMinBefore, eventId + 2,
                    "Event in 10 Minutes", eventName + " starts soon");

        if (eventTime > now)
            setExactAlarm(alarmManager, eventTime, eventId + 3,
                    "Event Starting Now", eventName + " is starting now!");
    }

    private void setExactAlarm(AlarmManager alarmManager,
                               long triggerTime,
                               long reqCode,
                               String title,
                               String message) {

        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("title", title);
        intent.putExtra("message", message);

        PendingIntent pi = PendingIntent.getBroadcast(
                this,
                (int) reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerTime, pi);
        else
            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP, triggerTime, pi);
    }

    private void ensureExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
            }
        }
    }
}
