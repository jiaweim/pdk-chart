package pdk.chart.demo;


import pdk.chart.Chart;
import pdk.chart.api.RectangleEdge;
import pdk.chart.axis.NumberAxis;
import pdk.chart.data.xy.DefaultXYZDataset;
import pdk.chart.data.xy.XYZDataset;
import pdk.chart.legend.PaintScaleLegend;
import pdk.chart.plot.XYPlot;
import pdk.chart.renderer.LookupPaintScale;
import pdk.chart.renderer.xy.XYBlockRenderer;
import pdk.chart.swing.ChartPanel;

import javax.swing.*;
import java.awt.*;

public class HeatmapExample extends JFrame {

    public HeatmapExample() {
        super("Plotly Custom Heatmap in JFreeChart");

        // 1. 准备数据 (这里用模拟数据代替从 JSON 加载的 z 矩阵)
        // 实际使用时，请将 figure.z 解析为 double[][] zMatrix
        double[][] zMatrix = generateSampleData();
        XYZDataset dataset = createXYZDataset(zMatrix);

        // 2. 创建自定义的 PaintScale (对应 Plotly 的 colorscale)
        LookupPaintScale paintScale = createCustomPaintScale(zMatrix);

        // 3. 创建渲染器
        XYBlockRenderer renderer = new XYBlockRenderer();
        renderer.setPaintScale(paintScale);
        renderer.setBlockWidth(1.0);  // 每个块的宽度
        renderer.setBlockHeight(1.0); // 每个块的高度

        // 4. 创建 Plot 和图表
        NumberAxis xAxis = new NumberAxis("X");
        NumberAxis yAxis = new NumberAxis("Y");
        XYPlot plot = new XYPlot(dataset, xAxis, yAxis, renderer);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setDomainGridlinesVisible(false);
        plot.setRangeGridlinesVisible(false);
        plot.setOutlinePaint(null);

        Chart chart = new Chart("Custom Heatmap", Chart.DEFAULT_TITLE_FONT, plot, false);
        chart.setBackgroundPaint(Color.WHITE);

        // 5. 添加颜色图例 (PaintScaleLegend)
        NumberAxis scaleAxis = new NumberAxis("Z Value");
        PaintScaleLegend legend = new PaintScaleLegend(paintScale, scaleAxis);
        legend.setPosition(RectangleEdge.RIGHT);
        legend.setMargin(5.0, 5.0, 5.0, 5.0);
        legend.setAxisOffset(2.0);
        chart.addSubtitle(legend);

        // 6. 显示
        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(800, 600));
        setContentPane(panel);
        pack();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    /** 将 Z 值矩阵转换为 JFreeChart 需要的 XYZDataset */
    private static XYZDataset createXYZDataset(double[][] zMatrix) {
        int rows = zMatrix.length;
        int cols = zMatrix[0].length;
        double[][] data = new double[3][rows * cols];

        int idx = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                data[0][idx] = c;          // X 坐标 (列索引)
                data[1][idx] = r;          // Y 坐标 (行索引)
                data[2][idx] = zMatrix[r][c]; // Z 值
                idx++;
            }
        }

        DefaultXYZDataset dataset = new DefaultXYZDataset();
        dataset.addSeries("Heatmap", data);
        return dataset;
    }

    /** 创建与 Plotly colorscale 对应的 LookupPaintScale */
    private static LookupPaintScale createCustomPaintScale(double[][] zMatrix) {
        // 计算 Z 值的实际范围
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (double[] row : zMatrix) {
            for (double v : row) {
                minZ = Math.min(minZ, v);
                maxZ = Math.max(maxZ, v);
            }
        }

        // 初始化 PaintScale，默认颜色设为灰色
        LookupPaintScale scale = new LookupPaintScale(minZ, maxZ, Color.GRAY);

        // Plotly 提供的颜色断点 (归一化位置 0.0 ~ 1.0)
        double[] positions = {0.0, 0.111111111111, 0.222222222222, 0.333333333333,
                0.444444444444, 0.555555555556, 0.666666666667,
                0.777777777778, 0.888888888889, 1.0};

        // 对应的 RGB 颜色
        Color[] colors = {
                new Color(165, 0, 38),
                new Color(215, 48, 39),
                new Color(244, 109, 67),
                new Color(253, 174, 97),
                new Color(254, 224, 144),
                new Color(224, 243, 248),
                new Color(171, 217, 233),
                new Color(116, 173, 209),
                new Color(69, 117, 180),
                new Color(49, 54, 149)
        };

        // 将归一化位置映射到实际的 Z 值范围，并添加颜色断点
        double range = maxZ - minZ;
        for (int i = 0; i < positions.length; i++) {
            double zValue = minZ + positions[i] * range;
            scale.add(zValue, colors[i]);
        }

        return scale;
    }

    /** 生成模拟的二维数据矩阵 (仅供演示) */
    private static double[][] generateSampleData() {
        int rows = 50;
        int cols = 50;
        double[][] data = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                // 生成一个简单的二维波形，让热力图有视觉层次
                data[r][c] = Math.sin(r / 5.0) * Math.cos(c / 5.0) * 10 + 10;
            }
        }
        return data;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(HeatmapExample::new);
    }
}