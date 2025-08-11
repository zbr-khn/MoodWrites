package com.example.moodwrites;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements JournalEntryAdapter.MultiSelectListener {

    private static final int REQUEST_CODE_EDIT_ENTRY = 1;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private RecyclerView recyclerView;
    private FloatingActionButton fabAddEntry;
    private ImageView drawerIcon, viewToggleButton;
    private View toolbarNormal, toolbarSelection;
    private TextView selectionCount;
    private ImageView btnSelectAll, btnPin, btnArchive, btnDelete, btnRecover, btnClose;

    private JournalEntryAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<JournalEntry> entryList;
    private boolean useCardLayout = true;

    private TextView emptyView;

    private View fakeSearchContainer;
    private androidx.appcompat.widget.SearchView searchView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        recyclerView = findViewById(R.id.recyclerView);
        fabAddEntry = findViewById(R.id.fabAddEntry);
        emptyView = findViewById(R.id.emptyNotesText);

        toolbarNormal = findViewById(R.id.toolbarNormal);
        toolbarSelection = findViewById(R.id.toolbarSelection);
        drawerIcon = findViewById(R.id.drawerIcon);
        viewToggleButton = findViewById(R.id.viewToggleButton);
        selectionCount = findViewById(R.id.selectionCount);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        btnPin = findViewById(R.id.btnPin);
        btnArchive = findViewById(R.id.btnArchive);
        btnRecover = findViewById(R.id.btnRecover);
        btnDelete = findViewById(R.id.btnDelete);
        btnClose = findViewById(R.id.btnClose);

        fakeSearchContainer = findViewById(R.id.fakeSearchContainer);
        searchView = findViewById(R.id.searchView);

        btnRecover.setVisibility(View.GONE);

        drawerIcon.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_archive) {
                startActivity(new Intent(this, ArchiveActivity.class));
            } else if (id == R.id.nav_bin) {
                startActivity(new Intent(this, RecycleBinActivity.class));
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });

        viewToggleButton.setOnClickListener(v -> {
            useCardLayout = !useCardLayout;
            if (adapter != null) {
                adapter.setUseCardLayout(useCardLayout);
                setRecyclerLayoutManager();
                adapter.notifyDataSetChanged();
            }
            viewToggleButton.setImageResource(useCardLayout ? R.drawable.ic_view_grid : R.drawable.ic_view_list);
        });

        fabAddEntry.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EntryDetailActivity.class);
            startActivityForResult(intent, REQUEST_CODE_EDIT_ENTRY);
        });

        btnSelectAll.setOnClickListener(v -> {
            if (adapter != null) adapter.selectAll();
        });

        btnPin.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.togglePinSelected();
                adapter.clearSelection();
                loadEntries();
            }
        });

        btnArchive.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.archiveSelected();
                adapter.clearSelection();
                loadEntries();
            }
        });

        btnDelete.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.deleteSelected();
                adapter.clearSelection();
                loadEntries();
            }
        });

        btnClose.setOnClickListener(v -> {
            if (adapter != null) adapter.exitMultiSelectMode();
        });

        fakeSearchContainer.setOnClickListener(v -> {
            fakeSearchContainer.setVisibility(View.GONE);
            searchView.setVisibility(View.VISIBLE);
            searchView.setIconified(false);
            searchView.requestFocus();
        });

        searchView.setOnCloseListener(() -> {
            searchView.setVisibility(View.GONE);
            fakeSearchContainer.setVisibility(View.VISIBLE);
            return true;
        });

        searchView.setOnQueryTextListener(new androidx.appcompat.widget.SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (adapter != null) adapter.getFilter().filter(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (adapter != null) adapter.getFilter().filter(newText);
                return true;
            }
        });

        // Force SearchView input text color to black
        int searchTextId = searchView.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        TextView searchText = searchView.findViewById(searchTextId);
        if (searchText != null) {
            searchText.setTextColor(Color.BLACK);
            searchText.setHintTextColor(Color.DKGRAY);
        }

        insertWelcomeNotesIfNeeded();

        loadEntries();
    }

    private void insertWelcomeNotesIfNeeded() {
        SharedPreferences prefs = getSharedPreferences("MoodWritesPrefs", MODE_PRIVATE);
        boolean welcomeInserted = prefs.getBoolean("welcomeInserted", false);
        if (!welcomeInserted && dbHelper.isFirstLaunch()) {
            dbHelper.insertWelcomeNotesIfNeeded();
            prefs.edit().putBoolean("welcomeInserted", true).apply();
        }
    }

    private void loadEntries() {
        entryList = new ArrayList<>(dbHelper.getAllEntries());

        if (entryList.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }

        adapter = new JournalEntryAdapter(entryList, this, useCardLayout, false);
        adapter.setMultiSelectListener(this);

        adapter.setIsArchiveView(false);
        adapter.setIsBinView(false);

        adapter.setOnItemClickListener((position, entry) -> {
            Intent intent = new Intent(MainActivity.this, EntryDetailActivity.class);
            intent.putExtra("id", entry.getId());
            intent.putExtra("title", entry.getTitle());
            intent.putExtra("content", entry.getContent());
            intent.putExtra("timestamp", entry.getTimestamp());
            intent.putExtra("backgroundColor", entry.getBackgroundColor());
            startActivityForResult(intent, REQUEST_CODE_EDIT_ENTRY);
        });

        recyclerView.setAdapter(adapter);
        setRecyclerLayoutManager();
    }

    private void setRecyclerLayoutManager() {
        if (useCardLayout) {
            recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        } else {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
        }
    }

    @Override
    public void onMultiSelectStart() {
        toolbarNormal.setVisibility(View.GONE);
        toolbarSelection.setVisibility(View.VISIBLE);
        btnRecover.setVisibility(View.GONE);
        btnArchive.setVisibility(View.VISIBLE);
        btnPin.setVisibility(View.VISIBLE);
        btnDelete.setVisibility(View.VISIBLE);
        btnSelectAll.setVisibility(View.VISIBLE);
        btnClose.setVisibility(View.VISIBLE);
    }

    @Override
    public void onMultiSelectEnd() {
        toolbarSelection.setVisibility(View.GONE);
        toolbarNormal.setVisibility(View.VISIBLE);
    }

    @Override
    public void onSelectionChanged(int count) {
        selectionCount.setText(count + " selected");
    }

    @Override
    public void onRequestActionModeFinish() {
        if (adapter != null) adapter.exitMultiSelectMode();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_EDIT_ENTRY && resultCode == RESULT_OK) {
            loadEntries();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEntries();
    }
}
