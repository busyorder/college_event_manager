package com.busyorder.collegeeventmanager;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;
import android.content.ContentValues;
import android.provider.MediaStore;
import java.io.OutputStream;
import java.net.HttpURLConnection;



import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.action.PdfAction;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Link;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;

import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.URL;

import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.layout.element.Image;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.action.PdfAction;


import java.io.File;
import java.text.DecimalFormat;
import java.util.*;

public class EventDetailActivity extends AppCompatActivity {

    private TextView tvName, tvDateTime, tvLocation, tvDesc, tvReport;
    private ImageView imgEvent;
    private LinearLayout reportImagesContainer;
    private HorizontalScrollView reportImagesScroll;
    private Button btnMarkDone, btnAddReport, btnDelete, btnViewFullReport,
            btnShareReport, btnDownloadPdf;
    private Button btnAddFeedback;


    private FirebaseFirestore fireDb;
    private FirebaseAuth auth;

    private Event event;
    private String eventId;
    private Button btnViewFeedback;              // >>> VIEW FEEDBACK



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        tvName = findViewById(R.id.det_name);
        tvDateTime = findViewById(R.id.det_datetime);
        tvLocation = findViewById(R.id.det_location);
        tvDesc = findViewById(R.id.det_desc);
        imgEvent = findViewById(R.id.det_image);
        tvReport = findViewById(R.id.det_report_notes);
        reportImagesContainer = findViewById(R.id.report_images_container);
        reportImagesScroll = findViewById(R.id.report_images_scroll);

        btnMarkDone = findViewById(R.id.btn_mark_done);
        btnAddReport = findViewById(R.id.btn_add_report);
        btnDelete = findViewById(R.id.btn_delete);
        btnViewFullReport = findViewById(R.id.btn_view_full_report);
        btnShareReport = findViewById(R.id.btn_share_report);
        btnDownloadPdf = findViewById(R.id.btn_download_pdf);
        btnViewFeedback = findViewById(R.id.btn_view_feedback);
        btnViewFeedback.setVisibility(View.VISIBLE);
        btnAddFeedback = findViewById(R.id.btn_add_feedback);

        btnViewFeedback.setEnabled(false); // disable initially


        fireDb = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        eventId = getIntent().getStringExtra("eventId");
        if (eventId == null) finish();

        loadEventDetails();


        btnMarkDone.setOnClickListener(v -> markAsFinished());
        btnAddReport.setOnClickListener(v -> openAddReport());
        btnDelete.setOnClickListener(v -> confirmDelete());
        btnViewFullReport.setOnClickListener(v -> showFullReportDialog());
        btnShareReport.setOnClickListener(v -> shareReport());
        btnDownloadPdf.setOnClickListener(v -> generateCompletePdfReport());


