package com.busyorder.collegeeventmanager;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.provider.Settings;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EventAdapter adapter;
    private ArrayList<Event> eventList;

    private DBHelper db;
    private FirebaseAuth auth;
    private FirebaseFirestore fireDb;

    private EditText etSearch;
    private Button btnSearch;

    // 🔔 Notification permission launcher
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (!isGranted) {
                    Toast.makeText(this,
                            "Notifications disabled — alerts may not appear.",
                            Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        auth = FirebaseAuth.getInstance();
        fireDb = FirebaseFirestore.getInstance();
        db = new DBHelper(this);

        // =========================
        // 🔔 FCM TOKEN + TOPIC
        // =========================
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> {

                    if (auth.getCurrentUser() == null) return;

                    String uid = auth.getCurrentUser().getUid();

                    fireDb.collection("users")
                            .document(uid)
                            .collection("tokens")
                            .document(token)
                            .set(new HashMap<>());
                });

        FirebaseMessaging.getInstance().subscribeToTopic("events");

        // =========================
        // 🔔 Permissions
        // =========================
        requestNotificationPermissionProperly();
        requestExactAlarmPermission();


        // =========================
        // Toolbar
        // =========================
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        // =========================
        // UI
        // =========================
        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);

        recyclerView = findViewById(R.id.recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        eventList = new ArrayList<>();
        adapter = new EventAdapter(this, eventList);
        recyclerView.setAdapter(adapter);

        // =========================
        // 🔄 REALTIME EVENTS (FROM USER PATH)
        // =========================
        listenForEventsRealtime();

        // =========================
        // ➕ Add Event
        // =========================
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);
        fabAdd.setOnClickListener(v ->
                startActivity(new Intent(this, AddEventActivity.class))
        );

        // =========================
        // 🔍 Search (local cache)
        // =========================
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.updateList(db.searchEvents(s.toString()));
            }
        });

        btnSearch.setOnClickListener(v -> {
            String key = etSearch.getText().toString().trim();
            if (key.isEmpty()) {
                Toast.makeText(this, "Enter event name or date", Toast.LENGTH_SHORT).show();
                return;
            }

            ArrayList<Event> result = db.searchEvents(key);
            adapter.updateList(result);

            if (result.isEmpty()) {
                Toast.makeText(this, "No events found", Toast.LENGTH_SHORT).show();
            }
        });

        // =========================
        // 📅 Date picker icon
        // =========================
        etSearch.setOnTouchListener((v, event) -> {

            if (event.getAction() == MotionEvent.ACTION_UP) {

                Drawable rightDrawable = etSearch.getCompoundDrawables()[2];

                if (rightDrawable != null &&
                        event.getRawX() >=
                                (etSearch.getRight()
                                        - rightDrawable.getBounds().width()
                                        - 20)) {

                    openDatePicker();
                    return true;
                }
            }
            return false;
        });
    }

    // -------------------------------------------------------------------------
    // 📅 DATE PICKER
    // -------------------------------------------------------------------------
    private void openDatePicker() {

        Calendar cal = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, y, m, d) -> {

                    String dateText = d + "/" + (m + 1) + "/" + y;
                    etSearch.setText(dateText);

                    Calendar start = Calendar.getInstance();
                    start.set(y, m, d, 0, 0, 0);

                    Calendar end = Calendar.getInstance();
                    end.set(y, m, d, 23, 59, 59);

                    ArrayList<Event> result =
                            db.searchEventsByDate(
                                    start.getTimeInMillis(),
                                    end.getTimeInMillis());

                    adapter.updateList(result);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );

        dialog.show();
    }

    // -------------------------------------------------------------------------
    // 🔥 REALTIME LISTENER — READ FROM /users/{uid}/events
    // -------------------------------------------------------------------------
    private void listenForEventsRealtime() {

        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        fireDb.collection("users")
                .document(uid)
                .collection("events")   // ✅ CORRECT PATH
                .orderBy("dateTimeMillis", Query.Direction.ASCENDING)
                .addSnapshotListener((snap, e) -> {

                    if (e != null) {
                        Log.e("FIRESTORE", "Listen failed", e);
                        return;
                    }

                    if (snap == null) return;

                    ArrayList<Event> list = new ArrayList<>();

                    for (DocumentSnapshot d : snap.getDocuments()) {

                        Event ev = new Event();
                        ev.setId(d.getId());
                        ev.setName(d.getString("name"));
                        ev.setDescription(d.getString("description"));
                        ev.setLocation(d.getString("location"));

                        Long t = d.getLong("dateTimeMillis");
                        if (t != null) ev.setDateTimeMillis(t);

                        ev.setImageUrl(d.getString("imageUrl"));
                        ev.setFinished(Boolean.TRUE.equals(d.getBoolean("finished")));

                        list.add(ev);
                        // 🔔 IMPORTANT — schedule alarm on THIS device
                        scheduleAlarmForThisDevice(ev);
                    }

                    // 🔄 UI refresh on ALL DEVICES
                    adapter.updateList(list);

                    // 💾 cache locally
                    syncToLocalDB(list);

                    Log.d("SYNC", "Events synced: " + list.size());
                });
    }

    // -------------------------------------------------------------------------
    // 💾 CACHE TO SQLITE
    // -------------------------------------------------------------------------
    private void syncToLocalDB(ArrayList<Event> list) {

        db.clearAllEvents();
        for (Event e : list) {
            db.addEvent(e);
        }
    }

    // -------------------------------------------------------------------------
    // AUTH CHECK
    // -------------------------------------------------------------------------
    @Override
    protected void onStart() {
        super.onStart();

        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }
    }

    // -------------------------------------------------------------------------
    // MENU
    // -------------------------------------------------------------------------
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        if (item.getItemId() == R.id.action_logout) {
            logout();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    // -------------------------------------------------------------------------
    // LOGOUT
    // -------------------------------------------------------------------------
    private void logout() {
        auth.signOut();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    // ===============================
    // 🔔 Notification permission (Android 13+)
    // ===============================
    private void requestNotificationPermissionProperly() {

        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void scheduleAlarmForThisDevice(Event ev) {
        long eventTime = ev.getDateTimeMillis();
        if (eventTime <= System.currentTimeMillis())
            return;
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        // =========================
        // 🔔 EVENT START ALARM
        // =========================
        setAlarm(alarmManager,
                ev.getId().hashCode(),
                eventTime,
                "🚀 Event Started",
                ev.getName() + " is starting now!");
        // =========================
        // 🔔 5 MIN BEFORE ALARM
        // =========================
        long fiveMinBefore = eventTime - 5 * 60 * 1000;
        if (fiveMinBefore > System.currentTimeMillis())
        {
            setAlarm(alarmManager,
                    (ev.getId() + "_5").hashCode(),
                    fiveMinBefore,
                    "⏰ Event in 5 minutes",
                    ev.getName() + " will start soon");
        }
    }
    private void setAlarm(AlarmManager am, int reqCode,
                          long time, String title, String msg) {

        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("title", title);
        intent.putExtra("message", msg);

        PendingIntent pi = PendingIntent.getBroadcast(
                this,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        am.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                time,
                pi
        );
    }

    // ===============================
    // ⏰ Exact alarm permission
    // ===============================
    private void requestExactAlarmPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            AlarmManager am =
                    (AlarmManager) getSystemService(Context.ALARM_SERVICE);

            if (am != null && !am.canScheduleExactAlarms()) {
                try {
                    startActivity(
                            new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
                } catch (Exception ignored) {}
            }
        }
    }
}
