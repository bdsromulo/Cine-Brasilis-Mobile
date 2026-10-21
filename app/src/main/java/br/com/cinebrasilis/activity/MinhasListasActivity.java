package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.ListaCuradoriaAdapter;
import br.com.cinebrasilis.dao.ListaDAO;
import br.com.cinebrasilis.modelo.ListaCuradoria;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class MinhasListasActivity extends Activity {

    private ListaDAO listaDAO;
    private SessaoManager sessaoManager;
    private ListView listViewMinhasListas;
    private ListaCuradoria listaSelecionadaContexto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minhas_listas);

        this.listaDAO = new ListaDAO(this);
        this.sessaoManager = new SessaoManager(this);

        listViewMinhasListas = (ListView) findViewById(R.id.lista_minhas_listas);
        Button btnNovaLista = (Button) findViewById(R.id.btn_nova_lista_curadoria);

        btnNovaLista.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MinhasListasActivity.this, ListaFormActivity.class);
                startActivity(intent);
            }
        });

        listViewMinhasListas.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                ListaCuradoria lista = (ListaCuradoria) parent.getItemAtPosition(position);
                if (lista != null) {
                    Intent intent = new Intent(MinhasListasActivity.this, ListaFormActivity.class);
                    intent.putExtra("listaId", lista.getId());
                    startActivity(intent);
                }
            }
        });

        // UC8 - Fluxo 5: O Curador podera excluir apenas as listas de sua autoria, mediante confirmacao
        registerForContextMenu(listViewMinhasListas);
        listViewMinhasListas.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                listaSelecionadaContexto = (ListaCuradoria) parent.getItemAtPosition(position);
                return false;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarMinhasListas();
    }

    private void carregarMinhasListas() {
        String email = sessaoManager.getEmailUsuario();
        List<ListaCuradoria> minhas = listaDAO.listarPorCurador(email);
        ListaCuradoriaAdapter adapter = new ListaCuradoriaAdapter(minhas, this, true);
        listViewMinhasListas.setAdapter(adapter);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        if (listaSelecionadaContexto != null) {
            MenuItem excluir = menu.add("Excluir lista");
            excluir.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    confirmarExclusaoLista(listaSelecionadaContexto);
                    return true;
                }
            });
        }
        super.onCreateContextMenu(menu, v, menuInfo);
    }

    private void confirmarExclusaoLista(final ListaCuradoria lista) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir Lista de Curadoria")
                .setMessage("Confirma a exclusão da lista '" + lista.getTitulo() + "'?")
                .setPositiveButton("Excluir", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        boolean excluida = listaDAO.excluirListaDoCurador(lista.getId(), sessaoManager.getEmailUsuario());
                        if (excluida) {
                            Toast.makeText(MinhasListasActivity.this, "Lista excluída com sucesso.", Toast.LENGTH_SHORT).show();
                            carregarMinhasListas();
                        } else {
                            Toast.makeText(MinhasListasActivity.this, "Apenas o autor pode excluir esta lista.", Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
