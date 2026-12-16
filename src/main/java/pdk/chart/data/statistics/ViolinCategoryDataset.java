package pdk.chart.data.statistics;

import pdk.chart.data.category.CategoryDataset;

/**
 * A category dataset that provides statistical information and kernel
 * density estimates for displaying violin plots.
 * <p>
 * Each row represents a series and each column represents a category.
 * The intersection of a row and a column contains a {@link ViolinItem}
 * representing the distribution of a sample of observations.
 * <p>
 * Each {@code ViolinItem} provides the following information:
 * <ul>
 *     <li>the sorted sample observations;</li>
 *     <li>the box-and-whisker statistics;</li>
 *     <li>the evaluation points and corresponding probability densities;</li>
 *     <li>the bandwidth used for kernel density estimation;</li>
 *     <li>the maximum sampled density and the area under the sampled
 *         density curve.</li>
 * </ul>
 * For compatibility with {@link CategoryDataset}, implementations should
 * return the sample median from the inherited {@code getValue()} methods,
 * or {@code null} if no item is available for the specified row and
 * column.
 * <p>
 *
 * @param <R> the type of the row keys
 * @param <C> the type of the column keys
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 6:59 PM
 */
public interface ViolinCategoryDataset<R extends Comparable<R>, C extends Comparable<C>>
        extends CategoryDataset<R, C> {

    /**
     * Returns the violin item for the specified row and column indices.
     *
     * @param row    the row index (zero-based)
     * @param column the column index (zero-based)
     * @return the violin item, or {@code null} if no item is available
     * for the specified row and column
     * @throws IndexOutOfBoundsException if either index is out of range
     * @see #getItem(Comparable, Comparable)
     */
    ViolinItem getItem(int row, int column);

    /**
     * Returns the violin item for the specified row and column keys.
     *
     * @param rowKey    the row key ({@code null} not permitted)
     * @param columnKey the column key ({@code null} not permitted)
     * @return the violin item, or {@code null} if no item is available
     * for the specified row and column
     * @see #getItem(int, int)
     */
    ViolinItem getItem(R rowKey, C columnKey);
}
