package br.com.cinebrasilis.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.dao.EstanteDAO;
import br.com.cinebrasilis.dao.IndicacaoDAO;
import br.com.cinebrasilis.dao.ListaDAO;
import br.com.cinebrasilis.modelo.Filme;
import br.com.cinebrasilis.modelo.Indicacao;
import br.com.cinebrasilis.modelo.ItemEstante;
import br.com.cinebrasilis.modelo.ListaCuradoria;
import br.com.cinebrasilis.recomendacao.MotorIndicacao;
import br.com.cinebrasilis.seguranca.SessaoManager;
import br.com.cinebrasilis.sensor.ShakeDetector;
import br.com.cinebrasilis.sensor.VibracaoHelper;
import br.com.cinebrasilis.sync.PosterLoader;

public class IndicacaoActivity extends Activity {

    private SensorManager sensorManager;
    private Sensor acelerometro;
    private ShakeDetector shakeDetector;

    private SessaoManager sessaoManager;
    private ListaDAO listaDAO;
    private EstanteDAO estanteDAO;
    private IndicacaoDAO indicacaoDAO;
    private MotorIndicacao motorIndicacao;

    private Spinner spinnerFonte;
    private TextView txtStatusSensor;
    private TextView txtRoleta;
    private LinearLayout cartaoIndicado;
    private ImageView imgIndicadoPoster;
    private TextView txtIndicadoTitulo;
    private TextView txtIndicadoInfo;
    private TextView txtIndicadoMotivoPeso;
    private TextView txtIndicadoSinopse;

    private final List<String> nomesFontes = new ArrayList<String>();
    private final List<String> generosFontes = new ArrayList<String>();
    private final List<Long> listasIdsFontes = new ArrayList<Long>();

