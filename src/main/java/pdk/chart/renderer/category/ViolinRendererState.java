package pdk.chart.renderer.category;

import pdk.chart.plot.PlotRenderingInfo;

/**
 * Normalization is local to one rendering pass.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 5:14 PM
 */
public final class ViolinRendererState extends CategoryItemRendererState {

    double peak;
    int maxCount;

    public ViolinRendererState(PlotRenderingInfo info) {super(info);}

    public double getMaxNormalizedDensity() {return peak;}

    public int getMaxSampleCount() {return maxCount;}
}
