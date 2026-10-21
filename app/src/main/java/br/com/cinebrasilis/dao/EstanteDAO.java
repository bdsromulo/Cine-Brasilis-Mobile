package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemEstante;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class EstanteDAO {

    private static final String TABELA = "estante";
    private final BancoHelper helper;
    private final PendenciaDAO pendenciaDAO;
    private final Context context;

    public EstanteDAO(Context context) {
        this.context = context.getApplicationContext();
        this.helper = BancoHelper.getInstance(this.context);
        this.pendenciaDAO = new PendenciaDAO(this.context);
    }

    public void salvarNaEstante(String usuarioEmail, Long filmeId, String tipo, int notaPessoal) {
        if (usuarioEmail == null || filmeId == null) return;
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("usuario_email", usuarioEmail.trim().toLowerCase());
        cv.put("filme_id", filmeId);
        cv.put("tipo", tipo);
        cv.put("nota_pessoal", ItemEstante.TIPO_JA_VI.equals(tipo) ? notaPessoal : 0);
        cv.put("data_marcacao", System.currentTimeMillis());

        db.insertWithOnConflict(TABELA, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        pendenciaDAO.registrarPendencia("estante", "UPSERT:" + tipo + ":nota=" + notaPessoal,
                usuarioEmail + "|" + filmeId);
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public void moverAba(String usuarioEmail, Long filmeId, String novoTipo, int notaPessoal) {
        salvarNaEstante(usuarioEmail, filmeId, novoTipo, notaPessoal);
    }

    public void removerDaEstante(String usuarioEmail, Long filmeId) {
        if (usuarioEmail == null || filmeId == null) return;
        helper.getWritableDatabase().delete(TABELA,
                "LOWER(usuario_email) = LOWER(?) AND filme_id = ?",
                new String[]{usuarioEmail.trim(), String.valueOf(filmeId)});
        pendenciaDAO.registrarPendencia("estante", "DELETE", usuarioEmail + "|" + filmeId);
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public ItemEstante buscarMarcacao(String usuarioEmail, Long filmeId) {
        if (usuarioEmail == null || filmeId == null) return null;
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABELA + " WHERE LOWER(usuario_email) = LOWER(?) AND filme_id = ?;",
                new String[]{usuarioEmail.trim(), String.valueOf(filmeId)});
        ItemEstante item = null;
        if (c.moveToFirst()) {
            item = new ItemEstante();
            item.setId(c.getLong(c.getColumnIndexOrThrow("id")));
            item.setUsuarioEmail(c.getString(c.getColumnIndexOrThrow("usuario_email")));
            item.setFilmeId(c.getLong(c.getColumnIndexOrThrow("filme_id")));
            item.setTipo(c.getString(c.getColumnIndexOrThrow("tipo")));
            item.setNotaPessoal(c.getInt(c.getColumnIndexOrThrow("nota_pessoal")));
            item.setDataMarcacao(c.getLong(c.getColumnIndexOrThrow("data_marcacao")));
        }
        c.close();
        return item;
    }

    public List<ItemEstante> listarPorTipo(String usuarioEmail, String tipo) {
        List<ItemEstante> lista = new ArrayList<ItemEstante>();
        if (usuarioEmail == null) return lista;

        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT e.id AS est_id, e.usuario_email, e.filme_id, e.tipo, e.nota_pessoal, e.data_marcacao, "
                + "f.* FROM " + TABELA + " e "
                + "INNER JOIN filmes f ON f.id = e.filme_id "
                + "WHERE LOWER(e.usuario_email) = LOWER(?) AND e.tipo = ? "
                + "ORDER BY e.data_marcacao DESC;";

        Cursor c = db.rawQuery(sql, new String[]{usuarioEmail.trim(), tipo});
        while (c.moveToNext()) {
            ItemEstante item = new ItemEstante();
            item.setId(c.getLong(c.getColumnIndexOrThrow("est_id")));
            item.setUsuarioEmail(c.getString(c.getColumnIndexOrThrow("usuario_email")));
            item.setFilmeId(c.getLong(c.getColumnIndexOrThrow("filme_id")));
            item.setTipo(c.getString(c.getColumnIndexOrThrow("tipo")));
            item.setNotaPessoal(c.getInt(c.getColumnIndexOrThrow("nota_pessoal")));
            item.setDataMarcacao(c.getLong(c.getColumnIndexOrThrow("data_marcacao")));

            Filme filme = FilmeDAO.mapearCursor(c);
            item.setFilme(filme);
            lista.add(item);
        }
        c.close();
        return lista;
    }

    public Set<Long> listarIdsPorTipo(String usuarioEmail, String tipo) {
        Set<Long> ids = new HashSet<Long>();
        if (usuarioEmail == null) return ids;
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT filme_id FROM " + TABELA + " WHERE LOWER(usuario_email) = LOWER(?) AND tipo = ?;",
                new String[]{usuarioEmail.trim(), tipo});
        while (c.moveToNext()) {
            ids.add(c.getLong(0));
        }
        c.close();
        return ids;
    }
}
