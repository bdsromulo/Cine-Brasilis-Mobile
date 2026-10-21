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
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.EstanteAdapter;
import br.com.cinebrasilis.dao.EstanteDAO;
import br.com.cinebrasilis.modelo.ItemEstante;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class EstanteActivity extends Activity {

    private EstanteDAO estanteDAO;
    private SessaoManager sessaoManager;

    private String abaAtual = ItemEstante.TIPO_QUERO_VER;
    private TextView txtStatus;
    private ListView listViewEstante;
    private ItemEstante itemSelecionadoContexto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_estante);

        this.estanteDAO = new EstanteDAO(this);
        this.sessaoManager = new SessaoManager(this);

        txtStatus = (TextView) findViewById(R.id.estante_status_texto);
        listViewEstante = (ListView) findViewById(R.id.lista_estante);

        Button btnQueroVer = (Button) findViewById(R.id.btn_aba_quero_ver);
        Button btnJaVi = (Button) findViewById(R.id.btn_aba_ja_vi);

        btnQueroVer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abaAtual = ItemEstante.TIPO_QUERO_VER;
                carregarListaEstante();
            }
        });

        btnJaVi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abaAtual = ItemEstante.TIPO_JA_VI;
                carregarListaEstante();
            }
        });

        listViewEstante.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                ItemEstante item = (ItemEstante) parent.getItemAtPosition(position);
                if (item != null) {
                    Intent intent = new Intent(EstanteActivity.this, FilmeActivity.class);
                    intent.putExtra("filmeId", item.getFilmeId());
                    startActivity(intent);
                }
            }
        });

        // UC5 - Fluxo 4: Clique longo com opcoes "Mover" e "Remover"
        registerForContextMenu(listViewEstante);
        listViewEstante.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                itemSelecionadoContexto = (ItemEstante) parent.getItemAtPosition(position);
                return false;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarListaEstante();
    }

    private void carregarListaEstante() {
        String email = sessaoManager.getEmailUsuario();
        List<ItemEstante> itens = estanteDAO.listarPorTipo(email, abaAtual);
        String nomeAba = ItemEstante.TIPO_JA_VI.equals(abaAtual) ? "Já vi" : "Quero ver";
        txtStatus.setText("Aba '" + nomeAba + "': " + itens.size() + " filme(s) na estante");

        EstanteAdapter adapter = new EstanteAdapter(itens, this);
        listViewEstante.setAdapter(adapter);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        if (itemSelecionadoContexto != null) {
            MenuItem mover = menu.add("Mover");
            mover.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    moverEntreAbas(itemSelecionadoContexto);
                    return true;
                }
            });

            MenuItem remover = menu.add("Remover");
            remover.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    estanteDAO.removerDaEstante(sessaoManager.getEmailUsuario(), itemSelecionadoContexto.getFilmeId());
                    Toast.makeText(EstanteActivity.this, "Filme removido da estante.", Toast.LENGTH_SHORT).show();
                    carregarListaEstante();
                    return true;
                }
            });
        }
        super.onCreateContextMenu(menu, v, menuInfo);
    }

    private void moverEntreAbas(final ItemEstante item) {
        final String email = sessaoManager.getEmailUsuario();
        if (ItemEstante.TIPO_QUERO_VER.equals(item.getTipo())) {
            final String[] opcoes = {
                    "★ 1", "★★ 2", "★★★ 3", "★★★★ 4", "★★★★★ 5"
            };
            new AlertDialog.Builder(this)
                    .setTitle("Mover para 'Já vi' — Atribuir nota pessoal")
                    .setItems(opcoes, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            int nota = which + 1;
                            estanteDAO.moverAba(email, item.getFilmeId(), ItemEstante.TIPO_JA_VI, nota);
                            Toast.makeText(EstanteActivity.this, "Movido para 'Já vi' (Nota " + nota + "/5)!", Toast.LENGTH_SHORT).show();
                            carregarListaEstante();
                        }
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        } else {
            estanteDAO.moverAba(email, item.getFilmeId(), ItemEstante.TIPO_QUERO_VER, 0);
            Toast.makeText(this, "Movido para 'Quero ver'!", Toast.LENGTH_SHORT).show();
            carregarListaEstante();
        }
    }
}
