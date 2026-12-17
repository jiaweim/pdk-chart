Proteomics chart library
==========

Overview
--------
pdk-chart is a chart library modified from JFreeChart. It adds features related to proteomics data visualization and fluent-style APIs.

pdk-chart requires JDK 25 or later.

For Developers
--------------

### Using pdk-chart
To use pdk-chart in your projects, add the following dependency to your build tool:

```xml
<dependency>
    <groupId>io.github.jiaweim</groupId>
    <artifactId>pdk-chart</artifactId>
    <version>2.10.0</version>
</dependency>
```

## Chart Types

- Scatter
- Line Chart
- Bar Chart
- Pie Chart
- Bubble Chart
- Box Plot
- Histogram
- Violin Plot
- Heatmap
- Radar Chart
- Polar Chart

### Renderer

#### Shape Lookup Fallback Chain

1. Explicit per-series shape (`getSeriesShape`).
2. If null and `autoPopulateSeriesShape` is on → pull next shape from `DrawingSupplier`.
3. Otherwise → `defaultShape`.

> [!TIP]
>
> To configure the `defaultShape` property, you must disable `autoPopulateSeriesShape` first, which defaults to `true`.

### Scatter

```java
ScatterChart chart = new ScatterChart(
        new double[]{
                10.0, 8.07, 13.0, 9.05, 11.0,
                14.0, 13.4, 10.0, 14.0, 12.5,
                9.15, 11.5, 3.03, 12.2, 2.02,
                1.05, 4.05, 6.03, 12.0, 12.0,
                7.08, 5.02},
        new double[]{
                8.04, 6.95, 7.58, 8.81, 8.33,
                7.66, 6.81, 6.33, 8.96, 6.82,
                7.2, 7.2, 4.23, 7.83, 4.47,
                3.33, 4.96, 7.24, 6.26, 8.84,
                5.82, 5.68}
);
```



### Line

- Basic Line Chart

#### Category Line

The `pdk.chart.renderer.category.LineAndShapeRenderer` class is used to render category line charts.

##### Line Properties

##### Shape Properties

```java
public void setSeriesShapesVisible(int series, boolean visible)
```

Set whether to draw shapes for every data point of the designated series.

```java
public void setDefaultShapesVisible(boolean flag)
```

Use this property value to control shape visibility for series that do not have an explicit `seriesShapeVisible` configuration.

```java
public void setDrawOutlines(boolean flag)
```

Whether to render the outline stroke of data point shapes.

```java
public void setUseFillPaint(boolean flag)
```

Whether to apply an independent fill paint. When undefined, the fill color defaults to be the series paint.

```java
public void setDefaultFillPaint(Paint paint);
```

Default fill color of the shape.

```java
public void setDefaultShape(Shape shape);
```

Set the default shape. The default shape will only take effect when no series shape is specified and AutoPopulateSeriesShape is disabled.



### Box Plot



### Violin Plot

```java
import org.apache.commons.csv.CSVFormat;
import pdk.chart.CategoryViolinChart;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.awt.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Reproduces px.violin(px.data.tips(), y="total_bill").
 */
public final class ViolinDemo1 {

    private static double[] readBills() throws IOException {
        var input = ViolinDemo1.class.getResourceAsStream("tips.csv");
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8);
             var csv = format.parse(reader)) {
            return csv.stream().mapToDouble(row -> Double.parseDouble(row.get("total_bill")))
                    .toArray();
        }
    }

    /**
     * Creates a single vertical violin with outlier markers.
     *
     * @return the styled chart
     * @throws IOException if the bundled tips data cannot be read
     */
    public static CategoryViolinChart createChart() throws IOException {
        var dataset = new DefaultViolinCategoryDataset<String, String>(ViolinCalculator.plotly());
        dataset.add(readBills(), "total_bill", "total_bill");

        var chart = new CategoryViolinChart(dataset, null, "total_bill", false)
                .withInner(ViolinInner.NONE)
                .withPoints(ViolinPoints.OUTLIERS)
                .withPointSize(6)
                .withViolinWidth(0.49)
                .withFillAlpha(0.5f);
        PlotlyChartTheme.INSTANCE.apply(chart);

        chart.getDomainAxis().withVisible(false).withLowerMargin(0).withUpperMargin(0);
        var y = chart.getRangeAxisAsNumber();
        y.setTickUnit(new NumberTickUnit(10));
        y.setLowerMargin(1.0 / 18);
        y.setUpperMargin(1.0 / 18);

        var blue = new Color(0x636EFA);
        chart.setSeriesPaint(0, blue);
        chart.getRenderer().setSeriesOutlinePaint(0, blue);
        chart.getRenderer().setSeriesOutlineStroke(0, new BasicStroke(2f));
        return chart;
    }
    
    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}
```

<img src="./images/image-20261217113317682.png" alt="image-20261217113317682" width="600" />

#### Violin plot with box and data points

```java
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
```

<img src="./images/image-20261216112957206.png" alt="image-20261216112957206" style="zoom:50%;" />

#### Multiple Violin Plots

