package com.example.nexus;

public class TextBlock extends NoteBlock {

    private String text;

    public TextBlock(long id, String text, int position) {
        super(id, position);
        this.text = text == null ? "" : text;
    }

    @Override
    public BlockType getType() {
        return BlockType.TEXT;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
    }
}
