package com.saimvibecoder.typewriterkeyboard;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Vibrator;

/** Sound and vibration for a key strike. */
final class Feel {
    private final SoundPool pool;
    /** Per machine: eight strikes, then space, then backspace. */
    private static final int[][] RAW = {
        {R.raw.olivetti1, R.raw.olivetti2, R.raw.olivetti3, R.raw.olivetti4, R.raw.olivetti5, R.raw.olivetti6, R.raw.olivetti7, R.raw.olivetti8, R.raw.olivetti_space, R.raw.olivetti_back},
        {R.raw.hermes1, R.raw.hermes2, R.raw.hermes3, R.raw.hermes4, R.raw.hermes5, R.raw.hermes6, R.raw.hermes7, R.raw.hermes8, R.raw.hermes_space, R.raw.hermes_back},
        {R.raw.smith1, R.raw.smith2, R.raw.smith3, R.raw.smith4, R.raw.smith5, R.raw.smith6, R.raw.smith7, R.raw.smith8, R.raw.smith_space, R.raw.smith_back},
    };
    private final int[][] ids = new int[3][10];
    private final int ret;
    private final AudioManager audio;
    private final Vibrator vib;

    Feel(Context c) {
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        for (int m = 0; m < 3; m++) for (int i = 0; i < 10; i++) ids[m][i] = pool.load(c, RAW[m][i], 1);
        ret = pool.load(c, R.raw.ret, 1);
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
    }

    void strike(int code, Prefs p) {
        if (p.vibrate && vib != null) try { vib.vibrate(code == Keys.SPACE || code == Keys.ENTER ? 16 : 10); } catch (RuntimeException ignored) { }
        if (!p.sound || audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        // like the real thing, each key has its own typebar and so its own voice
        int id = code == Keys.ENTER ? ret : ids[p.machine][code == Keys.SPACE ? 8 : code == Keys.BACK ? 9 : Math.abs(code * 5) % 8];
        float v = p.volume / 100f * (.88f + .12f * (float) Math.random()); v = v * v;      // squared: perceived loudness
        pool.play(id, v, v, 1, 0, code > 32 ? .985f + (float) Math.random() * .03f : 1f);
    }

    void release() { pool.release(); }
}
