package com.busyorder.collegeeventmanager;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FullScreenImageActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private FullScreenImageAdapter adapter;
    private List<String> imagePaths = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fullscreen_image);

        viewPager = findViewById(R.id.viewPager);

        // Get image paths from intent
        String[] paths = getIntent().getStringArrayExtra("imagePaths");
        int startPosition = getIntent().getIntExtra("startPosition", 0);

        if (paths != null && paths.length > 0) {
            imagePaths = new ArrayList<>(Arrays.asList(paths));
        }

        adapter = new FullScreenImageAdapter(this, imagePaths);
        viewPager.setAdapter(adapter);
        viewPager.setCurrentItem(startPosition, false);
    }
}
