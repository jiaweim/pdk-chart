package pdk.chart.ms.label;

import pdk.chart.text.TextAnchor;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.Objects;

/**
 * A peak label in Java2D user coordinates for one rendering pass.
 * The peak anchor remains fixed when the text is moved.
 */
public final class PeakLabel {
    /**
     * Label sources in decreasing placement priority.
     */
    public enum Kind {
        /**
         * A matched ion, such as b3, y5, c7.
         */
        ION,
        /**
         * A user-supplied peak label.
         */
        ITEM,
        /**
         * A user-supplied baseline label.
         */
        BASELINE,
        /**
         * An automatically formatted mass-to-charge ratio (m/z).
         */
        AUTO
    }

    private final int series;
    private final int item;
    private final double mz;
    private final double intensity;
    private final double relativeIntensity;
    private final String text;
    private final double anchorX;
    private final double anchorY;
    private final double labelX;
    private final double labelY;
    private final Kind kind;
    private final Font font;
    private final Paint paint;
    private final TextAnchor textAnchor;
    private final double angle;
    private final TextAnchor rotationAnchor;
    private final Rectangle2D bounds;
    private final boolean leader;

    /**
     * Creates an unmeasured automatic label with bottom-center alignment.
     *
     * @param series            zero-based series index
     * @param item              zero-based item index within the series
     * @param mz                mass-to-charge ratio
     * @param intensity         peak intensity
     * @param relativeIntensity absolute intensity relative to the visible range limit
     * @param text              display text
     * @param anchorX           peak or baseline x coordinate
     * @param anchorY           peak or baseline y coordinate
     * @param labelX            text anchor x coordinate
     * @param labelY            text anchor y coordinate
     */
    public PeakLabel(int series,
            int item,
            double mz,
            double intensity,
            double relativeIntensity,
            String text,
            double anchorX,
            double anchorY,
            double labelX,
            double labelY) {
        this(series, item, mz, intensity, relativeIntensity, text, anchorX, anchorY,
                labelX, labelY, Kind.AUTO, new Font(Font.SANS_SERIF, Font.PLAIN, 10),
                Color.BLACK, TextAnchor.BOTTOM_CENTER, 0, TextAnchor.CENTER, null, false);
    }

    /**
     * Creates a candidate or a measured label with its drawing attributes.
     *
     * @param series            zero-based series index
     * @param item              zero-based item index within the series
     * @param mz                mass-to-charge ratio
     * @param intensity         peak intensity
     * @param relativeIntensity absolute intensity relative to the visible range limit
     * @param text              display text
     * @param anchorX           peak or baseline x coordinate
     * @param anchorY           peak or baseline y coordinate
     * @param labelX            text anchor x coordinate
     * @param labelY            text anchor y coordinate
     * @param kind              source of the label
     * @param font              text font
     * @param paint             text and leader paint
     * @param textAnchor        text alignment
     * @param angle             rotation angle in radians
     * @param rotationAnchor    rotation origin within the text
     * @param bounds            axis-aligned text bounds, or null before measurement
     * @param leader            whether to connect the peak to the label
     */
    public PeakLabel(int series,
            int item,
            double mz,
            double intensity,
            double relativeIntensity,
            String text,
            double anchorX,
            double anchorY,
            double labelX,
            double labelY,
            Kind kind,
            Font font,
            Paint paint,
            TextAnchor textAnchor,
            double angle,
            TextAnchor rotationAnchor,
            Rectangle2D bounds,
            boolean leader) {
        this.series = series;
        this.item = item;
        this.mz = mz;
        this.intensity = intensity;
        this.relativeIntensity = relativeIntensity;
        this.text = Objects.requireNonNull(text);
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.labelX = labelX;
        this.labelY = labelY;
        this.kind = Objects.requireNonNull(kind);
        this.font = Objects.requireNonNull(font);
        this.paint = Objects.requireNonNull(paint);
        this.textAnchor = Objects.requireNonNull(textAnchor);
        this.angle = angle;
        this.rotationAnchor = Objects.requireNonNull(rotationAnchor);
        this.bounds = bounds == null ? null : (Rectangle2D) bounds.clone();
        this.leader = leader;
    }

    PeakLabel placed(double x, double y, Rectangle2D box, boolean connect) {
        return new PeakLabel(series, item, mz, intensity, relativeIntensity, text,
                anchorX, anchorY, x, y, kind, font, paint, textAnchor, angle,
                rotationAnchor, box, connect);
    }

    /**
     * Returns the zero-based series index.
     *
     * @return zero-based series index
     */
    public int getSeries() {
        return series;
    }

    /**
     * Returns the zero-based item index within the series.
     *
     * @return zero-based item index within the series
     */
    public int getItem() {
        return item;
    }

    /**
     * Returns the mass-to-charge ratio.
     *
     * @return mass-to-charge ratio
     */
    public double getMz() {
        return mz;
    }

    /**
     * Returns the peak intensity.
     *
     * @return peak intensity
     */
    public double getIntensity() {
        return intensity;
    }

    /**
     * Returns the absolute intensity relative to the visible range limit.
     *
     * @return absolute intensity relative to the visible range limit
     */
    public double getRelativeIntensity() {
        return relativeIntensity;
    }

    /**
     * Returns the display text.
     *
     * @return display text
     */
    public String getText() {
        return text;
    }

    /**
     * Returns the peak or baseline x coordinate.
     *
     * @return peak or baseline x coordinate
     */
    public double getAnchorX() {
        return anchorX;
    }

    /**
     * Returns the peak or baseline y coordinate.
     *
     * @return peak or baseline y coordinate
     */
    public double getAnchorY() {
        return anchorY;
    }

    /**
     * Returns the text anchor x coordinate.
     *
     * @return text anchor x coordinate
     */
    public double getLabelX() {
        return labelX;
    }

    /**
     * Returns the text anchor y coordinate.
     *
     * @return text anchor y coordinate
     */
    public double getLabelY() {
        return labelY;
    }

    /**
     * Returns the source of the label.
     *
     * @return source of the label
     */
    public Kind getKind() {
        return kind;
    }

    /**
     * Returns the text font.
     *
     * @return text font
     */
    public Font getFont() {
        return font;
    }

    /**
     * Returns the text and leader paint.
     *
     * @return text and leader paint
     */
    public Paint getPaint() {
        return paint;
    }

    /**
     * Returns the text alignment.
     *
     * @return text alignment
     */
    public TextAnchor getTextAnchor() {
        return textAnchor;
    }

    /**
     * Returns the rotation angle in radians.
     *
     * @return rotation angle in radians
     */
    public double getAngle() {
        return angle;
    }

    /**
     * Returns the rotation origin within the text.
     *
     * @return rotation origin within the text
     */
    public TextAnchor getRotationAnchor() {
        return rotationAnchor;
    }

    /**
     * Returns the axis-aligned text bounds, or null before measurement.
     *
     * @return axis-aligned text bounds, or null before measurement
     */
    public Rectangle2D getBounds() {
        return bounds == null ? null : (Rectangle2D) bounds.clone();
    }

    /**
     * Returns whether to connect the peak to the label.
     *
     * @return whether to connect the peak to the label
     */
    public boolean hasLeader() {
        return leader;
    }
}
