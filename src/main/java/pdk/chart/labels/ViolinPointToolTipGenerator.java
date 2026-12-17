package pdk.chart.labels;

import pdk.chart.data.statistics.ViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinItem;

import java.io.Serializable;

/**
 * Supplies a tooltip for a single marker drawn by a violin renderer.
 * Implementations should be immutable because cloned renderers share them.
 * Captured state must be serializable if the chart is serialized.
 */
@FunctionalInterface
public interface ViolinPointToolTipGenerator extends Serializable {

    /**
     * Generates text for a visible observation. To associate additional
     * metadata, sort it by the same finite sample values as the violin,
     * preserving input order among ties.
     *
     * @param dataset     the dataset being rendered
     * @param row         the zero-based series index
     * @param column      the zero-based category index
     * @param sampleIndex index in the complete sorted sample, including
     *                    when only outliers are displayed
     * @return tooltip text, or null to use the regular item tooltip
     * @see ViolinItem#getSample(int)
     */
    String generateToolTip(ViolinCategoryDataset<?, ?> dataset,
            int row, int column, int sampleIndex);
}