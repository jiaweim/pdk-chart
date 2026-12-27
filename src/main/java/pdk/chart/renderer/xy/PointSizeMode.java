package pdk.chart.renderer.xy;

/**
 * Determines how positive observation values encode marker size.
 * Scatter datasets use the independent size column. The bubble factory also accepts Z.
 * A minimum point size may clamp small positive values.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @see XYLineAndShapeRenderer#setSizeMode(PointSizeMode)
 * @see PointSizeUnit
 * @since 27 Dec 2026, 4:41 PM
 */
public enum PointSizeMode {

    /**
     * Area is proportional to the size value for circular bubbles on a linear scale.
     */
    AREA,

    /**
     * Diameter is proportional to the size value on a linear scale.
     */
    DIAMETER
}

