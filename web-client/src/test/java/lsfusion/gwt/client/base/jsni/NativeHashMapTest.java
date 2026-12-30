package lsfusion.gwt.client.base.jsni;

import com.google.gwt.junit.client.GWTTestCase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

// a NativeHashMap whose keys have one hash: gone over, a key removed meanwhile - the one given
// too - leaves the rest of them to go, and is not gone over itself; its size is the number of its keys
public class NativeHashMapTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override protected void gwtSetUp() { JsniTestSupport.installMapDelete(); }

    private static final class Key {
        final String name;
        final int hash;

        Key(String name, int hash) {
            this.name = name;
            this.hash = hash;
        }
        @Override
        public int hashCode() {
            return hash;
        }
        @Override
        public boolean equals(Object o) {
            return o instanceof Key && name.equals(((Key) o).name);
        }
    }
    private final Key a = new Key("a", 1), b = new Key("b", 1), c = new Key("c", 1), other = new Key("other", 2);

    private NativeHashMap<Key, String> map() {
        NativeHashMap<Key, String> map = new NativeHashMap<>();
        for (Key key : Arrays.asList(a, b, c, other))
            map.put(key, key.name);
        return map;
    }

    private static void assertGone(ArrayList<String> gone, String... expected) {
        Collections.sort(gone); // in no order
        assertEquals(Arrays.asList(expected), gone);
    }

    public void testEveryKeyRemovedAsItIsGiven() {
        NativeHashMap<Key, String> keys = map(), entries = map();
        ArrayList<String> goneKeys = new ArrayList<>(), goneEntries = new ArrayList<>();
        keys.foreachKey(key -> {
            goneKeys.add(key.name);
            keys.remove(key);
        });
        entries.foreachEntry((key, value) -> {
            goneEntries.add(value);
            entries.remove(key);
        });
        assertGone(goneKeys, "a", "b", "c", "other");
        assertGone(goneEntries, "a", "b", "c", "other");
        assertTrue(keys.isEmpty());
        assertTrue(entries.isEmpty());
    }

    // ... each of them in turn, as the first is given: the rest are gone over, those after it too
    public void testAKeyRemovedWhileGoingOverIsNotGoneOver() {
        for (Key removed : Arrays.asList(a, b, c)) {
            NativeHashMap<Key, String> map = map();
            ArrayList<String> gone = new ArrayList<>(), expected = new ArrayList<>(Arrays.asList("a", "b", "c", "other"));
            map.foreachValue(given -> {
                if (gone.isEmpty() && !given.equals(removed.name))
                    expected.remove(removed.name);
                gone.add(given);
                map.remove(removed);
            });
            assertGone(gone, expected.toArray(new String[0]));
        }
    }

    // ... and the whole hash removed, the one given first
    public void testEveryKeyOfAHashRemovedAtOnceIsNotGoneOver() {
        NativeHashMap<Key, String> map = map();
        map.remove(other);
        ArrayList<String> gone = new ArrayList<>();
        map.foreachKey(given -> {
            gone.add(given.name);
            map.remove(given);
            for (Key key : Arrays.asList(a, b, c))
                map.remove(key);
        });
        assertEquals(1, gone.size());
        assertTrue(map.isEmpty());
    }

    public void testTheSizeIsTheNumberOfKeys() {
        NativeHashMap<Key, String> map = new NativeHashMap<>();
        assertEquals(0, map.size());
        map.put(a, null);
        map.put(b, "b");
        map.put(other, "other");
        assertEquals(3, map.size());
        map.put(a, "a"); // there already, with no value
        assertEquals(3, map.size());
        map.remove(c); // not there
        assertEquals(3, map.size());
        map.put(c, null);
        map.remove(c); // there, with no value
        assertEquals(3, map.size());
        map.remove(a);
        assertEquals(2, map.size());
        map.remove(b);
        map.remove(other);
        assertEquals(0, map.size());
        assertTrue(map.isEmpty());
        map.put(a, "a");
        map.clear();
        assertEquals(0, map.size());
        map.put(b, "b");
        assertEquals(1, map.size());
    }
}
