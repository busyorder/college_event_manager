package com.busyorder.collegeeventmanager;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.*;

public class AddReportActivity extends AppCompatActivity {

    private EditText reportNotesEt;
    private LinearLayout pickedFilesContainer;
    private Button pickReportFileBtn, saveReportBtn, btnAddStudent, generateBtn;
    private ProgressBar progressBar;
    private RecyclerView rvStudents;

    private FirebaseAuth auth;
    private FirebaseFirestore fireDb;
    private StorageReference storageRef;

    private String eventId;
    private final List<Uri> pickedUris = new ArrayList<>();
    private final List<Student> students = new ArrayList<>();
    private StudentAdapter studentAdapter;
    private int uploadCount = 0;

    private final ActivityResultLauncher<String[]> filePicker =
            registerForActivityResult(
                    new ActivityResultContracts.OpenMultipleDocuments(),
                    uris -> {
                        if (uris != null && !uris.isEmpty()) {
                            pickedUris.clear();
                            pickedUris.addAll(uris);
                            showPickedPreviews();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_report);

        reportNotesEt = findViewById(R.id.report_notes_et);
        pickedFilesContainer = findViewById(R.id.picked_files_container);
        pickReportFileBtn = findViewById(R.id.btn_pick_report_file);
        saveReportBtn = findViewById(R.id.btn_save_report);
        progressBar = findViewById(R.id.upload_progress);
        rvStudents = findViewById(R.id.rv_students);
        btnAddStudent = findViewById(R.id.btn_add_student);
        generateBtn = findViewById(R.id.btn_generate_certificate);

        auth = FirebaseAuth.getInstance();
        fireDb = FirebaseFirestore.getInstance();

        eventId = getIntent().getStringExtra("eventId");
        if (eventId == null || auth.getCurrentUser() == null) {
            finish();
            return;
        }

        storageRef = FirebaseStorage.getInstance()
                .getReference("event_reports")
                .child(auth.getCurrentUser().getUid())
                .child(eventId);

        setupStudents();

        pickReportFileBtn.setOnClickListener(v -> openFilePicker());
        saveReportBtn.setOnClickListener(v -> saveReport());

        generateBtn.setOnClickListener(v -> {

            List<Student> validStudents = getValidStudents();

            if (validStudents.isEmpty()) {
                Toast.makeText(this,
                        "Add at least one valid student",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(this, CertificateActivity.class);
            intent.putExtra("students", new ArrayList<>(validStudents));
            startActivity(intent);
        });
    }

    // ------------------ STUDENTS ------------------

    private void setupStudents() {
        studentAdapter = new StudentAdapter(students);
        rvStudents.setLayoutManager(new LinearLayoutManager(this));
        rvStudents.setAdapter(studentAdapter);

        btnAddStudent.setOnClickListener(v -> {
            students.add(new Student("", "", "", ""));
            studentAdapter.notifyItemInserted(students.size() - 1);
        });
    }

    // ------------------ FILE PICKER ------------------

    private void openFilePicker() {
        filePicker.launch(new String[]{
                "image/*",
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        });
    }

    private void showPickedPreviews() {

        pickedFilesContainer.removeAllViews();

        for (int i = 0; i < pickedUris.size(); i++) {

            Uri uri = pickedUris.get(i);
            int index = i;

            View view = getLayoutInflater()
                    .inflate(R.layout.item_report_file, pickedFilesContainer, false);

            ImageView preview = view.findViewById(R.id.file_preview);
            TextView fileName = view.findViewById(R.id.file_name);
            ImageButton removeBtn = view.findViewById(R.id.btn_remove);

            fileName.setText(uri.getLastPathSegment());

            String mime = getContentResolver().getType(uri);

            if (mime != null && mime.startsWith("image")) {
                Glide.with(this).load(uri).centerCrop().into(preview);
            } else {
                preview.setImageResource(R.drawable.ic_file);
                preview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            }

            removeBtn.setOnClickListener(v -> {
                pickedUris.remove(index);
                showPickedPreviews();
            });

            pickedFilesContainer.addView(view);
        }
    }

    // ------------------ SAVE REPORT ------------------

    private void saveReport() {

        String notes = reportNotesEt.getText().toString().trim();
        List<Student> validStudents = getValidStudents();

        if (validStudents.isEmpty()) {
            Toast.makeText(this,
                    "Add at least one valid student",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        saveReportBtn.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        if (pickedUris.isEmpty()) {
            saveToFirestore(notes, new ArrayList<>(), validStudents);
        } else {
            uploadFiles(notes, validStudents);
        }
    }

    private void uploadFiles(String notes, List<Student> validStudents) {

        List<String> urls = new ArrayList<>();
        uploadCount = 0;

        for (Uri uri : pickedUris) {

            String fileName = UUID.randomUUID().toString();
            StorageReference ref = storageRef.child(fileName);

            ref.putFile(uri)
                    .addOnSuccessListener(task ->
                            ref.getDownloadUrl().addOnSuccessListener(download -> {
                                urls.add(download.toString());
                                uploadCount++;

                                if (uploadCount == pickedUris.size()) {
                                    saveToFirestore(notes, urls, validStudents);
                                }
                            }))
                    .addOnFailureListener(e -> {
                        Toast.makeText(this,
                                "Upload failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                        restoreUI();
                    });
        }
    }

    private void saveToFirestore(
            String notes,
            List<String> fileUrls,
            List<Student> students
    ) {

        Map<String, Object> data = new HashMap<>();
        data.put("reportNotes", notes);
        data.put("reportImageUrls", fileUrls);
        data.put("students", students);
        data.put("updatedAt", System.currentTimeMillis());

        fireDb.collection("users")
                .document(auth.getCurrentUser().getUid())
                .collection("events")
                .document(eventId)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(v -> {
                    Toast.makeText(this,
                            "Report saved",
                            Toast.LENGTH_SHORT).show();
                    setResult(Activity.RESULT_OK);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Save failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    restoreUI();
                });
    }

    private List<Student> getValidStudents() {

        List<Student> list = new ArrayList<>();

        for (Student s : students) {
            if (!s.name.trim().isEmpty()
                    && !s.rollNo.trim().isEmpty()
                    && s.department != null
                    && s.year != null) {
                list.add(s);
            }
        }

        return list;
    }

    private void restoreUI() {
        saveReportBtn.setEnabled(true);
        progressBar.setVisibility(View.GONE);
    }
}