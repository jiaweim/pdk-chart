package pdk.chart.data.xy;

import java.util.Arrays;
import java.util.List;

import static java.util.Objects.requireNonNull;

/**
 * Builds scatter snapshots from columns in source-row order.
 * Supply X and Y and either a single key or one key per row. Color and size
 * are independent and optional. Setters snapshot arrays immediately. Boxed
 * null entries become NaN. Key objects must have stable equality and hash codes.
 * The builder is reusable but not thread-safe. Replacing a column does not
 * change earlier datasets. Each build shares private numeric snapshots and
 * creates the grouping once, without retaining the per-row key list.
 *
 * @param <S> series key type
 * @see pdk.chart.data.general.DatasetUtils#scatter()
 */
public final class ScatterDatasetBuilder<S extends Comparable<S>> {

    private double[] x;
    private double[] y;
    private double[] color;
    private double[] size;
    /**
     * series key, work for one series.
     */
    private S key;
    /**
     * Series keys, work for multiple series.
     */
    private List<S> series;

    /**
     * Creates an empty builder.
     */
    public ScatterDatasetBuilder() {}

    /**
     * Groups all rows into one series, replacing any previous grouping.
     *
     * @param key non-null series key
     * @return this builder
     */
    public ScatterDatasetBuilder<S> seriesKey(S key) {
        this.key = requireNonNull(key, "key");
        this.series = null;
        return this;
    }

    /**
     * Groups rows by first occurrence, preserving input order within groups.
     * Replaces any previous grouping. An empty array yields zero series.
     *
     * @param names one non-null key per source row
     * @return this builder
     * @throws NullPointerException if the array or a key is null
     */
    public ScatterDatasetBuilder<S> seriesNames(S[] names) {
        S[] snapshot = names.clone();
        for (S name : snapshot) {
            requireNonNull(name, "series key");
        }
        this.series = Arrays.asList(snapshot);
        this.key = null;
        return this;
    }

    /**
     * Sets the horizontal coordinates.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> x(double[] values) {
        x = values.clone();
        return this;
    }

    /**
     * Sets the horizontal coordinates. Null elements become NaN.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> x(Double[] values) {
        x = DefaultScatterDataset.unbox(values);
        return this;
    }

    /**
     * Sets the vertical coordinates.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> y(double[] values) {
        y = values.clone();
        return this;
    }

    /**
     * Sets the vertical coordinates. Null elements become NaN.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> y(Double[] values) {
        y = DefaultScatterDataset.unbox(values);
        return this;
    }

    /**
     * Sets the raw color values.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> colorValues(double[] values) {
        color = values.clone();
        return this;
    }

    /**
     * Sets the raw color values. Null elements become NaN.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> colorValues(Double[] values) {
        color = DefaultScatterDataset.unbox(values);
        return this;
    }

    /**
     * Sets the raw size values.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> sizeValues(double[] values) {
        size = values.clone();
        return this;
    }

    /**
     * Sets the raw size values. Null elements become NaN.
     *
     * @param values non-null array in input order
     * @return this builder
     */
    public ScatterDatasetBuilder<S> sizeValues(Double[] values) {
        size = DefaultScatterDataset.unbox(values);
        return this;
    }

    /**
     * Creates a dataset using the current columns without recopying them.
     *
     * @return a new snapshot
     * @throws IllegalStateException    if X, Y or the series selection is missing
     * @throws IllegalArgumentException if column lengths differ
     */
    public DefaultScatterDataset<S> build() {
        if (x == null || y == null || (key == null && series == null)) {
            throw new IllegalStateException("Set x, y and either seriesKey or seriesNames.");
        }
        return new DefaultScatterDataset<>(x, y, color, size, key, series);
    }
}
