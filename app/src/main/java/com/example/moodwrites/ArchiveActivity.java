package com.example.moodwrites;

import android.content.Intent;
import android.os.AsyncTask;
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

import com.google.android.material.navigation.NavigationView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public class ArchiveActivity extends AppCompatActivity implements JournalEntryAdapter.MultiSelectListener {

    private RecyclerView recyclerView;
    private TextView emptyView;
    private View toolbarNormal, toolbarSelection;
    private TextView selectionCount;
    private ImageView btnSelectAll, btnPin, btnDelete, btnRecover, btnClose, btnArchive;

    private ImageView drawerIcon, viewToggleButton;
    private DrawerLayout drawerLayout;

    private boolean useCardLayout = true;

    private JournalEntryAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<JournalEntry> entryList = new ArrayList<>();

    private static final int REQUEST_CODE_EDIT_ENTRY = 1;

    private View fakeSearchContainer;
    private androidx.appcompat.widget.SearchView searchView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        dbHelper = new DatabaseHelper(this);

        drawerLayout = findViewById(R.id.drawer_layout);
        drawerIcon = findViewById(R.id.drawerIcon);
        viewToggleButton = findViewById(R.id.viewToggleButton);

        recyclerView = findViewById(R.id.recyclerViewArchive);
        emptyView = findViewById(R.id.emptyArchiveText);
        toolbarNormal = findViewById(R.id.toolbarNormal);
        toolbarSelection = findViewById(R.id.toolbarSelection);
        selectionCount = findViewById(R.id.selectionCount);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        btnPin = findViewById(R.id.btnPin);
        btnDelete = findViewById(R.id.btnDelete);
        btnRecover = findViewById(R.id.btnRecover);
        btnClose = findViewById(R.id.btnClose);
        btnArchive = findViewById(R.id.btnArchive);

        fakeSearchContainer = findViewById(R.id.fakeSearchContainer);
        searchView = findViewById(R.id.searchView);

        recyclerView.setLayoutManager(useCardLayout ? new GridLayoutManager(this, 2) : new LinearLayoutManager(this));

        adapter = new JournalEntryAdapter(entryList, this, useCardLayout, false);
        adapter.setMultiSelectListener(this);
        adapter.setIsArchiveView(true);
        adapter.setIsBinView(false);

        adapter.setOnItemClickListener((position, entry) -> {
            Intent intent = new Intent(ArchiveActivity.this, EntryDetailActivity.class);
            intent.putExtra("id", entry.getId());
            intent.putExtra("title", entry.getTitle());
            intent.putExtra("content", entry.getContent());
            intent.putExtra("timestamp", entry.getTimestamp());
            intent.putExtra("backgroundColor", entry.getBackgroundColor());
            startActivityForResult(intent, REQUEST_CODE_EDIT_ENTRY);
        });

        recyclerView.setAdapter(adapter);

        btnSelectAll.setOnClickListener(v -> {
            if (adapter != null) adapter.selectAll();
        });

        btnPin.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.togglePinSelected();
                adapter.clearSelection();
                refreshEntriesAsync();
            }
        });

        btnDelete.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.deleteSelected();
                adapter.clearSelection();
                refreshEntriesAsync();
            }
        });

        btnRecover.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.restoreSelected();
                adapter.clearSelection();
                refreshEntriesAsync();
            }
        });

        btnClose.setOnClickListener(v -> {
            if (adapter != null) adapter.exitMultiSelectMode();
        });

        drawerIcon.setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        });

        viewToggleButton.setOnClickListener(v -> {
            useCardLayout = !useCardLayout;
            if (useCardLayout) {
                recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
                viewToggleButton.setImageResource(R.drawable.ic_view_grid);
            } else {
                recyclerView.setLayoutManager(new LinearLayoutManager(this));
                viewToggleButton.setImageResource(useCardLayout ? R.drawable.ic_view_grid : R.drawable.ic_view_list);
            }
            adapter.setUseCardLayout(useCardLayout);
            adapter.notifyDataSetChanged();
        });

        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_notes) {
                startActivity(new Intent(ArchiveActivity.this, MainActivity.class));
                finish();
                return true;
            } else if (id == R.id.nav_archive) {
                return true;
            } else if (id == R.id.nav_bin) {
                startActivity(new Intent(ArchiveActivity.this, RecycleBinActivity.class));
                finish();
                return true;
            }
            return false;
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

        refreshEntriesAsync();
    }

    private void refreshEntriesAsync() {
        new LoadEntriesTask(this).execute();
    }

    private static class LoadEntriesTask extends AsyncTask<Void, Void, List<JournalEntry>> {
        private final WeakReference<ArchiveActivity> activityRef;

        LoadEntriesTask(ArchiveActivity activity) {
            activityRef = new WeakReference<>(activity);
        }

        @Override
        protected List<JournalEntry> doInBackground(Void... voids) {
            ArchiveActivity activity = activityRef.get();
            if (activity == null) return new ArrayList<>();
            return new ArrayList<>(activity.dbHelper.getArchivedEntries());
        }

        @Override
        protected void onPostExecute(List<JournalEntry> entries) {
            ArchiveActivity activity = activityRef.get();
            if (activity == null || activity.isFinishing()) return;

            activity.entryList.clear();
            activity.entryList.addAll(entries);
            activity.adapter.notifyDataSetChanged();

            if (activity.entryList.isEmpty()) {
                activity.recyclerView.setVisibility(View.GONE);
                activity.emptyView.setVisibility(View.VISIBLE);
            } else {
                activity.recyclerView.setVisibility(View.VISIBLE);
                activity.emptyView.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void onMultiSelectStart() {
        toolbarNormal.setVisibility(View.GONE);
        toolbarSelection.setVisibility(View.VISIBLE);

        btnRecover.setVisibility(View.VISIBLE);
        btnDelete.setVisibility(View.VISIBLE);
        btnClose.setVisibility(View.VISIBLE);
        btnPin.setVisibility(View.GONE);
        btnSelectAll.setVisibility(View.VISIBLE);
        btnArchive.setVisibility(View.GONE);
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
            refreshEntriesAsync();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshEntriesAsync();
    }
}
