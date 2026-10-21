package br.com.cinebrasilis.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.HashUtil;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class UsuarioDAO {

    private static final String TABELA = "usuarios";
    private final BancoHelper helper;
    private final PendenciaDAO pendenciaDAO;
    private final Context context;

    public UsuarioDAO(Context context) {
        this.context = context.getApplicationContext();
        this.helper = BancoHelper.getInstance(this.context);
        this.pendenciaDAO = new PendenciaDAO(this.context);
    }

    public boolean emailJaCadastrado(String email) {
        return buscarPorEmail(email) != null;
    }

    public Usuario buscarPorEmail(String email) {
        if (email == null) return null;
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABELA + " WHERE LOWER(email) = LOWER(?);", new String[]{email.trim()});
        Usuario usuario = null;
        if (c.moveToFirst()) {
            usuario = mapearCursor(c);
        }
        c.close();
        return usuario;
    }

    public Usuario autenticar(String email, String senhaPura) {
        if (email == null || senhaPura == null) return null;
        Usuario u = buscarPorEmail(email);
        if (u == null) return null;
        String hashInformado = HashUtil.gerarHash(senhaPura);
        if (hashInformado.equals(u.getSenha())) {
            return u;
        }
        return null;
    }

    public boolean inserirNovoUsuario(String nome, String email, String senhaPura) {
        if (emailJaCadastrado(email)) {
            return false;
        }
        ContentValues cv = new ContentValues();
        cv.put("nome", nome.trim());
        cv.put("email", email.trim().toLowerCase());
        cv.put("senha", HashUtil.gerarHash(senhaPura));
        cv.put("perfil", Usuario.PERFIL_USUARIO);
        cv.put("biografia", "");
        cv.put("foto", (String) null);
        cv.put("generos_preferidos", "Drama, Comédia");
        cv.put("situacao", Usuario.SITUACAO_ATIVO);

        long id = helper.getWritableDatabase().insert(TABELA, null, cv);
        if (id > 0) {
            pendenciaDAO.registrarPendencia("usuarios", "INSERT", email.trim().toLowerCase());
            SincronizadorManager.agendarSincronizacaoEmBackground(context);
            return true;
        }
        return false;
    }

    public void atualizarPerfil(Usuario usuario) {
        ContentValues cv = new ContentValues();
        cv.put("nome", usuario.getNome());
        cv.put("foto", usuario.getFoto());
        cv.put("biografia", usuario.getBiografia());
        cv.put("generos_preferidos", usuario.getGenerosPreferidos());
        helper.getWritableDatabase().update(TABELA, cv, "LOWER(email) = LOWER(?)", new String[]{usuario.getEmail()});
        pendenciaDAO.registrarPendencia("usuarios", "UPDATE_PERFIL", usuario.getEmail());
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public void alterarSituacaoConta(String email, String novaSituacao) {
        ContentValues cv = new ContentValues();
        cv.put("situacao", novaSituacao);
        helper.getWritableDatabase().update(TABELA, cv, "LOWER(email) = LOWER(?)", new String[]{email});
        pendenciaDAO.registrarPendencia("usuarios", "UPDATE_SITUACAO:" + novaSituacao, email);
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public void promoverParaCurador(String email, String biografia) {
        ContentValues cv = new ContentValues();
        cv.put("perfil", Usuario.PERFIL_CURADOR);
        cv.put("biografia", biografia);
        helper.getWritableDatabase().update(TABELA, cv, "LOWER(email) = LOWER(?)", new String[]{email});
        pendenciaDAO.registrarPendencia("usuarios", "PROMOVER_CURADOR", email);
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    public List<Usuario> listarUsuarios(String termoBusca) {
        List<Usuario> lista = new ArrayList<Usuario>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c;
        if (termoBusca != null && !termoBusca.trim().isEmpty()) {
            String like = "%" + termoBusca.trim() + "%";
            c = db.rawQuery("SELECT * FROM " + TABELA + " WHERE nome LIKE ? OR email LIKE ? OR perfil LIKE ? ORDER BY nome ASC;",
                    new String[]{like, like, like});
        } else {
            c = db.rawQuery("SELECT * FROM " + TABELA + " ORDER BY nome ASC;", null);
        }
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    private Usuario mapearCursor(Cursor c) {
        Usuario u = new Usuario();
        u.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        u.setEmail(c.getString(c.getColumnIndexOrThrow("email")));
        u.setSenha(c.getString(c.getColumnIndexOrThrow("senha")));
        u.setNome(c.getString(c.getColumnIndexOrThrow("nome")));
        u.setPerfil(c.getString(c.getColumnIndexOrThrow("perfil")));
        u.setBiografia(c.getString(c.getColumnIndexOrThrow("biografia")));
        u.setFoto(c.getString(c.getColumnIndexOrThrow("foto")));
        u.setGenerosPreferidos(c.getString(c.getColumnIndexOrThrow("generos_preferidos")));
        u.setSituacao(c.getString(c.getColumnIndexOrThrow("situacao")));
        return u;
    }
}
