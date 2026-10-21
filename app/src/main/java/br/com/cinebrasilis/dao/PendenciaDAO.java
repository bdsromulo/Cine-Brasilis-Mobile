package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import br.com.cinebrasilis.modelo.PendenciaSync;

public class PendenciaDAO {

    private static final String TABELA = "pendencias_sync";
    private final BancoHelper helper;

    public PendenciaDAO(Context context) {
        this.helper = BancoHelper.getInstance(context);
    }

    public void registrarPendencia(String entidade, String operacao, String payload) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("entidade", entidade);
        cv.put("operacao", operacao);
        cv.put("payload", payload);
        cv.put("timestamp", System.currentTimeMillis());
        cv.put("sincronizado", 0);
        db.insert(TABELA, null, cv);
    }

    public List<PendenciaSync> listarNaoSincronizadas() {
        List<PendenciaSync> lista = new ArrayList<PendenciaSync>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABELA + " WHERE sincronizado = 0 ORDER BY timestamp ASC;", null);
        while (c.moveToNext()) {
            PendenciaSync p = new PendenciaSync();
            p.setId(c.getLong(c.getColumnIndexOrThrow("id")));
            p.setEntidade(c.getString(c.getColumnIndexOrThrow("entidade")));
            p.setOperacao(c.getString(c.getColumnIndexOrThrow("operacao")));
            p.setPayload(c.getString(c.getColumnIndexOrThrow("payload")));
            p.setTimestamp(c.getLong(c.getColumnIndexOrThrow("timestamp")));
            p.setSincronizado(c.getInt(c.getColumnIndexOrThrow("sincronizado")));
            lista.add(p);
        }
        c.close();
        return lista;
    }

    public int contarNaoSincronizadas() {
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + TABELA + " WHERE sincronizado = 0;", null);
        int count = 0;
        if (c.moveToFirst()) {
            count = c.getInt(0);
        }
        c.close();
        return count;
    }

    public void marcarComoSincronizada(Long id) {
        ContentValues cv = new ContentValues();
        cv.put("sincronizado", 1);
        helper.getWritableDatabase().update(TABELA, cv, "id = ?", new String[]{String.valueOf(id)});
    }
}
