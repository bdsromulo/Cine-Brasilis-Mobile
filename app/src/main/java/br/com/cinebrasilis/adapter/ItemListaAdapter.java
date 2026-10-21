package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemLista;
import br.com.cinebrasilis.sync.PosterLoader;

public class ItemListaAdapter extends BaseAdapter {

    public interface OnItemListaEdicaoListener {
        void onSubir(int posicao);
        void onDescer(int posicao);
        void onEditarComentario(int posicao);
        void onRemover(int posicao);
    }

    private final List<ItemLista> itens;
    private final Activity activity;
    private final boolean modoEdicao;
    private final OnItemListaEdicaoListener listener;

    public ItemListaAdapter(List<ItemLista> itens, Activity activity, boolean modoEdicao, OnItemListaEdicaoListener listener) {
        this.itens = itens;
        this.activity = activity;
        this.modoEdicao = modoEdicao;
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return itens.size();
    }

    @Override
    public Object getItem(int position) {
        return itens.get(position);
    }

    @Override
    public long getItemId(int position) {
        return itens.get(position).getFilmeId() != null ? itens.get(position).getFilmeId() : position;
    }

    @Override
    public View getView(final int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_filme_lista, parent, false);
        }

        ItemLista item = itens.get(position);
        Filme f = item.getFilme();

        ImageView poster = (ImageView) linha.findViewById(R.id.item_fl_poster);
        TextView titulo = (TextView) linha.findViewById(R.id.item_fl_titulo);
        TextView subtitulo = (TextView) linha.findViewById(R.id.item_fl_subtitulo);
        TextView comentario = (TextView) linha.findViewById(R.id.item_fl_comentario);
        LinearLayout painelEdicao = (LinearLayout) linha.findViewById(R.id.item_fl_painel_edicao);

        int ordem = position + 1;
        if (f != null) {
            titulo.setText(ordem + "º • " + f.getTitulo());
            subtitulo.setText(f.getAno() + " • Dir.: " + f.getDiretor() + " (" + f.getRegiao() + ")");
            PosterLoader.carregarPoster(activity, f.getPosterUrl(), f.getTitulo(), poster);
        } else {
            titulo.setText(ordem + "º • Filme #" + item.getFilmeId());
            subtitulo.setText("");
        }

        if (item.getComentario() != null && !item.getComentario().trim().isEmpty()) {
            comentario.setVisibility(View.VISIBLE);
            comentario.setText("“" + item.getComentario() + "”");
        } else if (modoEdicao) {
            comentario.setVisibility(View.VISIBLE);
            comentario.setText("(Sem comentário — toque em 'Comentário' para adicionar)");
        } else {
            comentario.setVisibility(View.GONE);
        }

        if (modoEdicao && listener != null) {
            painelEdicao.setVisibility(View.VISIBLE);
            Button btnSubir = (Button) linha.findViewById(R.id.btn_item_subir);
            Button btnDescer = (Button) linha.findViewById(R.id.btn_item_descer);
            Button btnComentario = (Button) linha.findViewById(R.id.btn_item_comentario);
            Button btnRemover = (Button) linha.findViewById(R.id.btn_item_remover);

            btnSubir.setEnabled(position > 0);
            btnDescer.setEnabled(position < itens.size() - 1);

            btnSubir.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onSubir(position);
                }
            });
            btnDescer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDescer(position);
                }
            });
            btnComentario.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onEditarComentario(position);
                }
            });
            btnRemover.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onRemover(position);
                }
            });
        } else {
            painelEdicao.setVisibility(View.GONE);
        }

        return linha;
    }
}
