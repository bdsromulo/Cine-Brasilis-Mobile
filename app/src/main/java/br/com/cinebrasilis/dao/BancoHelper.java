package br.com.cinebrasilis.dao;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.HashUtil;

public class BancoHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "CineBrasilisDB";
    public static final int DATABASE_VERSION = 2;

    private static BancoHelper instance;
    private final Context appContext;

    public static synchronized BancoHelper getInstance(Context context) {
        if (instance == null) {
            instance = new BancoHelper(context.getApplicationContext());
        }
        return instance;
    }

    public BancoHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE usuarios ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "email TEXT UNIQUE NOT NULL, "
                + "senha TEXT NOT NULL, "
                + "nome TEXT NOT NULL, "
                + "perfil TEXT NOT NULL, "
                + "biografia TEXT, "
                + "foto TEXT, "
                + "generos_preferidos TEXT, "
                + "situacao TEXT NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE filmes ("
                + "id INTEGER PRIMARY KEY, "
                + "titulo TEXT NOT NULL, "
                + "ano INTEGER, "
                + "decada TEXT, "
                + "duracao INTEGER, "
                + "diretor TEXT, "
                + "elenco TEXT, "
                + "genero TEXT, "
                + "regiao TEXT, "
                + "metragem TEXT, "
                + "sinopse TEXT, "
                + "poster_url TEXT, "
                + "trailer TEXT, "
                + "nota_media REAL, "
                + "votos_base INTEGER"
                + ");");

        db.execSQL("CREATE INDEX idx_filmes_votos ON filmes(votos_base DESC);");
        db.execSQL("CREATE INDEX idx_filmes_regiao ON filmes(regiao);");
        db.execSQL("CREATE INDEX idx_filmes_decada ON filmes(decada);");
        db.execSQL("CREATE INDEX idx_filmes_metragem ON filmes(metragem);");

        db.execSQL("CREATE TABLE estante ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "usuario_email TEXT NOT NULL, "
                + "filme_id INTEGER NOT NULL, "
                + "tipo TEXT NOT NULL, "
                + "nota_pessoal INTEGER DEFAULT 0, "
                + "data_marcacao INTEGER NOT NULL, "
                + "UNIQUE(usuario_email, filme_id)"
                + ");");

        db.execSQL("CREATE TABLE listas_curadoria ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "curador_email TEXT NOT NULL, "
                + "curador_nome TEXT NOT NULL, "
                + "titulo TEXT NOT NULL, "
                + "descricao TEXT, "
                + "situacao TEXT NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE itens_lista ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "lista_id INTEGER NOT NULL, "
                + "filme_id INTEGER NOT NULL, "
                + "ordem INTEGER NOT NULL, "
                + "comentario TEXT"
                + ");");

        db.execSQL("CREATE TABLE reviews ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "filme_id INTEGER NOT NULL, "
                + "curador_email TEXT NOT NULL, "
                + "curador_nome TEXT NOT NULL, "
                + "nota INTEGER NOT NULL, "
                + "texto TEXT NOT NULL, "
                + "situacao TEXT NOT NULL, "
                + "motivo_denuncia TEXT, "
                + "quantidade_denuncias INTEGER DEFAULT 0, "
                + "data_publicacao TEXT, "
                + "UNIQUE(filme_id, curador_email)"
                + ");");

        db.execSQL("CREATE TABLE solicitacoes_curador ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "usuario_email TEXT NOT NULL, "
                + "usuario_nome TEXT NOT NULL, "
                + "biografia TEXT NOT NULL, "
                + "justificativa TEXT NOT NULL, "
                + "situacao TEXT NOT NULL, "
                + "data_solicitacao TEXT"
                + ");");

        db.execSQL("CREATE TABLE indicacoes ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "usuario_email TEXT NOT NULL, "
                + "filme_id INTEGER NOT NULL, "
                + "fonte TEXT, "
                + "resposta TEXT, "
                + "timestamp INTEGER NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE pendencias_sync ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "entidade TEXT NOT NULL, "
                + "operacao TEXT NOT NULL, "
                + "payload TEXT, "
                + "timestamp INTEGER NOT NULL, "
                + "sincronizado INTEGER DEFAULT 0"
                + ");");

        popularDadosIniciais(db);
        carregarCatalogoFilmesSeed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS pendencias_sync;");
        db.execSQL("DROP TABLE IF EXISTS indicacoes;");
        db.execSQL("DROP TABLE IF EXISTS solicitacoes_curador;");
        db.execSQL("DROP TABLE IF EXISTS reviews;");
        db.execSQL("DROP TABLE IF EXISTS itens_lista;");
        db.execSQL("DROP TABLE IF EXISTS listas_curadoria;");
        db.execSQL("DROP TABLE IF EXISTS estante;");
        db.execSQL("DROP TABLE IF EXISTS filmes;");
        db.execSQL("DROP TABLE IF EXISTS usuarios;");
        onCreate(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            garantirContasPadrao(db);
        }
    }

    /**
     * Garante as tres contas padrao (Administrador, Curador e Usuario, senha 123456).
     * Se a conta nao existe, ela e criada. Se existe, perfil, senha e situacao voltam ao padrao,
     * e nome, biografia, foto e generos preferidos sao mantidos.
     */
    public static void garantirContasPadrao(SQLiteDatabase db) {
        String senha = HashUtil.gerarHash("123456");
        String[][] contas = {
                {"admin@cinebrasilis.com.br", "Administrador CineBrasilis", Usuario.PERFIL_ADMINISTRADOR,
                        "Gestor da plataforma CineBrasilis Mobile.", "Drama, Documentário"},
                {"curador@cinebrasilis.com.br", "Helena Solberg (Curadora)", Usuario.PERFIL_CURADOR,
                        "Pesquisadora e crítica de cinema brasileiro contemporâneo e clássico.", "Drama, Documentário, História"},
                {"usuario@cinebrasilis.com.br", "Rômulo Barbosa", Usuario.PERFIL_USUARIO,
                        "", "Drama, Comédia, Crime, Documentário"}
        };
        for (String[] conta : contas) {
            db.execSQL("INSERT OR IGNORE INTO usuarios (email, senha, nome, perfil, biografia, foto, generos_preferidos, situacao) "
                    + "VALUES (?, ?, ?, ?, ?, null, ?, 'ativo')",
                    new Object[]{conta[0], senha, conta[1], conta[2], conta[3], conta[4]});
            db.execSQL("UPDATE usuarios SET senha = ?, perfil = ?, situacao = 'ativo' WHERE email = ?",
                    new Object[]{senha, conta[2], conta[0]});
        }
    }

    private void popularDadosIniciais(SQLiteDatabase db) {
        String senhaPadrao = HashUtil.gerarHash("123456");

        // Perfis dos 3 Atores: Administrador (A1), Curador (A2), Usuario (A3)
        // Administrador, Curador e Usuario padrao (tambem garantidos a cada abertura do banco)
        garantirContasPadrao(db);

        db.execSQL("INSERT INTO usuarios (email, senha, nome, perfil, biografia, foto, generos_preferidos, situacao) VALUES "
                + "('outro.curador@cinebrasilis.com.br', '" + senhaPadrao + "', 'Ismail Xavier (Curador)', '"
                + Usuario.PERFIL_CURADOR + "', 'Crítico e historiador dedicado ao Cinema Novo e às narrativas brasileiras.', null, 'Drama, Crime, História', 'ativo');");

        db.execSQL("INSERT INTO usuarios (email, senha, nome, perfil, biografia, foto, generos_preferidos, situacao) VALUES "
                + "('carlos@cinebrasilis.com.br', '" + senhaPadrao + "', 'Carlos Reichenbach Jr.', '"
                + Usuario.PERFIL_USUARIO + "', 'Cinéfilo e pesquisador de mostras universitárias.', null, 'Drama, Terror, Thriller', 'ativo');");

        // Solicitacao de curador pendente para avaliacao no UC11
        db.execSQL("INSERT INTO solicitacoes_curador (usuario_email, usuario_nome, biografia, justificativa, situacao, data_solicitacao) VALUES "
                + "('carlos@cinebrasilis.com.br', 'Carlos Reichenbach Jr.', "
                + "'Organizador de cineclubes acadêmicos há 4 anos, especializado em cinema independente paulista e nordestino.', "
                + "'Desejo contribuir com listas temáticas de curtas e longas regionais pouco conhecidos no circuito comercial.', "
                + "'pendente', '18/10/2026');");

        // Listas de curadoria publicadas e rascunho (UC3, UC6, UC8)
        db.execSQL("INSERT INTO listas_curadoria (id, curador_email, curador_nome, titulo, descricao, situacao) VALUES "
                + "(1, 'curador@cinebrasilis.com.br', 'Helena Solberg (Curadora)', "
                + "'Essenciais do Cinema Brasileiro Moderno', "
                + "'Obras fundamentais da retomada ao século XXI que marcaram a identidade audiovisual do Brasil no mundo.', "
                + "'publicada');");

        db.execSQL("INSERT INTO itens_lista (lista_id, filme_id, ordem, comentario) VALUES "
                + "(1, 598, 1, 'Montagem eletrizante e fotografia solar que transformaram a recepção mundial do cinema brasileiro.'), "
                + "(1, 666, 2, 'Road movie emocionante pelo coração do país, com atuação histórica de Fernanda Montenegro.'), "
                + "(1, 40096, 3, 'Adaptação brilhante de Ariano Suassuna que une tradição popular nordestina e humor universal.'), "
                + "(1, 446159, 4, 'Faroeste distópico sertanejo que conquistou o Prêmio do Júri no Festival de Cannes.'), "
                + "(1, 1000837, 5, 'Memória, resistência familiar e o primeiro Oscar de Melhor Filme Internacional do Brasil.');");

        db.execSQL("INSERT INTO listas_curadoria (id, curador_email, curador_nome, titulo, descricao, situacao) VALUES "
                + "(2, 'outro.curador@cinebrasilis.com.br', 'Ismail Xavier (Curador)', "
                + "'Retratos Sociais e Tensões Urbanas', "
                + "'Recorte curatorial sobre desigualdade, trabalho, conflitos urbanos e transformações da sociedade brasileira.', "
                + "'publicada');");

        db.execSQL("INSERT INTO itens_lista (lista_id, filme_id, ordem, comentario) VALUES "
                + "(2, 310569, 1, 'Crítica afiada às heranças coloniais nas relações domésticas da classe média brasileira.'), "
                + "(2, 7347, 2, 'Retrato contundente do cotidiano policial e das contradições da segurança pública no Rio.'), "
                + "(2, 8440, 3, 'Coral humano impactante baseado nos relatos de Drauzio Varella na Casa de Detenção.'), "
                + "(2, 377273, 4, 'Estudo de personagem fascinante sobre memória afetiva e especulação imobiliária no Recife.');");

        db.execSQL("INSERT INTO listas_curadoria (id, curador_email, curador_nome, titulo, descricao, situacao) VALUES "
                + "(3, 'curador@cinebrasilis.com.br', 'Helena Solberg (Curadora)', "
                + "'Comédias e Dramas Familiares para o Fim de Semana', "
                + "'Lista em preparação com grandes sucessos de público e obras leves do cinema nacional.', "
                + "'rascunho');");

        db.execSQL("INSERT INTO itens_lista (lista_id, filme_id, ordem, comentario) VALUES "
                + "(3, 203217, 1, 'Fenômeno absoluto de bilheteria protagonizado pelo inesquecível Paulo Gustavo.'), "
                + "(3, 237791, 2, 'Delicado romance de amadurecimento e descoberta com grande acolhida internacional.'), "
                + "(3, 49367, 3, 'Cinebiografia musical emocionante sobre perseverança e raízes sertanejas.');");

        // Reviews iniciais dos curadores (UC4, UC9, UC10)
        db.execSQL("INSERT INTO reviews (filme_id, curador_email, curador_nome, nota, texto, situacao, motivo_denuncia, quantidade_denuncias, data_publicacao) VALUES "
                + "(598, 'curador@cinebrasilis.com.br', 'Helena Solberg (Curadora)', 5, "
                + "'Cidade de Deus permanece como um marco técnico e narrativo inigualável. A direção de Fernando Meirelles e Kátia Lund articula décadas de história com ritmo vertiginoso e atuações naturais impressionantes.', "
                + "'ativa', null, 0, '10/10/2026');");

        db.execSQL("INSERT INTO reviews (filme_id, curador_email, curador_nome, nota, texto, situacao, motivo_denuncia, quantidade_denuncias, data_publicacao) VALUES "
                + "(598, 'outro.curador@cinebrasilis.com.br', 'Ismail Xavier (Curador)', 4, "
                + "'O desfecho trágico de Zé Pequeno emboscado na viela final pelas crianças do Caixa Baixa fecha o ciclo de violência, mas atenção: esta análise entrega detalhes diretos do clímax sem aviso prévio.', "
                + "'denunciada', 'Spoiler', 2, '12/10/2026');");

        db.execSQL("INSERT INTO reviews (filme_id, curador_email, curador_nome, nota, texto, situacao, motivo_denuncia, quantidade_denuncias, data_publicacao) VALUES "
                + "(1000837, 'curador@cinebrasilis.com.br', 'Helena Solberg (Curadora)', 5, "
                + "'Walter Salles entrega uma obra de maturidade extraordinária. A contenção dramática de Fernanda Torres como Eunice Paiva transforma a dor histórica em cinema de altíssima potência emocional.', "
                + "'ativa', null, 0, '14/10/2026');");

        db.execSQL("INSERT INTO reviews (filme_id, curador_email, curador_nome, nota, texto, situacao, motivo_denuncia, quantidade_denuncias, data_publicacao) VALUES "
                + "(446159, 'outro.curador@cinebrasilis.com.br', 'Ismail Xavier (Curador)', 5, "
                + "'Kleber Mendonça Filho e Juliano Dornelles reinventam o cinema de gênero no Brasil ao cruzar cangaço, ficção científica e alegoria anti-imperialista no sertão do Seridó.', "
                + "'ativa', null, 0, '15/10/2026');");

        // Estante inicial de demonstracao do usuario (UC5)
        long agora = System.currentTimeMillis();
        db.execSQL("INSERT INTO estante (usuario_email, filme_id, tipo, nota_pessoal, data_marcacao) VALUES "
                + "('usuario@cinebrasilis.com.br', 598, 'JA_VI', 5, " + (agora - 86400000L) + "), "
                + "('usuario@cinebrasilis.com.br', 40096, 'JA_VI', 5, " + (agora - 43200000L) + "), "
                + "('usuario@cinebrasilis.com.br', 1000837, 'QUERO_VER', 0, " + (agora - 7200000L) + "), "
                + "('usuario@cinebrasilis.com.br', 446159, 'QUERO_VER', 0, " + (agora - 3600000L) + ");");
    }

    private void carregarCatalogoFilmesSeed(SQLiteDatabase db) {
        BufferedReader reader = null;
        db.beginTransaction();
        try {
            InputStream is = appContext.getAssets().open("filmes_seed.tsv");
            reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8), 32768);
            String sql = "INSERT OR IGNORE INTO filmes "
                    + "(id, titulo, ano, decada, duracao, diretor, elenco, genero, regiao, metragem, sinopse, poster_url, trailer, nota_media, votos_base) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);";
            SQLiteStatement stmt = db.compileStatement(sql);

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] cols = line.split("\t", -1);
                if (cols.length < 15) continue;

                stmt.clearBindings();
                stmt.bindLong(1, parseLongSafe(cols[0], 0L));
                stmt.bindString(2, cols[1]);
                stmt.bindLong(3, parseLongSafe(cols[2], 2020L));
                stmt.bindString(4, cols[3]);
                stmt.bindLong(5, parseLongSafe(cols[4], 0L));
                stmt.bindString(6, cols[5]);
                stmt.bindString(7, cols[6]);
                stmt.bindString(8, cols[7]);
                stmt.bindString(9, cols[8]);
                stmt.bindString(10, cols[9]);
                stmt.bindString(11, cols[10]);
                stmt.bindString(12, cols[11]);
                stmt.bindString(13, cols[12]);
                stmt.bindDouble(14, parseDoubleSafe(cols[13], 3.5));
                stmt.bindLong(15, parseLongSafe(cols[14], 0L));
                stmt.executeInsert();
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.endTransaction();
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private long parseLongSafe(String s, long fallback) {
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private double parseDoubleSafe(String s, double fallback) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public int contarFilmes() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM filmes;", null);
        int total = 0;
        if (c.moveToFirst()) {
            total = c.getInt(0);
        }
        c.close();
        return total;
    }
}
