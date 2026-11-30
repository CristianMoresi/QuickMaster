package com.quickmaster.processing.clip;

import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tape alignments' linear responses, measured with steady tones far below saturation. */
class TapePresetTest
{
    private static final int RATE = 48000;

    /** The gain of a tone through a fresh machine at its least drive, in dB. */
    private static double gainDb(Supplier<AnalogModel> f, double hz)
    {
        AnalogModel m = f.get();
        m.setDriveDb(m.minDriveDb());
        m.prepare(RATE, 2, 2048);
        int frames = RATE * 6, skip = RATE * 3;
        double[][] b = new double[2][2048];
        double in = 0, out = 0;
        int lat = m.latency();
        for (int pos = 0; pos < frames; pos += 2048)
        {
            int n = Math.min(2048, frames - pos);
            for (int i = 0; i < n; i++)
            {
                double v = 1e-3 * Math.sin(2 * Math.PI * hz * (pos + i) / RATE);
                b[0][i] = v;
                b[1][i] = v;
                if (pos + i - lat >= skip) in += v * v;
            }
            m.process(b, n);
            for (int i = 0; i < n; i++) if (pos + i >= skip + lat) out += b[0][i] * b[0][i];
        }
        return 10 * Math.log10(out / in);
    }

    @Test
    void theCleanMasterIsFlatFromTwentyHertzToSixteenKilohertz()
    {
        Supplier<AnalogModel> clean = AnalogModels.factory(SaturationType.TAPE, TapePreset.CLEAN_MASTER_30);
        double ref = gainDb(clean, 1000);
        for (double hz : new double[] { 20, 25, 31.5, 40, 63, 125, 250, 500, 2000, 4000, 8000, 12500, 16000 })
        {
            double d = gainDb(clean, hz) - ref;
            assertTrue(Math.abs(d) <= 0.5, hz + " Hz is " + d + " dB from 1 kHz");
        }
    }

    @Test
    void theFatAlignmentKeepsItsBumpOverAWholeLowEnd()
    {
        Supplier<AnalogModel> fat = AnalogModels.factory(SaturationType.TAPE, TapePreset.FAT_30);
        double ref = gainDb(fat, 1000);
        double sub = gainDb(fat, 20) - ref, bump = gainDb(fat, 125) - ref;
        assertTrue(sub > -2.0, "30 ips Fat at 20 Hz is " + sub + " dB");
        assertTrue(bump > 2.0, "30 ips Fat at 125 Hz is " + bump + " dB");
    }

    @Test
    void theSlowerAlignmentsKeepTheMachinesLowEnd()
    {
        for (TapePreset p : new TapePreset[] { TapePreset.MASTER_15, TapePreset.COLORED_15,
                TapePreset.WARM_7_5, TapePreset.VINTAGE_3_75 })
        {
            Supplier<AnalogModel> f = AnalogModels.factory(SaturationType.TAPE, p);
            double d = gainDb(f, 20) - gainDb(f, 1000);
            assertTrue(d < -3.0, p + " at 20 Hz is " + d + " dB");
        }
    }
}
