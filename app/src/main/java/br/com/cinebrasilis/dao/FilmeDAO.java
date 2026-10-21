package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import br.com.cinebrasilis.modelo.Filme;

public class FilmeDAO {

    public static final int TAMANHO_PAGINA = 30;
    private static final String TABELA = "filmes";
    private final BancoHelper helper;

    public FilmeDAO(Context context) {
        this.helper = BancoHelper.getInstance(context);
    }

    public Filme buscarPorId(Long id) {
        if (id == null) return null;
        Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM " + TABELA + " WHERE id = ?;",
                new String[]{String.valueOf(id)});
        Filme f = null;
        if (c.moveToFirst()) {
            f = mapearCursor(c);
        }
        c.close();
        return f;
    }

    /**
     * Consulta paginada do catalogo em paginas de 30 itens (UC3 - Fluxo 2, 3 e 4).
     */
    public List<Filme> consultarCatalogoPaginado(String buscaTitulo, String genero, String decada, String regiao, String metragem, int pagina) {
        List<Filme> lista = new ArrayList<Filme>();
        StringBuilder sql = new StringBuilder("SELECT * FROM " + TABELA + " WHERE 1=1");
        List<String> args = new ArrayList<String>();

        if (buscaTitulo != null && !buscaTitulo.trim().isEmpty()) {
            sql.append(" AND (titulo LIKE ? OR diretor LIKE ?)");
            String like = "%" + buscaTitulo.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (genero != null && !genero.isEmpty() && !genero.equalsIgnoreCase("Todos")) {
            sql.append(" AND genero LIKE ?");
            args.add("%" + genero + "%");
        }
        if (decada != null && !decada.isEmpty() && !decada.equalsIgnoreCase("Todas")) {
            sql.append(" AND decada = ?");
            args.add(decada);
        }
        if (regiao != null && !regiao.isEmpty() && !regiao.equalsIgnoreCase("Todas")) {
            sql.append(" AND regiao = ?");
            args.add(regiao);
        }
        if (metragem != null && !metragem.isEmpty() && !metragem.equalsIgnoreCase("Todas")) {
            sql.append(" AND metragem = ?");
            args.add(metragem);
        }

        int offset = Math.max(0, pagina) * TAMANHO_PAGINA;
        sql.append(" ORDER BY votos_base DESC, nota_media DESC, titulo ASC LIMIT ")
                .append(TAMANHO_PAGINA)
                .append(" OFFSET ")
                .append(offset)
                .append(";");

        Cursor c = helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    public int contarFilmesComFiltros(String buscaTitulo, String genero, String decada, String regiao, String metragem) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM " + TABELA + " WHERE 1=1");
        List<String> args = new ArrayList<String>();

        if (buscaTitulo != null && !buscaTitulo.trim().isEmpty()) {
            sql.append(" AND (titulo LIKE ? OR diretor LIKE ?)");
            String like = "%" + buscaTitulo.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (genero != null && !genero.isEmpty() && !genero.equalsIgnoreCase("Todos")) {
            sql.append(" AND genero LIKE ?");
            args.add("%" + genero + "%");
        }
        if (decada != null && !decada.isEmpty() && !decada.equalsIgnoreCase("Todas")) {
            sql.append(" AND decada = ?");
            args.add(decada);
        }
        if (regiao != null && !regiao.isEmpty() && !regiao.equalsIgnoreCase("Todas")) {
            sql.append(" AND regiao = ?");
            args.add(regiao);
        }
        if (metragem != null && !metragem.isEmpty() && !metragem.equalsIgnoreCase("Todas")) {
            sql.append(" AND metragem = ?");
            args.add(metragem);
        }

        Cursor c = helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        int total = 0;
        if (c.moveToFirst()) {
            total = c.getInt(0);
        }
        c.close();
        return total;
    }

    /**
     * Busca rapida para o AutoCompleteTextView na edicao de listas do curador (UC8).
     */
    public List<Filme> buscarPorTituloParaAutoComplete(String termo) {
        List<Filme> lista = new ArrayList<Filme>();
        Cursor c;
        if (termo == null || termo.trim().isEmpty()) {
            c = helper.getReadableDatabase().rawQuery(
                    "SELECT * FROM " + TABELA + " ORDER BY votos_base DESC LIMIT 40;", null);
        } else {
            String like = "%" + termo.trim() + "%";
            c = helper.getReadableDatabase().rawQuery(
                    "SELECT * FROM " + TABELA + " WHERE titulo LIKE ? ORDER BY votos_base DESC LIMIT 40;",
                    new String[]{like});
        }
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    /**
     * Lista filmes candidatos para o motor de indicacao (UC6).
     * Limita a uma amostra ampla dos mais relevantes para performance instantanea.
     */
    public List<Filme> listarCandidatosPorFonte(String generoFiltro, Long listaCuradoriaId) {
        List<Filme> lista = new ArrayList<Filme>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c;
        if (listaCuradoriaId != null && listaCuradoriaId > 0) {
            c = db.rawQuery("SELECT f.* FROM " + TABELA + " f "
                    + "INNER JOIN itens_lista il ON il.filme_id = f.id "
                    + "WHERE il.lista_id = ? ORDER BY il.ordem ASC;",
                    new String[]{String.valueOf(listaCuradoriaId)});
        } else if (generoFiltro != null && !generoFiltro.isEmpty()) {
            c = db.rawQuery("SELECT * FROM " + TABELA + " WHERE genero LIKE ? ORDER BY votos_base DESC LIMIT 400;",
                    new String[]{"%" + generoFiltro + "%"});
        } else {
            c = db.rawQuery("SELECT * FROM " + TABELA + " ORDER BY votos_base DESC LIMIT 500;", null);
        }
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    public void recalcularNotaMediaFilme(Long filmeId) {
        if (filmeId == null) return;
        SQLiteDatabase db = helper.getWritableDatabase();
        Cursor c = db.rawQuery(
                "SELECT AVG(nota), COUNT(*) FROM reviews WHERE filme_id = ? AND situacao != 'oculta';",
                new String[]{String.valueOf(filmeId)});
        if (c.moveToFirst()) {
            int qtdReviews = c.getInt(1);
            if (qtdReviews > 0) {
                double media = Math.round(c.getDouble(0) * 10.0) / 10.0;
                ContentValues cv = new ContentValues();
                cv.put("nota_media", media);
                db.update(TABELA, cv, "id = ?", new String[]{String.valueOf(filmeId)});
            }
        }
        c.close();
    }

    public static Filme mapearCursor(Cursor c) {
        Filme f = new Filme();
        f.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        f.setTitulo(c.getString(c.getColumnIndexOrThrow("titulo")));
        f.setAno(c.getInt(c.getColumnIndexOrThrow("ano")));
        f.setDecada(c.getString(c.getColumnIndexOrThrow("decada")));
        f.setDuracao(c.getInt(c.getColumnIndexOrThrow("duracao")));
        f.setDiretor(c.getString(c.getColumnIndexOrThrow("diretor")));
        f.setElenco(c.getString(c.getColumnIndexOrThrow("elenco")));
        f.setGenero(c.getString(c.getColumnIndexOrThrow("genero")));
        f.setRegiao(c.getString(c.getColumnIndexOrThrow("regiao")));
        f.setMetragem(c.getString(c.getColumnIndexOrThrow("metragem")));
        f.setSinopse(c.getString(c.getColumnIndexOrThrow("sinopse")));
        f.setPosterUrl(c.getString(c.getColumnIndexOrThrow("poster_url")));
        f.setTrailer(c.getString(c.getColumnIndexOrThrow("trailer")));
        f.setNotaMedia(c.getDouble(c.getColumnIndexOrThrow("nota_media")));
        f.setVotosBase(c.getInt(c.getColumnIndexOrThrow("votos_base")));
        return f;
    }
}
