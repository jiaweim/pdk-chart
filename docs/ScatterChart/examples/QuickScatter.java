import pdk.chart.ScatterChart;
import pdk.chart.model.PlotlyChartTheme;

public final class QuickScatter {
    static ScatterChart createChart() {
        double[] x = {0, 1, 2, 3, 4};
        double[] y = {0, 1, 4, 9, 16};
        var chart = new ScatterChart(x, y, "x", "y");
        PlotlyChartTheme.INSTANCE.apply(chart);
        return chart;
    }

    static void main() {
        createChart().show(760, 440);
    }
}

