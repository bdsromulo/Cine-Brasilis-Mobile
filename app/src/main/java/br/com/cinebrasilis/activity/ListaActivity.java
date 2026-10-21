package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.ItemListaAdapter;
import br.com.cinebrasilis.dao.ListaDAO;
import br.com.cinebrasilis.modelo.ItemLista;
import br.com.cinebrasilis.modelo.ListaCuradoria;

public class ListaActivity extends Activity {

    private ListaDAO listaDAO;
    private Long listaId;
    private ListaCuradoria listaCuradoria;

    private TextView campoTitulo;
    private TextView campoCurador;
    private TextView campoDescricao;
    private ListView listViewItens;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista);

        this.listaDAO = new ListaDAO(this);
        this.listaId = getIntent().getLongExtra("listaId", -1L);

        campoTitulo = (TextView) findViewById(R.id.detalhe_lista_titulo);
        campoCurador = (TextView) findViewById(R.id.detalhe_lista_curador);
        campoDescricao = (TextView) findViewById(R.id.detalhe_lista_descricao);
        listViewItens = (ListView) findViewById(R.id.lista_filmes_da_curadoria);
        Button btnIndicarDestaLista = (Button) findViewById(R.id.btn_indicar_desta_lista);

        // UC3 - Fluxo 7.A: tocar em "Indicar desta lista" abre o UC6 utilizando a lista como fonte
        btnIndicarDestaLista.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listaCuradoria != null) {
                    Intent intent = new Intent(ListaActivity.this, IndicacaoActivity.class);
                    intent.putExtra("listaCuradoriaId", listaCuradoria.getId());
                    intent.putExtra("listaCuradoriaTitulo", listaCuradoria.getTitulo());
                    startActivity(intent);
                }
            }
        });

        // UC3 - Fluxo 7: ao tocar em um filme, exibe os seus detalhes (UC4)
        listViewItens.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                ItemLista item = (ItemLista) parent.getItemAtPosition(position);
                if (item != null && item.getFilmeId() != null) {
                    Intent intent = new Intent(ListaActivity.this, FilmeActivity.class);
                    intent.putExtra("filmeId", item.getFilmeId());
                    startActivity(intent);
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarDadosDaLista();
    }

    private void carregarDadosDaLista() {
        listaCuradoria = listaDAO.buscarPorIdComItens(listaId);
        if (listaCuradoria == null) {
            finish();
            return;
        }

        campoTitulo.setText(listaCuradoria.getTitulo());
        campoCurador.setText("Curadoria por: " + listaCuradoria.getCuradorNome());
        campoDescricao.setText(listaCuradoria.getDescricao());

        ItemListaAdapter adapter = new ItemListaAdapter(listaCuradoria.getItens(), this, false, null);
        listViewItens.setAdapter(adapter);
    }
}
