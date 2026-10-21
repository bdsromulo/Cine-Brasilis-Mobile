package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.FilmeAdapter;
import br.com.cinebrasilis.adapter.ListaCuradoriaAdapter;
import br.com.cinebrasilis.dao.FilmeDAO;
import br.com.cinebrasilis.dao.ListaDAO;
import br.com.cinebrasilis.dao.UsuarioDAO;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ListaCuradoria;
import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.SessaoManager;
import br.com.cinebrasilis.sync.SincronizadorManager;

public class CatalogoActivity extends Activity {

    private SessaoManager sessaoManager;
    private FilmeDAO filmeDAO;
    private ListaDAO listaDAO;
    private UsuarioDAO usuarioDAO;

    private TextView textoBoasVindas;
    private TextView textoResumoResultados;
    private EditText campoBusca;
    private Spinner spinnerGenero;
    private Spinner spinnerDecada;
    private Spinner spinnerRegiao;
    private Spinner spinnerMetragem;

    private LinearLayout painelAbaFilmes;
    private LinearLayout painelAbaListas;
    private ListView listViewFilmes;
    private ListView listViewListas;

    private final List<Filme> filmesCarregados = new ArrayList<Filme>();
    private FilmeAdapter filmeAdapter;

    private int paginaAtual = 0;
    private int totalResultadosFiltro = 0;
    private boolean carregandoPagina = false;
    private boolean spinnersProntos = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalogo);

        this.sessaoManager = new SessaoManager(this);
        if (!sessaoManager.estaLogado()) {
            voltarParaLogin();
            return;
        }

        this.filmeDAO = new FilmeDAO(this);
        this.listaDAO = new ListaDAO(this);
        this.usuarioDAO = new UsuarioDAO(this);

        inicializarComponentes();
        configurarSpinnersDeFiltro();
        configurarEventos();

        // Sincronizacao automatica em background quando houver rede (UC3 - Fluxo 2.A)
        SincronizadorManager.agendarSincronizacaoEmBackground(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessaoManager.estaLogado()) {
            voltarParaLogin();
            return;
        }
        atualizarCabecalhoPerfil();
        reiniciarEExecutarBuscaFilmes();
        carregarListasPublicadas();
    }

    private void inicializarComponentes() {
        textoBoasVindas = (TextView) findViewById(R.id.catalogo_boas_vindas);
        textoResumoResultados = (TextView) findViewById(R.id.catalogo_resumo_resultados);
        campoBusca = (EditText) findViewById(R.id.catalogo_busca);
        spinnerGenero = (Spinner) findViewById(R.id.spinner_genero);
        spinnerDecada = (Spinner) findViewById(R.id.spinner_decada);
        spinnerRegiao = (Spinner) findViewById(R.id.spinner_regiao);
        spinnerMetragem = (Spinner) findViewById(R.id.spinner_metragem);

        painelAbaFilmes = (LinearLayout) findViewById(R.id.painel_aba_filmes);
        painelAbaListas = (LinearLayout) findViewById(R.id.painel_aba_listas);
        listViewFilmes = (ListView) findViewById(R.id.lista_filmes_catalogo);
        listViewListas = (ListView) findViewById(R.id.lista_curadoria_publicadas);

        filmeAdapter = new FilmeAdapter(filmesCarregados, this);
        listViewFilmes.setAdapter(filmeAdapter);
    }

    private void atualizarCabecalhoPerfil() {
        Usuario u = usuarioDAO.buscarPorEmail(sessaoManager.getEmailUsuario());
        if (u != null) {
            sessaoManager.salvarSessao(u);
        }
        String nome = sessaoManager.getNomeUsuario();
        String perfil = sessaoManager.getPerfilUsuario();
        textoBoasVindas.setText(nome + " (" + perfil + ")");

        Button btnCuradoria = (Button) findViewById(R.id.btn_nav_curadoria);
        Button btnAdmin = (Button) findViewById(R.id.btn_nav_admin);
        Button btnModeracao = (Button) findViewById(R.id.btn_nav_moderacao);

        if (sessaoManager.isCurador()) {
            btnCuradoria.setText("Minhas Listas");
            btnCuradoria.setVisibility(View.VISIBLE);
            btnAdmin.setVisibility(View.GONE);
            btnModeracao.setVisibility(View.GONE);
        } else if (sessaoManager.isAdministrador()) {
            btnCuradoria.setVisibility(View.GONE);
            btnAdmin.setVisibility(View.VISIBLE);
            btnModeracao.setVisibility(View.VISIBLE);
        } else {
            btnCuradoria.setText("Quero ser Curador");
            btnCuradoria.setVisibility(View.VISIBLE);
            btnAdmin.setVisibility(View.GONE);
            btnModeracao.setVisibility(View.GONE);
        }
        invalidateOptionsMenu();
    }

    private void configurarSpinnersDeFiltro() {
        String[] generos = {
                "Todos", "Drama", "Comédia", "Documentário", "Crime", "Ação",
                "Romance", "Aventura", "História", "Thriller", "Terror",
                "Animação", "Fantasia", "Música", "Família", "Ficção científica", "Guerra", "Faroeste"
        };
        String[] decadas = {
                "Todas", "2020s", "2010s", "2000s", "1990s", "1980s", "1970s", "1960s", "1950s"
        };
        String[] regioes = {
                "Todas", "Sudeste", "Nordeste", "Sul", "Centro-Oeste", "Norte"
        };
        String[] metragens = {
                "Todas", "Longa", "Média", "Curta"
        };

        spinnerGenero.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, generos));
        spinnerDecada.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, decadas));
        spinnerRegiao.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, regioes));
        spinnerMetragem.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, metragens));

        AdapterView.OnItemSelectedListener filtroListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (spinnersProntos) {
                    reiniciarEExecutarBuscaFilmes();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerGenero.setOnItemSelectedListener(filtroListener);
        spinnerDecada.setOnItemSelectedListener(filtroListener);
        spinnerRegiao.setOnItemSelectedListener(filtroListener);
        spinnerMetragem.setOnItemSelectedListener(filtroListener);
        spinnersProntos = true;
    }

    private void configurarEventos() {
        Button btnAbaFilmes = (Button) findViewById(R.id.btn_aba_filmes);
        Button btnAbaListas = (Button) findViewById(R.id.btn_aba_listas);
        Button btnFiltrar = (Button) findViewById(R.id.btn_filtrar_catalogo);
        Button btnAtalhoIndicacao = (Button) findViewById(R.id.btn_atalho_indicacao);
        Button btnNavEstante = (Button) findViewById(R.id.btn_nav_estante);
        Button btnNavPerfil = (Button) findViewById(R.id.btn_nav_perfil);
        Button btnNavCuradoria = (Button) findViewById(R.id.btn_nav_curadoria);
        Button btnNavAdmin = (Button) findViewById(R.id.btn_nav_admin);
        Button btnNavModeracao = (Button) findViewById(R.id.btn_nav_moderacao);

        btnAbaFilmes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                painelAbaFilmes.setVisibility(View.VISIBLE);
                painelAbaListas.setVisibility(View.GONE);
            }
        });

        btnAbaListas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                painelAbaFilmes.setVisibility(View.GONE);
                painelAbaListas.setVisibility(View.VISIBLE);
                carregarListasPublicadas();
            }
        });

        btnFiltrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reiniciarEExecutarBuscaFilmes();
            }
        });

        btnAtalhoIndicacao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CatalogoActivity.this, IndicacaoActivity.class));
            }
        });

        btnNavEstante.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CatalogoActivity.this, EstanteActivity.class));
            }
        });

        btnNavPerfil.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CatalogoActivity.this, PerfilActivity.class));
            }
        });

        btnNavCuradoria.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sessaoManager.isCurador()) {
                    startActivity(new Intent(CatalogoActivity.this, MinhasListasActivity.class));
                } else {
                    startActivity(new Intent(CatalogoActivity.this, SolicitacaoCuradorActivity.class));
                }
            }
        });

        btnNavAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CatalogoActivity.this, AdminActivity.class));
            }
        });

        btnNavModeracao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CatalogoActivity.this, ModeracaoActivity.class));
            }
        });

        // Paginacao de 30 em 30 itens ao rolar ate o fim da lista (UC3 - Fluxo 2 e 4)
        listViewFilmes.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
            }

            @Override
            public void onScroll(AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
                if (!carregandoPagina && totalItemCount > 0
                        && (firstVisibleItem + visibleItemCount >= totalItemCount - 3)
                        && totalItemCount < totalResultadosFiltro) {
                    carregarProximaPaginaFilmes();
                }
            }
        });

        // Toque em um filme abre os detalhes (UC3 - Fluxo 5 -> UC4)
        listViewFilmes.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Filme filmeSelecionado = (Filme) parent.getItemAtPosition(position);
                if (filmeSelecionado != null) {
                    Intent intent = new Intent(CatalogoActivity.this, FilmeActivity.class);
                    intent.putExtra("filmeId", filmeSelecionado.getId());
                    startActivity(intent);
                }
            }
        });

        // Toque em uma lista de curadoria abre ListaActivity (UC3 - Fluxo 6 e 7)
        listViewListas.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                ListaCuradoria lista = (ListaCuradoria) parent.getItemAtPosition(position);
                if (lista != null) {
                    Intent intent = new Intent(CatalogoActivity.this, ListaActivity.class);
                    intent.putExtra("listaId", lista.getId());
                    startActivity(intent);
                }
            }
        });
    }

    private void reiniciarEExecutarBuscaFilmes() {
        paginaAtual = 0;
        filmesCarregados.clear();

        String busca = campoBusca.getText().toString().trim();
        String genero = (String) spinnerGenero.getSelectedItem();
        String decada = (String) spinnerDecada.getSelectedItem();
        String regiao = (String) spinnerRegiao.getSelectedItem();
        String metragem = (String) spinnerMetragem.getSelectedItem();

        totalResultadosFiltro = filmeDAO.contarFilmesComFiltros(busca, genero, decada, regiao, metragem);
        List<Filme> primeiraPagina = filmeDAO.consultarCatalogoPaginado(busca, genero, decada, regiao, metragem, 0);
        filmesCarregados.addAll(primeiraPagina);
        filmeAdapter.notifyDataSetChanged();

        atualizarTextoResumo();
    }

    private void carregarProximaPaginaFilmes() {
        carregandoPagina = true;
        paginaAtual++;

        String busca = campoBusca.getText().toString().trim();
        String genero = (String) spinnerGenero.getSelectedItem();
        String decada = (String) spinnerDecada.getSelectedItem();
        String regiao = (String) spinnerRegiao.getSelectedItem();
        String metragem = (String) spinnerMetragem.getSelectedItem();

        List<Filme> novos = filmeDAO.consultarCatalogoPaginado(busca, genero, decada, regiao, metragem, paginaAtual);
        if (!novos.isEmpty()) {
            filmesCarregados.addAll(novos);
            filmeAdapter.notifyDataSetChanged();
            atualizarTextoResumo();
        }
        carregandoPagina = false;
    }

    private void atualizarTextoResumo() {
        textoResumoResultados.setText("Exibindo " + filmesCarregados.size()
                + " de " + totalResultadosFiltro + " filmes nacionais (pág. de 30 itens)");
    }

    private void carregarListasPublicadas() {
        List<ListaCuradoria> publicadas = listaDAO.listarPublicadas();
        ListaCuradoriaAdapter adapter = new ListaCuradoriaAdapter(publicadas, this, false);
        listViewListas.setAdapter(adapter);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu_catalogo, menu);

        boolean isCurador = sessaoManager.isCurador();
        boolean isAdmin = sessaoManager.isAdministrador();

        menu.findItem(R.id.menu_solicitar_curador).setVisible(!isCurador && !isAdmin);
        menu.findItem(R.id.menu_minhas_listas).setVisible(isCurador);
        menu.findItem(R.id.menu_admin_usuarios).setVisible(isAdmin);
        menu.findItem(R.id.menu_moderacao_reviews).setVisible(isAdmin);

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_indicacao) {
            startActivity(new Intent(this, IndicacaoActivity.class));
            return true;
        } else if (id == R.id.menu_estante) {
            startActivity(new Intent(this, EstanteActivity.class));
            return true;
        } else if (id == R.id.menu_perfil) {
            startActivity(new Intent(this, PerfilActivity.class));
            return true;
        } else if (id == R.id.menu_solicitar_curador) {
            startActivity(new Intent(this, SolicitacaoCuradorActivity.class));
            return true;
        } else if (id == R.id.menu_minhas_listas) {
            startActivity(new Intent(this, MinhasListasActivity.class));
            return true;
        } else if (id == R.id.menu_admin_usuarios) {
            startActivity(new Intent(this, AdminActivity.class));
            return true;
        } else if (id == R.id.menu_moderacao_reviews) {
            startActivity(new Intent(this, ModeracaoActivity.class));
            return true;
        } else if (id == R.id.menu_sair) {
            sessaoManager.encerrarSessao();
            voltarParaLogin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void voltarParaLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