```java
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import pdk.chart.CategoryViolinChart;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.data.statistics.ViolinItem;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.awt.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.StringJoiner;

/**
 * Tip distributions by smoking status and sex, with one tooltip per bill.
 */
public final class ViolinDemo4 {

    private static List<CSVRecord> readTips() throws IOException {
        var input = ViolinDemo4.class.getResourceAsStream("tips.csv");
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8);
             var csv = format.parse(reader)) {
            return csv.getRecords();
        }
    }

    private static double tip(CSVRecord row) {
        return Double.parseDouble(row.get("tip"));
    }

    private static String tooltip(CSVRecord row) {
        var text = new StringJoiner("<br>", "<html>", "</html>");
        row.toMap().forEach((name, value) -> text.add(name + "=" + value));
        return text.toString();
    }

    /**
     * Creates four grouped violins using the bundled tips dataset.
     *
     * @return the themed chart with box plots and individual observations
     * @throws IOException if the CSV cannot be loaded
     */
    public static CategoryViolinChart createChart() throws IOException {
        var rows = readTips();
        var data = new DefaultViolinCategoryDataset<String, String>(ViolinCalculator.plotly());
        IdentityHashMap<ViolinItem, List<String>> labels = new IdentityHashMap<>();
        for (String sex : List.of("Female", "Male")) {
            for (String smoker : List.of("No", "Yes")) {
                // Stable sorting preserves source order among equal tips.
                var group = rows.stream()
                        .filter(r -> sex.equals(r.get("sex")) && smoker.equals(r.get("smoker")))
                        .sorted(Comparator.comparingDouble(ViolinDemo4::tip))
                        .toList();
                data.add(group.stream().mapToDouble(ViolinDemo4::tip).toArray(), sex, smoker);
                labels.put(data.getItem(sex, smoker), group.stream().map(ViolinDemo4::tooltip).toList());
            }
        }

        CategoryViolinChart chart = new CategoryViolinChart(data, "smoker", "tip", true)
                .withPointToolTipGenerator((dataset, row, column, index) -> {
                    var texts = labels.get(dataset.getItem(row, column));
                    return texts == null ? null : texts.get(index);
                })
                .withInner(ViolinInner.BOX)
                .withPoints(ViolinPoints.ALL)
                .withPointSize(6)
                .withFillAlpha(0.5f)
                .withViolinWidth(0.94)
                .withItemMargin(0.08);
        PlotlyChartTheme.INSTANCE.apply(chart);

        chart.getRangeAxisAsNumber().setTickUnit(new NumberTickUnit(2));
        var colors = List.of(new Color(0x636EFA), new Color(0xEF553B));
        for (int i = 0; i < colors.size(); i++) {
            chart.setSeriesPaint(i, colors.get(i));
            chart.getRenderer().setSeriesOutlinePaint(i, colors.get(i));
            chart.getRenderer().setSeriesOutlineStroke(i, new BasicStroke(2f));
        }
        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(1000, 600);
    }
}
```

<img src="./images/image-20261217115637396.png" alt="image-20261217115637396" style="zoom:67%;" />

### Volcano Plot

```java
import org.apache.commons.csv.CSVFormat;
import pdk.chart.VolcanoChart;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.data.bio.VolcanoItem;
import pdk.chart.axis.NumberTickUnit;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Dash Bio example using the bundled volcano_data1.csv.
 */
public final class VolcanoPlotDemo1 {

    /**
     * Creates the default plot from the bundled CSV.
     */
    public static VolcanoChart createChart() throws IOException {
        var input = VolcanoPlotDemo1.class.getResourceAsStream("volcano_data1.csv");
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return createChart(reader);
        }
    }

    /**
     * Reads EFFECTSIZE, P, SNP and GENE columns and closes the reader.
     *
     * @param reader CSV input with a header row
     * @return the styled volcano chart
     * @throws IOException if the input cannot be read or a row is invalid
     */
    public static VolcanoChart createChart(Reader reader) throws IOException {
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        var rows = new ArrayList<VolcanoItem>();
        try (var csv = format.parse(reader)) {
            for (var row : csv) {
                rows.add(new VolcanoItem(Double.parseDouble(row.get("EFFECTSIZE")),
                        Double.parseDouble(row.get("P")), row.get("SNP"), row.get("GENE")));
            }
        }
        VolcanoChart chart = new VolcanoChart(rows);
        PlotlyChartTheme.INSTANCE.apply(chart);
        
        chart.getDomainAxisAsNumber().setTickUnit(new NumberTickUnit(0.5));
        chart.getRangeAxisAsNumber().setTickUnit(new NumberTickUnit(1));
        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        System.out.printf("Total: %d, significant: %d%n",
                chart.getVolcanoDataset().getObservations().size(), chart.getSignificantCount());
        chart.show(1100, 640);
    }
}
```

<img src="./images/image-20261217111955299.png" alt="image-20261217111955299" width="600" />

#### Point size and line width

