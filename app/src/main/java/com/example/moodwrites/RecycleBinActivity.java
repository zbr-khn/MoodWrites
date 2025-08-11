package com.example.moodwrites;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import androidx.appcompat.widget.SearchView;

import com.google.android.material.navigation.NavigationView;

import java.util.List;

public class RecycleBinActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener, JournalEntryAdapter.MultiSelectListener {

    private RecyclerView recyclerViewBin;
    private View emptyBinText;
    private JournalEntryAdapter adapter;
    private DatabaseHelper databaseHelper;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    private ImageView drawerIcon;
    private ImageView viewToggleButton;
    private ImageView btnClose, btnDelete, btnArchive, btnRecover, btnPin, btnSelectAll;
    private View toolbarNormal, toolbarSelection;
    private TextView selectionCount;

    private boolean isListView;
    private SharedPreferences prefs;

    private View fakeSearchContainer;
    private SearchView searchView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recycle_bin);

        prefs = getSharedPreferences("ViewPrefs", MODE_PRIVATE);
        isListView = prefs.getBoolean("isListView", true);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        drawerIcon = findViewById(R.id.drawerIcon);
        drawerIcon.setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        });

        viewToggleButton = findViewById(R.id.viewToggleButton);
        viewToggleButton.setOnClickListener(v -> {
            isListView = !isListView;
            prefs.edit().putBoolean("isListView", isListView).apply();
            updateLayoutManager();
        });

        recyclerViewBin = findViewById(R.id.recyclerView);
        emptyBinText = findViewById(R.id.emptyBin);
        databaseHelper = new DatabaseHelper(this);

        toolbarNormal = findViewById(R.id.toolbarNormal);
        toolbarSelection = findViewById(R.id.toolbarSelection);
        selectionCount = findViewById(R.id.selectionCount);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        btnPin = findViewById(R.id.btnPin);
        btnArchive = findViewById(R.id.btnArchive);
        btnRecover = findViewById(R.id.btnRecover);
        btnDelete = findViewById(R.id.btnDelete);
        btnClose = findViewById(R.id.btnClose);

        fakeSearchContainer = findViewById(R.id.fakeSearchContainer);
        searchView = findViewById(R.id.searchView);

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

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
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

        updateLayoutManager();
        setupToolbarButtons();
        loadRecycleBinEntries();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else if (adapter != null && adapter.multiSelectMode) {
                    adapter.exitMultiSelectMode();
                } else {
                    setEnabled(false);
                    onBackPressed();
                }
            }
        });
    }

    private void updateLayoutManager() {
        if (isListView) {
            recyclerViewBin.setLayoutManager(new LinearLayoutManager(this));
            viewToggleButton.setImageResource(R.drawable.ic_view_list);
        } else {
            recyclerViewBin.setLayoutManager(new GridLayoutManager(this, 2));
            viewToggleButton.setImageResource(R.drawable.ic_view_grid);
        }
    }

    private void setupToolbarButtons() {
        btnClose.setOnClickListener(v -> {
            if (adapter != null) adapter.exitMultiSelectMode();
        });

        btnDelete.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.deleteSelected();
                adapter.clearSelection();
                loadRecycleBinEntries();
            }
        });

        btnArchive.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.archiveSelected();
                adapter.clearSelection();
                loadRecycleBinEntries();
            }
        });

        btnRecover.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.restoreSelected();
                adapter.clearSelection();
                loadRecycleBinEntries();
            }
        });

        btnPin.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.togglePinSelected();
                adapter.clearSelection();
                loadRecycleBinEntries();
            }
        });

        btnSelectAll.setOnClickListener(v -> {
            if (adapter != null) adapter.selectAll();
        });
    }

    private void loadRecycleBinEntries() {
        List<JournalEntry> recycleBinEntries = databaseHelper.getRecycleBinEntries();

        if (recycleBinEntries.isEmpty()) {
            recyclerViewBin.setVisibility(View.GONE);
            emptyBinText.setVisibility(View.VISIBLE);
        } else {
            recyclerViewBin.setVisibility(View.VISIBLE);
            emptyBinText.setVisibility(View.GONE);
        }

        adapter = new JournalEntryAdapter(recycleBinEntries, this, !isListView, true);
        adapter.setMultiSelectListener(this);
        adapter.setIsArchiveView(false);
        adapter.setIsBinView(true);

        adapter.setOnItemClickListener((position, entry) -> {
            Intent intent = new Intent(RecycleBinActivity.this, EntryDetailActivity.class);
            intent.putExtra("id", entry.getId());
            intent.putExtra("title", entry.getTitle());
            intent.putExtra("content", entry.getContent());
            intent.putExtra("timestamp", entry.getTimestamp());
            intent.putExtra("backgroundColor", entry.getBackgroundColor());
            startActivityForResult(intent, 1);
        });

        recyclerViewBin.setAdapter(adapter);
        toolbarNormal.setVisibility(View.VISIBLE);
        toolbarSelection.setVisibility(View.GONE);
        updateLayoutManager();
    }

    @Override
    public void onMultiSelectStart() {
        toolbarNormal.setVisibility(View.GONE);
        toolbarSelection.setVisibility(View.VISIBLE);

        btnRecover.setVisibility(View.VISIBLE);
        btnArchive.setVisibility(View.VISIBLE);
        btnDelete.setVisibility(View.VISIBLE);
        btnPin.setVisibility(View.GONE);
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
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        drawerLayout.closeDrawer(GravityCompat.START);
        int id = item.getItemId();

        if (id == R.id.nav_notes) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return true;
        } else if (id == R.id.nav_archive) {
            startActivity(new Intent(this, ArchiveActivity.class));
            finish();
            return true;
        } else if (id == R.id.nav_bin) {
            return true;
        }
        return false;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        loadRecycleBinEntries();
    }
}
