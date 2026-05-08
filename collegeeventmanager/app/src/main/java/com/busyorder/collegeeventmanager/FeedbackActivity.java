package com.busyorder.collegeeventmanager;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class FeedbackActivity extends AppCompatActivity {

    private Button btnSubmit;
    private Spinner spinnerYear;
    private EditText etStudentName, etDepartment, etFeedback;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String eventId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);

        etFeedback = findViewById(R.id.et_feedback);
        btnSubmit = findViewById(R.id.btn_submit_feedback);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        spinnerYear = findViewById(R.id.spinner_year);
        etStudentName = findViewById(R.id.et_student_name);
        etDepartment = findViewById(R.id.et_department);
        etFeedback = findViewById(R.id.et_feedback);
        spinnerYear = findViewById(R.id.spinner_year);



        eventId = getIntent().getStringExtra("eventId");
        if (eventId == null || auth.getCurrentUser() == null) finish();

        btnSubmit.setOnClickListener(v -> submitFeedback());
    }

    private void submitFeedback() {

        String name = etStudentName.getText().toString().trim();
        String department = etDepartment.getText().toString().trim();
        String year = spinnerYear.getSelectedItem().toString();
        String feedbackText = etFeedback.getText().toString().trim();

        if (name.isEmpty() || department.isEmpty() || feedbackText.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (year.equals("Select Year")) {
            Toast.makeText(this, "Please select year", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("studentName", name);
        data.put("department", department);
        data.put("year", year);
        data.put("feedback", feedbackText);
        data.put("timestamp", System.currentTimeMillis());

        db.collection("users")
                .document(auth.getCurrentUser().getUid())
                .collection("events")
                .document(eventId)
                .collection("feedback")
                .add(data)
                .addOnSuccessListener(r -> {
                    Toast.makeText(this, "Feedback saved", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

}
