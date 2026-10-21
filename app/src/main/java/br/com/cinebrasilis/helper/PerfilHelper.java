package br.com.cinebrasilis.helper;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.sync.PosterLoader;

public class PerfilHelper {

    public static final String[] GENEROS_DISPONIVEIS = {
            "Drama", "Comédia", "Documentário", "Crime", "Ação",
            "Romance", "Aventura", "História", "Suspense / Thriller",
            "Terror", "Animação", "Fantasia", "Música", "Família", "Ficção científica"
    };

    private final Activity activity;
    private final ImageView campoFoto;
    private final TextView campoCaminhoFoto;
    private final TextView campoInfoConta;
    private final EditText campoNome;
    private final TextView labelBiografia;
    private final EditText campoBiografia;
    private final LinearLayout containerGeneros;
    private final List<CheckBox> checkBoxesGeneros = new ArrayList<CheckBox>();

    private Usuario usuario;

    public PerfilHelper(Activity activity) {
        this.activity = activity;
        this.usuario = new Usuario();
        this.campoFoto = (ImageView) activity.findViewById(R.id.perfil_foto);
        this.campoCaminhoFoto = (TextView) activity.findViewById(R.id.perfil_caminho_foto);
        this.campoInfoConta = (TextView) activity.findViewById(R.id.perfil_info_conta);
        this.campoNome = (EditText) activity.findViewById(R.id.perfil_nome);
        this.labelBiografia = (TextView) activity.findViewById(R.id.label_perfil_biografia);
        this.campoBiografia = (EditText) activity.findViewById(R.id.perfil_biografia);
        this.containerGeneros = (LinearLayout) activity.findViewById(R.id.container_generos_checkbox);

        montarCheckBoxesGeneros();
    }

    private void montarCheckBoxesGeneros() {
        containerGeneros.removeAllViews();
        checkBoxesGeneros.clear();
        for (String genero : GENEROS_DISPONIVEIS) {
            CheckBox cb = new CheckBox(activity);
            cb.setText(genero);
            cb.setTextSize(14f);
            containerGeneros.addView(cb);
            checkBoxesGeneros.add(cb);
        }
    }

    public void colocaUsuarioNoFormulario(Usuario u) {
        if (u == null) return;
        this.usuario = u;
        campoInfoConta.setText(u.getEmail() + " • Perfil: " + u.getPerfil());
        campoNome.setText(u.getNome());
        campoBiografia.setText(u.getBiografia());

        if (u.isCurador() || u.isAdministrador()) {
            labelBiografia.setVisibility(View.VISIBLE);
            campoBiografia.setVisibility(View.VISIBLE);
        } else {
            labelBiografia.setVisibility(View.GONE);
            campoBiografia.setVisibility(View.GONE);
        }

        List<String> preferidos = u.getListaGenerosPreferidos();
        for (CheckBox cb : checkBoxesGeneros) {
            String texto = cb.getText().toString();
            boolean marcado = false;
            for (String p : preferidos) {
                if (texto.toLowerCase().contains(p.toLowerCase()) || p.toLowerCase().contains(texto.toLowerCase())) {
                    marcado = true;
                    break;
                }
            }
            cb.setChecked(marcado);
        }

        if (u.getFoto() != null && !u.getFoto().trim().isEmpty()) {
            carregaImagem(u.getFoto());
        } else {
            campoFoto.setImageBitmap(PosterLoader.gerarPosterPlaceholder(u.getNome()));
            campoCaminhoFoto.setText("Sem foto capturada (toque em 'Tirar foto')");
        }
    }

    public void carregaImagem(String caminhoArquivo) {
        if (caminhoArquivo == null) return;
        File arquivo = new File(caminhoArquivo);
        if (arquivo.exists()) {
            Bitmap imagem = BitmapFactory.decodeFile(caminhoArquivo);
            if (imagem != null) {
                Bitmap imagemReduzida = Bitmap.createScaledBitmap(imagem, 160, 160, true);
                campoFoto.setImageBitmap(imagemReduzida);
                usuario.setFoto(caminhoArquivo);
                campoCaminhoFoto.setText("Salva em: " + arquivo.getName());
                return;
            }
        }
        campoFoto.setImageBitmap(PosterLoader.gerarPosterPlaceholder(usuario.getNome()));
    }

    public boolean validarFormulario() {
        String nome = campoNome.getText().toString().trim();
        if (nome.isEmpty()) {
            campoNome.setError("O nome não pode ficar em branco");
            return false;
        }
        return true;
    }

    public Usuario pegaUsuarioDoFormulario() {
        usuario.setNome(campoNome.getText().toString().trim());
        usuario.setBiografia(campoBiografia.getText().toString().trim());

        List<String> selecionados = new ArrayList<String>();
        for (CheckBox cb : checkBoxesGeneros) {
            if (cb.isChecked()) {
                String g = cb.getText().toString();
                if (g.contains("/")) {
                    g = g.split("/")[1].trim();
                }
                selecionados.add(g);
            }
        }
        usuario.setListaGenerosPreferidos(selecionados);
        return usuario;
    }
}
