package pdk.chart.demo.plotly;

import pdk.chart.ScatterChart;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.swing.ChartPanel;

import javax.swing.*;

/**
 * Iris sepals with color for petal width and area for petal length.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 01 Jul 2026, 10:29
 */
public class Scatter5 {

    private Scatter5() {}

    private static ScatterChart createChart() {
        var iris = new IrisScatterData();
        var data = iris.sepals()
                .sizeValues(iris.petalLength())
                .colorValues(iris.petalWidth())
                .build();

        var chart = new ScatterChart(data, "sepal_width", "sepal_length")
                .withSizeLabel("petal_length")
                .withColorBarLabel("petal_width")
                .withMaxPointSize(24)
                .withOpacity(0.8f);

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