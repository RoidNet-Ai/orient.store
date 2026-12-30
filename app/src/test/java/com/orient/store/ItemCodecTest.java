package com.orient.store;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class ItemCodecTest {
    @Test public void roundTripKeepsUserText() {
        List<Item> in = Arrays.asList(
            new Item(1, "Milk\tfresh", 2, "Food", "line1\nline2", false),
            new Item(2, "حليب", 1, "Food", "", true));
        List<Item> out = ItemCodec.decode(ItemCodec.encode(in));
        assertEquals(2, out.size());
        assertEquals("Milk\tfresh", out.get(0).name);
        assertEquals("حليب", out.get(1).name);
        assertTrue(out.get(1).done);
    }
    @Test public void boughtItemsGoLast() {
        List<Item> in = Arrays.asList(
            new Item(1, "A", 1, "Food", "", true),
            new Item(2, "B", 1, "Food", "", false));
        assertEquals("B", ItemCodec.sorted(in).get(0).name);
    }
    @Test public void emptyDataIsEmptyList() {
        assertTrue(ItemCodec.decode("").isEmpty());
        assertTrue(ItemCodec.decode(null).isEmpty());
    }
}
