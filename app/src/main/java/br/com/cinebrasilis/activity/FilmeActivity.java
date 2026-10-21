package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.adapter.ReviewAdapter;
import br.com.cinebrasilis.dao.EstanteDAO;
import br.com.cinebrasilis.dao.FilmeDAO;
import br.com.cinebrasilis.dao.ReviewDAO;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.ItemEstante;
import br.com.cinebrasilis.modelo.Review;
import br.com.cinebrasilis.seguranca.SessaoManager;
import br.com.cinebrasilis.sync.PosterLoader;

public class FilmeActivity extends Activity {

    private FilmeDAO filmeDAO;
    private ReviewDAO reviewDAO;
    private EstanteDAO estanteDAO;
    private SessaoManager sessaoManager;

    private Long filmeId;
    private Filme filme;
    private Review reviewSelecionadaContexto;

    private ListView listViewReviews;
    private View headerView;

    private ImageView imgPoster;
    private TextView txtTitulo;
    private TextView txtFicha;
    private TextView txtNotaMedia;
    private TextView txtStatusEstante;
    private TextView txtElenco;
    private TextView txtSinopse;
    private TextView txtTituloReviews;
    private Button btnEscreverReview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filme);

        this.filmeDAO = new FilmeDAO(this);
        this.reviewDAO = new ReviewDAO(this);
        this.estanteDAO = new EstanteDAO(this);
        this.sessaoManager = new SessaoManager(this);

        this.filmeId = getIntent().getLongExtra("filmeId", -1L);
        if (filmeId <= 0) {
            finish();
            return;
        }

        listViewReviews = (ListView) findViewById(R.id.filme_lista_reviews);
        headerView = getLayoutInflater().inflate(R.layout.header_filme_detalhes, listViewReviews, false);
        listViewReviews.addHeaderView(headerView, null, false);

        imgPoster = (ImageView) headerView.findViewById(R.id.detalhe_filme_poster);
        txtTitulo = (TextView) headerView.findViewById(R.id.detalhe_filme_titulo);
        txtFicha = (TextView) headerView.findViewById(R.id.detalhe_filme_ficha);
        txtNotaMedia = (TextView) headerView.findViewById(R.id.detalhe_filme_nota_media);
        txtStatusEstante = (TextView) headerView.findViewById(R.id.detalhe_filme_status_estante);
        txtElenco = (TextView) headerView.findViewById(R.id.detalhe_filme_elenco);
        txtSinopse = (TextView) headerView.findViewById(R.id.detalhe_filme_sinopse);
        txtTituloReviews = (TextView) headerView.findViewById(R.id.titulo_secao_reviews);

        Button btnQueroVer = (Button) headerView.findViewById(R.id.btn_filme_quero_ver);
        Button btnJaVi = (Button) headerView.findViewById(R.id.btn_filme_ja_vi);
        Button btnTrailer = (Button) headerView.findViewById(R.id.btn_filme_trailer);
        btnEscreverReview = (Button) headerView.findViewById(R.id.btn_escrever_review);

        btnQueroVer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                estanteDAO.salvarNaEstante(sessaoManager.getEmailUsuario(), filmeId, ItemEstante.TIPO_QUERO_VER, 0);
                Toast.makeText(FilmeActivity.this, "Marcado como 'Quero ver' na sua estante!", Toast.LENGTH_SHORT).show();
                atualizarStatusEstante();
            }
        });

        btnJaVi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exibirDialogoNotaJaVi();
            }
        });

        btnTrailer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirTrailerExterno();
            }
        });

        btnEscreverReview.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FilmeActivity.this, ReviewFormActivity.class);
                intent.putExtra("filmeId", filmeId);
                startActivity(intent);
            }
        });

        // UC4 - Fluxo 5 e UC10 - Fluxo 1: Clique longo sobre uma review permite denuncia-la
        registerForContextMenu(listViewReviews);
        listViewReviews.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                Object item = parent.getItemAtPosition(position);
                if (item instanceof Review) {
                    reviewSelecionadaContexto = (Review) item;
                    return false;
                }
                reviewSelecionadaContexto = null;
                return true;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarDetalhesEReviews();
    }

    private void carregarDetalhesEReviews() {
        filme = filmeDAO.buscarPorId(filmeId);
        if (filme == null) {
            finish();
            return;
        }

        txtTitulo.setText(filme.getTitulo());
        String duracaoStr = filme.getDuracao() > 0 ? (filme.getDuracao() + " min") : filme.getMetragem();
        txtFicha.setText("Ano: " + filme.getAno() + " (" + filme.getDecada() + ")\n"
                + "Duração: " + duracaoStr + " • " + filme.getMetragem() + "\n"
                + "Direção: " + filme.getDiretor() + "\n"
                + "Região: " + filme.getRegiao() + "\n"
                + "Gênero: " + filme.getGenero());

        txtNotaMedia.setText(String.format(Locale.getDefault(), "Nota Média: ★ %.1f / 5.0", filme.getNotaMedia()));
        txtElenco.setText(filme.getElenco());
        txtSinopse.setText(filme.getSinopse());

        PosterLoader.carregarPoster(this, filme.getPosterUrl(), filme.getTitulo(), imgPoster);
        atualizarStatusEstante();

        if (sessaoManager.isCurador()) {
            btnEscreverReview.setVisibility(View.VISIBLE);
            Review existente = reviewDAO.buscarPorFilmeECurador(filmeId, sessaoManager.getEmailUsuario());
            if (existente != null) {
                btnEscreverReview.setText("Editar minha review (Curador)");
            } else {
                btnEscreverReview.setText("Escrever review (Curador)");
            }
        } else {
            btnEscreverReview.setVisibility(View.GONE);
        }

        List<Review> reviews = reviewDAO.listarVisiveisPorFilme(filmeId);
        txtTituloReviews.setText("Reviews dos Curadores (" + reviews.size() + ") — clique longo para denunciar:");
        ReviewAdapter adapter = new ReviewAdapter(reviews, this);
        listViewReviews.setAdapter(adapter);
    }

    private void atualizarStatusEstante() {
        ItemEstante item = estanteDAO.buscarMarcacao(sessaoManager.getEmailUsuario(), filmeId);
        if (item == null) {
            txtStatusEstante.setText("Não está na sua estante pessoal");
        } else if (ItemEstante.TIPO_JA_VI.equals(item.getTipo())) {
            txtStatusEstante.setText("✓ Na sua estante: Já vi (Sua nota: " + item.getNotaPessoal() + "/5)");
        } else {
            txtStatusEstante.setText("✓ Na sua estante: Quero ver");
        }
    }

    /**
     * UC5 - Fluxo 1.A: Ao marcar "Ja vi", o sistema permite atribuir uma nota pessoal de 1 a 5.
     */
    private void exibirDialogoNotaJaVi() {
        final String[] opcoes = {
                "★ 1 - Fraco",
                "★★ 2 - Regular",
                "★★★ 3 - Bom",
                "★★★★ 4 - Ótimo",
                "★★★★★ 5 - Obra-prima"
        };
        new AlertDialog.Builder(this)
                .setTitle("Marcar como 'Já vi' — Sua nota pessoal (1 a 5)")
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int notaEscolhida = which + 1;
                        estanteDAO.salvarNaEstante(sessaoManager.getEmailUsuario(), filmeId, ItemEstante.TIPO_JA_VI, notaEscolhida);
                        Toast.makeText(FilmeActivity.this,
                                "Marcado como 'Já vi' com nota " + notaEscolhida + "/5!",
                                Toast.LENGTH_SHORT).show();
                        atualizarStatusEstante();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * UC4 - Fluxo 4: Abrir o trailer em um aplicativo externo.
     */
    private void abrirTrailerExterno() {
        String urlTrailer = filme.getTrailer();
        if (urlTrailer == null || urlTrailer.trim().isEmpty()) {
            urlTrailer = "https://www.youtube.com/results?search_query="
                    + Uri.encode(filme.getTitulo() + " " + filme.getAno() + " trailer filme brasileiro");
        } else if (urlTrailer.contains("/embed/")) {
            String key = urlTrailer.substring(urlTrailer.lastIndexOf("/embed/") + 7);
            urlTrailer = "https://www.youtube.com/watch?v=" + key;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(urlTrailer));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Nenhum aplicativo externo encontrado para abrir o trailer.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        if (reviewSelecionadaContexto != null) {
            MenuItem denunciar = menu.add("Denunciar");
            denunciar.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(MenuItem item) {
                    exibirDialogoDenuncia(reviewSelecionadaContexto);
                    return true;
                }
            });
        }
        super.onCreateContextMenu(menu, v, menuInfo);
    }

    /**
     * UC10 - Fluxo 2 e 3: Escolhe o motivo (spoiler, conteudo ofensivo ou outro) e confirma.
     */
    private void exibirDialogoDenuncia(final Review review) {
        final String[] motivos = {"Spoiler", "Conteúdo ofensivo", "Outro"};
        new AlertDialog.Builder(this)
                .setTitle("Denunciar review de " + review.getCuradorNome())
                .setItems(motivos, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String motivoEscolhido = motivos[which];
                        reviewDAO.denunciarReview(review.getId(), motivoEscolhido);
                        Toast.makeText(FilmeActivity.this,
                                "Denúncia registrada (" + motivoEscolhido + "). A review foi encaminhada à moderação.",
                                Toast.LENGTH_LONG).show();
                        carregarDetalhesEReviews();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
