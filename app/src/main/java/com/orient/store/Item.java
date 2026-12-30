package com.orient.store;

public class Item {
    public long id;
    public String name;
    public int qty;
    public String category;
    public String note;
    public boolean done;
    public Item(long id, String name, int qty, String category, String note, boolean done) {
        this.id = id; this.name = name; this.qty = qty;
        this.category = category; this.note = note; this.done = done;
    }
}
