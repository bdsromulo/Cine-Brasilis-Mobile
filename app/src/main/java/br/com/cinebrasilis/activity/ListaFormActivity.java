package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.ItemListaAdapter;
import br.com.cinebrasilis.dao.FilmeDAO;
import br.com.cinebrasilis.dao.ListaDAO;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemLista;
import br.com.cinebrasilis.modelo.ListaCuradoria;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class ListaFormActivity extends Activity {

    private ListaDAO listaDAO;
    private FilmeDAO filmeDAO;
    private SessaoManager sessaoManager;

    private EditText campoTitulo;
    private EditText campoDescricao;
    private AutoCompleteTextView campoBuscaFilme;
    private TextView txtContador;
    private ListView listViewItens;

    private ListaCuradoria listaAtual;
    private final List<ItemLista> itensEmEdicao = new ArrayList<ItemLista>();
    private ItemListaAdapter itemAdapter;

    private List<Filme> sugestoesAtuais = new ArrayList<Filme>();
    private Filme filmeSelecionadoAutoComplete;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_form);

        this.listaDAO = new ListaDAO(this);
        this.filmeDAO = new FilmeDAO(this);
        this.sessaoManager = new SessaoManager(this);

        campoTitulo = (EditText) findViewById(R.id.lista_form_titulo);
        campoDescricao = (EditText) findViewById(R.id.lista_form_descricao);
        campoBuscaFilme = (AutoCompleteTextView) findViewById(R.id.lista_form_busca_filme);
        txtContador = (TextView) findViewById(R.id.lista_form_contador);
        listViewItens = (ListView) findViewById(R.id.lista_form_itens_ordenaveis);

        Button btnAdicionarFilme = (Button) findViewById(R.id.btn_adicionar_filme_lista);
        Button btnSalvarRascunho = (Button) findViewById(R.id.btn_salvar_rascunho);
        Button btnPublicar = (Button) findViewById(R.id.btn_publicar_lista);

        configurarAdapterOrdenavel();
        configurarAutoCompleteFilmes();

        long listaId = getIntent().getLongExtra("listaId", -1L);
        if (listaId > 0) {
            listaAtual = listaDAO.buscarPorIdComItens(listaId);
            if (listaAtual != null) {
                campoTitulo.setText(listaAtual.getTitulo());
                campoDescricao.setText(listaAtual.getDescricao());
                itensEmEdicao.clear();
                itensEmEdicao.addAll(listaAtual.getItens());
                atualizarListaOrdenavel();
            }
        }
        if (listaAtual == null) {
            listaAtual = new ListaCuradoria();
            listaAtual.setCuradorEmail(sessaoManager.getEmailUsuario());
            listaAtual.setCuradorNome(sessaoManager.getNomeUsuario());
            listaAtual.setSituacao(ListaCuradoria.SITUACAO_RASCUNHO);
        }

        btnAdicionarFilme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adicionarFilmeSelecionado();
            }
        });

        btnSalvarRascunho.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                salvarLista(ListaCuradoria.SITUACAO_RASCUNHO);
            }
        });

        btnPublicar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                salvarLista(ListaCuradoria.SITUACAO_PUBLICADA);
            }
        });
    }

    private void configurarAdapterOrdenavel() {
        itemAdapter = new ItemListaAdapter(itensEmEdicao, this, true, new ItemListaAdapter.OnItemListaEdicaoListener() {
            @Override
            public void onSubir(int posicao) {
                if (posicao > 0) {
                    Collections.swap(itensEmEdicao, posicao, posicao - 1);
                    atualizarListaOrdenavel();
                }
            }

            @Override
            public void onDescer(int posicao) {
                if (posicao < itensEmEdicao.size() - 1) {
                    Collections.swap(itensEmEdicao, posicao, posicao + 1);
                    atualizarListaOrdenavel();
                }
            }

            @Override
            public void onEditarComentario(final int posicao) {
                final ItemLista item = itensEmEdicao.get(posicao);
                final EditText input = new EditText(ListaFormActivity.this);
                input.setText(item.getComentario());
                input.setHint("Comentário curatorial sobre este filme...");
                new AlertDialog.Builder(ListaFormActivity.this)
                        .setTitle("Comentário para " + (item.getFilme() != null ? item.getFilme().getTitulo() : "o filme"))
                        .setView(input)
                        .setPositiveButton("Salvar comentário", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                item.setComentario(input.getText().toString().trim());
                                atualizarListaOrdenavel();
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }

            @Override
            public void onRemover(int posicao) {
                itensEmEdicao.remove(posicao);
                atualizarListaOrdenavel();
            }
        });
        listViewItens.setAdapter(itemAdapter);
    }

    private void configurarAutoCompleteFilmes() {
        atualizarSugestoesAutoComplete("");

        campoBuscaFilme.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                atualizarSugestoesAutoComplete(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        campoBuscaFilme.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Object obj = parent.getItemAtPosition(position);
                if (obj instanceof Filme) {
                    filmeSelecionadoAutoComplete = (Filme) obj;
                }
            }
        });
    }

    private void atualizarSugestoesAutoComplete(String termo) {
        sugestoesAtuais = filmeDAO.buscarPorTituloParaAutoComplete(termo);
        ArrayAdapter<Filme> adapter = new ArrayAdapter<Filme>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                sugestoesAtuais
        );
        campoBuscaFilme.setAdapter(adapter);
    }

    private void adicionarFilmeSelecionado() {
        Filme filme = filmeSelecionadoAutoComplete;
        if (filme == null) {
            String digitado = campoBuscaFilme.getText().toString().trim();
            if (!digitado.isEmpty()) {
                List<Filme> encontrados = filmeDAO.buscarPorTituloParaAutoComplete(digitado);
                if (!encontrados.isEmpty()) {
                    filme = encontrados.get(0);
                }
            }
        }

        if (filme == null) {
            Toast.makeText(this, "Digite e selecione um filme da busca para adicionar.", Toast.LENGTH_SHORT).show();
            return;
        }

        for (ItemLista existente : itensEmEdicao) {
            if (existente.getFilmeId().equals(filme.getId())) {
                Toast.makeText(this, "Este filme já está na lista.", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        ItemLista novo = new ItemLista();
        novo.setFilmeId(filme.getId());
        novo.setFilme(filme);
        novo.setOrdem(itensEmEdicao.size() + 1);
        novo.setComentario("");
        itensEmEdicao.add(novo);

        filmeSelecionadoAutoComplete = null;
        campoBuscaFilme.setText("");
        atualizarListaOrdenavel();
    }

    private void atualizarListaOrdenavel() {
        for (int i = 0; i < itensEmEdicao.size(); i++) {
            itensEmEdicao.get(i).setOrdem(i + 1);
        }
        txtContador.setText("Filmes na lista: " + itensEmEdicao.size() + " (mínimo de 3 para publicar)");
        itemAdapter.notifyDataSetChanged();
    }

    private void salvarLista(String situacaoDesejada) {
        String titulo = campoTitulo.getText().toString().trim();
        String descricao = campoDescricao.getText().toString().trim();

        if (titulo.isEmpty()) {
            campoTitulo.setError("Informe o título da lista");
            return;
        }
        if (descricao.isEmpty()) {
            campoDescricao.setError("Informe a descrição da lista");
            return;
        }

        // UC8 - Fluxo 4.A: Para ser publicada, a lista devera conter no minimo 3 filmes
        if (ListaCuradoria.SITUACAO_PUBLICADA.equals(situacaoDesejada) && itensEmEdicao.size() < 3) {
            Toast.makeText(this,
                    "Para ser publicada, a lista deve conter no mínimo 3 filmes (atual: " + itensEmEdicao.size() + ").",
                    Toast.LENGTH_LONG).show();
            return;
        }

        listaAtual.setTitulo(titulo);
        listaAtual.setDescricao(descricao);
        listaAtual.setSituacao(situacaoDesejada);
        listaAtual.setItens(itensEmEdicao);

        listaDAO.salvarListaCompleta(listaAtual);
        if (ListaCuradoria.SITUACAO_PUBLICADA.equals(situacaoDesejada)) {
            Toast.makeText(this, "Lista publicada com sucesso no catálogo!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Rascunho salvo com sucesso!", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
