package pdk.chart.demo;

import pdk.chart.VolcanoChart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.io.IOException;

/**
 * Dash Bio volcano plot with larger points and thicker threshold lines.
 */
public final class VolcanoPlotDemo2 {

    /**
     * Reuses the data, theme and axis settings of the first example.
     *
     * @return a chart with 10-unit points and dashed threshold lines
     * @throws IOException if the data cannot be loaded
     */
    public static VolcanoChart createChart() throws IOException {
        return VolcanoPlotDemo1.createChart()
                .withPointSize(10)
                .withHighlightSize(10)
                .withEffectSizeLineStyle(Color.GRAY, dashed(4f))
                .withPValueLineStyle(Color.GRAY, dashed(2f));
    }

    private static BasicStroke dashed(float width) {
        return new BasicStroke(width, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER, 10f, new float[]{9f, 9f}, 0f);
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(1100, 640);
    }
}