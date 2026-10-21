package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.dao.FilmeDAO;
import br.com.cinebrasilis.dao.ReviewDAO;
import br.com.cinebrasilis.helper.ReviewFormHelper;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.Review;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class ReviewFormActivity extends Activity {

    private ReviewDAO reviewDAO;
    private FilmeDAO filmeDAO;
    private SessaoManager sessaoManager;
    private ReviewFormHelper helper;

    private Long filmeId;
    private Review reviewExistente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review_form);

        this.reviewDAO = new ReviewDAO(this);
        this.filmeDAO = new FilmeDAO(this);
        this.sessaoManager = new SessaoManager(this);
        this.helper = new ReviewFormHelper(this);

        this.filmeId = getIntent().getLongExtra("filmeId", -1L);
        Filme filme = filmeDAO.buscarPorId(filmeId);
        if (filme == null) {
            finish();
            return;
        }

        TextView txtTituloFilme = (TextView) findViewById(R.id.review_form_titulo_filme);
        Button btnPublicar = (Button) findViewById(R.id.btn_publicar_review);
        Button btnExcluir = (Button) findViewById(R.id.btn_excluir_review);

        txtTituloFilme.setText(filme.getTitulo() + " (" + filme.getAno() + ")");

        // UC9 - Fluxo 1.A: Caso ja possua uma review para o filme, abre a existente para alteracao
        reviewExistente = reviewDAO.buscarPorFilmeECurador(filmeId, sessaoManager.getEmailUsuario());
        if (reviewExistente != null) {
            helper.colocaReviewNoFormulario(reviewExistente);
            btnExcluir.setVisibility(View.VISIBLE);
        }

        btnPublicar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!helper.validarReview()) {
                    return;
                }
                reviewDAO.salvarOuAtualizarReview(
                        filmeId,
                        sessaoManager.getEmailUsuario(),
                        sessaoManager.getNomeUsuario(),
                        helper.getNota(),
                        helper.getTexto()
                );
                Toast.makeText(ReviewFormActivity.this,
                        "Review publicada e nota média do filme recalculada!",
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        // UC9 - Fluxo 4: O Curador podera excluir apenas as reviews de sua autoria
        btnExcluir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(ReviewFormActivity.this)
                        .setTitle("Excluir Review")
                        .setMessage("Deseja realmente excluir a sua review deste filme?")
                        .setPositiveButton("Excluir", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                boolean ok = reviewDAO.excluirReviewDoCurador(filmeId, sessaoManager.getEmailUsuario());
                                if (ok) {
                                    Toast.makeText(ReviewFormActivity.this,
                                            "Review excluída e nota média recalculada.",
                                            Toast.LENGTH_SHORT).show();
                                    finish();
                                }
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });
    }
}
