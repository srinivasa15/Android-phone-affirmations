package com.affirmations.model;

/**
 * Data model for an affirmation
 * Supports dynamic add/edit/delete operations
 */
public class AffirmationModel {
    private String text;
    private long createdTimestamp;
    private boolean isActive;

    public AffirmationModel() {
        this.text = "";
        this.createdTimestamp = System.currentTimeMillis();
        this.isActive = true;
    }

    public AffirmationModel(String text) {
        this.text = text != null ? text : "";
        this.createdTimestamp = System.currentTimeMillis();
        this.isActive = true;
    }

    public AffirmationModel(String text, long timestamp) {
        this.text = text != null ? text : "";
        this.createdTimestamp = timestamp;
        this.isActive = true;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text != null ? text : "";
    }

    public long getCreatedTimestamp() {
        return createdTimestamp;
    }

    public void setCreatedTimestamp(long createdTimestamp) {
        this.createdTimestamp = createdTimestamp;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        this.isActive = active;
    }

    public boolean isValid() {
        return text != null && text.trim().length() > 3;
    }

    @Override
    public String toString() {
        return text;
    }
}