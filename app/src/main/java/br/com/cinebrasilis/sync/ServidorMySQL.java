package br.com.cinebrasilis.sync;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.cinebrasilis.BuildConfig;
import br.com.cinebrasilis.dao.BancoHelper;
import br.com.cinebrasilis.dao.PendenciaDAO;
import br.com.cinebrasilis.modelo.PendenciaSync;

/**
 * Armazenamento externo em MySQL (JDBC). Envia a fila de pendencias e depois
 * traz o estado do servidor para o SQLite. Nao pode ser chamada na thread da tela.
 */
public class ServidorMySQL {

    private static final String[] TABELAS = {"usuarios", "estante", "listas_curadoria",
            "itens_lista", "reviews", "solicitacoes_curador", "indicacoes"};

    private final Context context;

    public ServidorMySQL(Context context) {
        this.context = context.getApplicationContext();
    }

    public static boolean configurado() {
        return !BuildConfig.MYSQL_URL.isEmpty();
    }

    public void sincronizar() throws Exception {
        Class.forName("com.mysql.jdbc.Driver");
        DriverManager.setLoginTimeout(5);
        SQLiteDatabase local = BancoHelper.getInstance(context).getWritableDatabase();
        Connection servidor = DriverManager.getConnection(
                BuildConfig.MYSQL_URL, BuildConfig.MYSQL_USER, BuildConfig.MYSQL_PASSWORD);
        try {
            criarTabelas(servidor);
            if (estaVazio(servidor)) {
                // Primeiro acesso ao banco externo: publica a carga inicial do aplicativo
                servidor.setAutoCommit(false);
                for (String tabela : TABELAS) {
                    substituirNoServidor(local, servidor, tabela, null);
                }
                servidor.commit();
                servidor.setAutoCommit(true);
            }
            enviarPendencias(local, servidor);
            receber(local, servidor);
        } finally {
            servidor.close();
        }
    }

