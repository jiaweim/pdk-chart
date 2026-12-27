package pdk.chart.demo.plotly;

import pdk.chart.ScatterChart;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.swing.ChartPanel;

import javax.swing.*;

/**
 * Iris sepal measurements grouped by species, with area proportional to petal length.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 28 Jun 2026, 10:47
 */
public class Scatter3 {

    private Scatter3() {}

    private static ScatterChart createChart() {
        var iris = new IrisScatterData();
        var data = iris.sepals()
                .seriesNames(iris.species())
                .sizeValues(iris.petalLength())
                .build();

        var chart = new ScatterChart(data, "sepal_width", "sepal_length")
                .withSeriesLabel("species")
                .withSizeLabel("petal_length")
                .withHoverData("petal_width", iris.petalWidth())
                .withOpacity(0.7f);

        PlotlyChartTheme.INSTANCE.apply(chart);
        return chart;
    }

    /**
     * Creates a panel for the Iris example.
     *
     * @return a panel displaying the interactive scatter plot
     */
    public static JPanel createDemoPanel() {
        return new ChartPanel(createChart());
    }

    static void main() {
        createChart().show();
    }
}