    private Filme filmeAtualIndicado;
    private Long indicacaoAtualId;
    private boolean sorteando = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_indicacao);

        this.sessaoManager = new SessaoManager(this);
        this.listaDAO = new ListaDAO(this);
        this.estanteDAO = new EstanteDAO(this);
        this.indicacaoDAO = new IndicacaoDAO(this);
        this.motorIndicacao = new MotorIndicacao(this);

        spinnerFonte = (Spinner) findViewById(R.id.spinner_fonte_indicacao);
        txtStatusSensor = (TextView) findViewById(R.id.indicacao_status_sensor);
        txtRoleta = (TextView) findViewById(R.id.indicacao_roleta_texto);
        cartaoIndicado = (LinearLayout) findViewById(R.id.cartao_filme_indicado);
        imgIndicadoPoster = (ImageView) findViewById(R.id.indicado_poster);
        txtIndicadoTitulo = (TextView) findViewById(R.id.indicado_titulo);
        txtIndicadoInfo = (TextView) findViewById(R.id.indicado_info);
        txtIndicadoMotivoPeso = (TextView) findViewById(R.id.indicado_motivo_peso);
        txtIndicadoSinopse = (TextView) findViewById(R.id.indicado_sinopse);

        Button btnSortear = (Button) findViewById(R.id.btn_sortear_alternativo);
        Button btnVerDetalhes = (Button) findViewById(R.id.btn_indicado_ver_detalhes);
        Button btnQueroVer = (Button) findViewById(R.id.btn_indicado_quero_ver);
        Button btnJaVi = (Button) findViewById(R.id.btn_indicado_ja_vi);
        Button btnOutra = (Button) findViewById(R.id.btn_indicado_outra);

        configurarSensorAcelerometro();
        carregarFontesDeIndicacao();

        // UC6 - Fluxo 3.A: Alternativamente, o Usuario toca no botao "Sortear"
        btnSortear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                executarSorteioComAnimacao();
            }
        });

        btnVerDetalhes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (filmeAtualIndicado != null) {
                    Intent intent = new Intent(IndicacaoActivity.this, FilmeActivity.class);
                    intent.putExtra("filmeId", filmeAtualIndicado.getId());
                    startActivity(intent);
                }
            }
        });

        // UC6 - Fluxo 6: Respostas "Quero ver", "Ja vi" ou "Outra indicacao"
        btnQueroVer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (filmeAtualIndicado != null) {
                    estanteDAO.salvarNaEstante(sessaoManager.getEmailUsuario(),
                            filmeAtualIndicado.getId(), ItemEstante.TIPO_QUERO_VER, 0);
                    indicacaoDAO.registrarResposta(indicacaoAtualId, Indicacao.RESPOSTA_QUERO_VER);
                    Toast.makeText(IndicacaoActivity.this,
                            "Adicionado a 'Quero ver'! Sua resposta foi registrada.",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnJaVi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (filmeAtualIndicado != null) {
                    exibirDialogoNotaJaViIndicado();
                }
            }
        });

        btnOutra.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (indicacaoAtualId != null) {
                    indicacaoDAO.registrarResposta(indicacaoAtualId, Indicacao.RESPOSTA_OUTRA);
                }
                executarSorteioComAnimacao();
            }
        });

        // Se veio do botao "Indicar desta lista" (UC3 - Fluxo 7.A), ja realiza o primeiro sorteio
        long listaPreSelecionada = getIntent().getLongExtra("listaCuradoriaId", -1L);
        if (listaPreSelecionada > 0) {
            for (int i = 0; i < listasIdsFontes.size(); i++) {
                Long idFonte = listasIdsFontes.get(i);
                if (idFonte != null && idFonte == listaPreSelecionada) {
                    spinnerFonte.setSelection(i);
                    break;
                }
            }
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    executarSorteioComAnimacao();
                }
            }, 250);
        }
    }

    private void configurarSensorAcelerometro() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
        if (acelerometro != null) {
            txtStatusSensor.setText("Sensor Acelerômetro pronto (2 picos > 2,7 g em 500 ms)");
            shakeDetector = new ShakeDetector(new ShakeDetector.OnShakeListener() {
                @Override
                public void onShake() {
                    executarSorteioComAnimacao();
                }
            });
        } else {
            txtStatusSensor.setText("Dispositivo sem acelerômetro — utilize o botão 'Sortear' abaixo");
        }
    }

    private void carregarFontesDeIndicacao() {
        nomesFontes.clear();
        generosFontes.clear();
        listasIdsFontes.clear();

        // Opcao 1: Catalogo Completo
        nomesFontes.add("Catálogo Completo (+26 mil filmes)");
        generosFontes.add(null);
        listasIdsFontes.add(null);

        // Opcoes de Listas Publicadas pelos Curadores
        List<ListaCuradoria> publicadas = listaDAO.listarPublicadas();
        for (ListaCuradoria l : publicadas) {
            nomesFontes.add("Lista: " + l.getTitulo() + " (" + l.getCuradorNome() + ")");
            generosFontes.add(null);
            listasIdsFontes.add(l.getId());
        }

        // Opcoes de Generos
        String[] generos = {"Drama", "Comédia", "Documentário", "Crime", "Ação", "Romance", "Aventura", "História", "Terror"};
        for (String g : generos) {
            nomesFontes.add("Gênero: " + g);
            generosFontes.add(g);
            listasIdsFontes.add(null);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, nomesFontes);
        spinnerFonte.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && acelerometro != null && shakeDetector != null) {
            sensorManager.registerListener(shakeDetector, acelerometro, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null && shakeDetector != null) {
            sensorManager.unregisterListener(shakeDetector);
        }
    }

    private void executarSorteioComAnimacao() {
        if (sorteando) return;
        int pos = spinnerFonte.getSelectedItemPosition();
        if (pos < 0 || pos >= nomesFontes.size()) pos = 0;

        final String nomeFonte = nomesFontes.get(pos);
        final String generoFiltro = generosFontes.get(pos);
        final Long listaId = listasIdsFontes.get(pos);
        final String emailUsuario = sessaoManager.getEmailUsuario();

        final List<Filme> candidatos = motorIndicacao.obterCandidatosElegiveis(emailUsuario, generoFiltro, listaId);

        // UC6 - Fluxo 2.A: Caso nao haja candidatos, informa e oferece reiniciar o historico da fonte escolhida
        if (candidatos.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Sem candidatos inéditos nesta fonte")
                    .setMessage("Todos os filmes desta fonte já foram marcados como 'Já vi' ou indicados nos últimos 7 dias.\n\nDeseja reiniciar o histórico de indicações da fonte '" + nomeFonte + "'?")
                    .setPositiveButton("Reiniciar histórico", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            indicacaoDAO.reiniciarHistoricoFonte(emailUsuario, nomeFonte);
                            Toast.makeText(IndicacaoActivity.this, "Histórico reiniciado! Sorteando novamente...", Toast.LENGTH_SHORT).show();
                            executarSorteioComAnimacao();
                        }
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            return;
        }

        sorteando = true;
        final Filme vencedor = motorIndicacao.sortearFilmePonderado(emailUsuario, candidatos);

        // Animacao de roleta passando pelos candidatos antes de revelar o vencedor (UC6 - Fluxo 5)
        final int totalPassos = 6;
        for (int passo = 0; passo < totalPassos; passo++) {
            final int indicePasso = passo;
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (indicePasso < totalPassos - 1) {
                        Filme amostra = candidatos.get((indicePasso * 7) % candidatos.size());
                        txtRoleta.setText("🎞 Sorteando: " + amostra.getTitulo() + " (" + amostra.getAno() + ")...");
                    } else {
                        revelarFilmeSorteado(vencedor, nomeFonte, candidatos.size());
                        sorteando = false;
                    }
                }
            }, passo * 110L);
        }
    }

    private void revelarFilmeSorteado(Filme filme, String nomeFonte, int totalCandidatos) {
        if (filme == null) return;
        this.filmeAtualIndicado = filme;
        this.indicacaoAtualId = indicacaoDAO.registrarIndicacao(
                sessaoManager.getEmailUsuario(),
                filme.getId(),
                nomeFonte
        );

        // Retorno tatil no motor de vibracao (UC6 - Fluxo 5)
        VibracaoHelper.vibrarConfirmacao(this);

        txtRoleta.setText("✨ Filme sorteado entre " + totalCandidatos + " candidatos elegíveis!");
        cartaoIndicado.setVisibility(View.VISIBLE);

        txtIndicadoTitulo.setText(filme.getTitulo() + " (" + filme.getAno() + ")");
        txtIndicadoInfo.setText("Direção: " + filme.getDiretor() + "\n"
                + filme.getGenero() + " • " + filme.getRegiao() + " • " + filme.getMetragem());
        txtIndicadoMotivoPeso.setText(String.format(Locale.getDefault(),
                "★ Nota Média: %.1f/5.0 • Ponderado por seu perfil", filme.getNotaMedia()));
        txtIndicadoSinopse.setText(filme.getSinopse());

        PosterLoader.carregarPoster(this, filme.getPosterUrl(), filme.getTitulo(), imgIndicadoPoster);
    }

    private void exibirDialogoNotaJaViIndicado() {
        final String[] opcoes = {
                "★ 1", "★★ 2", "★★★ 3", "★★★★ 4", "★★★★★ 5"
        };
        new AlertDialog.Builder(this)
                .setTitle("Marcar como 'Já vi' — Sua nota (1 a 5)")
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int nota = which + 1;
                        estanteDAO.salvarNaEstante(sessaoManager.getEmailUsuario(),
                                filmeAtualIndicado.getId(), ItemEstante.TIPO_JA_VI, nota);
                        indicacaoDAO.registrarResposta(indicacaoAtualId, Indicacao.RESPOSTA_JA_VI);
                        Toast.makeText(IndicacaoActivity.this,
                                "Marcado como 'Já vi' (Nota " + nota + "/5)! Não será sorteado novamente.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
