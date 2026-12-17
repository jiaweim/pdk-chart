package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.io.IOException;

/**
 * Reproduces px.violin(px.data.tips(), y="total_bill", box=True, points="all").
 */
public final class ViolinDemo2 {

    /**
     * Adds an inner box plot and displays every observation beside the violin.
     * The renderer supplies the default point position and jitter for ALL.
     *
     * @return the styled chart of total bills
     * @throws IOException if the bundled tips data cannot be read
     */
    public static CategoryViolinChart createChart() throws IOException {
        return ViolinDemo1.createChart()
                .withInner(ViolinInner.BOX)
                .withPoints(ViolinPoints.ALL);
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}