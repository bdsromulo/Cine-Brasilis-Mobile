package br.com.cinebrasilis.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.com.cinebrasilis.dao.BancoHelper;

/**
 * Camada transversal de sincronizacao de dados:
 * Mantem o aplicativo 100% funcional localmente via SQLite (offline-first)
 * e gerencia a fila de pendencias para sincronizacao com o servidor MySQL externo (ver ServidorMySQL).
 */
public class SincronizadorManager {

    private static final ExecutorService SYNC_EXECUTOR = Executors.newSingleThreadExecutor();

    public static boolean possuiConexaoRede(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                NetworkInfo info = cm.getActiveNetworkInfo();
                return info != null && info.isConnected();
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static void agendarSincronizacaoEmBackground(Context context) {
        sincronizar(context, null);
    }

    /** Sincroniza em segundo plano e, ao terminar (com ou sem sucesso), executa depois na thread da tela. */
    public static void sincronizar(Context context, final Runnable depois) {
        final Context appContext = context.getApplicationContext();
        SYNC_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                // Abre o SQLite fora da thread da tela (a primeira carga do catalogo e demorada)
                BancoHelper.getInstance(appContext).getWritableDatabase();
                if (ServidorMySQL.configurado() && possuiConexaoRede(appContext)) {
                    try {
                        new ServidorMySQL(appContext).sincronizar();
                    } catch (Exception e) {
                        // Sem servidor: as pendencias continuam na fila
                        Log.w("CineBrasilisSync", "Falha ao sincronizar", e);
                    }
                }
                if (depois != null) {
                    new Handler(Looper.getMainLooper()).post(depois);
                }
            }
        });
    }
}
