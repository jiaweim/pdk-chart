package pdk.chart.demo;

import pdk.chart.PSMChart;
import pdk.chart.ms.PeptideAnnotation;
import pdk.chart.ms.PeptideDataset;
import pdk.chart.ms.SeriesType;
import pdk.chart.ms.SpectrumDataset;
import pdk.chart.swing.ChartPanel;

import javax.swing.*;

/**
 * Shows peptide annotations and labeled peaks without a mass error panel.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 10 Jun 2026, 10:03 AM
 */
public final class PSMPeaksOnlyDemo {
    private PSMPeaksOnlyDemo() {}

    private static SpectrumDataset createSpectrum() {
        SpectrumDataset dataset = new SpectrumDataset();
        dataset.addSeries(SeriesType.b,
                new double[]{
                        228.1341, 285.1545, 342.1753, 413.2128, 526.2987,
                        655.34, 712.8742, 770.3787, 857.414, 985.4645,
                        1098.542, 1197.613, 1268.649, 1325.671, 1424.735,
                        1495.793, 1642.826
                }, new double[]{
                        112008.6, 43334.66, 8376.56, 62263.06, 67977.81,
                        72482.51, 8750.06, 56773.65, 13201.99, 51972.33,
                        83754.65, 131718.9, 69352.54, 23037.11, 64890.68,
                        30063.89, 9145.89
                }, new String[]{
                        "b₂⁺", "b₃⁺", "b₄⁺", "b₅⁺", "b₆⁺",
                        "b₇⁺", "b₁₅²⁺", "b₈⁺", "b₉⁺", "b₁₀⁺",
                        "b₁₁⁺", "b₁₂⁺", "b₁₃⁺", "b₁₄⁺", "b₁₅⁺",
                        "b₁₆⁺", "b₁₇⁺"
                });

        dataset.addSeries(SeriesType.y,
                new double[]{
                        147.1126, 317.2188, 464.2874, 535.3242, 634.3874,
                        691.4147, 762.451, 837.9556, 861.5209, 866.4677,
                        930.4941, 974.6055, 1102.667, 1189.69, 1304.723,
                        1433.76, 1546.85, 1617.882, 1674.907, 1731.93
                }, new double[]{
                        29957.03, 96978.47, 106502.3, 283045.4, 40711.02,
                        236354.8, 346259.9, 8308.74, 199971.4, 150735.8,
                        65683.38, 118410.1, 62309.86, 139539.8, 221273.3,
                        227456.6, 119288.1, 28702.7, 9805.49, 121513.2
                }, new String[]{
                        "y₁⁺", "y₂⁺", "y₃⁺", "y₄⁺", "y₅⁺",
                        "y₆⁺", "y₇⁺", "y₁₆²⁺", "y₈⁺", "y₁₇²⁺",
                        "y₁₈²⁺", "y₉⁺", "y₁₀⁺", "y₁₁⁺", "y₁₂⁺",
                        "y₁₃⁺", "y₁₄⁺", "y₁₅⁺", "y₁₆⁺", "y₁₇⁺"
                });
        dataset.addSeries(SeriesType.mz,
                new double[]{
                        108.8904, 108.8989, 109.1423, 110.2423, 114.1308,
                        117.1023, 126.0916, 130.0864, 135.7945, 153.6947,
                        159.3061, 178.2171, 186.0856, 211.1082, 217.4034,
                        228.9214, 283.9395, 297.1198, 299.1709, 314.1448,
                        340.2496, 368.1932, 382.2067, 385.2217, 389.2206,
                        395.2038, 396.1847, 398.2417, 410.2011, 427.2313,
                        428.216, 481.2777, 498.3054, 536.3236, 539.2479,
                        543.2471, 545.3076, 556.2755, 637.3248, 638.3091,
                        692.4168, 758.3186, 763.4496, 839.3943, 856.4341,
                        866.9691, 871.423, 921.4898, 930.9938, 962.5176,
                        970.4943, 971.0331, 971.517, 979.5316, 980.5255,
                        1041.523, 1080.532, 1081.522, 1179.605, 1180.586,
                        1250.641, 1290.612, 1305.72, 1415.753, 1433.363,
                        1434.776, 1547.868, 1732.943
                }, new double[]{
                        28965.21, 8937.91, 4097.86, 3818.06, 4212.73,
                        22802.75, 9449.42, 6899.44, 4759.79, 5695.33,
                        5054.94, 53549.16, 8744.76, 24633.79, 5483.46,
                        5852.08, 6281.21, 11717.5, 23427.03, 23951.6,
                        6005.45, 11423.48, 7975.51, 28080.61, 9619.74,
                        7733.47, 10309.18, 27206.47, 44277.61, 11438.2,
                        9872.84, 8834.68, 32194.99, 12867.98, 24114.31,
                        12966.37, 7378.4, 10571.57, 10476.05, 8463.27,
                        9452.19, 8837.07, 13478.58, 11274.63, 8058.06,
                        12108.55, 25381.49, 23175.88, 10277.26, 46260.55,
                        41894.57, 106725.5, 93123.02, 37611.89, 205187.3,
                        12294.16, 26808.9, 14028.99, 28642.09, 9701.6,
                        11528.85, 7874.29, 24402.94, 22364.17, 13167.73,
                        10463.09, 10858.71, 10689.76
                });

        return dataset;
    }

    private static PeptideDataset createPeptide() {
        char[] aaArray = "VQGGALEDSQLVAGVAFKK".toCharArray();
        boolean[] markArray = new boolean[aaArray.length];
        markArray[8] = true;
        PeptideDataset peptideDataset = new PeptideDataset(aaArray, markArray);
        for (int i = 2; i <= 17; i++) {
            peptideDataset.addAnnotation(new PeptideAnnotation(SeriesType.b, i, "b" + i));
        }
        for (int i = 1; i <= 18; i++) {
            peptideDataset.addAnnotation(new PeptideAnnotation(SeriesType.y, i, "y" + i));
        }

        return peptideDataset;
    }

    /**
     * Creates the example using peak series without error columns.
     *
     * @return a single-panel chart
     */
    public static PSMChart createChart() {
        return new PSMChart(createPeptide(), createSpectrum());
    }


    /**
     * Creates an embeddable chart panel.
     *
     * @return the demo panel
     */
    public static JPanel createDemoPanel() {
        return new ChartPanel(createChart());
    }

    static void main() {
        createChart().show(1080, 600);
    }
}


