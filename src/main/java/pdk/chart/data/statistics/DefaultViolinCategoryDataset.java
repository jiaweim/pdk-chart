package pdk.chart.data.statistics;

import org.jspecify.annotations.Nullable;
import pdk.chart.api.PublicCloneable;
import pdk.chart.data.KeyedObjects2D;
import pdk.chart.data.Range;
import pdk.chart.data.RangeInfo;
import pdk.chart.data.general.AbstractDataset;

import java.io.Serial;
import java.util.List;
import java.util.Objects;

import static java.util.Objects.requireNonNull;

/**
 * A mutable dataset of violin distributions indexed by series (rows)
 * and categories (columns). Keys retain their insertion order.
 * <p>
 * Adding observations computes the distribution once. Adding a precomputed
 * item bypasses the calculator. Both operations replace the previous entry
 * at the given keys. An empty sample stores a missing item and retains its
 * keys. Removing an item can also remove its row or column.
 * <p>
 * The scalar value of an item is its sample median. Range queries can use
 * either the medians or the full evaluation grids, including any extension
 * beyond the observed data. Missing items contribute to neither range.
 * <p>
 * Each successful update notifies registered listeners if notifications
 * are enabled. For bulk updates, see {@link #setNotify(boolean)}.
 * <pre>{@code
 * var dataset = new DefaultViolinCategoryDataset<String, String>();
 * dataset.add(new double[]{1, 3, 5}, "Control", "Day 1");
 * Number median = dataset.getValue("Control", "Day 1"); // 3.0
 * }</pre>
 *
 * @param <R> the series key type
 * @param <C> the category key type
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 7:03 PM
 */
