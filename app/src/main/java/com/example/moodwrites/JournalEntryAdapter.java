package com.example.moodwrites;

import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class JournalEntryAdapter extends RecyclerView.Adapter<JournalEntryAdapter.ViewHolder> implements Filterable {

    public interface MultiSelectListener {
        void onMultiSelectStart();
        void onMultiSelectEnd();
        void onSelectionChanged(int count);
        void onRequestActionModeFinish();
    }

    public interface OnEntryRestoredListener {
        void onEntryRestored(JournalEntry entry);
    }

    public interface OnItemClickListener {
        void onItemClick(int position, JournalEntry entry);
    }

    private List<JournalEntry> journalList;
    private List<JournalEntry> originalList;
    private final android.content.Context context;
    private boolean useCardLayout = true;
    private boolean isBinView = false;
    private boolean isArchiveView = false;

    boolean multiSelectMode = false;
    private final Set<Integer> selectedPositions = new HashSet<>();
    private MultiSelectListener multiSelectListener;
    private final DatabaseHelper dbHelper;
    private OnEntryRestoredListener restoreListener;
    private OnItemClickListener itemClickListener;

    public JournalEntryAdapter(List<JournalEntry> journalList, android.content.Context context, boolean useCardLayout, boolean isBinView) {
        this.journalList = journalList != null ? journalList : new ArrayList<>();
        this.originalList = new ArrayList<>(this.journalList);
        this.context = context;
        this.useCardLayout = useCardLayout;
        this.isBinView = isBinView;
        this.dbHelper = new DatabaseHelper(context);
        setHasStableIds(true);
    }

    public void setUseCardLayout(boolean useCardLayout) {
        this.useCardLayout = useCardLayout;
    }

    public void setIsBinView(boolean isBinView) {
        this.isBinView = isBinView;
    }

    public void setIsArchiveView(boolean isArchiveView) {
        this.isArchiveView = isArchiveView;
    }

    public void setMultiSelectListener(MultiSelectListener listener) {
        this.multiSelectListener = listener;
    }

    public void setOnEntryRestoredListener(OnEntryRestoredListener listener) {
        this.restoreListener = listener;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutId = useCardLayout ? R.layout.item_journal_card : R.layout.item_journal_list;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JournalEntry entry = journalList.get(position);
        holder.title.setText(entry.getTitle());
        holder.content.setText(entry.getContent());
        holder.timestamp.setText(entry.getTimestamp());

        try {
            holder.itemView.setBackgroundColor(Color.parseColor(entry.getBackgroundColor()));
        } catch (Exception e) {
            holder.itemView.setBackgroundColor(Color.WHITE);
        }

        holder.itemView.setBackgroundResource(
                selectedPositions.contains(position)
                        ? R.drawable.selected_item_background
                        : R.drawable.unselected_item_background
        );

        if (entry.isPinned()) {
            holder.title.setCompoundDrawablesWithIntrinsicBounds(
                    ContextCompat.getDrawable(context, R.drawable.ic_pin),
                    null, null, null
            );
            holder.title.setCompoundDrawablePadding(8);
        } else {
            holder.title.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
            holder.title.setCompoundDrawablePadding(0);
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;

            if (multiSelectMode) {
                toggleSelection(pos);
            } else {
                JournalEntry selectedEntry = journalList.get(pos);
                if (itemClickListener != null) {
                    itemClickListener.onItemClick(pos, selectedEntry);
                } else {
                    Intent intent = new Intent(context, EntryDetailActivity.class);
                    intent.putExtra("id", selectedEntry.getId());
                    intent.putExtra("title", selectedEntry.getTitle());
                    intent.putExtra("content", selectedEntry.getContent());
                    intent.putExtra("timestamp", selectedEntry.getTimestamp());
                    intent.putExtra("backgroundColor", selectedEntry.getBackgroundColor());
                    context.startActivity(intent);
                }
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return false;

            if (!multiSelectMode) {
                multiSelectMode = true;
                selectedPositions.add(pos);
                notifyItemChanged(pos);
                if (multiSelectListener != null) multiSelectListener.onMultiSelectStart();
                if (multiSelectListener != null) multiSelectListener.onSelectionChanged(selectedPositions.size());
            }
            return true;
        });
    }

    private void toggleSelection(int pos) {
        if (selectedPositions.contains(pos)) {
            selectedPositions.remove(pos);
            notifyItemChanged(pos);
            if (selectedPositions.isEmpty()) {
                multiSelectMode = false;
                if (multiSelectListener != null) multiSelectListener.onMultiSelectEnd();
            }
            if (multiSelectListener != null) multiSelectListener.onSelectionChanged(selectedPositions.size());
        } else {
            selectedPositions.add(pos);
            notifyItemChanged(pos);
            if (multiSelectListener != null) multiSelectListener.onSelectionChanged(selectedPositions.size());
        }
    }

    public void togglePinSelected() {
        for (int pos : new ArrayList<>(selectedPositions)) {
            if (pos >= 0 && pos < journalList.size()) {
                JournalEntry entry = journalList.get(pos);
                entry.setPinned(!entry.isPinned());
                dbHelper.updateEntry(entry);
            }
        }
        clearSelection();
        notifyDataSetChanged();
    }

    public void archiveSelected() {
        List<JournalEntry> toRemove = new ArrayList<>();
        for (JournalEntry entry : getSelectedEntries()) {
            entry.setArchived(true);
            entry.setDeleted(false);
            int result = dbHelper.updateEntry(entry);
            if (result > 0) toRemove.add(entry);
        }
        if (!toRemove.isEmpty()) {
            journalList.removeAll(toRemove);
            originalList.removeAll(toRemove);
        }
        clearSelection();
        notifyDataSetChanged();
    }

    public void deleteSelected() {
        List<JournalEntry> toRemove = new ArrayList<>();
        for (JournalEntry entry : getSelectedEntries()) {
            if (isBinView) {
                dbHelper.deleteEntry(entry.getId());
                toRemove.add(entry);
            } else {
                entry.setDeleted(true);
                entry.setArchived(false);
                int rows = dbHelper.updateEntry(entry);
                if (rows > 0) toRemove.add(entry);
            }
        }
        if (!toRemove.isEmpty()) {
            journalList.removeAll(toRemove);
            originalList.removeAll(toRemove);
        }
        clearSelection();
        notifyDataSetChanged();
    }

    public void restoreSelected() {
        List<JournalEntry> toRemove = new ArrayList<>();
        for (JournalEntry entry : getSelectedEntries()) {
            entry.setArchived(false);
            entry.setDeleted(false);
            int rows = dbHelper.updateEntry(entry);
            if (rows > 0) {
                toRemove.add(entry);
                if (restoreListener != null) restoreListener.onEntryRestored(entry);
            }
        }
        if (!toRemove.isEmpty()) {
            journalList.removeAll(toRemove);
            originalList.removeAll(toRemove);
        }
        clearSelection();
        notifyDataSetChanged();
    }

    public void selectAll() {
        selectedPositions.clear();
        for (int i = 0; i < journalList.size(); i++) selectedPositions.add(i);
        notifyDataSetChanged();
        if (multiSelectListener != null) multiSelectListener.onSelectionChanged(selectedPositions.size());
    }

    public List<JournalEntry> getSelectedEntries() {
        List<JournalEntry> selected = new ArrayList<>();
        for (Integer pos : new HashSet<>(selectedPositions)) {
            if (pos >= 0 && pos < journalList.size()) selected.add(journalList.get(pos));
        }
        return selected;
    }

    public void clearSelection() {
        selectedPositions.clear();
        multiSelectMode = false;
        notifyDataSetChanged();
        if (multiSelectListener != null) multiSelectListener.onMultiSelectEnd();
    }

    public void exitMultiSelectMode() {
        clearSelection();
    }

    @Override
    public int getItemCount() {
        return journalList.size();
    }

    @Override
    public long getItemId(int position) {
        return journalList.get(position).getId();
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                String query = constraint == null ? "" : constraint.toString().toLowerCase().trim();
                List<JournalEntry> filteredList = new ArrayList<>();
                if (query.isEmpty()) {
                    filteredList.addAll(originalList);
                } else {
                    for (JournalEntry entry : originalList) {
                        if (entry.getTitle().toLowerCase().contains(query) ||
                                entry.getContent().toLowerCase().contains(query)) {
                            filteredList.add(entry);
                        }
                    }
                }
                FilterResults results = new FilterResults();
                results.values = filteredList;
                results.count = filteredList.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                journalList.clear();
                //noinspection unchecked
                journalList.addAll((List<JournalEntry>) results.values);
                notifyDataSetChanged();
            }
        };
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, content, timestamp;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.textViewTitle);
            content = itemView.findViewById(R.id.textViewContent);
            timestamp = itemView.findViewById(R.id.textViewTimestamp);
        }
    }
}
