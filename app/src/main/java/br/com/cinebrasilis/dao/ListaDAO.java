package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemLista;
import br.com.cinebrasilis.modelo.ListaCuradoria;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class ListaDAO {

    private static final String TABELA_LISTAS = "listas_curadoria";
    private static final String TABELA_ITENS = "itens_lista";

    private final BancoHelper helper;
    private final PendenciaDAO pendenciaDAO;
    private final Context context;

    public ListaDAO(Context context) {
        this.context = context.getApplicationContext();
        this.helper = BancoHelper.getInstance(this.context);
        this.pendenciaDAO = new PendenciaDAO(this.context);
    }

    public List<ListaCuradoria> listarPublicadas() {
        List<ListaCuradoria> listas = new ArrayList<ListaCuradoria>();
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT l.*, (SELECT COUNT(*) FROM " + TABELA_ITENS + " i WHERE i.lista_id = l.id) AS qtd "
                + "FROM " + TABELA_LISTAS + " l "
                + "WHERE l.situacao = ? "
                + "ORDER BY l.id DESC;";
        Cursor c = db.rawQuery(sql, new String[]{ListaCuradoria.SITUACAO_PUBLICADA});
        while (c.moveToNext()) {
            listas.add(mapearLista(c));
        }
        c.close();
        return listas;
    }

    public List<ListaCuradoria> listarPorCurador(String curadorEmail) {
        List<ListaCuradoria> listas = new ArrayList<ListaCuradoria>();
        if (curadorEmail == null) return listas;
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT l.*, (SELECT COUNT(*) FROM " + TABELA_ITENS + " i WHERE i.lista_id = l.id) AS qtd "
                + "FROM " + TABELA_LISTAS + " l "
                + "WHERE LOWER(l.curador_email) = LOWER(?) "
                + "ORDER BY l.id DESC;";
        Cursor c = db.rawQuery(sql, new String[]{curadorEmail.trim()});
        while (c.moveToNext()) {
            listas.add(mapearLista(c));
        }
        c.close();
        return listas;
    }

    public ListaCuradoria buscarPorIdComItens(Long listaId) {
        if (listaId == null) return null;
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT l.*, (SELECT COUNT(*) FROM " + TABELA_ITENS + " i WHERE i.lista_id = l.id) AS qtd "
                + "FROM " + TABELA_LISTAS + " l WHERE l.id = ?;";
        Cursor c = db.rawQuery(sql, new String[]{String.valueOf(listaId)});
        ListaCuradoria lista = null;
        if (c.moveToFirst()) {
            lista = mapearLista(c);
        }
        c.close();

        if (lista != null) {
            lista.setItens(listarItensDaLista(listaId));
        }
        return lista;
    }

    public List<ItemLista> listarItensDaLista(Long listaId) {
        List<ItemLista> itens = new ArrayList<ItemLista>();
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT il.id AS item_id, il.lista_id, il.filme_id, il.ordem, il.comentario, f.* "
                + "FROM " + TABELA_ITENS + " il "
                + "INNER JOIN filmes f ON f.id = il.filme_id "
                + "WHERE il.lista_id = ? "
                + "ORDER BY il.ordem ASC;";
        Cursor c = db.rawQuery(sql, new String[]{String.valueOf(listaId)});
        while (c.moveToNext()) {
            ItemLista item = new ItemLista();
            item.setId(c.getLong(c.getColumnIndexOrThrow("item_id")));
            item.setListaId(c.getLong(c.getColumnIndexOrThrow("lista_id")));
            item.setFilmeId(c.getLong(c.getColumnIndexOrThrow("filme_id")));
            item.setOrdem(c.getInt(c.getColumnIndexOrThrow("ordem")));
            item.setComentario(c.getString(c.getColumnIndexOrThrow("comentario")));

            Filme filme = FilmeDAO.mapearCursor(c);
            item.setFilme(filme);
            itens.add(item);
        }
        c.close();
        return itens;
    }

    public Long salvarListaCompleta(ListaCuradoria lista) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        Long listaId = lista.getId();
        try {
            ContentValues cv = new ContentValues();
            cv.put("curador_email", lista.getCuradorEmail());
            cv.put("curador_nome", lista.getCuradorNome());
            cv.put("titulo", lista.getTitulo());
            cv.put("descricao", lista.getDescricao());
            cv.put("situacao", lista.getSituacao());

            if (listaId == null || listaId <= 0) {
                listaId = db.insert(TABELA_LISTAS, null, cv);
                lista.setId(listaId);
            } else {
                db.update(TABELA_LISTAS, cv, "id = ?", new String[]{String.valueOf(listaId)});
                db.delete(TABELA_ITENS, "lista_id = ?", new String[]{String.valueOf(listaId)});
            }

            List<ItemLista> itens = lista.getItens();
            if (itens != null) {
                for (int i = 0; i < itens.size(); i++) {
                    ItemLista item = itens.get(i);
                    ContentValues cvItem = new ContentValues();
                    cvItem.put("lista_id", listaId);
                    cvItem.put("filme_id", item.getFilmeId());
                    cvItem.put("ordem", i + 1);
                    cvItem.put("comentario", item.getComentario());
                    db.insert(TABELA_ITENS, null, cvItem);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        pendenciaDAO.registrarPendencia("listas_curadoria", "SAVE:" + lista.getSituacao(), String.valueOf(listaId));
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
        return listaId;
    }

    public boolean excluirListaDoCurador(Long listaId, String curadorEmail) {
        if (listaId == null || curadorEmail == null) return false;
        SQLiteDatabase db = helper.getWritableDatabase();
        int afetados = db.delete(TABELA_LISTAS, "id = ? AND LOWER(curador_email) = LOWER(?)",
                new String[]{String.valueOf(listaId), curadorEmail.trim()});
        if (afetados > 0) {
            db.delete(TABELA_ITENS, "lista_id = ?", new String[]{String.valueOf(listaId)});
            pendenciaDAO.registrarPendencia("listas_curadoria", "DELETE", String.valueOf(listaId));
            SincronizadorManager.agendarSincronizacaoEmBackground(context);
            return true;
        }
        return false;
    }

    private ListaCuradoria mapearLista(Cursor c) {
        ListaCuradoria l = new ListaCuradoria();
        l.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        l.setCuradorEmail(c.getString(c.getColumnIndexOrThrow("curador_email")));
        l.setCuradorNome(c.getString(c.getColumnIndexOrThrow("curador_nome")));
        l.setTitulo(c.getString(c.getColumnIndexOrThrow("titulo")));
        l.setDescricao(c.getString(c.getColumnIndexOrThrow("descricao")));
        l.setSituacao(c.getString(c.getColumnIndexOrThrow("situacao")));
        int idxQtd = c.getColumnIndex("qtd");
        if (idxQtd >= 0) {
            l.setQuantidadeFilmes(c.getInt(idxQtd));
        }
        return l;
    }
}
