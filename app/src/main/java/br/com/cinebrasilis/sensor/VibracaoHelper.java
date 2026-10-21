package br.com.cinebrasilis.sensor;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Recurso fisico de vibracao (UC6 - Fluxo 5):
 * Aciona o motor de vibracao quando disponivel no dispositivo para retorno tatil da indicacao.
 */
public class VibracaoHelper {

    public static void vibrarConfirmacao(Context context) {
        try {
            Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(180);
                }
            }
        } catch (Exception ignored) {
            // Caso o dispositivo nao possua motor de vibracao ou permissao
        }
    }
}
