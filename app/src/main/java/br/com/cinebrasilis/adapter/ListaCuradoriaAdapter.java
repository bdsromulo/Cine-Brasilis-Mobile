package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.ListaCuradoria;

public class ListaCuradoriaAdapter extends BaseAdapter {

    private final List<ListaCuradoria> listas;
    private final Activity activity;
    private final boolean exibirSituacao;

    public ListaCuradoriaAdapter(List<ListaCuradoria> listas, Activity activity, boolean exibirSituacao) {
        this.listas = listas;
        this.activity = activity;
        this.exibirSituacao = exibirSituacao;
    }

    @Override
    public int getCount() {
        return listas.size();
    }

    @Override
    public Object getItem(int position) {
        return listas.get(position);
    }

    @Override
    public long getItemId(int position) {
        return listas.get(position).getId() != null ? listas.get(position).getId() : position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_lista_curadoria, parent, false);
        }

        ListaCuradoria lista = listas.get(position);

        TextView titulo = (TextView) linha.findViewById(R.id.item_lista_titulo);
        TextView curador = (TextView) linha.findViewById(R.id.item_lista_curador);
        TextView descricao = (TextView) linha.findViewById(R.id.item_lista_descricao);
        TextView qtd = (TextView) linha.findViewById(R.id.item_lista_qtd);

        titulo.setText(lista.getTitulo());
        if (exibirSituacao) {
            curador.setText("Situação: " + lista.getSituacao().toUpperCase() + " • Por " + lista.getCuradorNome());
        } else {
            curador.setText("Curadoria por: " + lista.getCuradorNome());
        }
        descricao.setText(lista.getDescricao());
        qtd.setText(lista.getQuantidadeFilmes() + " filmes na lista");

        return linha;
    }
}
