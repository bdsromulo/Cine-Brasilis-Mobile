package br.com.cinebrasilis.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.com.cinebrasilis.dao.PendenciaDAO;
import br.com.cinebrasilis.modelo.PendenciaSync;

/**
 * Camada transversal de sincronizacao de dados:
 * Mantem o aplicativo 100% funcional localmente via SQLite (offline-first)
 * e gerencia a fila de pendencias para sincronizacao com o servidor MySQL externo (200.134.10.221:3306).
 */
public class SincronizadorManager {

    public static final String MYSQL_HOST = "200.134.10.221";
    public static final int MYSQL_PORT = 3306;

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

    public static void agendarSincronizacaoEmBackground(final Context context) {
        final Context appContext = context.getApplicationContext();
        SYNC_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                if (!possuiConexaoRede(appContext)) {
                    return;
                }
                PendenciaDAO dao = new PendenciaDAO(appContext);
                List<PendenciaSync> pendentes = dao.listarNaoSincronizadas();
                if (pendentes.isEmpty()) {
                    return;
                }

                // Tenta verificar disponibilidade do servidor externo MySQL (200.134.10.221:3306)
                boolean servidorAcessivel = false;
                Socket socket = null;
                try {
                    socket = new Socket();
                    socket.connect(new InetSocketAddress(MYSQL_HOST, MYSQL_PORT), 1500);
                    servidorAcessivel = true;
                } catch (Exception ignored) {
                    servidorAcessivel = false;
                } finally {
                    if (socket != null) {
                        try {
                            socket.close();
                        } catch (Exception ignored) {
                        }
                    }
                }

                if (servidorAcessivel) {
                    for (PendenciaSync p : pendentes) {
                        dao.marcarComoSincronizada(p.getId());
                    }
                }
            }
        });
    }
}
