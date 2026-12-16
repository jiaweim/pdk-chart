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
import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.renderer.category.ViolinInner;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class ViolinDemo2 {

    // read data
    private static double[] readBills() throws IOException {
        var input = ViolinDemo2.class.getResourceAsStream("tips.csv");
        try (var reader = new BufferedReader(new InputStreamReader(input,
                StandardCharsets.UTF_8))) {
            // skip header
            reader.readLine();
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .mapToDouble(line ->
                            Double.parseDouble(line.substring(0, line.indexOf(','))))
                    .sorted().toArray();
        }
    }

    public static CategoryViolinChart createChart() throws IOException {
        double[] bills = readBills();

        DefaultViolinCategoryDataset<String, String> dataset
                = new DefaultViolinCategoryDataset<>(ViolinCalculator.plotly());
        dataset.add(bills, "total_bill", "total_bill");

        CategoryViolinChart chart = new CategoryViolinChart(dataset,
                null, "total_bill", false)
                .withInner(ViolinInner.NONE)
                .withViolinWidth(0.49)
                .withOutliersVisible(true);
        chart.getDomainAxis().setVisible(false);

        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}
```

<img src="./images/image-20261216110617107.png" alt="image-20261216110617107" style="zoom:50%;" />

#### Violin plot with box and data points

```java
import pdk.chart.CategoryViolinChart;
import pdk.chart.api.RectangleInsets;
import pdk.chart.axis.NumberAxis;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.awt.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class ViolinDemo3 {

    private static final Color BLUE = new Color(0x636EFA);
    private static final Color TEXT = new Color(0x2A3F5F);

    private static double[] readBills() throws IOException {
        var input = ViolinDemo3.class.getResourceAsStream("tips.csv");
        try (var reader = new BufferedReader(new InputStreamReader(input,
                StandardCharsets.UTF_8))) {
            // skip header
            reader.readLine();
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .mapToDouble(line ->
                            Double.parseDouble(line.substring(0, line.indexOf(','))))
                    .toArray();
        }
    }

    public static CategoryViolinChart createChart() throws IOException {
        double[] bills = readBills();

        var dataset = new DefaultViolinCategoryDataset<String, String>(ViolinCalculator.plotly());
        dataset.add(bills, "total_bill", "total_bill");

        CategoryViolinChart chart = new CategoryViolinChart(dataset,
                null, "total_bill", false)
                .withInner(ViolinInner.BOX)
                .withViolinWidth(0.75);

        // Customize settings to match Plotly's style.
        chart.getDomainAxis()
                .withVisible(false)
                .withLowerMargin(0.05)
                .withUpperMargin(0.05);

        chart.withBackgroundPaint(Color.WHITE)
                .withPadding(new RectangleInsets(40, 22, 42, 44))
                .withPlotBackgroundPaint(new Color(0xE5ECF6))
                .withPlotOutlineVisible(false)
                .withDomainGridlinesVisible(false)
                .withRangeGridlinesVisible(true)
                .withRangeGridlinePaint(Color.WHITE)
                .withRangeGridlineStroke(new BasicStroke(1f))
                .withRangeZeroBaselineVisible(false)
                .withAxisOffset(new RectangleInsets(0, 0, 0, 0));


        var y = (NumberAxis) chart.getRangeAxis();
        y.setAxisLineVisible(false);
        y.setTickMarksVisible(false);
        y.setTickUnit(new NumberTickUnit(10));
        y.setLabelFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        y.setTickLabelFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        y.setLabelPaint(TEXT);
        y.setTickLabelPaint(TEXT);
        y.setLowerMargin(1.0 / 18);
        y.setUpperMargin(1.0 / 18);

        var renderer = chart.getRenderer();
        renderer.setSeriesPaint(0, BLUE);
        renderer.setSeriesOutlinePaint(0, BLUE);
        renderer.setSeriesOutlineStroke(0, new BasicStroke(2f));
        renderer.setFillAlpha(0.5f);

        renderer.setPoints(ViolinPoints.ALL);

        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}
```

<img src="./images/image-20261216112957206.png" alt="image-20261216112957206" style="zoom:50%;" />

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

