package local.ohealth.ecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Descriptive beat-spacing estimates from an uncalibrated single lead. */
final class RhythmAnalysis {
    enum Pattern { STEADY, VARIABLE, INCONCLUSIVE }

    final Pattern pattern;
    final int bpm;
    final int beats;
    final int medianIntervalMs;
    final int variationPercent;

    private RhythmAnalysis(Pattern pattern, int bpm, int beats, int medianIntervalMs, int variationPercent) {
        this.pattern = pattern;
        this.bpm = bpm;
        this.beats = beats;
        this.medianIntervalMs = medianIntervalMs;
        this.variationPercent = variationPercent;
    }

    static RhythmAnalysis analyze(float[] samples) {
        RhythmAnalysis inconclusive = new RhythmAnalysis(Pattern.INCONCLUSIVE, 0, 0, 0, 0);
        if (samples.length != Recording.SAMPLE_COUNT) return inconclusive;
        double[] raw = new double[samples.length];
        for (int i = 0; i < samples.length; i++) {
            if (!Float.isFinite(samples[i])) return inconclusive;
            raw[i] = samples[i];
        }

        double[] shortAverage = average(raw, 4);
        double[] baseline = average(raw, 35);
        double[] filtered = new double[raw.length];
        for (int i = 0; i < raw.length; i++) filtered[i] = shortAverage[i] - baseline[i];
        double[] power = new double[raw.length];
        for (int i = 2; i < raw.length - 2; i++) {
            double slope = filtered[i + 2] - filtered[i - 2];
            power[i] = slope * slope;
        }
        double[] energy = average(power, 10);
        double[] sorted = Arrays.copyOfRange(energy, 75, energy.length - 75);
        Arrays.sort(sorted);
        double floor = quantile(sorted, 0.50);
        double peaks = quantile(sorted, 0.95);
        if (peaks <= 0 || peaks < 5 * floor) return inconclusive;

        List<Integer> lenient = findBeats(energy, filtered, Math.max(floor * 5, peaks * 0.16));
        List<Integer> beats = findBeats(energy, filtered, Math.max(floor * 7, peaks * 0.28));
        if (beats.size() < 12 || beats.size() < 0.87 * lenient.size()
                || !similarBeats(energy, beats)) return inconclusive;

        int[] intervals = new int[beats.size() - 1];
        for (int i = 0; i < intervals.length; i++) {
            intervals[i] = (beats.get(i + 1) - beats.get(i)) * 1000 / Recording.SAMPLE_RATE;
        }
        int[] ordered = intervals.clone();
        Arrays.sort(ordered);
        double median = (ordered[(ordered.length - 1) / 2] + ordered[ordered.length / 2]) / 2.0;
        // A long uncovered segment or an outlier may be a missed detection or a contact artifact.
        if (beats.get(beats.size() - 1) - beats.get(0) < 24 * Recording.SAMPLE_RATE
                || ordered[0] < 280 || ordered[ordered.length - 1] > Math.min(2100, 2.15 * median)
                || median < 330 || median > 1600) return inconclusive;

        double squaredDifferences = 0;
        for (int i = 1; i < intervals.length; i++) {
            double difference = intervals[i] - intervals[i - 1];
            squaredDifferences += difference * difference;
        }
        double variation = 100 * Math.sqrt(squaredDifferences / (intervals.length - 1)) / median;
        Pattern pattern = variation >= 13 ? Pattern.VARIABLE : Pattern.STEADY;
        return new RhythmAnalysis(pattern, (int) Math.round(60_000 / median), beats.size(),
                (int) Math.round(median), (int) Math.round(variation));
    }

    private static List<Integer> findBeats(double[] energy, double[] signal, double threshold) {
        List<Integer> candidates = new ArrayList<>();
        int strongest = -1;
        for (int i = 75; i < energy.length - 75; i++) {
            if (energy[i] >= threshold) {
                if (strongest < 0 || energy[i] > energy[strongest]) strongest = i;
            } else if (strongest >= 0) {
                if (candidates.isEmpty() || strongest - candidates.get(candidates.size() - 1) >= 60) {
                    candidates.add(strongest);
                } else if (energy[strongest] > energy[candidates.get(candidates.size() - 1)]) {
                    candidates.set(candidates.size() - 1, strongest);
                }
                strongest = -1;
            }
        }
        for (int i = 0; i < candidates.size(); i++) {
            int center = candidates.get(i);
            int peak = center;
            for (int index = center - 15; index <= center + 15; index++) {
                if (Math.abs(signal[index]) > Math.abs(signal[peak])) peak = index;
            }
            candidates.set(i, peak);
        }
        return candidates;
    }

    private static boolean similarBeats(double[] signal, List<Integer> beats) {
        // Compare the energy envelopes of representative complexes. The strongest
        // point can move a few samples within a narrow, biphasic complex.
        for (int exemplar = 0; exemplar < 5; exemplar++) {
            int reference = beats.get(exemplar * (beats.size() - 1) / 4);
            int matches = 0;
            for (int candidate : beats) {
                for (int shift = -5; shift <= 5; shift++) {
                    if (similarShape(signal, reference, candidate + shift)) {
                        matches++;
                        break;
                    }
                }
            }
            if (matches >= beats.size() * 0.80) return true;
        }
        return false;
    }

    private static boolean similarShape(double[] signal, int first, int second) {
        double dot = 0;
        double firstPower = 0;
        double secondPower = 0;
        for (int offset = -15; offset <= 15; offset++) {
            double a = signal[first + offset];
            double b = signal[second + offset];
            dot += a * b;
            firstPower += a * a;
            secondPower += b * b;
        }
        return firstPower > 0 && secondPower > 0
                && dot / Math.sqrt(firstPower * secondPower) >= 0.67;
    }

    private static double[] average(double[] values, int radius) {
        double[] sums = new double[values.length + 1];
        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++) sums[i + 1] = sums[i] + values[i];
        for (int i = 0; i < values.length; i++) {
            int start = Math.max(0, i - radius);
            int end = Math.min(values.length, i + radius + 1);
            result[i] = (sums[end] - sums[start]) / (end - start);
        }
        return result;
    }

    private static double quantile(double[] sorted, double fraction) {
        return sorted[(int) ((sorted.length - 1) * fraction)];
    }
}
