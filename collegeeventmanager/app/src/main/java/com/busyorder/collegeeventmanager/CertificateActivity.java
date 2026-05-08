package com.busyorder.collegeeventmanager;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.OutputStream;
import java.util.ArrayList;

public class CertificateActivity extends AppCompatActivity {

    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_certificate);

        container = findViewById(R.id.certificate_container);

        ArrayList<Student> students =
                (ArrayList<Student>) getIntent().getSerializableExtra("students");

        if (students == null || students.isEmpty()) {
            Toast.makeText(this, "No students found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        for (Student student : students) {

            View itemView = getLayoutInflater()
                    .inflate(R.layout.item_certificate, container, false);

            FrameLayout certificateLayout =
                    itemView.findViewById(R.id.certificate_layout);

            TextView tvName = itemView.findViewById(R.id.tv_name);
            TextView tvYear = itemView.findViewById(R.id.tv_year);
            TextView tvDept = itemView.findViewById(R.id.tv_department);
            Button downloadBtn = itemView.findViewById(R.id.btn_download);

            // 🔥 IMPORTANT: use student data directly
            tvName.setText(student.name);
            tvYear.setText(student.year != null ? student.year : "");
            tvDept.setText(student.department != null ? student.department : "");

            downloadBtn.setOnClickListener(v ->
                    saveCertificate(certificateLayout, student.name)
            );

            container.addView(itemView);
        }
    }

    private void saveCertificate(View certificateView, String studentName) {

        certificateView.post(() -> {

            Bitmap bitmap = Bitmap.createBitmap(
                    certificateView.getWidth(),
                    certificateView.getHeight(),
                    Bitmap.Config.ARGB_8888
            );

            Canvas canvas = new Canvas(bitmap);
            certificateView.draw(canvas);

            try {

                String fileName = "Certificate_" + studentName + ".png";

                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "image/png");

                Uri uri;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    uri = getContentResolver().insert(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            values
                    );
                } else {
                    uri = null;
                }

                if (uri != null) {
                    OutputStream out =
                            getContentResolver().openOutputStream(uri);

                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                    out.close();

                    Toast.makeText(this,
                            "Saved to Downloads",
                            Toast.LENGTH_SHORT).show();
                }

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this,
                        "Save failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }

        });
    }
}