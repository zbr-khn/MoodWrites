package com.example.moodwrites;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class EntryDetailActivity extends AppCompatActivity {

    private EditText titleView, contentView;
    private FrameLayout rootLayout;
    private String timestamp;
    private int entryId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry_detail);

        rootLayout = findViewById(R.id.rootLayout);
        titleView = findViewById(R.id.editTextTitleDetail);
        contentView = findViewById(R.id.editTextContentDetail);

        Intent intent = getIntent();
        entryId = intent.getIntExtra("id", -1);
        String title = intent.getStringExtra("title");
        String content = intent.getStringExtra("content");
        timestamp = intent.getStringExtra("timestamp");
        String backgroundColor = intent.getStringExtra("backgroundColor");

        if (title != null) titleView.setText(title);
        if (content != null) contentView.setText(content);
        if (backgroundColor != null) {
            try {
                rootLayout.setBackgroundColor(Color.parseColor(backgroundColor));
            } catch (Exception ignored) {}
        }

        findViewById(R.id.btnShare).setOnClickListener(v -> shareNote());
        findViewById(R.id.btnColor).setOnClickListener(v -> showColorPicker());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                saveAndReturn();
            }
        });
    }

    private void saveAndReturn() {
        String updatedTitle = titleView.getText().toString().trim();
        String updatedContent = contentView.getText().toString().trim();

        if (updatedTitle.isEmpty() && updatedContent.isEmpty()) {
            finish();
            return;
        }

        int bgColor = ((ColorDrawable) rootLayout.getBackground()).getColor();
        String hexColor = String.format("#%06X", (0xFFFFFF & bgColor));

        DatabaseHelper db = new DatabaseHelper(this);
        JournalEntry entry;

        if (entryId == -1) {
            // New entry
            String newTimestamp = String.valueOf(System.currentTimeMillis());
            entry = new JournalEntry(-1, updatedTitle, updatedContent, newTimestamp, false, false, false, hexColor);
            long newId = db.addEntry(entry);
            entry.setId((int) newId);
        } else {
            // Update existing
            entry = new JournalEntry(entryId, updatedTitle, updatedContent, timestamp, false, false, false, hexColor);
            db.updateEntry(entry);
        }

        // Send result back to MainActivity
        Intent resultIntent = new Intent();
        resultIntent.putExtra("updatedEntryId", entry.getId());
        resultIntent.putExtra("updatedTitle", entry.getTitle());
        resultIntent.putExtra("updatedContent", entry.getContent());
        resultIntent.putExtra("updatedTimestamp", entry.getTimestamp());
        resultIntent.putExtra("updatedBackgroundColor", entry.getBackgroundColor());
        setResult(RESULT_OK, resultIntent);

        finish();
    }

    private void showColorPicker() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_color_picker, null);
        dialog.setContentView(view);

        int[] colors = {
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#FFCDD2"),
                Color.parseColor("#C8E6C9"),
                Color.parseColor("#BBDEFB"),
                Color.parseColor("#FFF9C4"),
                Color.parseColor("#D1C4E9")
        };

        LinearLayout container = view.findViewById(R.id.colorContainer);
        for (int color : colors) {
            View colorView = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(100, 100);
            params.setMargins(16, 16, 16, 16);
            colorView.setLayoutParams(params);
            colorView.setBackgroundResource(R.drawable.circle_shape);
            colorView.getBackground().setTint(color);
            colorView.setOnClickListener(v -> {
                rootLayout.setBackgroundColor(color);
                dialog.dismiss();
            });
            container.addView(colorView);
        }

        dialog.show();
    }

    private void shareNote() {
        String title = titleView.getText().toString().trim();
        String content = contentView.getText().toString().trim();

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, title.isEmpty() ? "My Journal Entry" : title);
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Title: " + title + "\n\n" + content);
        startActivity(Intent.createChooser(shareIntent, "Share via"));
    }
}
