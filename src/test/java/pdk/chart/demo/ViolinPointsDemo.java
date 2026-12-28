package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;
import pdk.chart.swing.ChartPanel;

import javax.swing.*;
import java.awt.*;

/**
 * Compares the four observation layers on the same distribution.
 * Q1 = 8, Q3 = 12 and IQR = 4. Both 20 and 27 exceed 18, but only
 * 27 exceeds 24 and receives a ring in SUSPECTED_OUTLIERS mode.
 */
public final class ViolinPointsDemo {
    private ViolinPointsDemo() {}

    static DefaultViolinCategoryDataset<String, String> createDataset() {
        DefaultViolinCategoryDataset<String, String> data = new DefaultViolinCategoryDataset<>();
        data.add(new double[]{
                4, 5, 6, 7, 8, 8, 9, 9, 10, 10,
                10, 11, 11, 12, 12, 12, 13, 14, 20, 27
        }, "Sample", "Sample");
        return data;
    }

    /**
     * Creates one chart with the default point position and jitter.
     *
     * @param data shared sample and density estimate
     * @param mode observation layer
     * @return the configured chart
     */
    public static CategoryViolinChart createChart(
            DefaultViolinCategoryDataset<String, String> data, ViolinPoints mode) {
        CategoryViolinChart chart = new CategoryViolinChart(data, null, null, false)
                .withInner(ViolinInner.NONE)
                .withPoints(mode)
                .withPointSize(10)
                .withFillAlpha(0.35f)
                // ALL reserves an extra 40% of the slot for the marker strip.
                .withViolinWidth(mode == ViolinPoints.ALL ? 0.84 : 0.60);
        PlotlyChartTheme.INSTANCE.apply(chart);
        chart.getDomainAxis().withVisible(false).withLowerMargin(0).withUpperMargin(0);
        var axis = chart.getRangeAxisAsNumber();
        axis.setRange(0, 30);
        axis.setTickUnit(new NumberTickUnit(2));
        var blue = new Color(0x356AE6);
        chart.setSeriesPaint(0, blue);
        chart.getRenderer().setSeriesOutlinePaint(0, blue);
        return chart;
    }

    /**
     * Builds a side-by-side comparison without recomputing the KDE.
     *
     * @return a panel with one chart per mode
     */
    public static JPanel createDemoPanel() {
        var data = createDataset();
        var panel = new JPanel(new GridLayout(1, 0, 8, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        for (var mode : ViolinPoints.values()) {
            var column = new JPanel(new BorderLayout(0, 8));
            column.setBackground(Color.WHITE);
            var label = new JLabel(mode.name(), SwingConstants.CENTER);
            label.setForeground(new Color(0x233A60));
            label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            column.add(label, BorderLayout.NORTH);
            var view = new ChartPanel(createChart(data, mode));
            view.setMinimumDrawWidth(1);
            view.setPreferredSize(new Dimension(285, 480));
            column.add(view, BorderLayout.CENTER);
            panel.add(column);
        }
        return panel;
    }

    static void main() {
        SwingUtilities.invokeLater(() -> {
            var frame = new JFrame("ViolinPoints");
            frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            frame.setContentPane(createDemoPanel());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