        btnAddFeedback.setOnClickListener(v -> {
            Intent i = new Intent(this, FeedbackActivity.class);
            i.putExtra("eventId", eventId);
            startActivity(i);
        });

    }

    // -------------------------------------------------------------------------
    // LOAD EVENT
    // -------------------------------------------------------------------------
    private void loadEventDetails() {

        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();

        fireDb.collection("users")
                .document(uid)
                .collection("events")
                .document(eventId)
                .get()
                .addOnSuccessListener(this::bindEvent);
    }

    private void bindEvent(DocumentSnapshot d) {

        if (!d.exists()) return;

        event = new Event();
        event.setId(d.getId());
        event.setUserId(d.getString("userId"));
        event.setName(d.getString("name"));
        event.setDescription(d.getString("description"));
        event.setLocation(d.getString("location"));

        Long t = d.getLong("dateTimeMillis");
        if (t != null) event.setDateTimeMillis(t);

        event.setImageUrl(d.getString("imageUrl"));
        event.setFinished(Boolean.TRUE.equals(d.getBoolean("finished")));
        event.setReportNotes(d.getString("reportNotes"));

        // 🔥 LOAD STUDENTS CORRECTLY
        List<Map<String, Object>> rawStudents =
                (List<Map<String, Object>>) d.get("students");

        if (rawStudents != null && !rawStudents.isEmpty()) {

            List<Student> list = new ArrayList<>();

            for (Map<String, Object> m : rawStudents) {

                String name = String.valueOf(m.get("name"));
                String roll = String.valueOf(m.get("rollNo"));
                String department = String.valueOf(m.get("department"));
                String year = String.valueOf(m.get("year"));

                list.add(new Student(name, roll, department, year));
            }

            event.setStudents(list);
        }

        btnViewFeedback = findViewById(R.id.btn_view_feedback);
        btnViewFeedback.setEnabled(true);

        btnViewFeedback.setOnClickListener(v -> {

            if (event == null || event.getUserId() == null) {
                Toast.makeText(this, "Event not loaded properly", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(this, ViewFeedbackActivity.class);
            intent.putExtra("eventId", eventId);
            intent.putExtra("userId", event.getUserId());
            startActivity(intent);
        });


        // 🔥 LOAD ATTACHMENTS
        List<String> urls = (List<String>) d.get("reportImageUrls");
        if (urls != null && !urls.isEmpty()) {
            event.setReportImageUrl(TextUtils.join(",", urls));
        }

        renderUI();
    }
    // -------------------------------------------------------------------------
    // RENDER UI
    // -------------------------------------------------------------------------
    private void renderUI() {

        tvName.setText(event.getName());
        tvDesc.setText(event.getDescription());
        tvLocation.setText(event.getLocation());

        tvDateTime.setText(android.text.format.DateFormat.format(
                "dd MMM yyyy, hh:mm a",
                new Date(event.getDateTimeMillis())
        ));

        if (event.getImageUrl() != null && !event.getImageUrl().isEmpty())
            Glide.with(this).load(event.getImageUrl()).into(imgEvent);
        else
            imgEvent.setImageResource(android.R.drawable.ic_menu_gallery);

        if (event.getReportNotes() != null && !event.getReportNotes().isEmpty()) {
            tvReport.setText(event.getReportNotes());
            btnViewFullReport.setVisibility(View.VISIBLE);
            btnShareReport.setVisibility(View.VISIBLE);
            btnDownloadPdf.setVisibility(View.VISIBLE);
        } else {
            tvReport.setText("No report yet.");
            btnViewFullReport.setVisibility(View.GONE);
            btnShareReport.setVisibility(View.GONE);
            btnDownloadPdf.setVisibility(View.GONE);
        }

        loadReportImages();
    }

    // -------------------------------------------------------------------------
    // LOAD REPORT IMAGES
    // -------------------------------------------------------------------------
    private void loadReportImages() {

        reportImagesContainer.removeAllViews();

        if (event.getReportImageUrl() == null || event.getReportImageUrl().isEmpty()) {
            reportImagesScroll.setVisibility(View.GONE);
            return;
        }

        String[] urls = event.getReportImageUrl().split(",");
        reportImagesScroll.setVisibility(View.VISIBLE);

        for (String url : urls) {

            if (url.trim().isEmpty()) continue;

            ImageView img = new ImageView(this);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(300, 300);
            lp.setMargins(8, 8, 8, 8);
            img.setLayoutParams(lp);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);

            Glide.with(this).load(url).into(img);
            img.setOnClickListener(v -> openRemoteFile(url));

            reportImagesContainer.addView(img);
        }
    }

    private void openRemoteFile(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this,
                    "No app found to open file", Toast.LENGTH_SHORT).show();
        }
    }

    // -------------------------------------------------------------------------
    // FULL REPORT DIALOG
    // -------------------------------------------------------------------------
    private void showFullReportDialog() {

        View view = LayoutInflater.from(this)
                .inflate(R.layout.dialog_full_report, null);

        TextView tvNotes = view.findViewById(R.id.dialog_report_notes);
        LinearLayout container =
                view.findViewById(R.id.dialog_report_images_container);

        tvNotes.setText(event.getReportNotes());

        if (event.getReportImageUrl() != null) {
            String[] urls = event.getReportImageUrl().split(",");
            for (String url : urls) {

                if (url.trim().isEmpty()) continue;

                View item = LayoutInflater.from(this)
                        .inflate(R.layout.item_report_file, container, false);

                TextView name = item.findViewById(R.id.file_name);
                ImageView preview = item.findViewById(R.id.file_preview);

                name.setText(Uri.parse(url).getLastPathSegment());

                if (url.endsWith(".jpg") || url.endsWith(".png"))
                    Glide.with(this).load(url).into(preview);
                else
                    preview.setImageResource(android.R.drawable.ic_menu_save);

                container.addView(item);
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Full Report")
                .setView(view)
                .setPositiveButton("Close", null)
                .show();
    }

    // -------------------------------------------------------------------------
    // SHARE REPORT
    // -------------------------------------------------------------------------
    private void shareReport() {

        String reportText =
                "Event: " + event.getName() + "\n\n" +
                        "Notes:\n" + event.getReportNotes();

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, reportText);

        startActivity(Intent.createChooser(
                shareIntent, "Share Report"));
    }

    // -------------------------------------------------------------------------
    // PDF
    // -------------------------------------------------------------------------
    private void generateCompletePdfReport() {

        try {
            String fileName = "EventReport_" + event.getName() + ".pdf";

            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
            values.put(MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS);

            Uri uri = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                uri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );
            }

            if (uri == null) {
                throw new Exception("Failed to create file");
            }

            OutputStream os = getContentResolver().openOutputStream(uri);

            PdfWriter writer = new PdfWriter(os);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);

            // -------- PDF CONTENT --------
            document.add(new Paragraph("Event Report")
                    .setBold().setFontSize(18));
            document.add(new Paragraph(""));

            document.add(new Paragraph("Event Name: " + event.getName())
                    .setBold());
            document.add(new Paragraph("Location: " + event.getLocation()));
            document.add(new Paragraph(""));

            document.add(new Paragraph("Description:")
                    .setBold());
            document.add(new Paragraph(event.getDescription()));
            document.add(new Paragraph(""));

            document.add(new Paragraph("Notes:")
                    .setBold());
            document.add(new Paragraph(event.getReportNotes()));
            document.add(new Paragraph(""));

            // ---------- STUDENTS ----------
            List<Student> students = event.getStudents();
            if (students != null && !students.isEmpty()) {

                document.add(new Paragraph("Participants").setBold());

                Table table = new Table(2);
                table.addHeaderCell(new Cell().add(new Paragraph("Name")));
                table.addHeaderCell(new Cell().add(new Paragraph("Roll No")));

                for (Student s : students) {
                    table.addCell(s.name);
                    table.addCell(s.rollNo);
                }

                document.add(table);
                document.add(new Paragraph(""));
            }

            // ---------- ATTACHMENTS (IMAGE + LINK) ----------
            // ---------- ATTACHMENTS (IMAGE + LINK) ----------
            if (event.getReportImageUrl() != null) {

                document.add(new Paragraph("Attachments").setBold());

                for (String urlStr : event.getReportImageUrl().split(",")) {

                    if (urlStr.trim().isEmpty()) continue;

                    try {
                        URL url = new URL(urlStr);

                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setInstanceFollowRedirects(true);
                        conn.setConnectTimeout(20000);
                        conn.setReadTimeout(20000);
                        conn.setRequestMethod("GET");
                        conn.connect();

                        if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                            throw new RuntimeException("HTTP " + conn.getResponseCode());
                        }

                        InputStream is = conn.getInputStream();
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();

                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = is.read(buffer)) != -1) {
                            baos.write(buffer, 0, len);
                        }

                        byte[] imageBytes = baos.toByteArray();

                        if (imageBytes.length == 0) {
                            throw new RuntimeException("Empty image");
                        }

                        ImageData imgData = ImageDataFactory.create(imageBytes);
                        Image img = new Image(imgData)
                                .scaleToFit(350, 350)
                                .setAutoScale(true);

                        document.add(img);

                        // clickable link below image
                        Link link = new Link(
                                Uri.parse(urlStr).getLastPathSegment(),
                                PdfAction.createURI(urlStr)
                        );
                        link.setFontColor(ColorConstants.BLUE).setUnderline();

                        document.add(new Paragraph(link));
                        document.add(new Paragraph(""));

                        is.close();
                        conn.disconnect();

                    } catch (Exception e) {
                        // Fallback: show link only
                        Link link = new Link(
                                Uri.parse(urlStr).getLastPathSegment(),
                                PdfAction.createURI(urlStr)
                        );
                        document.add(new Paragraph(link));
                    }
                }
            }

            document.close();
            os.close();

            Toast.makeText(this,
                    "PDF saved in Downloads",
                    Toast.LENGTH_LONG).show();

            openPdfFromUri(uri);

        } catch (Exception e) {
            Toast.makeText(this,
                    "PDF error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private void openPdfFromUri(Uri uri) {

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(intent, "Open PDF"));
    }

    private void openGeneratedPdf(File pdfFile) {

        Uri uri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".provider",
                pdfFile
        );

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(intent, "Open PDF"));
    }


    // -------------------------------------------------------------------------
    // MARK DONE
    // -------------------------------------------------------------------------
    private void markAsFinished() {

        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();

        fireDb.collection("users")
                .document(uid)
                .collection("events")
                .document(eventId)
                .update("finished", true)
                .addOnSuccessListener(v ->
                        Toast.makeText(this,
                                "Marked finished",
                                Toast.LENGTH_SHORT).show());
    }

    // -------------------------------------------------------------------------
    // DELETE
    // -------------------------------------------------------------------------
    private void confirmDelete() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Delete this event?")
                .setPositiveButton("Yes", (d, w) -> deleteEvent())
                .setNegativeButton("No", null)
                .show();
    }

    private void deleteEvent() {

        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();

        fireDb.collection("users")
                .document(uid)
                .collection("events")
                .document(eventId)
                .delete()
                .addOnSuccessListener(v -> {
                    Toast.makeText(this,
                            "Event deleted",
                            Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

     // -------------------------------------------------------------------------
    private void openAddReport() {
        Intent intent = new Intent(this, AddReportActivity.class);
        intent.putExtra("eventId", eventId);
        startActivity(intent);
    }
}
