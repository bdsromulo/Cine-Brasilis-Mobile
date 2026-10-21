package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import br.com.cinebrasilis.modelo.Review;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class ReviewDAO {

    private static final String TABELA = "reviews";
    private final BancoHelper helper;
    private final FilmeDAO filmeDAO;
    private final PendenciaDAO pendenciaDAO;
    private final Context context;

    public ReviewDAO(Context context) {
        this.context = context.getApplicationContext();
        this.helper = BancoHelper.getInstance(this.context);
        this.filmeDAO = new FilmeDAO(this.context);
        this.pendenciaDAO = new PendenciaDAO(this.context);
    }

    /**
     * Lista as reviews visiveis (ativas ou denunciadas, pois permanecem visiveis ate moderacao conforme UC10 - Fluxo 3).
     */
    public List<Review> listarVisiveisPorFilme(Long filmeId) {
        List<Review> lista = new ArrayList<Review>();
        if (filmeId == null) return lista;
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT r.*, f.titulo AS filme_titulo FROM " + TABELA + " r "
                + "LEFT JOIN filmes f ON f.id = r.filme_id "
                + "WHERE r.filme_id = ? AND r.situacao != ? "
                + "ORDER BY r.id DESC;";
        Cursor c = db.rawQuery(sql, new String[]{String.valueOf(filmeId), Review.SITUACAO_OCULTA});
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    /**
     * Busca review existente de um curador para um filme (limite de 1 review por filme por curador - UC9).
     */
    public Review buscarPorFilmeECurador(Long filmeId, String curadorEmail) {
        if (filmeId == null || curadorEmail == null) return null;
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT r.*, f.titulo AS filme_titulo FROM " + TABELA + " r "
                + "LEFT JOIN filmes f ON f.id = r.filme_id "
                + "WHERE r.filme_id = ? AND LOWER(r.curador_email) = LOWER(?);";
        Cursor c = db.rawQuery(sql, new String[]{String.valueOf(filmeId), curadorEmail.trim()});
        Review r = null;
        if (c.moveToFirst()) {
            r = mapearCursor(c);
        }
        c.close();
        return r;
    }

    public void salvarOuAtualizarReview(Long filmeId, String curadorEmail, String curadorNome, int nota, String texto) {
        SQLiteDatabase db = helper.getWritableDatabase();
        Review existente = buscarPorFilmeECurador(filmeId, curadorEmail);
        String hoje = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());

        ContentValues cv = new ContentValues();
        cv.put("filme_id", filmeId);
        cv.put("curador_email", curadorEmail.trim().toLowerCase());
        cv.put("curador_nome", curadorNome);
        cv.put("nota", nota);
        cv.put("texto", texto.trim());
        cv.put("data_publicacao", hoje);

        if (existente == null) {
            cv.put("situacao", Review.SITUACAO_ATIVA);
            cv.put("quantidade_denuncias", 0);
            db.insert(TABELA, null, cv);
        } else {
            if (Review.SITUACAO_OCULTA.equals(existente.getSituacao())) {
                cv.put("situacao", Review.SITUACAO_ATIVA);
            }
            db.update(TABELA, cv, "id = ?", new String[]{String.valueOf(existente.getId())});
        }

        filmeDAO.recalcularNotaMediaFilme(filmeId);
        pendenciaDAO.registrarPendencia("reviews", "UPSERT", filmeId + "|" + curadorEmail);
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public boolean excluirReviewDoCurador(Long filmeId, String curadorEmail) {
        if (filmeId == null || curadorEmail == null) return false;
        int afetados = helper.getWritableDatabase().delete(TABELA,
                "filme_id = ? AND LOWER(curador_email) = LOWER(?)",
                new String[]{String.valueOf(filmeId), curadorEmail.trim()});
        if (afetados > 0) {
            filmeDAO.recalcularNotaMediaFilme(filmeId);
            pendenciaDAO.registrarPendencia("reviews", "DELETE", filmeId + "|" + curadorEmail);
            SincronizadorManager.agendarSincronizacaoEmBackground(context);
            return true;
        }
        return false;
    }

    /**
     * Denuncia de review (UC10 - Fluxo 1, 2 e 3):
     * Registra o motivo, incrementa a contagem e altera a situacao para "denunciada", permanecendo visivel.
     */
    public void denunciarReview(Long reviewId, String motivo) {
        if (reviewId == null) return;
        SQLiteDatabase db = helper.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT motivo_denuncia, quantidade_denuncias FROM " + TABELA + " WHERE id = ?;",
                new String[]{String.valueOf(reviewId)});
        int qtdAtual = 0;
        String motivoAtual = "";
        if (c.moveToFirst()) {
            motivoAtual = c.getString(0);
            qtdAtual = c.getInt(1);
        }
        c.close();

        String novoMotivo = motivo;
        if (motivoAtual != null && !motivoAtual.isEmpty() && !motivoAtual.contains(motivo)) {
            novoMotivo = motivoAtual + ", " + motivo;
        }

        ContentValues cv = new ContentValues();
        cv.put("situacao", Review.SITUACAO_DENUNCIADA);
        cv.put("motivo_denuncia", novoMotivo);
        cv.put("quantidade_denuncias", qtdAtual + 1);
        db.update(TABELA, cv, "id = ?", new String[]{String.valueOf(reviewId)});

        pendenciaDAO.registrarPendencia("reviews", "DENUNCIAR:" + motivo, String.valueOf(reviewId));
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public List<Review> listarDenunciadas() {
        List<Review> lista = new ArrayList<Review>();
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT r.*, f.titulo AS filme_titulo FROM " + TABELA + " r "
                + "LEFT JOIN filmes f ON f.id = r.filme_id "
                + "WHERE r.situacao = ? "
                + "ORDER BY r.quantidade_denuncias DESC, r.id DESC;";
        Cursor c = db.rawQuery(sql, new String[]{Review.SITUACAO_DENUNCIADA});
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    /**
     * Moderacao pelo Administrador (UC10 - Fluxo 5):
     * Oculta a review ou a mantem ativa, encerrando as denuncias.
     */
    public void moderarReview(Long reviewId, Long filmeId, boolean ocultar) {
        ContentValues cv = new ContentValues();
        cv.put("situacao", ocultar ? Review.SITUACAO_OCULTA : Review.SITUACAO_ATIVA);
        if (!ocultar) {
            cv.put("quantidade_denuncias", 0);
            cv.put("motivo_denuncia", (String) null);
        }
        helper.getWritableDatabase().update(TABELA, cv, "id = ?", new String[]{String.valueOf(reviewId)});
        if (filmeId != null) {
            filmeDAO.recalcularNotaMediaFilme(filmeId);
        }
        pendenciaDAO.registrarPendencia("reviews", ocultar ? "MODERAR_OCULTAR" : "MODERAR_MANTER", String.valueOf(reviewId));
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    private Review mapearCursor(Cursor c) {
        Review r = new Review();
        r.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        r.setFilmeId(c.getLong(c.getColumnIndexOrThrow("filme_id")));
        r.setCuradorEmail(c.getString(c.getColumnIndexOrThrow("curador_email")));
        r.setCuradorNome(c.getString(c.getColumnIndexOrThrow("curador_nome")));
        r.setNota(c.getInt(c.getColumnIndexOrThrow("nota")));
        r.setTexto(c.getString(c.getColumnIndexOrThrow("texto")));
        r.setSituacao(c.getString(c.getColumnIndexOrThrow("situacao")));
        r.setMotivoDenuncia(c.getString(c.getColumnIndexOrThrow("motivo_denuncia")));
        r.setQuantidadeDenuncias(c.getInt(c.getColumnIndexOrThrow("quantidade_denuncias")));
        r.setDataPublicacao(c.getString(c.getColumnIndexOrThrow("data_publicacao")));
        int idxTitulo = c.getColumnIndex("filme_titulo");
        if (idxTitulo >= 0) {
            r.setFilmeTitulo(c.getString(idxTitulo));
        }
        return r;
    }
}
