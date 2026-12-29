package pdk.chart.ms.label;

import pdk.chart.axis.ValueAxis;
import pdk.chart.data.DomainOrder;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.ms.SeriesType;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.plot.XYPlot;
import pdk.chart.renderer.RendererUtils;
import pdk.chart.text.TextAnchor;
import pdk.chart.text.TextUtils;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.io.Serial;
import java.io.Serializable;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Places all visible peak labels in a shared Java2D coordinate system.
 * Matched ions precede other explicit labels, then automatic m/z labels.
 * Within a priority group stronger peaks are placed first. The automatic
 * intensity threshold and count limit never suppress explicit annotations.
 * A candidate is omitted if none of its allowed positions fits.
 * <p>
 * The default grid contains 17 lateral positions and nine outward positions,
 * spaced three Java2D units apart. The two limits are independent. The
 * preferred anchor counts as zero displacement, even with a label offset.
 * For absolute lateral shift {@code m} along m/z and outward shift {@code f}
 * along intensity, the base cost is
 * {@code f + 1.5 * m + distancePenalty * (f*f + m*m)}.
 * Both axes follow the plot orientation. At equal total cost, the lower
 * base cost wins, then smaller lateral movement, then left or up.
 * Displacements shorter than the configured leader threshold have no arrow.
 * Placement is greedy across labels. Accepted labels are never moved.
 * Other peaks incur additive penalties when stick geometry is supplied.
 * A label may cover a stick if all alternatives are more expensive.
 * Label boxes include the halo and cannot overlap while avoidance is active.
 * Disabling label overlap avoidance also disables stick penalties.
 */
