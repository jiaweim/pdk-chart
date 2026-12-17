package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.JChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.model.PlotlyChartTheme;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;

/** Demonstrates temporary registration of the theme during chart creation. */
public final class PlotlyViolinDemo {
    private PlotlyViolinDemo() {
    }

    /** Creates a two-category chart with synthetic data.
     * @return a chart without a title or legend
     */
    public static CategoryViolinChart createChart() {
        var data = new DefaultViolinCategoryDataset<String, String>();
        data.add(new double[]{1, 2, 2.5, 3, 3, 3.2, 4, 5, 6}, "Score", "A");
        data.add(new double[]{2, 3, 4, 5, 5, 5.2, 5.5, 6, 7}, "Score", "B");
        var previous = JChart.getChartTheme();
        JChart.setChartTheme(PlotlyChartTheme.INSTANCE);
        try {
            return new CategoryViolinChart(data, "Group", "Score", false);
        } finally {
            JChart.setChartTheme(previous);
        }
    }

    /** Displays or exports the chart.
     * @param args optional PNG destination
     * @throws IOException if export fails
     */
    public static void main(String[] args) throws IOException {
        var chart = createChart();
        if (args.length == 0) {
            SwingUtilities.invokeLater(() -> chart.show(680, 440));
        } else {
            ImageIO.write(chart.createBufferedImage(680, 440), "png", new File(args[0]));
        }
    }
}