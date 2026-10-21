package br.com.cinebrasilis.activity;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

import br.com.cinebrasilis.R;
import br.com.cinebrasilis.dao.UsuarioDAO;
import br.com.cinebrasilis.helper.PerfilHelper;
import br.com.cinebrasilis.modelo.Usuario;
import br.com.cinebrasilis.seguranca.SessaoManager;

public class PerfilActivity extends Activity {

    private static final int REQUEST_CAMERA_CAPTURE = 123;
    private static final int REQUEST_PERMISSION_CAMERA = 124;

    private PerfilHelper helper;
    private UsuarioDAO usuarioDAO;
    private SessaoManager sessaoManager;
    private Usuario usuarioAtual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        this.helper = new PerfilHelper(this);
        this.usuarioDAO = new UsuarioDAO(this);
        this.sessaoManager = new SessaoManager(this);

        String emailLogado = sessaoManager.getEmailUsuario();
        this.usuarioAtual = usuarioDAO.buscarPorEmail(emailLogado);
        if (usuarioAtual == null) {
            finish();
            return;
        }

        helper.colocaUsuarioNoFormulario(usuarioAtual);

        Button btnTirarFoto = (Button) findViewById(R.id.btn_tirar_foto);
        Button btnSalvar = (Button) findViewById(R.id.btn_salvar_perfil);
        Button btnExcluirConta = (Button) findViewById(R.id.btn_excluir_conta);

        btnTirarFoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                solicitarCameraOuAbrir();
            }
        });

        btnSalvar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!helper.validarFormulario()) {
                    return;
                }
                Usuario atualizado = helper.pegaUsuarioDoFormulario();
                usuarioDAO.atualizarPerfil(atualizado);
                sessaoManager.salvarSessao(atualizado);
                Toast.makeText(PerfilActivity.this,
                        "Perfil e gêneros preferidos salvos com sucesso!",
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        btnExcluirConta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmarInativacaoConta();
            }
        });
    }

    private void solicitarCameraOuAbrir() {
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            Toast.makeText(this, "Câmera indisponível neste dispositivo.", Toast.LENGTH_LONG).show();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_PERMISSION_CAMERA);
                return;
            }
        }
        abrirCameraDoDispositivo();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSION_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                abrirCameraDoDispositivo();
            } else {
                // UC2 - Fluxo 2.A: Caso a permissao seja negada, mantem a foto atual e informa indisponibilidade
                Toast.makeText(this,
                        "Permissão da câmera negada. O recurso está indisponível e a foto atual foi mantida.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void abrirCameraDoDispositivo() {
        try {
            Intent irParaCamera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            startActivityForResult(irParaCamera, REQUEST_CAMERA_CAPTURE);
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível abrir o aplicativo de câmera.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAMERA_CAPTURE && resultCode == Activity.RESULT_OK) {
            if (data != null && data.getExtras() != null) {
                Bitmap bitmapCapturado = (Bitmap) data.getExtras().get("data");
                if (bitmapCapturado != null) {
                    salvarFotoNoArmazenamentoInterno(bitmapCapturado);
                }
            }
        }
    }

    private void salvarFotoNoArmazenamentoInterno(Bitmap bitmap) {
        try {
            File diretorio = getExternalFilesDir(null);
            if (diretorio == null) {
                diretorio = getFilesDir();
            }
            File arquivoFoto = new File(diretorio, "perfil_" + System.currentTimeMillis() + ".png");
            FileOutputStream fos = new FileOutputStream(arquivoFoto);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            fos.close();

            String caminhoArquivo = arquivoFoto.getAbsolutePath();
            helper.carregaImagem(caminhoArquivo);
            Toast.makeText(this, "Foto capturada e gravada no armazenamento interno!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Erro ao gravar foto no armazenamento interno.", Toast.LENGTH_LONG).show();
        }
    }

    private void confirmarInativacaoConta() {
        if (usuarioAtual.isAdministrador()) {
            Toast.makeText(this, "Um Administrador não pode inativar a própria conta.", Toast.LENGTH_LONG).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Excluir / Inativar Conta")
                .setMessage("Deseja realmente tornar a sua conta inativa? Você será desconectado do aplicativo.")
                .setPositiveButton("Sim, excluir conta", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        usuarioDAO.alterarSituacaoConta(usuarioAtual.getEmail(), Usuario.SITUACAO_INATIVO);
                        sessaoManager.encerrarSessao();
                        Toast.makeText(PerfilActivity.this, "Sua conta foi tornada inativa.", Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(PerfilActivity.this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
