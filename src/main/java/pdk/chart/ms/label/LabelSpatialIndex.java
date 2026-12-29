package pdk.chart.ms.label;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draw-local index of label and stick rectangles. Small collections use
 * a flat scan. A sparse grid is built on insertion of the 33rd rectangle.
 * Each query returns a reusable list valid until the next query.
 * Not thread safe. Very large rectangles bypass the grid to bound memory.
 */
final class LabelSpatialIndex {

    private static final int THRESHOLD = 32;
    private static final double CELL = 32.0;
    private static final int MAX_CELLS = 256;
    private final List<Entry> entries = new ArrayList<>();
    private final List<Entry> overflow = new ArrayList<>();
    private final List<Entry> hits = new ArrayList<>();
    private Map<Long, List<Entry>> grid;
    private long stamp;

    /**
     * Owned geometry and metadata for one peak or label.
     */
    static final class Entry {
        final Rectangle2D box;
        final PeakLabel label;
        final int series;
        final int item;
        final boolean matched;
        long seen;

        Entry(Rectangle2D box, PeakLabel label, int series, int item, boolean matched) {
            this.box = box;
            this.label = label;
            this.series = series;
            this.item = item;
            this.matched = matched;
        }
    }

    void add(Rectangle2D box, PeakLabel label) {
        add(new Entry(box, label, -1, -1, false));
    }

    void add(Entry e) {
        if (e.box == null || e.box.isEmpty()) return;
        entries.add(e);
        if (grid != null) {
            index(e);
        } else if (entries.size() > THRESHOLD) {
            grid = new HashMap<>();
            for (Entry existing : entries) index(existing);
        }
    }

    private static int cell(double value) {
        return (int) Math.floor(value / CELL);
    }

    private static boolean large(int x0, int y0, int x1, int y1) {
        long w = (long) x1 - x0 + 1;
        long h = (long) y1 - y0 + 1;
        return w > MAX_CELLS || h > MAX_CELLS || w * h > MAX_CELLS;
    }

    private static long key(long x, long y) {
        // Spread neighboring cells before Long.hashCode folds the two halves.
        long packed = (x << 32) ^ (y & 0xffffffffL);
        return packed * 0x9E3779B97F4A7C15L;
    }

    private void index(Entry e) {
        Rectangle2D b = e.box;
        int x0 = cell(b.getMinX()), x1 = cell(b.getMaxX());
        int y0 = cell(b.getMinY()), y1 = cell(b.getMaxY());
        if (large(x0, y0, x1, y1)) {
            overflow.add(e);
            return;
        }
        for (long x = x0; x <= x1; x++) {
            for (long y = y0; y <= y1; y++) {
                grid.computeIfAbsent(key(x, y), k -> new ArrayList<>()).add(e);
            }
        }
    }

    /**
     * Returns each intersecting entry once even if it spans several cells.
     */
    List<Entry> query(Rectangle2D box) {
        hits.clear();
        stamp++;
        int x0 = cell(box.getMinX()), x1 = cell(box.getMaxX());
        int y0 = cell(box.getMinY()), y1 = cell(box.getMaxY());
        if (grid == null || large(x0, y0, x1, y1)) {
            collect(entries, box);
        } else {
            for (long x = x0; x <= x1; x++) {
                for (long y = y0; y <= y1; y++) {
                    collect(grid.get(key(x, y)), box);
                }
            }
            collect(overflow, box);
        }
        return hits;
    }

    private void collect(List<Entry> bucket, Rectangle2D box) {
        if (bucket == null) return;
        for (int i = 0; i < bucket.size(); i++) {
            Entry e = bucket.get(i);
            if (e.seen == stamp) continue;
            e.seen = stamp;
            if (e.box.intersects(box)) hits.add(e);
        }
    }
}
