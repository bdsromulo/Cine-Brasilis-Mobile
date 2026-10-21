package br.com.cinebrasilis.sensor;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Leitura do acelerometro conforme especificado no UC6:
 * Detecta dois picos acima de 2,7 g em ate 500 ms, com intervalo minimo de 1,5 s entre deteccoes.
 */
public class ShakeDetector implements SensorEventListener {

    private static final float LIMIAR_GRAVIDADE_G = 2.7F;
    private static final int JANELA_DOIS_PICOS_MS = 500;
    private static final int INTERVALO_MINIMO_DETECCAO_MS = 1500;
    private static final int DEBOUNCE_PICO_MS = 90;

    public interface OnShakeListener {
        void onShake();
    }

    private final OnShakeListener listener;
    private long timestampPrimeiroPico = 0;
    private long timestampUltimoPico = 0;
    private long timestampUltimaDeteccao = 0;
    private int contagemPicos = 0;

    public ShakeDetector(OnShakeListener listener) {
        this.listener = listener;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (listener == null || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        float gX = x / SensorManager.GRAVITY_EARTH;
        float gY = y / SensorManager.GRAVITY_EARTH;
        float gZ = z / SensorManager.GRAVITY_EARTH;

        // Forca G resultante
        float forcaG = (float) Math.sqrt(gX * gX + gY * gY + gZ * gZ);

        if (forcaG >= LIMIAR_GRAVIDADE_G) {
            long agora = System.currentTimeMillis();

            // Respeita o intervalo minimo de 1,5 s entre deteccoes completas
            if (agora - timestampUltimaDeteccao < INTERVALO_MINIMO_DETECCAO_MS) {
                return;
            }

            // Evita contar a mesma amostra continua como dois picos
            if (agora - timestampUltimoPico < DEBOUNCE_PICO_MS) {
                return;
            }

            if (contagemPicos == 0 || (agora - timestampPrimeiroPico > JANELA_DOIS_PICOS_MS)) {
                contagemPicos = 1;
                timestampPrimeiroPico = agora;
                timestampUltimoPico = agora;
            } else {
                contagemPicos++;
                timestampUltimoPico = agora;
                if (contagemPicos >= 2 && (agora - timestampPrimeiroPico <= JANELA_DOIS_PICOS_MS)) {
                    timestampUltimaDeteccao = agora;
                    contagemPicos = 0;
                    listener.onShake();
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Nao utilizado
    }
}
