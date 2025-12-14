package com.example.nexus;

import java.util.ArrayList;
import java.util.List;

public class ChecklistBlock extends NoteBlock {

    public static class Item {
        private String text;
        private boolean checked;

        public Item(String text, boolean checked) {
            this.text = text == null ? "" : text;
            this.checked = checked;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text == null ? "" : text;
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean checked) {
            this.checked = checked;
        }
    }

    private final List<Item> items = new ArrayList<>();

    public ChecklistBlock(long id, int position) {
        super(id, position);
    }

    @Override
    public BlockType getType() {
        return BlockType.CHECKLIST;
    }

    public List<Item> getItems() {
        return items;
    }

    public void addItem(String text, boolean checked) {
        items.add(new Item(text, checked));
    }
}
