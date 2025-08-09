import javax.sound.sampled.*;

public class SimpleBeepClip {
    private int frequency;
    private int duration;

    public SimpleBeepClip(int frequency, int duration) {
        this.frequency = frequency;
        this.duration = duration;
    }

    public void play() {
        try {
            int sampleRate = 8000;
            int samples = (sampleRate * duration) / 1000;
            byte[] buffer = new byte[samples];

            for (int i = 0; i < samples; i++) {
                double angle = 2.0 * Math.PI * i * frequency / sampleRate;
                buffer[i] = (byte) (Math.sin(angle) * 127);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            DataLine.Info info = new DataLine.Info(Clip.class, format);

            if (AudioSystem.isLineSupported(info)) {
                Clip clip = (Clip) AudioSystem.getLine(info);
                clip.open(format, buffer, 0, buffer.length);
                clip.start();
            }
        } catch (Exception e) {
            // Silently ignore audio errors
        }
    }
}