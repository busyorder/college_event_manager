package com.busyorder.collegeeventmanager;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class EventHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EventAdapter adapter;
    private ArrayList<Event> eventList;
    private DBHelper db;

    private EditText etSearch;
    private Button btnSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_history);

        db = new DBHelper(this);

        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);
        recyclerView = findViewById(R.id.recyclerHistory);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadAllEvents();

        // 🔍 Live typing filter (local filter only)
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

                String query = s.toString().trim();

                if (query.isEmpty()) {
                    loadAllEvents();   // reset list
                } else {
                    adapter.filter(query);
                }
            }

            @Override public void afterTextChanged(Editable s) {}
        });

        // 🔎 Button search (DB search)
        btnSearch.setOnClickListener(v -> {

            String key = etSearch.getText().toString().trim();

            if (key.isEmpty()) {
                Toast.makeText(this,
                        "Enter event name",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            ArrayList<Event> result = db.searchEvents(key);

            adapter.updateList(result);

            if (result.isEmpty()) {
                Toast.makeText(this,
                        "No events found",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    // 🔁 Refresh when returning to screen
    @Override
    protected void onResume() {
        super.onResume();
        loadAllEvents();
    }

    private void loadAllEvents() {

        eventList = new ArrayList<>(db.getAllEvents());

        if (adapter == null) {
            adapter = new EventAdapter(this, eventList);
            recyclerView.setAdapter(adapter);
        } else {
            adapter.updateList(eventList);
        }
    }
}
