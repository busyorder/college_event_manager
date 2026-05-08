package com.busyorder.collegeeventmanager;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ViewFeedbackActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView txtNoFeedback;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private String eventId;
    private String userId;

    private List<FeedbackModel> feedbackList;
    private FeedbackAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_feedback);

        recyclerView = findViewById(R.id.recycler_feedback);
        txtNoFeedback = findViewById(R.id.txt_no_feedback);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        eventId = getIntent().getStringExtra("eventId");
        userId = getIntent().getStringExtra("userId");

        if (eventId == null || userId == null) {
            Toast.makeText(this, "Invalid Event Data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        feedbackList = new ArrayList<>();

        adapter = new FeedbackAdapter(feedbackList, (feedbackId, position) -> {

            db.collection("users")
                    .document(userId)
                    .collection("events")
                    .document(eventId)
                    .collection("feedback")
                    .document(feedbackId)
                    .delete()
                    .addOnSuccessListener(v -> {

                        feedbackList.remove(position);
                        adapter.notifyItemRemoved(position);

                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();

                        if (feedbackList.isEmpty()) {
                            recyclerView.setVisibility(View.GONE);
                            txtNoFeedback.setVisibility(View.VISIBLE);
                        }

                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show()
                    );
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadFeedback();
    }

    private void loadFeedback() {

        db.collection("users")
                .document(userId)
                .collection("events")
                .document(eventId)
                .collection("feedback")
                .orderBy("timestamp")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    feedbackList.clear();

                    if (!queryDocumentSnapshots.isEmpty()) {

                        for (DocumentSnapshot doc : queryDocumentSnapshots) {
                            FeedbackModel model = doc.toObject(FeedbackModel.class);
                            if (model != null) {
                                model.setId(doc.getId());
                                feedbackList.add(model);
                            }
                        }

                        recyclerView.setVisibility(View.VISIBLE);
                        txtNoFeedback.setVisibility(View.GONE);

                    } else {
                        recyclerView.setVisibility(View.GONE);
                        txtNoFeedback.setVisibility(View.VISIBLE);
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }
}
