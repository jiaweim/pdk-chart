package pdk.chart.data.xy;

import pdk.chart.util.Args;

import java.io.Serial;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

import static java.util.Objects.requireNonNull;

/**
 * Column snapshots for a scatter plot. Group keys appear in first-seen
 * order, and items within each group keep their original order. Repeated
 * coordinates are distinct rows. Arrays are copied on input. Column
 * replacement returns another dataset, sharing only private unchanged data.
 * <p>
 * Keys must have stable equality and hash codes. A single series uses
 * direct indexing. Multiple series use exact-length primitive index arrays.
 *
 * @param <S> series key type
 * @author Jiawei Mao
 * @version 1.0.0
 * @see ScatterDatasetBuilder
 * @since 27 Dec 2026, 6:27 PM
 */
public final class DefaultScatterDataset<S extends Comparable<S>>
        extends AbstractXYZDataset<S> implements ScatterDataset<S> {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * Horizontal coordinates in input order.
     */
    private final double[] x;
    /**
     * Vertical coordinates in input order.
     */
    private final double[] y;
    /**
     * Optional raw colors.
     */
    private final double[] color;
    /**
     * Optional raw sizes.
     */
    private final double[] size;
    /**
     * Series keys in occurrence order.
     */
    private final List<S> keys;
    /**
     * Source rows by series, or null for a single series in input order.
     */
    private final int[][] rows;

    /**
     * Creates a single series with no color or size column.
     *
     * @param key series key
     * @param x   horizontal coordinates
     * @param y   vertical coordinates
     * @throws IllegalArgumentException if column lengths differ
     */
    public DefaultScatterDataset(S key, double[] x, double[] y) {
        this(x.clone(), column(y, x.length), null, null, key, null);
    }

    /**
     * Creates a single series. Null numeric entries become NaN.
     *
     * @param key series key
     * @param x   horizontal coordinates
     * @param y   vertical coordinates
     * @throws IllegalArgumentException if column lengths differ
     */
    public DefaultScatterDataset(S key, Double[] x, Double[] y) {
        this(unbox(x), unbox(y), null, null, key, null);
    }

    /**
     * Creates a grouped dataset. Use null for either optional numeric column.
     *
     * @param x      horizontal coordinates
     * @param y      vertical coordinates
     * @param color  unscaled numeric colors, or null
     * @param size   unscaled sizes, or null
     * @param series one non-null key per observation
     * @throws IllegalArgumentException if the column lengths differ
     */
    public DefaultScatterDataset(double[] x, double[] y, double[] color, double[] size, S[] series) {
        this(x.clone(), column(y, x.length), color == null ? null : column(color, x.length),
                size == null ? null : column(size, x.length), null, Arrays.asList(series));
    }

    /**
     * Creates a grouped dataset. Null numeric entries become NaN.
     *
     * @param x      horizontal coordinates
     * @param y      vertical coordinates
     * @param color  unscaled numeric colors, or null
     * @param size   unscaled sizes, or null
     * @param series one non-null key per observation
     * @throws IllegalArgumentException if the column lengths differ
     */
    public DefaultScatterDataset(Double[] x, Double[] y, Double[] color, Double[] size, S[] series) {
        this(unbox(x), unbox(y), color == null ? null : unbox(color),
                size == null ? null : unbox(size), null, Arrays.asList(series));
    }

    // Internal ownership boundary. Numeric columns must be private snapshots.
    DefaultScatterDataset(double[] x, double[] y, double[] color, double[] size,
            S key, List<S> series) {
        Args.requireEqualLength(x, y);
        if ((color != null && color.length != x.length)
                || (size != null && size.length != x.length)
                || (series != null && series.size() != x.length)) {
            throw new IllegalArgumentException("Column lengths must match.");
        }
        this.x = x;
        this.y = y;
        this.color = color;
        this.size = size;
        if (series == null) {
            keys = List.of(key);
            rows = null;
            return;
        }

        LinkedHashMap<S, Group> groups = new LinkedHashMap<>();
        for (S name : series) {
            groups.computeIfAbsent(requireNonNull(name, "series key"),
                    ignored -> new Group()).count++;
        }
        keys = List.copyOf(groups.keySet());
        if (keys.size() == 1) {
            rows = null;
            return;
        }
        rows = new int[keys.size()][];
        int index = 0;
        for (Group group : groups.values()) {
            group.indices = new int[group.count];
            rows[index++] = group.indices;
        }
        for (int i = 0; i < series.size(); i++) {
            Group group = groups.get(series.get(i));
            group.indices[group.next++] = i;
        }
    }

    // One temporary counter and write cursor per distinct key.
    private static final class Group {
        int count;
        int next;
        int[] indices;
    }

    private DefaultScatterDataset(DefaultScatterDataset<S> base, double[] color, double[] size) {
        x = base.x;
        y = base.y;
        keys = base.keys;
        rows = base.rows;
        this.color = color;
        this.size = size;
    }

    private static double[] column(double[] values, int n) {
        if (values.length != n) {
            throw new IllegalArgumentException("Column lengths must match.");
        }
        return values.clone();
    }

    private static double[] column(Double[] values, int n) {
        if (values.length != n) {
            throw new IllegalArgumentException("Column lengths must match.");
        }
        return unbox(values);
    }

    static double[] unbox(Double[] values) {
        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            Double value = values[i];
            result[i] = value == null ? Double.NaN : value;
        }
        return result;
    }

    /**
     * Regroups all columns by a new set of keys.
     *
     * @param <K>    new key type
     * @param series one key per original input row
     * @return the regrouped dataset
     * @throws IllegalArgumentException if the column length differs
     */
    public <K extends Comparable<K>> DefaultScatterDataset<K> withSeriesNames(K[] series) {
        return new DefaultScatterDataset<>(x, y, color, size, null, Arrays.asList(series));
    }

    /**
     * Replaces the color column in source order.
     *
     * @param values one value per original row
     * @return a dataset with the new column
     * @throws IllegalArgumentException if the column length differs
     */
    public DefaultScatterDataset<S> withColorValues(double[] values) {
        return new DefaultScatterDataset<>(this, column(values, x.length), size);
    }

    /**
     * Replaces the color column in source order. Null entries become NaN.
     *
     * @param values one value per original row
     * @return a dataset with the new column
     * @throws IllegalArgumentException if the column length differs
     */
    public DefaultScatterDataset<S> withColorValues(Double[] values) {
        return new DefaultScatterDataset<>(this, column(values, x.length), size);
    }

    /**
     * Replaces the size column in source order.
     *
     * @param values one value per original row
     * @return a dataset with the new column
     * @throws IllegalArgumentException if the column length differs
     */
    public DefaultScatterDataset<S> withSizeValues(double[] values) {
        return new DefaultScatterDataset<>(this, color, column(values, x.length));
    }

    /**
     * Replaces the size column in source order. Null entries become NaN.
     *
     * @param values one value per original row
     * @return a dataset with the new column
     * @throws IllegalArgumentException if the column length differs
     */
    public DefaultScatterDataset<S> withSizeValues(Double[] values) {
        return new DefaultScatterDataset<>(this, color, column(values, x.length));
    }

    /**
     * Counts rows across all series.
     *
     * @return the original row count
     */
    public int getRowCount() {return x.length;}

    @Override
    public int getSeriesCount() {return keys.size();}

    @Override
    public S getSeriesKey(int series) {return keys.get(series);}

    @Override
    public int getItemCount(int series) {
        Objects.checkIndex(series, keys.size());
        return rows == null ? x.length : rows[series].length;
    }

    @Override
    public int getSourceIndex(int series, int item) {
        if (rows != null) return rows[series][item];
        Objects.checkIndex(series, 1);
        return Objects.checkIndex(item, x.length);
    }

    @Override
    public boolean hasColorValues() {return color != null;}

    @Override
    public boolean hasSizeValues() {return size != null;}

    @Override
    public Number getX(int s, int i) {return getXValue(s, i);}

    @Override
    public Number getY(int s, int i) {return getYValue(s, i);}

    @Override
    public Number getZ(int s, int i) {return getZValue(s, i);}

    @Override
    public double getXValue(int s, int i) {return x[getSourceIndex(s, i)];}

    @Override
    public double getYValue(int s, int i) {return y[getSourceIndex(s, i)];}

    @Override
    public double getColorValue(int s, int i) {
        return color == null ? Double.NaN : color[getSourceIndex(s, i)];
    }

    @Override
    public double getSizeValue(int s, int i) {
        return size == null ? Double.NaN : size[getSourceIndex(s, i)];
    }

    @Override
    public double getZValue(int s, int i) {
        return color != null ? getColorValue(s, i) : getSizeValue(s, i);
    }
}
