package pdk.chart.demo;

import pdk.chart.ScatterChart;
import pdk.chart.data.general.DatasetUtils;
import pdk.chart.data.xy.XYZDataset;
import pdk.chart.renderer.xy.PointSizeUnit;
import pdk.chart.swing.ApplicationFrame;
import pdk.chart.swing.ChartPanel;
import pdk.chart.swing.UIUtils;

import javax.swing.*;
import java.awt.*;

/**
 * Demonstrates independent visibility controls for three bubble series.
 */
public class HideSeriesDemo3 extends ApplicationFrame {

    /**
     * Creates the demo window.
     *
     * @param title the window title
     */
    public HideSeriesDemo3(String title) {
        super(title);
        setContentPane(createDemoPanel());
    }

    private static XYZDataset<String> createSampleDataset() {
        return DatasetUtils.<String>xyz()
                .addSeries("Series 1",
                        new double[]{2.1, 2.3, 2.3},
                        new double[]{14.1, 11.1, 10.0},
                        new double[]{2.4, 2.7, 2.7})
                .addSeries("Series 2",
                        new double[]{2.2, 2.2, 1.8},
                        new double[]{14.1, 11.1, 10.0},
                        new double[]{2.2, 2.2, 2.2})
                .addSeries("Series 3",
                        new double[]{1.8, 1.9, 2.3, 3.8},
                        new double[]{5.4, 4.1, 4.1, 25.0},
                        new double[]{2.1, 2.2, 1.6, 4.0})
                .build();
    }

    private static ScatterChart createChart(XYZDataset<?> dataset) {
        ScatterChart chart = ScatterChart.bubble(
                dataset, "X", "Y", "Hide Series Demo 3", PointSizeUnit.RANGE_AXIS);
        chart.setPannable(true, true);
        return chart;
    }

    /**
     * Creates a chart panel with one checkbox per series.
     *
     * @return the panel for use in the demo browser or a standalone window
     */
    public static JPanel createDemoPanel() {
        XYZDataset<String> dataset = createSampleDataset();
        ScatterChart chart = createChart(dataset);
        DemoPanel panel = new DemoPanel(new BorderLayout());
        panel.addChart(chart);

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setMouseWheelEnabled(true);
        chartPanel.setPreferredSize(new Dimension(500, 270));
        panel.add(chartPanel, BorderLayout.CENTER);

        JPanel controls = new JPanel();
        for (int i = 0; i < dataset.getSeriesCount(); i++) {
            int series = i;
            JCheckBox box = new JCheckBox(dataset.getSeriesKey(series),
                    chart.isSeriesVisible(series));
            box.addItemListener(e -> chart.setSeriesVisible(series, box.isSelected()));
            controls.add(box);
        }
        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    static void main() {
        HideSeriesDemo3 demo = new HideSeriesDemo3("HideSeriesDemo3.java");
        demo.pack();
        UIUtils.centerFrameOnScreen(demo);
        demo.setVisible(true);
    }
}
