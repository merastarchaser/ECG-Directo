package local.ohealth.ecg;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class RhythmAnalysisTest {
    @Test public void flatAndRandomSignalsRemainInconclusive() {
        assertEquals(RhythmAnalysis.Pattern.INCONCLUSIVE,
                RhythmAnalysis.analyze(new float[Recording.SAMPLE_COUNT]).pattern);
        Random random = new Random(108);
        float[] noise = new float[Recording.SAMPLE_COUNT];
        for (int i = 0; i < noise.length; i++) noise[i] = random.nextFloat() * 400;
        assertEquals(RhythmAnalysis.Pattern.INCONCLUSIVE, RhythmAnalysis.analyze(noise).pattern);
    }

    @Test public void rejectsPartialAndInvalidSignals() {
        assertEquals(RhythmAnalysis.Pattern.INCONCLUSIVE, RhythmAnalysis.analyze(new float[100]).pattern);
        float[] samples = new float[Recording.SAMPLE_COUNT];
        samples[150] = Float.NaN;
        assertEquals(RhythmAnalysis.Pattern.INCONCLUSIVE, RhythmAnalysis.analyze(samples).pattern);
    }

    @Test public void estimatesSyntheticBeatSpacingWithoutClinicalClassification() {
        float[] signal = new float[Recording.SAMPLE_COUNT];
        for (int beat = 150; beat < signal.length - 100; beat += 200) {
            for (int j = -15; j <= 15; j++) signal[beat + j] += (float) (300 * Math.exp(-j * j / 16.0));
        }
        RhythmAnalysis result = RhythmAnalysis.analyze(signal);
        assertEquals(RhythmAnalysis.Pattern.STEADY, result.pattern);
        assertEquals(75, result.bpm);
        assertEquals(800, result.medianIntervalMs);
        assertEquals(0, result.variationPercent);
    }
}
