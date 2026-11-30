import com.dspark.analysis.LoudnessMeter;
import com.quickmaster.audio.WavFile;
import com.quickmaster.processing.ProcessingPipeline;
import com.quickmaster.processing.clip.SaturationProcessor;
import com.quickmaster.processing.clip.SaturationType;
import com.quickmaster.processing.clip.TapePreset;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * Whole-song acceptance of the saturation stage's analog models on a real
 * track, through the packaged classes: for every model (and every tape
 * alignment) at each reduction, the time the solve and render take, the
 * stage's meter on the song's loud peaks (the hops of the model's linear
 * response within 2 dB of its peak, at least the 32 loudest: never a gain,
 * the most nine in ten of them read exactly the knob to 0.001 dB, their
 * median, and the deepest reading anywhere), the fall of the song's peak from
 * the linear response and from the input, the loudness against the input,
 * the drive solved, whether the sine knee completed it, a second render
 * identical to the bit, and the source file unchanged.
 * <p>
 * Arguments: the WAV, then optional {@code db=1,3,6} and {@code types=TAPE,TUBE}.
 */
public final class SaturationTrackAudit
{
    public static void main(String[] args) throws Exception
    {
        Path wav = Path.of(args[0]);
        double[] reductions = { 1.0, 3.0, 6.0 };
        List<SaturationType> types = new ArrayList<>(List.of(SaturationType.TUBE_PREAMP,
                SaturationType.TRANSFORMER, SaturationType.MULTI_STAGE, SaturationType.TAPE));
        for (int i = 1; i < args.length; i++)
        {
            if (args[i].startsWith("db=")) reductions = Arrays.stream(args[i].substring(3).split(","))
                    .mapToDouble(Double::parseDouble).toArray();
            if (args[i].startsWith("types=")) types = Arrays.stream(args[i].substring(6).split(","))
                    .map(SaturationType::valueOf).toList();
        }
        String before = sha(wav);
        System.out.println("APPLICATION_CLASSES " + SaturationProcessor.class.getProtectionDomain().getCodeSource().getLocation());
        WavFile file = new WavFile(wav.toString());
        file.load();
        float[] source = file.getSamples();
        int ch = file.getChannels(), rate = file.getSampleRate();
        double inPeak = peakDb(source), inLufs = LoudnessMeter.measureIntegrated(source, rate, ch);
        System.out.printf(Locale.US, "SOURCE %s %.1f s %d Hz %d ch peak %.3f dBFS %.2f LUFS%n", wav.getFileName(),
                source.length / (double) ch / rate, rate, ch, inPeak, inLufs);
        int failures = 0;
        for (SaturationType type : types)
        {
            List<TapePreset> presets = type == SaturationType.TAPE ? List.of(TapePreset.values()) : Arrays.asList((TapePreset) null);
            for (TapePreset preset : presets)
                for (double db : reductions)
                {
                    float[] input = source.clone();
                    SaturationProcessor p = stage(type, preset, db);
                    long t = System.nanoTime();
                    float[] out = render(p, input, rate, ch);
                    double seconds = (System.nanoTime() - t) / 1e9;
                    float[] again = render(stage(type, preset, db), input, rate, ch);
                    double fall = p.getLinearPeakDb() - peakDb(out), inputFall = inPeak - peakDb(out);
                    double loud = LoudnessMeter.measureIntegrated(out, rate, ch) - inLufs;
                    boolean finite = true;
                    for (float v : out) finite &= Float.isFinite(v);
                    boolean same = Arrays.equals(out, again), untouched = Arrays.equals(input, source);
                    boolean kept = Math.abs(loud) <= 0.06 || p.isCompletedByKnee() && Math.abs(loud) <= 0.1;
                    int frames = out.length / ch;
                    double worst = 0.0;
                    boolean noGain = true;
                    for (long f = 0; f < frames; f += 512)
                    {
                        double gr = p.getGrAtPosition(f);
                        noGain &= gr <= 0.0;
                        worst = Math.min(worst, gr);
                    }
                    double[] peaks = loudReadings(p);
                    double ninth = share(peaks, 0.9), median = share(peaks, 0.5);
                    boolean exact = noGain && Math.abs(ninth - db) < 1e-3;
                    boolean pass = finite && same && untouched && exact && kept;
                    if (!pass) failures++;
                    System.out.printf(Locale.US, "%s %-11s %-16s %4.1f dB: %6.2f s renders %d drive %+7.3f dB loud peaks %d: nine in ten %.4f dB, median %.2f dB; deepest %.2f dB; peak fall from linear %.3f, from input %+.3f; loudness %+.3f dB knee=%b deterministic=%b%n",
                            pass ? "PASS" : "FAIL", type, preset == null ? "-" : preset.label(), db, seconds,
                            p.getSolveRenders(), p.getSolvedDriveDb(), peaks.length, ninth, median, -worst, fall,
                            inputFall, loud, p.isCompletedByKnee(), same);
                }
        }
        boolean sourceUnchanged = before.equals(sha(wav));
        System.out.println((failures == 0 && sourceUnchanged ? "SATURATION_TRACK_PASS" : "SATURATION_TRACK_FAIL")
                + " failures=" + failures + " sourceUnchanged=" + sourceUnchanged);
        if (failures != 0 || !sourceUnchanged) System.exit(1);
    }

    /** The meter's readings, as dB lost, on the loud peaks of the stage's linear response. */
    private static double[] loudReadings(SaturationProcessor p)
    {
        float[] ref = p.getLinearHopPeaks();
        double top = 0;
        for (float v : ref) top = Math.max(top, v);
        List<Integer> loud = new ArrayList<>();
        for (int h = 0; h < ref.length; h++) if (ref[h] > 0 && ref[h] >= top * Math.pow(10, -0.1)) loud.add(h);
        if (loud.size() < 32)
        {
            Integer[] order = new Integer[ref.length];
            for (int h = 0; h < order.length; h++) order[h] = h;
            Arrays.sort(order, (x, y) -> Float.compare(ref[y], ref[x]));
            loud.clear();
            for (int k = 0; k < Math.min(32, order.length); k++) if (ref[order[k]] > 0) loud.add(order[k]);
        }
        double[] r = new double[loud.size()];
        for (int i = 0; i < r.length; i++) r[i] = -p.getGrAtPosition((long) loud.get(i) * 1024);
        Arrays.sort(r);
        return r;
    }

    /** The value the given share of sorted values do not exceed, linear between ranks. */
    private static double share(double[] sorted, double share)
    {
        if (sorted.length == 0) return 0;
        double at = share * (sorted.length - 1);
        int i = (int) Math.floor(at);
        return i + 1 < sorted.length ? sorted[i] + (at - i) * (sorted[i + 1] - sorted[i]) : sorted[sorted.length - 1];
    }

    private static SaturationProcessor stage(SaturationType type, TapePreset preset, double db)
    {
        SaturationProcessor p = new SaturationProcessor();
        p.setEnabled(true);
        p.setType(type);
        if (preset != null) p.setTapePreset(preset);
        p.setSatDb(db);
        return p;
    }

    private static float[] render(SaturationProcessor p, float[] input, int rate, int ch)
    {
        ProcessingPipeline pipe = new ProcessingPipeline();
        pipe.addProcessor(p);
        pipe.prepare(rate, input.length);
        return pipe.analyzeAndRender(input, ch, 0, null, null, null);
    }

    private static double peakDb(float[] x)
    {
        double p = 0;
        for (float v : x) p = Math.max(p, Math.abs(v));
        return 20 * Math.log10(p);
    }

    private static String sha(Path p) throws Exception
    {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));
    }
}
