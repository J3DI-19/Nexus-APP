package com.example.nexus;

public abstract class NoteBlock {

    protected final long id;
    protected int position;

    protected NoteBlock(long id, int position) {
        this.id = id;
        this.position = position;
    }

    public long getId() {
        return id;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public abstract BlockType getType();

    public enum BlockType {
        TEXT,
        CHECKLIST
    }
}
