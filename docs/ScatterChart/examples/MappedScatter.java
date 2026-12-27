import pdk.chart.ScatterChart;
import pdk.chart.data.general.DatasetUtils;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.xy.PointSizeMode;

import java.awt.Color;

public final class MappedScatter {
    static ScatterChart createChart() {
        var data = DatasetUtils.scatter("Stores")
                .x(new double[]{10, 14, 17, 22, 25, 29, 32, 37})
                .y(new double[]{24, 18, 35, 28, 47, 37, 53, 44})
                .sizeValues(new double[]{25, 100, 36, 81, 144, 49, 64, 121})
                .colorValues(new double[]{2, 8, 3, 7, 9, 4, 6, 1})
                .build();

        var chart = new ScatterChart(data, "Visitors (hundreds)", "Revenue (k)")
                .withSizeLabel("Orders")
                .withColorBarLabel("Rating")
                .withHoverData("Store", new String[]{"A", "B", "C", "D", "E", "F", "G", "H"})
                .withSizeMode(PointSizeMode.AREA)
                .withMaxPointSize(32)
                .withOpacity(0.85f);
        PlotlyChartTheme.INSTANCE.apply(chart);
        chart.withColorScale(new Color(0x4338CA), new Color(0x0284C7),
                        new Color(0x059669))
                .withColorRange(0, 10)
                .withColorBarWidth(14);
        chart.withDomainAxisMargin(0.1, 0.1)
                .withRangeAxisMargin(0.12, 0.12);
        return chart;
    }

    static void main() {
        createChart().show(760, 440);
    }
}

