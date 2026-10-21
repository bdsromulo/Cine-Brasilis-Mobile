package br.com.cinebrasilis.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.sync.PosterLoader;

public class FilmeAdapter extends BaseAdapter {

    private final List<Filme> filmes;
    private final Activity activity;

    public FilmeAdapter(List<Filme> filmes, Activity activity) {
        this.filmes = filmes;
        this.activity = activity;
    }

    @Override
    public int getCount() {
        return filmes.size();
    }

    @Override
    public Object getItem(int position) {
        return filmes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return filmes.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View linha = convertView;
        if (linha == null) {
            LayoutInflater inflater = activity.getLayoutInflater();
            linha = inflater.inflate(R.layout.item_filme, parent, false);
        }

        Filme filme = filmes.get(position);

        ImageView poster = (ImageView) linha.findViewById(R.id.item_filme_poster);
        TextView titulo = (TextView) linha.findViewById(R.id.item_filme_titulo);
        TextView subtitulo = (TextView) linha.findViewById(R.id.item_filme_subtitulo);
        TextView meta = (TextView) linha.findViewById(R.id.item_filme_meta);
        TextView nota = (TextView) linha.findViewById(R.id.item_filme_nota);

        titulo.setText(filme.getTitulo());
        subtitulo.setText(filme.getAno() + " • Dir.: " + filme.getDiretor());
        meta.setText(filme.getGenero() + " | " + filme.getRegiao() + " | " + filme.getMetragem());
        nota.setText(String.format(Locale.getDefault(), "★ %.1f / 5.0", filme.getNotaMedia()));

        PosterLoader.carregarPoster(activity, filme.getPosterUrl(), filme.getTitulo(), poster);

        return linha;
    }
}
