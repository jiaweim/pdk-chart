package pdk.chart.ms.label;

import pdk.chart.plot.PlotRenderingInfo;
import pdk.chart.renderer.xy.XYItemRendererState;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores the accepted labels for one dataset draw. Series and item indices
 * jointly identify a peak, which can also have a separate baseline label.
 */
public class PeakRendererState extends XYItemRendererState {
    private LabelSpatialIndex bounds = new LabelSpatialIndex();
    private List<PeakLabel> labels = List.of();
    private final Map<Long, List<PeakLabel>> byPeak = new HashMap<>();

    /**
     * Creates a state without entity collection.
     */
    public PeakRendererState() {
        this(null);
    }

    /**
     * Creates an empty rendering state.
     *
     * @param info optional plot rendering information
     */
    public PeakRendererState(PlotRenderingInfo info) {
        super(info);
    }

    private static long key(int series, int item) {
        return ((long) series << 32) | (item & 0xffffffffL);
    }

    /**
     * Replaces all labels and rebuilds the per-peak index.
     *
     * @param labels accepted labels in placement order
     */
    public void setLabels(List<PeakLabel> labels) {
        this.labels = List.copyOf(labels);
        byPeak.clear();
        bounds = new LabelSpatialIndex();
        for (PeakLabel label : this.labels) {
            bounds.add(label.getBounds(), label);
            byPeak.computeIfAbsent(key(label.getSeries(), label.getItem()),
                    ignored -> new ArrayList<>(2)).add(label);
        }
        byPeak.replaceAll((k, v) -> List.copyOf(v));
    }

    /**
     * Returns all accepted labels in placement order.
     *
     * @return all accepted labels in placement order
     */
    public List<PeakLabel> getLabels() {
        return labels;
    }

    /**
     * Finds every accepted label for a peak.
     *
     * @param series series index
     * @param item   item index
     * @return all labels of this peak, or an empty list
     */
    public List<PeakLabel> getLabels(int series, int item) {
        return byPeak.getOrDefault(key(series, item), List.of());
    }

    /**
     * Finds the primary label for a peak.
     *
     * @param series series index
     * @param item   item index
     * @return the peak-tip label, or null if absent
     */
    public PeakLabel getLabel(int series, int item) {
        for (PeakLabel label : getLabels(series, item)) {
            if (label.getKind() != PeakLabel.Kind.BASELINE) return label;
        }
        return null;
    }

    /**
     * Finds a label in series zero.
     *
     * @param item item index in the first series
     * @return the peak-tip label, or null if absent
     * @deprecated Use {@link #getLabel(int, int)} for multi-series data.
     */
    @Deprecated
    public PeakLabel getLabel(int item) {
        return getLabel(0, item);
    }

    /**
     * Releases all labels from the current draw.
     */
    public void clear() {
        setLabels(List.of());
    }

    /**
     * Computes the clip for a leader using only nearby cached label bounds.
     * The shaft envelope must include half its stroke width. The method
     * skips the source label and allocates an Area only on a collision.
     *
     * @param source   displaced label
     * @param envelope combined shaft and arrowhead bounds
     * @param dataArea available plot area
     * @return the data area with intersecting foreign labels removed
     */
    public Shape leaderClip(PeakLabel source, Rectangle2D envelope, Rectangle2D dataArea) {
        Area mask = null;
        for (LabelSpatialIndex.Entry e : bounds.query(envelope)) {
            if (e.label == source) continue;
            if (mask == null) mask = new Area(dataArea);
            mask.subtract(new Area(e.box));
        }
        return mask == null ? dataArea : mask;
    }
}
