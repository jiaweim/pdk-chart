# CategoryViolinChart

`CategoryViolinChart` renders a violin plot from a `ViolinCategoryDataset`. Each **row** is a *series* and each **column** is a *category*; the intersection holds one `ViolinItem` describing a sampled distribution.

The chart wraps a `ViolinRenderer` and exposes fluent `with…()` methods that
configure the renderer and return the same chart instance for chaining.

> A violin plot is the combination of a box plot and a kernel density plot.
> See [data-to-viz](https://www.data-to-viz.com/graph/violin.html) and [Wikipedia](https://en.wikipedia.org/wiki/Violin_plot) for background.

---

## 1. Getting started

The simplest chart needs only a dataset and axis labels.

```java
import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.renderer.category.*;

var data = new DefaultViolinCategoryDataset<String, String>();
data.add(new double[]{2, 3, 3, 4, 5, 8},   "Control", "Day 1");
data.add(new double[]{3, 4, 4, 6, 7, 9},   "Control", "Day 2");
data.add(new double[]{4, 5, 6, 7, 8, 12},  "Treated", "Day 1");

var chart = new CategoryViolinChart(data, "Day", "Response", true)
        .withInner(ViolinInner.BOX)
        .withPoints(ViolinPoints.ALL);

chart.show();
```

Constructor arguments: `(dataset, domainLabel, rangeLabel, legend)`. The category axis shows the column keys; the numeric axis uses the density-grid bounds and does **not** force zero into its automatic range.

<img src="./images/violin1.png" alt="violin1" width="600" />

```java
private static double[] readBills() throws IOException {
    InputStream input = ViolinDemo1.class.getResourceAsStream("tips.csv");
    CSVFormat format = CSVFormat.DEFAULT.builder()
            .setHeader().setSkipHeaderRecord(true).get();
    try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8);
         var csv = format.parse(reader)) {
        return csv.stream().mapToDouble(
                        row -> Double.parseDouble(row.get("total_bill")))
                .toArray();
    }
}

var dataset = new DefaultViolinCategoryDataset<String, String>();
dataset.add(readBills(), "total_bill", "total_bill");

var chart = new CategoryViolinChart(dataset, null, "total_bill", false);
PlotlyChartTheme.INSTANCE.apply(chart);
chart.show();
```

<img src="./images/violin5.png" alt="violin5" width="600" />

---

## 2. Interior marks — `withInner(ViolinInner)`

Controls what is drawn inside each density curve. The default is `BOX`.

| Value | Effect |
|---|---|
| `NONE` | No interior marks; only the density curve, fill and outline. |
| `BOX` | Compact box-and-whisker: whisker over the regular range, thicker Q1–Q3 segment, white median dot. |
| `QUARTILE` | Three horizontal lines at Q1, median, Q3 (median solid/thick, quartiles dashed). |
| `POINT` | One dot per sample, scattered within the curve width. |
| `STICK` | One short horizontal tick per sample, spanning the curve width (barcode-like). |

```java
chart.withInner(ViolinInner.QUARTILE);
```

<img src="./images/violin2.png" alt="violin2" width="600" />

Note: with `ViolinPoints.ALL`, the renderer suppresses a duplicate `POINT`
interior strip, since both would draw the same observations.

```java
CategoryViolinChart chart = ViolinDemo1.createChart()
        .withInner(ViolinInner.BOX)
        .withPoints(ViolinPoints.ALL);
```

<img src="./images/violin6.png" alt="violin6" width="600" />

---

## 3. Density scaling — `withScale(ViolinScale)`

Determines how violin widths are compared across distributions. The default is `WIDTH`. Scaling is applied at render time; it never changes the KDE or the statistics.

| Value | Meaning |
|---|---|
| `WIDTH` | Each violin is independently normalized to the same peak width — compare shapes. |
| `AREA` | Each curve is divided by its integral, then a common scale is applied — equal rendered areas. |
| `COUNT` | Peak width is proportional to sample size (largest sample = full width) — conveys `n`. |

```java
chart.withScale(ViolinScale.COUNT);
```

`AREA` assumes a linear value axis, equal slot widths and no clipping.

---

## 4. Violin side — `withSide(ViolinSide)`

The default is `BOTH` (full mirrored violin).

| Value | Effect (vertical plot) |
|---|---|
| `BOTH` | Full violin, mirrored on both sides of the center line. |
| `LEFT` | Left half only. |
| `RIGHT` | Right half only. |
| `SPLIT` | Two series share one center line: row 0 on the left/top, row 1 on the right/bottom. |

In horizontal plots, left/right correspond to top/bottom.

```java
chart.withSide(ViolinSide.SPLIT);
```

<img src="./images/violin3.png" alt="violin3" width="600" />

`SPLIT` accepts at most **two** rows (including hidden ones); hiding a series does not change the side assigned to the remaining row.

---

## 5. Sample markers — `withPoints(ViolinPoints)`

Additional observation markers, independent of the interior. The default is `NONE`.

| Value | Effect |
|---|---|
| `NONE` | No scatter markers. |
| `OUTLIERS` | Draws only the outliers from the box-and-whisker statistics. |
| `SUSPECTED_OUTLIERS` | Outliers plus a contrasting ring on points beyond `Q1 − 3·IQR` / `Q3 + 3·IQR`. |
| `ALL` | Every finite observation once, including repeats and outliers. |

### Positioning the marker strip

```java
chart
        .withPoints(ViolinPoints.ALL)
        .withPointPosition(-1.5)   // offset in units of nominal half-width, range [-2, 2]
        .withJitter(0.3)           // max horizontal displacement fraction, [0, 1]
        .withPointSize(6.0);       // marker diameter in Java2D units
```

![All observations overlaid as a jittered strip](./images/violin-chart-points.png)

- **`withPointPosition(double)`** — moves the strip left/above (negative) or
  right/below (positive). Split violins mirror the magnitude. Default `-1.5`
  for `ALL`, otherwise `0`.
- **`withJitter(double)`** — random horizontal spread; `0` disables it.
  Values on the numeric axis are preserved.
- **`withPointSize(double)`** — preferred marker diameter (may shrink in
  narrow slots).

### Outliers shortcut

```java
chart.withOutliersVisible(true);   // == withPoints(ViolinPoints.OUTLIERS)
chart.withOutlierSize(6.0);        // == withPointSize(6.0), does NOT enable outliers
```

![Only outliers marked](./images/violin-chart-outliers.png)

---

## 6. Fill, outline and layout

```java
chart
        .withFillAlpha(0.65f)      // fill opacity multiplier, [0, 1]  (default 0.65)
        .withDrawOutline(true)     // density-curve outline (default true)
        .withViolinWidth(0.9)      // fraction of each slot used by the violin, (0, 1]
        .withItemMargin(0.2);      // gap fraction between series, [0, 1)
```

- **`withFillAlpha(float)`** — scales the fill only; outlines, interior marks
  and markers keep their own opacity.
- **`withDrawOutline(boolean)`** — toggles the curve outline; a constant
  sample's line stays visible.
- **`withViolinWidth(double)`** — portion of the series slot reserved for the
  violin and its point strip.
- **`withItemMargin(double)`** — gap between series; a single slot (including
  split mode) has no gaps.

---

## 7. Orientation — `withOrientation(PlotOrientation)`

```java
import pdk.chart.plot.PlotOrientation;

chart.withOrientation(PlotOrientation.HORIZONTAL); // or VERTICAL (default)
```

![Horizontal violin plot](./images/violin-chart-horizontal.png)

---

## 8. Tooltips

```java
import pdk.chart.labels.ViolinToolTipGenerator;

// Per-marker tooltips (individual hit testing on the point strip):
chart.withPointToolTipGenerator(generator);

// Body-level tooltip:
chart.getRenderer().setDefaultToolTipGenerator(new ViolinToolTipGenerator<>());
```

`withPointToolTipGenerator(null)` restores item-level tooltips.

---

## 9. The dataset — `DefaultViolinCategoryDataset`

```java
var data = new DefaultViolinCategoryDataset<String, String>();

// Add raw observations (computes KDE + statistics once):
data.add(new double[]{1.0, 2.0, 3.0}, "Series", "Category");
data.add(List.of(1.0, 2.0, 3.0), "Series", "Category");

// Add a precomputed item (bypasses the calculator):
data.add(violinItem, "Series", "Category");

// Remove / clear:
data.remove("Series", "Category");
data.clear();
```

- Keys retain **insertion order**; re-adding replaces the previous entry.
- `NaN`/infinite values are skipped; an all-invalid sample stores a missing
  (null) item but keeps its keys.
- `getValue(row, column)` returns the **sample median** (the item's scalar
  value).

---

## 10. Customizing the KDE — `ViolinCalculator`

Pass a calculator to the dataset constructor to control density estimation:

```java
import pdk.chart.data.statistics.ViolinCalculator;

var calc = new ViolinCalculator(points, bandwidth, bandwidthAdjust, cut);
var data = new DefaultViolinCategoryDataset<String, String>(calc);
```

| Parameter | Meaning |
|---|---|
| `points` | Number of equally spaced grid points (≥ 2). |
| `bandwidth` | Base bandwidth in sample units, or `null` for automatic selection. |
| `bandwidthAdjust` | Positive multiplier on the base bandwidth (smooths the curve when > 1). |
| `cut` | Number of bandwidths to extend the grid beyond each extreme (0 = observed range only). |

Defaults: `new ViolinCalculator()` → 128 points, automatic bandwidth, adjust
1.0, cut 0. Automatic bandwidth uses Silverman's rule
(`0.9 · min(s, IQR/1.34) · n^(−1/5)`).

Plotly-style adaptive estimation:

```java
var plotlyData = new DefaultViolinCategoryDataset<String, String>(ViolinCalculator.plotly());
```

> Changing display settings (`withInner`, `withScale`, etc.) **never**
> recomputes the KDE — only the dataset/calculator controls the density
> estimate.

---

## 11. Complete example

```java
import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.renderer.category.*;

var data = new DefaultViolinCategoryDataset<String, String>();
data.add(new double[]{2, 3, 3, 4, 5, 8},   "Control", "Day 1");
data.add(new double[]{4, 5, 6, 7, 8, 12},  "Treated", "Day 1");
data.add(new double[]{3, 4, 4, 6, 7, 9},   "Control", "Day 2");

var chart = new CategoryViolinChart(data, "Day", "Response", true)
        .withScale(ViolinScale.COUNT)       // width proportional to sample size
        .withInner(ViolinInner.BOX)         // box inside each violin
        .withPoints(ViolinPoints.ALL)       // overlay all observations
        .withPointPosition(-1.5)
        .withJitter(0.3)
        .withViolinWidth(0.9)
        .withItemMargin(0.2)
        .withFillAlpha(0.65f);

chart.show();
```

<img src="./images/violin4.png" alt="violin4" width="600" />

---

## Reference

- https://www.data-to-viz.com/graph/violin.html
- https://en.wikipedia.org/wiki/Violin_plot

