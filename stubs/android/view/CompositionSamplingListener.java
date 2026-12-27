package android.view;
import android.graphics.Rect;
import java.util.concurrent.Executor;
/** Compile-time stub of a hidden Android class; not packaged into the APK. */
public abstract class CompositionSamplingListener {
    public CompositionSamplingListener(Executor e) {}
    public abstract void onSampleCollected(float medianLuma);
    public static void register(CompositionSamplingListener l, int displayId, SurfaceControl stop, Rect area) {}
}
