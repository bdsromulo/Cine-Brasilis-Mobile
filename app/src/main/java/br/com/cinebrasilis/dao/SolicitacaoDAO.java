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

import br.com.cinebrasilis.modelo.SolicitacaoCurador;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class SolicitacaoDAO {

    private static final String TABELA = "solicitacoes_curador";
    private final BancoHelper helper;
    private final UsuarioDAO usuarioDAO;
    private final PendenciaDAO pendenciaDAO;
    private final Context context;

    public SolicitacaoDAO(Context context) {
        this.context = context.getApplicationContext();
        this.helper = BancoHelper.getInstance(this.context);
        this.usuarioDAO = new UsuarioDAO(this.context);
        this.pendenciaDAO = new PendenciaDAO(this.context);
    }

    public SolicitacaoCurador buscarUltimaPorUsuario(String usuarioEmail) {
        if (usuarioEmail == null) return null;
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABELA + " WHERE LOWER(usuario_email) = LOWER(?) ORDER BY id DESC LIMIT 1;",
                new String[]{usuarioEmail.trim()});
        SolicitacaoCurador s = null;
        if (c.moveToFirst()) {
            s = mapearCursor(c);
        }
        c.close();
        return s;
    }

    public boolean possuiSolicitacaoPendente(String usuarioEmail) {
        SolicitacaoCurador ultima = buscarUltimaPorUsuario(usuarioEmail);
        return ultima != null && SolicitacaoCurador.SITUACAO_PENDENTE.equalsIgnoreCase(ultima.getSituacao());
    }

    public boolean enviarSolicitacao(String usuarioEmail, String usuarioNome, String biografia, String justificativa) {
        if (possuiSolicitacaoPendente(usuarioEmail)) {
            return false;
        }
        String hoje = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        ContentValues cv = new ContentValues();
        cv.put("usuario_email", usuarioEmail.trim().toLowerCase());
        cv.put("usuario_nome", usuarioNome);
        cv.put("biografia", biografia.trim());
        cv.put("justificativa", justificativa.trim());
        cv.put("situacao", SolicitacaoCurador.SITUACAO_PENDENTE);
        cv.put("data_solicitacao", hoje);

        long id = helper.getWritableDatabase().insert(TABELA, null, cv);
        if (id > 0) {
            pendenciaDAO.registrarPendencia("solicitacoes_curador", "INSERT", usuarioEmail);
            SincronizadorManager.agendarSincronizacaoEmBackground(context);
            return true;
        }
        return false;
    }

    public List<SolicitacaoCurador> listarPendentes() {
        List<SolicitacaoCurador> lista = new ArrayList<SolicitacaoCurador>();
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM " + TABELA + " WHERE situacao = ? ORDER BY id ASC;",
                new String[]{SolicitacaoCurador.SITUACAO_PENDENTE});
        while (c.moveToNext()) {
            lista.add(mapearCursor(c));
        }
        c.close();
        return lista;
    }

    public void avaliarSolicitacao(SolicitacaoCurador solicitacao, boolean aprovar) {
        if (solicitacao == null || solicitacao.getId() == null) return;
        String novaSituacao = aprovar ? SolicitacaoCurador.SITUACAO_APROVADA : SolicitacaoCurador.SITUACAO_RECUSADA;
        ContentValues cv = new ContentValues();
        cv.put("situacao", novaSituacao);
        helper.getWritableDatabase().update(TABELA, cv, "id = ?", new String[]{String.valueOf(solicitacao.getId())});

        if (aprovar) {
            usuarioDAO.promoverParaCurador(solicitacao.getUsuarioEmail(), solicitacao.getBiografia());
        }
        pendenciaDAO.registrarPendencia("solicitacoes_curador", "AVALIAR:" + novaSituacao, solicitacao.getUsuarioEmail());
        SincronizadorManager.agendarSincronizacaoEmBackground(context);
    }

    private SolicitacaoCurador mapearCursor(Cursor c) {
        SolicitacaoCurador s = new SolicitacaoCurador();
        s.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        s.setUsuarioEmail(c.getString(c.getColumnIndexOrThrow("usuario_email")));
        s.setUsuarioNome(c.getString(c.getColumnIndexOrThrow("usuario_nome")));
        s.setBiografia(c.getString(c.getColumnIndexOrThrow("biografia")));
        s.setJustificativa(c.getString(c.getColumnIndexOrThrow("justificativa")));
        s.setSituacao(c.getString(c.getColumnIndexOrThrow("situacao")));
        s.setDataSolicitacao(c.getString(c.getColumnIndexOrThrow("data_solicitacao")));
        return s;
    }
}