    private void criarTabelas(Connection servidor) throws IOException, SQLException {
        StringBuilder script = new StringBuilder();
        BufferedReader leitor = new BufferedReader(new InputStreamReader(
                context.getAssets().open("schema_mysql.sql"), "UTF-8"));
        try {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                if (!linha.startsWith("--")) {
                    script.append(linha).append('\n');
                }
            }
        } finally {
            leitor.close();
        }
        Statement st = servidor.createStatement();
        for (String comando : script.toString().split(";")) {
            if (!comando.trim().isEmpty()) {
                st.execute(comando);
            }
        }
        st.close();
    }

    private boolean estaVazio(Connection servidor) throws SQLException {
        Statement st = servidor.createStatement();
        ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM usuarios");
        rs.next();
        boolean vazio = rs.getInt(1) == 0;
        st.close();
        return vazio;
    }

    private void enviarPendencias(SQLiteDatabase local, Connection servidor) throws SQLException {
        PendenciaDAO dao = new PendenciaDAO(context);
        for (PendenciaSync p : dao.listarNaoSincronizadas()) {
            servidor.setAutoCommit(false);
            enviar(local, servidor, p);
            servidor.commit();
            servidor.setAutoCommit(true);
            dao.marcarComoSincronizada(p.getId());
        }
    }

    /**
     * Copia para o servidor o estado atual do registro citado na pendencia.
     * Se ele nao existe mais no SQLite, a exclusao tambem e replicada.
     */
    private void enviar(SQLiteDatabase local, Connection servidor, PendenciaSync p) throws SQLException {
        String entidade = p.getEntidade();
        String[] partes = p.getPayload().split("\\|");

        if (entidade.equals("usuarios")) {
            substituirNoServidor(local, servidor, entidade, "email = ?", partes[0]);
        } else if (entidade.equals("estante")) {
            substituirNoServidor(local, servidor, entidade, "usuario_email = ? AND filme_id = ?", partes[0], partes[1]);
        } else if (entidade.equals("solicitacoes_curador")) {
            substituirNoServidor(local, servidor, entidade, "usuario_email = ?", partes[0]);
        } else if (entidade.equals("listas_curadoria")) {
            substituirNoServidor(local, servidor, entidade, "id = ?", partes[0]);
            substituirNoServidor(local, servidor, "itens_lista", "lista_id = ?", partes[0]);
        } else if (entidade.equals("reviews")) {
            if (partes.length == 2) {
                substituirNoServidor(local, servidor, entidade, "filme_id = ? AND curador_email = ?", partes[0], partes[1]);
            } else {
                substituirNoServidor(local, servidor, entidade, "id = ?", partes[0]);
            }
        } else if (entidade.equals("indicacoes")) {
            if (partes.length == 2) {
                substituirNoServidor(local, servidor, entidade, "usuario_email = ? AND filme_id = ?", partes[0], partes[1]);
            } else {
                substituirNoServidor(local, servidor, entidade, "id = ?", partes[0]);
            }
        }
    }

    private void substituirNoServidor(SQLiteDatabase local, Connection servidor, String tabela,
                                      String filtro, String... args) throws SQLException {
        String where = filtro == null ? "" : " WHERE " + filtro;

        PreparedStatement apagar = servidor.prepareStatement("DELETE FROM " + tabela + where);
        for (int i = 0; i < args.length; i++) {
            apagar.setString(i + 1, args[i]);
        }
        apagar.executeUpdate();
        apagar.close();

        Cursor c = local.rawQuery("SELECT * FROM " + tabela + where, args);
        try {
            while (c.moveToNext()) {
                StringBuilder colunas = new StringBuilder();
                StringBuilder marcas = new StringBuilder();
                for (String coluna : c.getColumnNames()) {
                    colunas.append(colunas.length() == 0 ? "" : ", ").append(coluna);
                    marcas.append(marcas.length() == 0 ? "?" : ", ?");
                }
                PreparedStatement inserir = servidor.prepareStatement(
                        "REPLACE INTO " + tabela + " (" + colunas + ") VALUES (" + marcas + ")");
                for (int i = 0; i < c.getColumnCount(); i++) {
                    inserir.setString(i + 1, c.getString(i));
                }
                inserir.executeUpdate();
                inserir.close();
            }
        } finally {
            c.close();
        }
    }

    private void receber(SQLiteDatabase local, Connection servidor) throws SQLException {
        Map<String, List<ContentValues>> dados = new LinkedHashMap<String, List<ContentValues>>();
        for (String tabela : TABELAS) {
            dados.put(tabela, ler(servidor, tabela));
        }
        // Filmes cadastrados ou corrigidos no servidor complementam o catalogo local
        List<ContentValues> filmes = ler(servidor, "filmes");

        local.beginTransaction();
        try {
            // Se o usuario alterou algo enquanto os dados chegavam, fica para a proxima vez
            if (new PendenciaDAO(context).contarNaoSincronizadas() > 0) {
                return;
            }
            for (Map.Entry<String, List<ContentValues>> tabela : dados.entrySet()) {
                local.delete(tabela.getKey(), null, null);
                for (ContentValues linha : tabela.getValue()) {
                    local.insertOrThrow(tabela.getKey(), null, linha);
                }
            }
            for (ContentValues filme : filmes) {
                local.insertWithOnConflict("filmes", null, filme, SQLiteDatabase.CONFLICT_REPLACE);
            }
            // O estado do servidor nao pode remover as contas padrao de demonstracao
            BancoHelper.garantirContasPadrao(local);
            local.setTransactionSuccessful();
        } finally {
            local.endTransaction();
        }
    }

    private List<ContentValues> ler(Connection servidor, String tabela) throws SQLException {
        List<ContentValues> linhas = new ArrayList<ContentValues>();
        Statement st = servidor.createStatement();
        ResultSet rs = st.executeQuery("SELECT * FROM " + tabela);
        ResultSetMetaData meta = rs.getMetaData();
        while (rs.next()) {
            ContentValues linha = new ContentValues();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                linha.put(meta.getColumnName(i), rs.getString(i));
            }
            linhas.add(linha);
        }
        st.close();
        return linhas;
    }
}