public class PeakLabelLayout implements Cloneable, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Relative cost of displacing a label along the m/z axis.
     */
    private static final double MZ_SHIFT_WEIGHT = 1.5;

    private transient Runnable onChange;
    private transient OffsetCache offsets;

    /**
     * Spacing between adjacent m/z positions in Java2D units.
     */
    private double horizontalShiftStep = 3.0;

    /**
     * Returns the spacing between adjacent m/z positions in Java2D units.
     *
     * @return the current setting (default {@code 3.0})
     */
    public double getHorizontalShiftStep() {
        return horizontalShiftStep;
    }

    /**
     * Sets the spacing between adjacent m/z positions in Java2D units.
     * Use a smaller value for finer lateral placement. This follows the m/z axis even in a horizontal plot.
     *
     * @param value new setting
     * @throws IllegalArgumentException for nonpositive or nonfinite values
     */
    public void setHorizontalShiftStep(double value) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException("Invalid horizontalShiftStep: " + value);
        }
        if (horizontalShiftStep != value) {
            horizontalShiftStep = value;
            offsets = null;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Maximum number of m/z steps on each side.
     */
    private int maxHorizontalShiftSteps = 8;

    /**
     * Returns the maximum number of m/z steps on each side.
     *
     * @return the current setting (default {@code 8})
     */
    public int getMaxHorizontalShiftSteps() {
        return maxHorizontalShiftSteps;
    }

    /**
     * Sets the maximum number of m/z steps on each side.
     * Zero restricts candidates to the original m/z coordinate.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative values
     */
    public void setMaxHorizontalShiftSteps(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Invalid maxHorizontalShiftSteps: " + value);
        }
        if (maxHorizontalShiftSteps != value) {
            maxHorizontalShiftSteps = value;
            offsets = null;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Coefficient of the squared displacement in the base cost.
     */
    private double distancePenalty = 0.03;

    /**
     * Returns the coefficient of the squared displacement in the base cost.
     *
     * @return the current setting (default {@code 0.03})
     */
    public double getDistancePenalty() {
        return distancePenalty;
    }

    /**
     * Sets the coefficient of the squared displacement in the base cost.
     * Zero gives a linear displacement cost. Larger values favor shorter moves.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     */
    public void setDistancePenalty(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid distancePenalty: " + value);
        }
        if (distancePenalty != value) {
            distancePenalty = value;
            offsets = null;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Minimum displacement for showing a leader in Java2D units.
     */
    private double minimumLeaderShift = 6.0;

    /**
     * Returns the minimum displacement for showing a leader in Java2D units.
     *
     * @return the current setting (default {@code 6.0})
     */
    public double getMinimumLeaderShift() {
        return minimumLeaderShift;
    }

    /**
     * Sets the minimum displacement for showing a leader in Java2D units.
     * Measured from the preferred position, excluding the initial label offset. Zero enables leaders for every nonzero move.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     */
    public void setMinimumLeaderShift(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid minimumLeaderShift: " + value);
        }
        if (minimumLeaderShift != value) {
            minimumLeaderShift = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Minimum drawable leader length in Java2D units.
     */
    private double minimumLeaderLength = 8.0;

    /**
     * Returns the minimum drawable leader length in Java2D units.
     *
     * @return the current setting (default {@code 8.0})
     */
    public double getMinimumLeaderLength() {
        return minimumLeaderLength;
    }

    /**
     * Sets the minimum drawable leader length in Java2D units. Measured from
     * the fixed anchor to the nearest point of the placed label box, so only
     * leaders with enough room for a shaft and an arrowhead are enabled.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     */
    public void setMinimumLeaderLength(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid minimumLeaderLength: " + value);
        }
        if (minimumLeaderLength != value) {
            minimumLeaderLength = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }


    /**
     * Initializes new settings in older streams while preserving saved step sizes and penalties.
     *
     * @param in object input stream
     * @throws java.io.IOException    on an input failure
     * @throws ClassNotFoundException if a field type cannot be resolved
     */
    @Serial
    private void readObject(java.io.ObjectInputStream in)
            throws java.io.IOException, ClassNotFoundException {
        in.defaultReadObject();
        // Only old streams can omit the strictly positive lateral step.
        if (horizontalShiftStep == 0.0) {
            horizontalShiftStep = 3.0;
            maxHorizontalShiftSteps = 8;
            distancePenalty = 0.03;
            minimumLeaderShift = 6.0;
        }
        if (haloColor == null) {
            haloColor = Color.WHITE;
            haloVisible = true;
            haloWidth = 1.5;
            avoidPeaks = true;
            peakPenalty = 8.0;
            matchedPeakPenalty = 24.0;
        }
    }

    /**
     * Whether to penalize labels covering other visible sticks.
     */
    private boolean avoidPeaks = true;

    /**
     * Returns whether to penalize labels covering other visible sticks.
     *
     * @return whether to penalize labels covering other visible sticks (default {@code true})
     */
    public boolean isAvoidPeaks() {
        return avoidPeaks;
    }

    /**
     * Sets whether to penalize labels covering other visible sticks.
     *
     * @param value new setting
     */
    public void setAvoidPeaks(boolean value) {
        if (avoidPeaks != value) {
            avoidPeaks = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Cost per intersecting unmatched stick in Java2D units.
     */
    private double peakPenalty = 8.0;

    /**
     * Returns the cost per intersecting unmatched stick in Java2D units.
     *
     * @return cost per intersecting unmatched stick in Java2D units (default {@code 8.0})
     */
    public double getPeakPenalty() {
        return peakPenalty;
    }

    /**
     * Sets the cost per intersecting unmatched stick in Java2D units.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     */
    public void setPeakPenalty(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid peakPenalty: " + value);
        }
        if (peakPenalty != value) {
            peakPenalty = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Cost per intersecting matched ion stick in Java2D units.
     */
    private double matchedPeakPenalty = 24.0;

    /**
     * Returns the cost per intersecting matched ion stick in Java2D units.
     *
     * @return cost per intersecting matched ion stick in Java2D units (default {@code 24.0})
     */
    public double getMatchedPeakPenalty() {
        return matchedPeakPenalty;
    }

    /**
     * Sets the cost per intersecting matched ion stick in Java2D units.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     */
    public void setMatchedPeakPenalty(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid matchedPeakPenalty: " + value);
        }
        if (matchedPeakPenalty != value) {
            matchedPeakPenalty = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Whether to outline label glyphs.
     */
    private boolean haloVisible = true;

    /**
     * Returns whether to outline label glyphs.
     *
     * @return whether to outline label glyphs (default {@code true})
     */
    public boolean isHaloVisible() {
        return haloVisible;
    }

    /**
     * Sets whether to outline label glyphs.
     *
     * @param value new setting
     */
    public void setHaloVisible(boolean value) {
        if (haloVisible != value) {
            haloVisible = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Full outline stroke width in Java2D units, zero to disable.
     */
    private double haloWidth = 1.5;

    /**
     * Returns the full outline stroke width in Java2D units, zero to disable.
     *
     * @return full outline stroke width in Java2D units, zero to disable (default {@code 1.5})
     */
    public double getHaloWidth() {
        return haloWidth;
    }

    /**
     * Sets the full outline stroke width in Java2D units, zero to disable.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values or widths above Float.MAX_VALUE
     */
    public void setHaloWidth(double value) {
        if (!Double.isFinite(value) || value < 0 || value > Float.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid haloWidth: " + value);
        }
        if (haloWidth != value) {
            haloWidth = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Non-null label outline color.
     */
    private Color haloColor = Color.WHITE;

    /**
     * Returns the non-null label outline color.
     *
     * @return non-null label outline color (default {@code Color.WHITE})
     */
    public Color getHaloColor() {
        return haloColor;
    }

    /**
     * Sets the non-null label outline color.
     *
     * @param value new setting
     * @throws NullPointerException for a null color
     */
    public void setHaloColor(Color value) {
        java.util.Objects.requireNonNull(value, "value");
        if (!value.equals(haloColor)) {
            haloColor = value;
            if (onChange != null) {
                onChange.run();
            }
        }
    }

    /**
     * Holds the visible stick segments for a single draw. Geometry is in
     * Java2D units. Rebuild when the dataset, axes or drawing area change.
     */
    public static final class Sticks {
        private final LabelSpatialIndex index = new LabelSpatialIndex();

        /**
         * Creates an empty set of visible sticks.
         */
        public Sticks() {}

        /**
         * Indexes the visible part of a peak including its stroke width.
         *
         * @param series     series index
         * @param item       item index
         * @param matched    whether this is a matched ion
         * @param u          domain coordinate
         * @param zero       intensity baseline
         * @param tip        intensity coordinate, possibly outside the plot
         * @param width      stroke width
         * @param horizontal true for a horizontal spectrum
         * @param area       data area
         */
        public void add(int series, int item, boolean matched, double u, double zero,
                double tip, double width, boolean horizontal, Rectangle2D area) {
            if (!Double.isFinite(u) || !Double.isFinite(zero) || !Double.isFinite(tip)) return;
            double low = Math.max(Math.min(zero, tip), horizontal ? area.getMinX() : area.getMinY());
            double high = Math.min(Math.max(zero, tip), horizontal ? area.getMaxX() : area.getMaxY());
            if (high <= low) return;
            double w = Math.max(1.0, width);
            Rectangle2D box = horizontal
                    ? new Rectangle2D.Double(low, u - w / 2, high - low, w)
                    : new Rectangle2D.Double(u - w / 2, low, w, high - low);
            index.add(new LabelSpatialIndex.Entry(box, null, series, item, matched));
        }
    }

    /**
     * Finds an inclusive domain window. Unordered series require a full scan.
     * Callers still check individual x values against the axis bounds.
     *
     * @param dataset source dataset
     * @param series  series index
     * @param domain  mapped domain axis
     * @return first and last indices, with a last index of -1 for empty data
     */
    public static int[] visibleItems(XYDataset dataset, int series, ValueAxis domain) {
        int n = dataset.getItemCount(series);
        if (n == 0 || dataset.getDomainOrder() == DomainOrder.NONE) return new int[]{0, n - 1};
        return RendererUtils.findLiveItems(dataset, series, domain.getLowerBound(), domain.getUpperBound());
    }

    /**
     * Numeric format for m/z labels.
     */
    private DecimalFormat format = new DecimalFormat("0.00");
    /**
     * Whether to avoid overlapping labels.
     */
    private boolean avoidLabelOverlap = true;
    /**
     * Whether to consider offsets along the m/z axis.
     */
    private boolean allowHorizontalShift = true;
    /**
     * Whether to connect displaced labels to their peaks.
     */
    private boolean leaderLineVisible = true;
    /**
     * Minimum separation of label boxes in Java2D units.
     */
    private double labelGap = 2.0;
    /**
     * Initial distance from the peak in Java2D units.
     */
    private double labelOffset = 4.0;
    /**
     * Positive outward displacement per attempt in Java2D units.
     */
    private double shiftStep = 3.0;
    /**
     * Maximum number of outward steps per direction.
     */
    private int maxShiftSteps = 8;
    /**
     * Minimum relative intensity for automatic labels.
     */
    private double minimumRelativeIntensity = 0.02;
    /**
     * Maximum number of automatic labels per dataset.
     */
    private int maximumLabels = 100;

    /**
     * Creates a standalone layout.
     */
    public PeakLabelLayout() {}

    /**
     * Creates a layout that notifies its owner.
     *
     * @param onChange renderer callback invoked after a setting changes
     */
    public PeakLabelLayout(Runnable onChange) {
        this.onChange = onChange;
    }

    /**
     * Returns an independent copy with no renderer callback.
     *
     * @return an independent copy with no renderer callback
     */
    @Override
    public PeakLabelLayout clone() {
        return copy(null);
    }

    /**
     * Copies the settings for another renderer.
     *
     * @param listener callback for the new owner, possibly null
     * @return an independent copy
     */
    public PeakLabelLayout copy(Runnable listener) {
        try {
            PeakLabelLayout result = (PeakLabelLayout) super.clone();
            result.format = (DecimalFormat) format.clone();
            result.offsets = null;
            result.onChange = listener;
            return result;
        } catch (CloneNotSupportedException ex) {
            throw new AssertionError(ex);
        }
    }

    /**
     * Returns whether to avoid overlapping labels (default true).
     *
     * @return whether to avoid overlapping labels (default true)
     */
    public boolean isAvoidLabelOverlap() {
        return avoidLabelOverlap;
    }

    /**
     * Sets whether to avoid overlapping labels.
     *
     * @param value new setting
     */
    public void setAvoidLabelOverlap(boolean value) {
        if (avoidLabelOverlap != value) {
            avoidLabelOverlap = value;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns whether to consider offsets along the m/z axis (default true).
     *
     * @return whether to consider offsets along the m/z axis (default true)
     */
    public boolean isAllowHorizontalShift() {
        return allowHorizontalShift;
    }

    /**
     * Sets whether to consider offsets along the m/z axis.
     *
     * @param value new setting
     */
    public void setAllowHorizontalShift(boolean value) {
        if (allowHorizontalShift != value) {
            allowHorizontalShift = value;
            offsets = null;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns whether to connect displaced labels to their peaks (default true).
     *
     * @return whether to connect displaced labels to their peaks (default true)
     */
    public boolean isLeaderLineVisible() {
        return leaderLineVisible;
    }

    /**
     * Sets whether to connect displaced labels to their peaks.
     *
     * @param value new setting
     */
    public void setLeaderLineVisible(boolean value) {
        if (leaderLineVisible != value) {
            leaderLineVisible = value;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns the minimum separation of label boxes in Java2D units (default 2.0).
     *
     * @return minimum separation of label boxes in Java2D units (default 2.0)
     */
    public double getLabelGap() {
        return labelGap;
    }

    /**
     * Sets minimum separation of label boxes in Java2D units.
     *
     * @param value new setting
     * @throws IllegalArgumentException if the value is negative or nonfinite
     */
    public void setLabelGap(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid labelGap: " + value);
        }
        if (labelGap != value) {
            labelGap = value;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns the initial distance from the peak in Java2D units (default 4.0).
     *
     * @return initial distance from the peak in Java2D units (default 4.0)
     */
    public double getLabelOffset() {
        return labelOffset;
    }

    /**
     * Sets initial distance from the peak in Java2D units.
     *
     * @param value new setting
     * @throws IllegalArgumentException if the value is negative or nonfinite
     */
    public void setLabelOffset(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid labelOffset: " + value);
        }
        if (labelOffset != value) {
            labelOffset = value;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns the positive outward displacement per attempt in Java2D units (default 3.0).
     *
     * @return positive outward displacement per attempt in Java2D units (default 3.0)
     */
    public double getShiftStep() {
        return shiftStep;
    }

    /**
     * Sets positive outward displacement per attempt in Java2D units.
     *
     * @param value new setting
     * @throws IllegalArgumentException if the value is nonpositive or nonfinite
     */
    public void setShiftStep(double value) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException("Invalid shiftStep: " + value);
        }
        if (shiftStep != value) {
            shiftStep = value;
            offsets = null;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns the maximum number of outward steps per direction (default 8).
     *
     * @return maximum number of outward steps per direction (default 8)
     */
    public int getMaxShiftSteps() {
        return maxShiftSteps;
    }

    /**
     * Sets maximum number of outward steps per direction.
     *
     * @param value new setting
     * @throws IllegalArgumentException if the value is negative
     */
    public void setMaxShiftSteps(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Invalid maxShiftSteps: " + value);
        }
        if (maxShiftSteps != value) {
            maxShiftSteps = value;
            offsets = null;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns the minimum relative intensity for automatic labels (default 0.02).
     *
     * @return minimum relative intensity for automatic labels (default 0.02)
     */
    public double getMinimumRelativeIntensity() {
        return minimumRelativeIntensity;
    }

    /**
     * Sets minimum relative intensity for automatic labels.
     *
     * @param value new setting
     * @throws IllegalArgumentException if the value is negative or nonfinite
     */
    public void setMinimumRelativeIntensity(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Invalid minimumRelativeIntensity: " + value);
        }
        if (minimumRelativeIntensity != value) {
            minimumRelativeIntensity = value;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Returns the maximum number of automatic labels per dataset (default 100).
     *
     * @return maximum number of automatic labels per dataset (default 100)
     */
    public int getMaximumLabels() {
        return maximumLabels;
    }

    /**
     * Sets maximum number of automatic labels per dataset.
     *
     * @param value new setting
     * @throws IllegalArgumentException if the value is negative
     */
    public void setMaximumLabels(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Invalid maximumLabels: " + value);
        }
        if (maximumLabels != value) {
            maximumLabels = value;
            if (onChange != null) onChange.run();
        }
    }

    /**
     * Formats an m/z value with two fractional digits.
     *
     * @param mz mass-to-charge ratio
     * @return the automatic label text
     */
    public String formatMz(double mz) {
        return format.format(mz);
    }

    /**
     * Measures and places candidates across all series without changing the input.
     * Each label takes its least expensive legal position across the enabled
     * columns. Each direction has its own step size and limit.
     * With overlap avoidance disabled, the
     * supplied anchor is retained without adding a leader.
     *
     * @param g2         graphics used for text measurement
     * @param candidates labels in screen coordinates
     * @param area       available data area
     * @param horizontal whether intensity runs horizontally
     * @param inverted   whether the intensity axis is inverted
     * @return accepted labels in priority order
     */
    public List<PeakLabel> layout(Graphics2D g2, List<PeakLabel> candidates,
            Rectangle2D area, boolean horizontal, boolean inverted) {

        return layout(g2, candidates, area, horizontal, inverted, null);
    }

    /**
     * Places labels with optional visible peak geometry.
     *
     * @param g2         graphics context for measurement
     * @param candidates unplaced labels from all series
     * @param area       data area
     * @param horizontal whether intensity runs horizontally
     * @param inverted   whether the intensity axis is inverted
     * @param sticks     visible sticks, or null for label-only collision checks
     * @return accepted labels in priority order
     */
    public List<PeakLabel> layout(Graphics2D g2, List<PeakLabel> candidates,
            Rectangle2D area, boolean horizontal, boolean inverted, Sticks sticks) {
        List<PeakLabel> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparingInt(
                        (PeakLabel l) -> switch (l.getKind()) {
                            case ION -> 0;
                            case ITEM, BASELINE -> 1;
                            case AUTO -> 2;
                        })
                .thenComparingDouble(l -> -Math.abs(l.getIntensity()))
                .thenComparingInt(PeakLabel::getSeries)
                .thenComparingInt(PeakLabel::getItem));
        List<PeakLabel> result = new ArrayList<>();
        LabelSpatialIndex occupied = new LabelSpatialIndex();
        int automatic = 0;
        Graphics2D g = (Graphics2D) g2.create();
        try {
            for (PeakLabel l : sorted) {
                boolean auto = l.getKind() == PeakLabel.Kind.AUTO;
                if (auto && automatic >= maximumLabels) break;
                if (auto && l.getRelativeIntensity() < minimumRelativeIntensity) continue;
                if (l.getText().isBlank())
                    continue;
                g.setFont(l.getFont());
                Shape shape = TextUtils.calculateRotatedStringBounds(l.getText(), g,
                        (float) l.getLabelX(), (float) l.getLabelY(), l.getTextAnchor(),
                        l.getAngle(), l.getRotationAnchor());
                if (shape == null)
                    continue;
                Rectangle2D box = shape.getBounds2D();
                if (haloVisible && haloWidth > 0) {
                    box.setRect(box.getX() - haloWidth / 2, box.getY() - haloWidth / 2,
                            box.getWidth() + haloWidth, box.getHeight() + haloWidth);
                }
                if (box.isEmpty() || box.getWidth() > area.getWidth()
                        || box.getHeight() > area.getHeight()) continue;
                double direction = (horizontal ? 1 : -1) * (inverted ? -1 : 1)
                        * (l.getIntensity() < 0 ? -1 : 1);
                PeakLabel placed = place(l, box, occupied, area, horizontal, direction, sticks);
                if (placed == null) continue;
                result.add(placed);
                if (auto) {
                    automatic++;
                }
            }
        } finally {
            g.dispose();
        }
        return List.copyOf(result);
    }

    /**
     * One relative position, independent of the label's font and width.
     */
    private static final class Offset {

        final int column;
        final int row;
        final double lateral;
        final double outward;
        final double cost;

        Offset(int column, int row, double xStep, double yStep, double weight) {
            this.column = column;
            this.row = row;
            lateral = column * xStep;
            outward = row * yStep;
            double squared = weight == 0 ? 0 : weight * (lateral * lateral + outward * outward);
            cost = outward + MZ_SHIFT_WEIGHT * Math.abs(lateral) + squared;
        }
    }

    /**
     * Merges cost-ordered columns. The first row of a column unlocks the
     * next column on the same side. All edges have nonnegative incremental
     * cost. Save the visited prefix so later labels reuse the same order.
     * Very large configured step counts do not require an upfront array.
     */
    private final class OffsetCache {
        private final List<Offset> ordered = new ArrayList<>();
        private final PriorityQueue<Offset> pending = new PriorityQueue<>(
                Comparator.comparingDouble((Offset o) -> o.cost)
                        .thenComparingInt(o -> Math.abs(o.column))
                        .thenComparingInt(o -> o.column)
                        .thenComparingInt(o -> o.row));

        OffsetCache() {
            offer(0, 0);
        }

        private void offer(int column, int row) {
            pending.add(new Offset(column, row, horizontalShiftStep, shiftStep, distancePenalty));
        }

        Offset at(int index) {
            if (index < ordered.size()) return ordered.get(index);
            Offset next = pending.poll();
            if (next == null) return null;
            ordered.add(next);
            if (next.row < maxShiftSteps) offer(next.column, next.row + 1);
            if (next.row == 0 && allowHorizontalShift
                    && Math.abs(next.column) < maxHorizontalShiftSteps) {
                if (next.column <= 0) offer(next.column - 1, 0);
                if (next.column >= 0) offer(next.column + 1, 0);
            }
            return next;
        }
    }

    /**
     * Minimum base cost is a lower bound on total cost because all stick
     * penalties are nonnegative. Test further positions only while they
     * can beat the current result. Reserve the winning rectangle once.
     */
    private PeakLabel place(PeakLabel label, Rectangle2D box, LabelSpatialIndex occupied,
            Rectangle2D area, boolean horizontal, double direction, Sticks sticks) {
        if (!avoidLabelOverlap) {
            return label.placed(label.getLabelX(), label.getLabelY(), box, false);
        }
        if (offsets == null) offsets = new OffsetCache();
        double bestCost = Double.POSITIVE_INFINITY;
        double bestDx = 0, bestDy = 0;
        Rectangle2D trial = new Rectangle2D.Double();
        for (int index = 0; ; index++) {
            Offset offset = offsets.at(index);
            if (offset == null || offset.cost >= bestCost)
                break;
            double forward = direction * offset.outward;
            double dx = horizontal ? forward : offset.lateral;
            double dy = horizontal ? offset.lateral : forward;
            trial.setRect(box.getX() + dx, box.getY() + dy, box.getWidth(), box.getHeight());
            if (!area.contains(trial) || !occupied.query(trial).isEmpty()) continue;

            double cost = offset.cost;
            if (avoidPeaks && sticks != null) {
                for (LabelSpatialIndex.Entry e : sticks.index.query(trial)) {
                    if (e.series == label.getSeries() && e.item == label.getItem()) continue;
                    cost += e.matched ? matchedPeakPenalty : peakPenalty;
                    if (cost >= bestCost) break;
                }
            }
            if (cost >= bestCost) continue;
            bestCost = cost;
            bestDx = dx;
            bestDy = dy;
            if (cost == offset.cost) break;
        }
        if (!Double.isFinite(bestCost)) return null;
        Rectangle2D best = new Rectangle2D.Double(box.getX() + bestDx, box.getY() + bestDy,
                box.getWidth(), box.getHeight());
        occupied.add(new Rectangle2D.Double(best.getX() - labelGap, best.getY() - labelGap,
                best.getWidth() + 2 * labelGap, best.getHeight() + 2 * labelGap), label);
        boolean leader = leaderLineVisible && (bestDx != 0 || bestDy != 0)
                && Math.hypot(bestDx, bestDy) >= minimumLeaderShift
                && leaderLength(label, best) >= minimumLeaderLength;

        return label.placed(label.getLabelX() + bestDx, label.getLabelY() + bestDy, best, leader);
    }

    /**
     * Returns the drawable leader length: the distance from the fixed anchor
     * to the nearest point of the placed label box. This mirrors the geometry
     * used by the renderer for the shaft and arrowhead.
     */
    private static double leaderLength(PeakLabel label, Rectangle2D box) {
        double x = Math.max(box.getMinX(), Math.min(label.getAnchorX(), box.getMaxX()));
        double y = Math.max(box.getMinY(), Math.min(label.getAnchorY(), box.getMaxY()));
        return Math.hypot(x - label.getAnchorX(), y - label.getAnchorY());
    }


    /**
     * Places automatic labels for a single series using the primary axes.
     *
     * @param g2        graphics context
     * @param labelFont automatic label font
     * @param dataset   peak data
     * @param series    series index
     * @param dataArea  drawing area
     * @param plot      owning plot
     * @return accepted automatic labels
     */
    public List<PeakLabel> layout(Graphics2D g2, Font labelFont, XYDataset dataset,
            int series, Rectangle2D dataArea, XYPlot plot) {
        ValueAxis domain = plot.getDomainAxis();
        ValueAxis range = plot.getRangeAxis();
        boolean horizontal = plot.getOrientation() == PlotOrientation.HORIZONTAL;
        List<PeakLabel> labels = new ArrayList<>();
        double limit = Math.max(Math.abs(range.getLowerBound()), Math.abs(range.getUpperBound()));
        int[] window = visibleItems(dataset, series, domain);
        Sticks sticks = avoidPeaks && avoidLabelOverlap ? new Sticks() : null;
        double zero = range.valueToJava2D(0, dataArea, plot.getRangeAxisEdge());
        Object key = dataset.getSeriesKey(series);
        boolean matched = key instanceof SeriesType && key != SeriesType.mz;
        for (int i = window[0]; i <= window[1]; i++) {
            double x = dataset.getXValue(series, i);
            double y = dataset.getYValue(series, i);
            if (!domain.getRange().contains(x) || !Double.isFinite(y)) continue;
            double u = domain.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
            double v = range.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
            if (sticks != null) sticks.add(series, i, matched, u, zero, v, 1, horizontal, dataArea);
            if (!range.getRange().contains(y)) continue;
            labels.add(automatic(series, i, x, y, limit == 0 ? 0 : Math.abs(y) / limit,
                    horizontal ? v : u, horizontal ? u : v, horizontal, range.isInverted(),
                    labelFont, Color.BLACK));
        }
        return layout(g2, labels, dataArea, horizontal, range.isInverted(), sticks);
    }

    /**
     * Creates a candidate pointing away from zero along the intensity axis.
     *
     * @param series     series index
     * @param item       peak index
     * @param mz         mass-to-charge ratio
     * @param intensity  peak intensity
     * @param relative   relative intensity
     * @param x          tip x coordinate
     * @param y          tip y coordinate
     * @param horizontal whether intensity runs horizontally
     * @param inverted   whether intensity is inverted
     * @param font       label font
     * @param paint      label paint
     * @return an automatic candidate
     */
    public PeakLabel automatic(int series, int item, double mz, double intensity,
            double relative, double x, double y, boolean horizontal, boolean inverted,
            Font font, Paint paint) {
        boolean positive = (intensity >= 0) != inverted;
        double delta = positive ? labelOffset : -labelOffset;
        TextAnchor anchor = horizontal
                ? (positive ? TextAnchor.CENTER_LEFT : TextAnchor.CENTER_RIGHT)
                : (positive ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER);
        return new PeakLabel(series, item, mz, intensity, relative, formatMz(mz), x, y,
                horizontal ? x + delta : x, horizontal ? y : y - delta, PeakLabel.Kind.AUTO,
                font, paint, anchor, 0, TextAnchor.CENTER, null, false);
    }
}