public class DefaultViolinCategoryDataset<R extends Comparable<R>, C extends Comparable<C>>
        extends AbstractDataset implements ViolinCategoryDataset<R, C>, RangeInfo, PublicCloneable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The keyed table of precomputed distributions.
     */
    private KeyedObjects2D<R, C> data = new KeyedObjects2D<>();

    /**
     * Calculator used when adding raw observations.
     */
    private final ViolinCalculator calculator;

    /**
     * Creates an empty dataset with the default density estimation settings.
     */
    public DefaultViolinCategoryDataset() {
        this(new ViolinCalculator());
    }

    /**
     * Creates an empty dataset with the specified calculator.
     *
     * @param calculator the calculator for raw observations
     * @throws NullPointerException if the calculator is null
     */
    public DefaultViolinCategoryDataset(ViolinCalculator calculator) {
        this.calculator = requireNonNull(calculator);
    }

    /**
     * Converts non-null numbers to doubles and adds or replaces a distribution.
     * NaN and infinite values are skipped. If no finite observations remain,
     * the cell is set to null and both keys are retained.
     *
     * @param values the observations
     * @param row    the series key
     * @param column the category key
     * @throws NullPointerException     if the input list or either key is null
     * @throws IllegalArgumentException if density estimation fails
     * @see ViolinCalculator#calculate(double[])
     */
    public void add(List<? extends Number> values, R row, C column) {
        requireNonNull(row, "row");
        requireNonNull(column, "column");
        requireNonNull(values, "values");

        add(values.stream().filter(Objects::nonNull)
                .mapToDouble(Number::doubleValue).toArray(), row, column);
    }

    /**
     * Computes and stores a distribution without modifying the input array.
     * NaN and infinite values are skipped. If no finite observations remain,
     * the cell is set to null and both keys are retained.
     *
     * @param values the observations
     * @param row    the series key
     * @param column the category key
     * @throws NullPointerException     if the input array or either key is null
     * @throws IllegalArgumentException if density estimation fails
     * @see ViolinCalculator#calculate(double[])
     */
    public void add(double[] values, R row, C column) {
        requireNonNull(row, "row");
        requireNonNull(column, "column");
        requireNonNull(values, "values");
        add(calculator.calculate(values), row, column);
    }

    /**
     * Stores a precomputed item without recalculating its density.
     * A null item clears the cell but still creates or retains both keys.
     *
     * @param item   the distribution, or null for a missing value
     * @param row    the series key
     * @param column the category key
     * @throws NullPointerException if either key is null
     * @see #remove(Comparable, Comparable)
     */
    public void add(ViolinItem item, R row, C column) {
        data.setObject(item, requireNonNull(row), requireNonNull(column));
        fireDatasetChanged();
    }

    /**
     * Clears the specified cell. Its row and column are each removed
     * if they contain no remaining non-null items.
     *
     * @param row    the series key
     * @param column the category key
     * @throws IllegalArgumentException if either key is null
     */
    public void remove(R row, C column) {
        data.removeObject(row, column);
        fireDatasetChanged();
    }

    /**
     * Removes all items and keys, notifying listeners if enabled.
     */
    public void clear() {
        data.clear();
        fireDatasetChanged();
    }

    /**
     * Returns the distribution at the specified indices.
     *
     * @param row    the zero-based series index
     * @param column the zero-based category index
     * @return the item, or null for a missing cell
     * @throws IndexOutOfBoundsException if either index is out of range
     */
    @Override
    public @Nullable ViolinItem getItem(int row, int column) {
        return (ViolinItem) data.getObject(row, column);
    }

    /**
     * Returns the distribution at the specified keys.
     *
     * @param row    the series key
     * @param column the category key
     * @return the item, or null for a missing cell
     * @throws IllegalArgumentException if either key is null
     */
    @Override
    public @Nullable ViolinItem getItem(R row, C column) {
        return (ViolinItem) data.getObject(row, column);
    }

    /**
     * Returns the sample median at the specified indices.
     *
     * @param row    the zero-based series index
     * @param column the zero-based category index
     * @return the median, or null for a missing cell
     * @throws IndexOutOfBoundsException if either index is out of range
     */
    @Override
    public @Nullable Number getValue(int row, int column) {
        ViolinItem item = getItem(row, column);
        return item == null ? null : item.getStatistics().getMedian();
    }

    /**
     * Returns the sample median at the specified keys.
     *
     * @param row    the series key
     * @param column the category key
     * @return the median, or null for a missing cell
     * @throws IllegalArgumentException if either key is null
     */
    @Override
    public @Nullable Number getValue(R row, C column) {
        ViolinItem item = getItem(row, column);
        return item == null ? null : item.getStatistics().getMedian();
    }

    /**
     * Returns the number of row keys, including keys with only missing cells.
     *
     * @return the row count
     */
    @Override
    public int getRowCount() {
        return data.getRowCount();
    }

    /**
     * Returns the number of column keys, including keys with only missing cells.
     *
     * @return the column count
     */
    @Override
    public int getColumnCount() {
        return data.getColumnCount();
    }

    /**
     * Returns the row key at the specified index.
     *
     * @param index the zero-based row index
     * @return the row key
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public R getRowKey(int index) {
        return data.getRowKey(index);
    }

    /**
     * Returns the column key at the specified index.
     *
     * @param index the zero-based column index
     * @return the column key
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public C getColumnKey(int index) {
        return data.getColumnKey(index);
    }


    /**
     * Returns an unmodifiable view of the row keys in insertion order.
     *
     * @return the ordered keys
     */
    @Override
    public List<R> getRowKeys() {
        return data.getRowKeys();
    }

    /**
     * Returns the zero-based index of the row key, or -1 if unknown.
     *
     * @param key the row key
     * @return the index, or -1 if absent
     * @throws IllegalArgumentException if the key is null
     */
    @Override
    public int getRowIndex(R key) {
        return data.getRowIndex(key);
    }

    /**
     * Returns an unmodifiable view of the column keys in insertion order.
     *
     * @return the ordered keys
     */
    @Override
    public List<C> getColumnKeys() {
        return data.getColumnKeys();
    }

    /**
     * Returns the zero-based index of the column key, or -1 if unknown.
     *
     * @param key the column key
     * @return the index, or -1 if absent
     * @throws IllegalArgumentException if the key is null
     */
    @Override
    public int getColumnIndex(C key) {
        return data.getColumnIndex(key);
    }

    /**
     * Computes the range across all non-null items, including hidden series.
     * A constant sample contributes its single observed value in either mode.
     *
     * @param includeInterval true to use the first and last grid coordinates
     *                        of each item, false to use only sample medians
     * @return the combined range, or null if no values contribute
     */
    @Override
    public Range getRangeBounds(boolean includeInterval) {
        double lower = Double.POSITIVE_INFINITY;
        double upper = Double.NEGATIVE_INFINITY;
        int rows = getRowCount();
        int columns = getColumnCount();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                ViolinItem item = getItem(r, c);
                if (item == null) {
                    continue;
                }
                if (includeInterval) {
                    lower = Math.min(lower, item.getValue(0));
                    upper = Math.max(upper, item.getValue(item.getPointCount() - 1));
                } else {
                    Number median = item.getStatistics().getMedian();
                    if (median != null) {
                        double value = median.doubleValue();
                        lower = Math.min(lower, value);
                        upper = Math.max(upper, value);
                    }
                }
            }
        }
        return lower <= upper ? new Range(lower, upper) : null;
    }

    /**
     * Returns the lower bound of the dataset range.
     *
     * @param includeInterval true for grid endpoints, false for medians
     * @return the lower bound, or {@link Double#NaN} if the range is empty
     * @see #getRangeBounds(boolean)
     */
    @Override
    public double getRangeLowerBound(boolean includeInterval) {
        Range range = getRangeBounds(includeInterval);
        return range == null ? Double.NaN : range.getLowerBound();
    }

    /**
     * Returns the upper bound of the dataset range.
     *
     * @param includeInterval true for grid endpoints, false for medians
     * @return the upper bound, or {@link Double#NaN} if the range is empty
     * @see #getRangeBounds(boolean)
     */
    @Override
    public double getRangeUpperBound(boolean includeInterval) {
        Range range = getRangeBounds(includeInterval);
        return range == null ? Double.NaN : range.getUpperBound();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object clone() throws CloneNotSupportedException {
        var copy = (DefaultViolinCategoryDataset<R, C>) super.clone();
        copy.data = (KeyedObjects2D<R, C>) data.clone();
        return copy;
    }
}
