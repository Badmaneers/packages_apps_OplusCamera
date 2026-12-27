package android.view.animation;

/**
 * Compatibility implementation of OplusBezierInterpolator backed by AOSP PathInterpolator.
 */
public class OplusBezierInterpolator extends PathInterpolator {
    public OplusBezierInterpolator(double controlX1, double controlY1,
                                   double controlX2, double controlY2,
                                   boolean limit) {
        super((float) controlX1, (float) controlY1, (float) controlX2, (float) controlY2);
    }

    public OplusBezierInterpolator(float controlX1, float controlY1,
                                   float controlX2, float controlY2,
                                   boolean limit) {
        super(controlX1, controlY1, controlX2, controlY2);
    }
}
