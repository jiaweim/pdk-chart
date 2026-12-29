package pdk.chart.ms;

import pdk.chart.data.xy.XYDataset;
import pdk.chart.data.xy.XYSeries;
import pdk.chart.data.xy.XYSeriesCollection;

import java.util.HashMap;
import java.util.Map;

import static java.util.Objects.requireNonNull;

/**
 * dataset for {@link PSMPlot}.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 09 Jun 2026, 5:15 PM
 */
public class SpectrumDataset extends XYSeriesCollection<SeriesType> {

    private final Map<SeriesType, String[]> labelMap = new HashMap<>();
    private final XYSeriesCollection<SeriesType> mzErrorDataset = new XYSeriesCollection<>();

    public SpectrumDataset() {
        super();
    }

    /**
     * Sort the series to ensure the rendering order.
     */
    public void sort() {
        data.sort((o1, o2) -> o2.getKey().compareTo(o1.getKey()));
    }

    /**
     * Add a series of peaks.
     *
     * @param seriesType {@link SeriesType} of the peaks.
     * @param x          mz values.
     * @param y          intensity values.
     */
    public void addSeries(SeriesType seriesType, double[] x, double[] y) {
        addSeries(seriesType, x, y, null);
    }

    /**
     * Add a series of peaks.
     *
     * @param seriesType {@link SeriesType} of the peaks.
     * @param x          mz values
     * @param y          intensity values.
     * @param labels     peak annotation labels.
     */
    public void addSeries(SeriesType seriesType, double[] x, double[] y, String[] labels) {
        addSeries(seriesType, x, y, null, labels);
    }

    /**
     * Add a series of peaks.
     *
     * @param seriesType {@link SeriesType} of the peaks.
     * @param x          mz values
     * @param y          intensity values.
     * @param labels     peak annotation labels.
     */
    public void addSeries(SeriesType seriesType,
            double[] x,
            double[] y,
            double[] mzError,
            String[] labels) {
        requireNonNull(seriesType);
        requireNonNull(x);
        requireNonNull(y);

        if (x.length != y.length) {
            throw new IllegalArgumentException("x and y arrays must have same length");
        }

        if (labels != null && labels.length != x.length) {
            throw new IllegalArgumentException("labels arrays must be null or have same length as x");
        }

        if (mzError != null) {
            if (x.length != mzError.length) {
                throw new IllegalArgumentException("x and mzError arrays must have same length");
            }
            XYSeries<SeriesType> series = new XYSeries<>(seriesType);
            series.add(x, mzError);
            mzErrorDataset.addSeries(series);
        }

        XYSeries<SeriesType> series = new XYSeries<>(seriesType);
        series.add(x, y);
        addSeries(series);
        labelMap.put(seriesType, labels);
    }

    public XYDataset<SeriesType> getMZErrorDataset() {
        return mzErrorDataset;
    }

    /**
     * Return the fragment size for a given {@link SeriesType}.
     *
     * @param seriesType {@link SeriesType}.
     * @return fragment size of a given series.
     */
    public String[] getLabels(SeriesType seriesType) {
        return labelMap.get(seriesType);
    }

}
