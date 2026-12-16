package pdk.chart.labels;

import java.io.Serial;
import java.io.Serializable;

import pdk.chart.data.category.CategoryDataset;
import pdk.chart.data.statistics.ViolinCategoryDataset;

public final class ViolinToolTipGenerator<R extends Comparable<R>, C extends Comparable<C>>
        implements CategoryToolTipGenerator<R, C>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Override
    public String generateToolTip(CategoryDataset<R, C> dataset, int row, int column) {
        if (!(dataset instanceof ViolinCategoryDataset<?, ?> data)) return null;
        var v = data.getItem(row, column);
        if (v == null) return null;
        var s = v.getStatistics();
        return String.format("%s / %s  n=%d  min=%.4g  Q1=%.4g  median=%.4g  Q3=%.4g  max=%.4g",
                data.getColumnKey(column), data.getRowKey(row), v.getCount(),
                v.getSample(0), s.getQ1().doubleValue(), s.getMedian().doubleValue(),
                s.getQ3().doubleValue(), v.getSample(v.getCount() - 1));
    }
}
