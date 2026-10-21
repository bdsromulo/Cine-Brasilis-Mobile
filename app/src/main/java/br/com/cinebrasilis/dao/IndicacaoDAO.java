package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.HashSet;
import java.util.Set;

import br.com.cinebrasilis.sync.SincronizadorManager;

public class IndicacaoDAO {

    private static final String TABELA = "indicacoes";
    private static final long SETE_DIAS_MS = 7L * 24L * 60L * 60L * 1000L;

    private final BancoHelper helper;
    private final PendenciaDAO pendenciaDAO;
    private final Context context;

    public IndicacaoDAO(Context context) {
        this.context = context.getApplicationContext();
        this.helper = BancoHelper.getInstance(this.context);
        this.pendenciaDAO = new PendenciaDAO(this.context);
    }

    public Long registrarIndicacao(String usuarioEmail, Long filmeId, String fonte) {
        ContentValues cv = new ContentValues();
        cv.put("usuario_email", usuarioEmail.trim().toLowerCase());
        cv.put("filme_id", filmeId);
        cv.put("fonte", fonte);
        cv.put("resposta", "");
        cv.put("timestamp", System.currentTimeMillis());
        long id = helper.getWritableDatabase().insert(TABELA, null, cv);
        pendenciaDAO.registrarPendencia("indicacoes", "INSERT", usuarioEmail + "|" + filmeId);
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
        return id;
    }

    public void registrarResposta(Long indicacaoId, String resposta) {
        if (indicacaoId == null) return;
        ContentValues cv = new ContentValues();
        cv.put("resposta", resposta);
        helper.getWritableDatabase().update(TABELA, cv, "id = ?", new String[]{String.valueOf(indicacaoId)});
        pendenciaDAO.registrarPendencia("indicacoes", "RESPOSTA:" + resposta, String.valueOf(indicacaoId));
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    /**
     * Retorna os IDs dos filmes indicados ao usuario nos ultimos 7 dias (UC6 - Fluxo 2).
     */
    public Set<Long> listarFilmesIndicadosUltimos7Dias(String usuarioEmail) {
        Set<Long> ids = new HashSet<Long>();
        if (usuarioEmail == null) return ids;
        long limite = System.currentTimeMillis() - SETE_DIAS_MS;
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT DISTINCT filme_id FROM " + TABELA + " WHERE LOWER(usuario_email) = LOWER(?) AND timestamp >= ?;",
                new String[]{usuarioEmail.trim(), String.valueOf(limite)});
        while (c.moveToNext()) {
            ids.add(c.getLong(0));
        }
        c.close();
        return ids;
    }

    /**
     * Reinicia o historico de indicacoes do usuario para a fonte escolhida (UC6 - Fluxo 2.A).
     */
    public void reiniciarHistoricoFonte(String usuarioEmail, String fonte) {
        if (usuarioEmail == null) return;
        SQLiteDatabase db = helper.getWritableDatabase();
        if (fonte != null && !fonte.isEmpty()) {
            db.delete(TABELA, "LOWER(usuario_email) = LOWER(?) AND fonte = ?",
                    new String[]{usuarioEmail.trim(), fonte});
        } else {
            db.delete(TABELA, "LOWER(usuario_email) = LOWER(?)",
                    new String[]{usuarioEmail.trim()});
        }
    }
}
