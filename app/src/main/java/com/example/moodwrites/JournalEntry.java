package com.example.moodwrites;

public class JournalEntry {
    private int id;
    private String title;
    private String content;
    private String timestamp;
    private boolean isPinned;
    private boolean isArchived;
    private boolean isDeleted;
    private String backgroundColor;

    public JournalEntry(int id, String title, String content, String timestamp, boolean isPinned, boolean isArchived, boolean isDeleted, String backgroundColor) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.timestamp = timestamp;
        this.isPinned = isPinned;
        this.isArchived = isArchived;
        this.isDeleted = isDeleted;
        this.backgroundColor = backgroundColor;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public boolean isPinned() {
        return isPinned;
    }

    public boolean isArchived() {
        return isArchived;
    }

    public boolean isDeleted() {
        return isDeleted;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public void setPinned(boolean pinned) {
        isPinned = pinned;
    }

    public void setArchived(boolean archived) {
        isArchived = archived;
    }

    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }

    public void setBackgroundColor(String backgroundColor) {
        this.backgroundColor = backgroundColor;
    }
}