```java
import pdk.chart.VolcanoChart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.io.IOException;

/**
 * Dash Bio volcano plot with larger points and thicker threshold lines.
 */
public final class VolcanoPlotDemo2 {

    /**
     * Reuses the data, theme and axis settings of the first example.
     *
     * @return a chart with 10-unit points and dashed threshold lines
     * @throws IOException if the data cannot be loaded
     */
    public static VolcanoChart createChart() throws IOException {
        return VolcanoPlotDemo1.createChart()
                .withPointSize(10)
                .withHighlightSize(10)
                .withEffectSizeLineStyle(Color.GRAY, dashed(4f))
                .withPValueLineStyle(Color.GRAY, dashed(2f));
    }

    private static BasicStroke dashed(float width) {
        return new BasicStroke(width, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER, 10f, new float[]{9f, 9f}, 0f);
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(1100, 640);
    }
}
```

<img src="./images/image-20261217112802319.png" alt="image-20261217112802319" width="600" />

## Configuration

### Title

`Chart` support setting one main title and multiple subtitles.

The `Title` class serves as the abstract class for all chart titles, managing layout, alignment, and visibility. It extends `AbstractBlock` and implements `ChartElement`, providing foundational configuration options for rendering titles within a chart.

The class diagram of `Title` is shown below.

<img src="./images/image-20260625114037180.png" alt="image-20260625114037180" width="600" />

The main title is of the `TextTitle` type, while subtitles can be any subclass of `Title`. The chart's legend is also implemented as a subtitle.

**Property Summary**

| Property            | Type                  | Default | Description                                          |
| ------------------- | --------------------- | ------- | ---------------------------------------------------- |
| visible             | `boolean`             | true    | Whether the title is rendered                        |
| position            | `RectangleEdge`       | TOP     | The edge of the chart where the title is placed      |
| horizontalAlignment | `HorizontalAlignment` | CENTER  | Horizontal positioning within the allocated area     |
| verticalAlignment   | `VerticalAlignment`   | CENTER  | Vertical positioning within the allocated area       |
| notify              | `boolean`             | true    | If change listeners are notified on property updates |

#### TextTitle

`TextTitle` defines the main title and optional subtitle displayed on the chart.

Methods provided by `Chart` for setting main title:

```java
public void setTitle(TextTitle title);
public void setTitle(String text); // Convenient methods for the previous
```

**Content Options**

| Option          | Type      | Default  | Description                                                  |
| --------------- | --------- | -------- | ------------------------------------------------------------ |
| **`text`**      | `string`  | `''`     | The title text. Supports `\n` for line breaks.               |
| **`subtext`**   | `string`  | `''`     | The subtitle text, displayed below the main title. Supports `\n` for line breaks. |
| **`show`**      | `boolean` | `true`   | Whether to display the title component.                      |
| **`link`**      | `string`  | `''`     | URL to navigate to when the main title is clicked.           |
| **`target`**    | `string`  | `'self'` | Target window for the link. Options: `'self'` (current), `'blank'` (new tab). |
| **`sublink`**   | `string`  | `''`     | URL to navigate to when the subtitle is clicked.             |
| **`subtarget`** | `string`  | `'self'` | Target window for the subtitle link.                         |

#### Legend

-  Custom Legend

```java
LegendItemCollection items = new LegendItemCollection();
items.add(new LegendItem("Against all torture", null, null, null,
        new Rectangle2D.Double(-6.0, -3.0, 12.0, 6.0), Color.GREEN));
items.add(new LegendItem("Some degree permissible", null, null, null,
        new Rectangle2D.Double(-6.0, -3.0, 12.0, 6.0), Color.RED));
plot.setFixedLegendItems(items);
```

##### Legend Shape

1. Set legend shape with `Renderer`

```java
// set default legend shape for all series
public void setDefaultLegendShape(Shape shape);

// set legend shape for a given series
public void setLegendShape(int series, Shape shape)
```



## Plot

### Gridline

Grid lines fall into two types: 

- domain gridlines
- range gridlines

Domain grid lines run perpendicular to the domain axis, while range grid lines run perpendicular to the range axis.

Grid lines have three properties: 

- `visible`, whether to display grid lines
- `stroke`, `Stroke` used for rendering grid lines
- `paint`, `Paint` used to rendering grid lines

Methods provided by `XYPlot` for configuring grid lines:

```java
public void setDomainGridlinesVisible(boolean visible);
public void setDomainMinorGridlinesVisible(boolean visible);

public void setDomainGridlineStroke(Stroke stroke);
public void setDomainMinorGridlineStroke(Stroke stroke);

public void setDomainGridlinePaint(Paint paint);
public void setDomainMinorGridlinePaint(Paint paint);
```

The same methods are available for range grid line; simply replace "Domain" with "Range".

### Crosshair

## Axis

- Remove axis titles

```java
CategoryAxis domainAxis = plot.getDomainAxis();
domainAxis.setLabel(null);
```

## ChartPanel

```java
public void setMouseWheelEnabled(boolean flag)
```

Zoom is the function that adjusts the axis range by scrolling the mouse wheel.

