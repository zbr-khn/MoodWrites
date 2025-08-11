package com.example.moodwrites;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "journal_db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_ENTRIES = "journal_entries";

    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_CONTENT = "content";
    private static final String COLUMN_TIMESTAMP = "timestamp";
    private static final String COLUMN_PINNED = "pinned";
    private static final String COLUMN_ARCHIVED = "archived";
    private static final String COLUMN_DELETED = "deleted";
    private static final String COLUMN_BACKGROUND_COLOR = "backgroundColor";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_ENTRIES_TABLE = "CREATE TABLE " + TABLE_ENTRIES + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_TITLE + " TEXT,"
                + COLUMN_CONTENT + " TEXT,"
                + COLUMN_TIMESTAMP + " TEXT,"
                + COLUMN_PINNED + " INTEGER,"
                + COLUMN_ARCHIVED + " INTEGER,"
                + COLUMN_DELETED + " INTEGER,"
                + COLUMN_BACKGROUND_COLOR + " TEXT"
                + ")";
        db.execSQL(CREATE_ENTRIES_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ENTRIES);
        onCreate(db);
    }

    public long addEntry(JournalEntry entry) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, entry.getTitle());
        values.put(COLUMN_CONTENT, entry.getContent());
        values.put(COLUMN_TIMESTAMP, entry.getTimestamp());
        values.put(COLUMN_PINNED, entry.isPinned() ? 1 : 0);
        values.put(COLUMN_ARCHIVED, entry.isArchived() ? 1 : 0);
        values.put(COLUMN_DELETED, entry.isDeleted() ? 1 : 0);
        values.put(COLUMN_BACKGROUND_COLOR, entry.getBackgroundColor());
        long newId = db.insert(TABLE_ENTRIES, null, values);
        if (newId != -1) {
            entry.setId((int) newId);
        }
        return newId;
    }

    public int updateEntry(JournalEntry entry) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, entry.getTitle());
        values.put(COLUMN_CONTENT, entry.getContent());
        values.put(COLUMN_TIMESTAMP, entry.getTimestamp());
        values.put(COLUMN_PINNED, entry.isPinned() ? 1 : 0);
        values.put(COLUMN_ARCHIVED, entry.isArchived() ? 1 : 0);
        values.put(COLUMN_DELETED, entry.isDeleted() ? 1 : 0);
        values.put(COLUMN_BACKGROUND_COLOR, entry.getBackgroundColor());
        return db.update(TABLE_ENTRIES, values, COLUMN_ID + " = ?",
                new String[]{String.valueOf(entry.getId())});
    }

    public void deleteEntry(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ENTRIES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public List<JournalEntry> getAllEntries() {
        List<JournalEntry> entries = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_ENTRIES + " WHERE "
                + COLUMN_ARCHIVED + " = 0 AND "
                + COLUMN_DELETED + " = 0 "
                + "ORDER BY " + COLUMN_PINNED + " DESC, " + COLUMN_ID + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                entries.add(new JournalEntry(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_PINNED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ARCHIVED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_DELETED)) == 1,
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BACKGROUND_COLOR))
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return entries;
    }

    public List<JournalEntry> getArchivedEntries() {
        return getFilteredEntries(true, false);
    }

    public List<JournalEntry> getDeletedEntries() {
        return getFilteredEntries(false, true);
    }

    public List<JournalEntry> getRecycleBinEntries() {
        List<JournalEntry> entries = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_ENTRIES + " WHERE "
                + COLUMN_DELETED + " = 1 "
                + "ORDER BY " + COLUMN_PINNED + " DESC, " + COLUMN_ID + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                entries.add(new JournalEntry(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_PINNED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ARCHIVED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_DELETED)) == 1,
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BACKGROUND_COLOR))
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return entries;
    }

    private List<JournalEntry> getFilteredEntries(boolean archived, boolean deleted) {
        List<JournalEntry> entries = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_ENTRIES + " WHERE "
                + COLUMN_ARCHIVED + " = " + (archived ? 1 : 0) + " AND "
                + COLUMN_DELETED + " = " + (deleted ? 1 : 0)
                + " ORDER BY " + COLUMN_PINNED + " DESC, " + COLUMN_ID + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                entries.add(new JournalEntry(
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_PINNED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ARCHIVED)) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_DELETED)) == 1,
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_BACKGROUND_COLOR))
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return entries;
    }

    public boolean isFirstLaunch() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ENTRIES, null);
        boolean isFirst = true;
        if (cursor.moveToFirst()) {
            isFirst = cursor.getInt(0) == 0;
        }
        cursor.close();
        return isFirst;
    }

    public void insertWelcomeNotesIfNeeded() {
        if (getAllEntries().isEmpty()) {
            String date = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                    .format(new Date());

            addEntry(new JournalEntry(0,
                    "Welcome to MoodWrites",
                    "This is your first note. Edit or delete it as you wish.",
                    date, false, false, false, "#EFF7D3"));

            addEntry(new JournalEntry(0,
                    "Getting Started",
                    "Create, edit, and organize your notes. Use colors, pin them, or archive them as you like.",
                    date, false, false, false, "#CEDCC3"));

            addEntry(new JournalEntry(0,
                    "Tip of the Day",
                    "Your thoughts matter. Even the small ones. Write freely.",
                    date, false, false, false, "#A7B99E"));
        }
    }
}
