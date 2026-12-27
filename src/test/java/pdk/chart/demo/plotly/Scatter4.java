package pdk.chart.demo.plotly;

import pdk.chart.ScatterChart;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.swing.ChartPanel;

import javax.swing.*;

/**
 * Iris sepal measurements colored by petal length.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 01 Jul 2026, 10:29
 */
public class Scatter4 {

    /**
     * Creates a demo instance.
     */
    public Scatter4() {}

    private static ScatterChart createChart() {
        var iris = new IrisScatterData();
        var data = iris.sepals()
                .colorValues(iris.petalLength())
                .build();

        var chart = new ScatterChart(data, "sepal_width", "sepal_length")
                .withColorBarLabel("petal_length");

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