package br.com.joao.diariodeviagens;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import br.com.joao.diariodeviagens.DAO.RegistroDAO;
import br.com.joao.diariodeviagens.Model.RegistroModel;

public class RegistroActivity extends AppCompatActivity {

    public static final String EXTRA_REGISTRO = "extra_registro";

    private static final int REQ_PERMISSAO_CAMERA = 100;
    private static final int LARGURA_PREVIEW_PX = 900;
    private static final int ALTURA_PREVIEW_PX = 600;
    private static final String KEY_CAMINHO_FOTO = "key_caminho_foto";
    private static final String KEY_CAMINHO_FOTO_TEMP = "key_caminho_foto_temp";

    private TextInputEditText edtTitulo;
    private TextInputEditText edtLocal;
    private TextInputEditText edtData;
    private TextInputEditText edtObservacoes;
    private RatingBar ratingAvaliacao;
    private ImageView imgPreviewFoto;
    private Button btnTirarFoto;
    private TextView txtStatusFoto;
    private Button btnSalvar;

    private RegistroDAO registroDAO;
    private RegistroModel registroEdicao;
    private String caminhoFotoAtual;
    private String caminhoFotoTemporaria;

    private final Calendar calendarioSelecionado = Calendar.getInstance();
    private final SimpleDateFormat formatoData = new SimpleDateFormat("dd/MM/yyyy", new Locale("pt", "BR"));

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && !TextUtils.isEmpty(caminhoFotoTemporaria)) {
                    File arquivoFoto = new File(caminhoFotoTemporaria);
                    if (arquivoFoto.exists() && arquivoFoto.length() > 0) {
                        caminhoFotoAtual = caminhoFotoTemporaria;
                        caminhoFotoTemporaria = null;
                        atualizarExibicaoFoto();
                        Toast.makeText(this, R.string.msg_foto_capturada, Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                descartarFotoTemporaria();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        registroDAO = new RegistroDAO(this);

        edtTitulo = findViewById(R.id.edtTitulo);
        edtLocal = findViewById(R.id.edtLocal);
        edtData = findViewById(R.id.edtData);
        edtObservacoes = findViewById(R.id.edtObservacoes);
        ratingAvaliacao = findViewById(R.id.ratingAvaliacao);
        imgPreviewFoto = findViewById(R.id.imgPreviewFoto);
        btnTirarFoto = findViewById(R.id.btnTirarFoto);
        txtStatusFoto = findViewById(R.id.txtStatusFoto);
        btnSalvar = findViewById(R.id.btnSalvar);

        registroEdicao = obterRegistroExtra();

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(
                    registroEdicao != null ? R.string.titulo_editar_registro : R.string.titulo_novo_registro
            );
        }

        if (registroEdicao != null) {
            preencherFormularioEdicao(registroEdicao);
        } else {
            atualizarCampoData();
        }

        // Restaura caminhos caso a Activity seja recriada enquanto o app de câmera está aberto.
        if (savedInstanceState != null) {
            caminhoFotoAtual = savedInstanceState.getString(KEY_CAMINHO_FOTO, caminhoFotoAtual);
            caminhoFotoTemporaria = savedInstanceState.getString(KEY_CAMINHO_FOTO_TEMP);
        }
        atualizarExibicaoFoto();

        edtData.setOnClickListener(v -> abrirSeletorData());
        btnTirarFoto.setOnClickListener(v -> verificarPermissaoEAbrirCamera());
        btnSalvar.setOnClickListener(v -> salvarRegistro());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_CAMINHO_FOTO, caminhoFotoAtual);
        outState.putString(KEY_CAMINHO_FOTO_TEMP, caminhoFotoTemporaria);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSAO_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                abrirCamera();
            } else {
                Toast.makeText(this, R.string.permissao_camera_negada, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        registroDAO.close();
    }

    // Usa a sobrecarga com classe no Android 13+ (API 33) e mantém compatibilidade com minSdk 23.
    @SuppressWarnings("deprecation")
    private RegistroModel obterRegistroExtra() {
        if (getIntent() == null || !getIntent().hasExtra(EXTRA_REGISTRO)) {
            return null;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(EXTRA_REGISTRO, RegistroModel.class);
        }
        return (RegistroModel) getIntent().getSerializableExtra(EXTRA_REGISTRO);
    }

    private void preencherFormularioEdicao(RegistroModel registro) {
        edtTitulo.setText(registro.getTitulo());
        edtLocal.setText(registro.getLocal());
        edtData.setText(registro.getData());
        edtObservacoes.setText(registro.getObservacoes());
        ratingAvaliacao.setRating(registro.getAvaliacao());
        btnSalvar.setText(R.string.btn_atualizar_registro);
        caminhoFotoAtual = registro.getCaminhoFoto();

        // Sincroniza o calendário para o DatePickerDialog abrir na data já salva.
        if (!TextUtils.isEmpty(registro.getData())) {
            try {
                Date dataSalva = formatoData.parse(registro.getData());
                if (dataSalva != null) {
                    calendarioSelecionado.setTime(dataSalva);
                }
            } catch (ParseException ignored) {
            }
        }
    }

    private void verificarPermissaoEAbrirCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.CAMERA},
                    REQ_PERMISSAO_CAMERA
            );
        }
    }

    private void abrirCamera() {
        Intent intentCamera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intentCamera.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, R.string.erro_sem_app_camera, Toast.LENGTH_SHORT).show();
            return;
        }

        File arquivoFoto;
        try {
            arquivoFoto = criarArquivoFoto();
        } catch (IOException e) {
            Toast.makeText(this, R.string.erro_criar_arquivo_foto, Toast.LENGTH_SHORT).show();
            return;
        }

        caminhoFotoTemporaria = arquivoFoto.getAbsolutePath();

        // FileProvider gera uma URI segura (content://) para o app de câmera gravar a foto.
        Uri fotoUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                arquivoFoto
        );
        intentCamera.putExtra(MediaStore.EXTRA_OUTPUT, fotoUri);
        intentCamera.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        cameraLauncher.launch(intentCamera);
    }

    private File criarArquivoFoto() throws IOException {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File diretorio = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (diretorio == null) {
            throw new IOException("Diretório de imagens indisponível.");
        }
        return File.createTempFile("FOTO_" + timestamp + "_", ".jpg", diretorio);
    }

    private void descartarFotoTemporaria() {
        if (!TextUtils.isEmpty(caminhoFotoTemporaria)) {
            File arquivo = new File(caminhoFotoTemporaria);
            if (arquivo.exists()) {
                arquivo.delete();
            }
            caminhoFotoTemporaria = null;
        }
    }

    private void atualizarExibicaoFoto() {
        Bitmap preview = ImagemHelper.carregarBitmapRedimensionado(
                caminhoFotoAtual,
                LARGURA_PREVIEW_PX,
                ALTURA_PREVIEW_PX
        );
        if (preview != null) {
            File arquivo = new File(caminhoFotoAtual);
            imgPreviewFoto.setImageBitmap(preview);
            imgPreviewFoto.setVisibility(View.VISIBLE);
            txtStatusFoto.setText(getString(R.string.status_foto_salva, arquivo.getName()));
            btnTirarFoto.setText(R.string.btn_alterar_foto);
        } else {
            imgPreviewFoto.setImageDrawable(null);
            imgPreviewFoto.setVisibility(View.GONE);
            txtStatusFoto.setText(R.string.status_sem_foto);
            btnTirarFoto.setText(R.string.btn_tirar_foto);
        }
    }

    private void abrirSeletorData() {
        int ano = calendarioSelecionado.get(Calendar.YEAR);
        int mes = calendarioSelecionado.get(Calendar.MONTH);
        int dia = calendarioSelecionado.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendarioSelecionado.set(year, month, dayOfMonth);
                    atualizarCampoData();
                },
                ano,
                mes,
                dia
        );
        dialog.show();
    }

    private void atualizarCampoData() {
        edtData.setText(formatoData.format(calendarioSelecionado.getTime()));
    }

    private void salvarRegistro() {
        String titulo = obterTexto(edtTitulo);
        String local = obterTexto(edtLocal);
        String data = obterTexto(edtData);
        String observacoes = obterTexto(edtObservacoes);
        int avaliacao = Math.round(ratingAvaliacao.getRating());

        // Valida os campos obrigatórios (NOT NULL na tabela registros).
        if (TextUtils.isEmpty(titulo)) {
            edtTitulo.setError(getString(R.string.erro_campo_obrigatorio));
            edtTitulo.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(local)) {
            edtLocal.setError(getString(R.string.erro_campo_obrigatorio));
            edtLocal.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(data)) {
            Toast.makeText(this, R.string.erro_data_obrigatoria, Toast.LENGTH_SHORT).show();
            return;
        }

        // Em edição, reaproveita o objeto existente para manter o ID e campos de mídia/GPS.
        RegistroModel registro = registroEdicao != null ? registroEdicao : new RegistroModel();
        registro.setTitulo(titulo);
        registro.setLocal(local);
        registro.setData(data);
        registro.setObservacoes(observacoes);
        registro.setAvaliacao(avaliacao);
        registro.setCaminhoFoto(caminhoFotoAtual);

        if (registroEdicao != null) {
            int linhasAtualizadas = registroDAO.atualizar(registro);
            if (linhasAtualizadas > 0) {
                Toast.makeText(this, R.string.msg_registro_atualizado, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, R.string.erro_atualizar_registro, Toast.LENGTH_SHORT).show();
            }
        } else {
            long idGerado = registroDAO.inserir(registro);
            if (idGerado != -1) {
                Toast.makeText(this, R.string.msg_registro_salvo, Toast.LENGTH_SHORT).show();
                // Ao finalizar, a MainActivity recarrega a lista no onResume().
                finish();
            } else {
                Toast.makeText(this, R.string.erro_salvar_registro, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String obterTexto(TextInputEditText campo) {
        return campo.getText() != null ? campo.getText().toString().trim() : "";
    }
}
