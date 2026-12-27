package io.github.dombisa.clock;

import android.graphics.Rect;
import android.view.CompositionSamplingListener;
import java.util.concurrent.Executor;

/** Runs as root through app_process. Prints screen luma; exits when stdin closes. */
public class Sampler {
    private static float last = -1;

    public static void main(String[] a) throws Exception {
        Rect r = new Rect(Integer.parseInt(a[0]), Integer.parseInt(a[1]),
                Integer.parseInt(a[2]), Integer.parseInt(a[3]));
        CompositionSamplingListener l = new CompositionSamplingListener(new Executor() {
            public void execute(Runnable c) { c.run(); }
        }) {
            public void onSampleCollected(float luma) {
                if (Math.abs(luma - last) < 0.01f) return;
                last = luma;
                System.out.println(luma);
                System.out.flush();
            }
        };
        CompositionSamplingListener.register(l, 0, null, r);
        while (System.in.read() != -1) { }
        System.exit(0);
    }
}
