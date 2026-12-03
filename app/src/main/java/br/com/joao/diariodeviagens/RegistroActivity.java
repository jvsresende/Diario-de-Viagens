package br.com.joao.diariodeviagens;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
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
    private static final int REQ_PERMISSAO_LOCALIZACAO = 101;
    private static final int REQ_PERMISSAO_AUDIO = 102;
    private static final long TIMEOUT_LOCALIZACAO_MS = 10000L;
    private static final int LARGURA_PREVIEW_PX = 900;
    private static final int ALTURA_PREVIEW_PX = 600;
    private static final String KEY_CAMINHO_FOTO = "key_caminho_foto";
    private static final String KEY_CAMINHO_FOTO_TEMP = "key_caminho_foto_temp";
    private static final String KEY_TEM_COORDENADAS = "key_tem_coordenadas";
    private static final String KEY_LATITUDE = "key_latitude";
    private static final String KEY_LONGITUDE = "key_longitude";
    private static final String KEY_CAMINHO_AUDIO = "key_caminho_audio";

    private TextInputEditText edtTitulo;
    private TextInputEditText edtLocal;
    private TextInputEditText edtData;
    private TextInputEditText edtObservacoes;
    private RatingBar ratingAvaliacao;
    private ImageView imgPreviewFoto;
    private Button btnTirarFoto;
    private TextView txtStatusFoto;
    private Button btnObterLocalizacao;
    private TextView txtCoordenadas;
    private Button btnGravarAudio;
    private Button btnPararAudio;
    private Button btnOuvirAudio;
    private TextView txtStatusAudio;
    private Button btnSalvar;

    private RegistroDAO registroDAO;
    private RegistroModel registroEdicao;
    private String caminhoFotoAtual;
    private String caminhoFotoTemporaria;
    private Double latitudeAtual;
    private Double longitudeAtual;
    private String caminhoAudioAtual;
    private String caminhoAudioTemporario;

    private LocationManager locationManager;
    private LocationListener locationListener;
    private final Handler handlerLocalizacao = new Handler(Looper.getMainLooper());
    private final Runnable timeoutLocalizacaoRunnable = this::tratarTimeoutLocalizacao;

    private MediaRecorder mediaRecorder;
    private MediaPlayer mediaPlayer;
    private boolean gravandoAudio;
    private boolean reproduzindoAudio;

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
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        edtTitulo = findViewById(R.id.edtTitulo);
        edtLocal = findViewById(R.id.edtLocal);
        edtData = findViewById(R.id.edtData);
        edtObservacoes = findViewById(R.id.edtObservacoes);
        ratingAvaliacao = findViewById(R.id.ratingAvaliacao);
        imgPreviewFoto = findViewById(R.id.imgPreviewFoto);
        btnTirarFoto = findViewById(R.id.btnTirarFoto);
        txtStatusFoto = findViewById(R.id.txtStatusFoto);
        btnObterLocalizacao = findViewById(R.id.btnObterLocalizacao);
        txtCoordenadas = findViewById(R.id.txtCoordenadas);
        btnGravarAudio = findViewById(R.id.btnGravarAudio);
        btnPararAudio = findViewById(R.id.btnPararAudio);
        btnOuvirAudio = findViewById(R.id.btnOuvirAudio);
        txtStatusAudio = findViewById(R.id.txtStatusAudio);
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

        // Restaura caminhos de foto, áudio e coordenadas caso a Activity seja recriada.
        if (savedInstanceState != null) {
            caminhoFotoAtual = savedInstanceState.getString(KEY_CAMINHO_FOTO, caminhoFotoAtual);
            caminhoFotoTemporaria = savedInstanceState.getString(KEY_CAMINHO_FOTO_TEMP);
            caminhoAudioAtual = savedInstanceState.getString(KEY_CAMINHO_AUDIO, caminhoAudioAtual);
            if (savedInstanceState.getBoolean(KEY_TEM_COORDENADAS, false)) {
                latitudeAtual = savedInstanceState.getDouble(KEY_LATITUDE);
                longitudeAtual = savedInstanceState.getDouble(KEY_LONGITUDE);
            }
        }
        atualizarExibicaoFoto();
        atualizarExibicaoLocalizacao();
        atualizarExibicaoAudio();

        edtData.setOnClickListener(v -> abrirSeletorData());
        btnTirarFoto.setOnClickListener(v -> verificarPermissaoEAbrirCamera());
        btnObterLocalizacao.setOnClickListener(v -> verificarPermissaoEObterLocalizacao());
        btnGravarAudio.setOnClickListener(v -> verificarPermissaoEGravarAudio());
        btnPararAudio.setOnClickListener(v -> pararAudioEmAndamento());
        btnOuvirAudio.setOnClickListener(v -> iniciarReproducaoAudio());
        btnSalvar.setOnClickListener(v -> salvarRegistro());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_CAMINHO_FOTO, caminhoFotoAtual);
        outState.putString(KEY_CAMINHO_FOTO_TEMP, caminhoFotoTemporaria);
        outState.putString(KEY_CAMINHO_AUDIO, caminhoAudioAtual);
        if (latitudeAtual != null && longitudeAtual != null) {
            outState.putBoolean(KEY_TEM_COORDENADAS, true);
            outState.putDouble(KEY_LATITUDE, latitudeAtual);
            outState.putDouble(KEY_LONGITUDE, longitudeAtual);
        }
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
        } else if (requestCode == REQ_PERMISSAO_LOCALIZACAO) {
            if (temPermissaoLocalizacao()) {
                obterLocalizacaoAtual();
            } else {
                Toast.makeText(this, R.string.permissao_localizacao_negada, Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_PERMISSAO_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                iniciarGravacaoAudio();
            } else {
                Toast.makeText(this, R.string.permissao_audio_negada, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Libera microfone e player se o usuário sair da tela durante gravação ou reprodução.
        if (gravandoAudio) {
            pararGravacaoAudio(false);
        }
        if (reproduzindoAudio) {
            pararReproducaoAudio();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pararBuscaLocalizacao();
        liberarMediaRecorder();
        liberarMediaPlayer();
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
        latitudeAtual = registro.getLatitude();
        longitudeAtual = registro.getLongitude();
        caminhoAudioAtual = registro.getCaminhoAudio();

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

    private boolean temPermissaoLocalizacao() {
        boolean temFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean temCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        return temFine || temCoarse;
    }

    private boolean temPermissaoLocalizacaoPrecisa() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void verificarPermissaoEObterLocalizacao() {
        if (temPermissaoLocalizacao()) {
            obterLocalizacaoAtual();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    REQ_PERMISSAO_LOCALIZACAO
            );
        }
    }

    private void obterLocalizacaoAtual() {
        if (locationManager == null) {
            Toast.makeText(this, R.string.erro_localizacao_indisponivel, Toast.LENGTH_SHORT).show();
            return;
        }

        boolean gpsAtivo = temPermissaoLocalizacaoPrecisa()
                && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean redeAtiva = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsAtivo && !redeAtiva) {
            Toast.makeText(this, R.string.erro_gps_desativado, Toast.LENGTH_LONG).show();
            return;
        }

        pararBuscaLocalizacao();
        btnObterLocalizacao.setEnabled(false);
        txtCoordenadas.setText(R.string.status_buscando_localizacao);

        // Classe anônima completa para evitar AbstractMethodError em Android 6 a 8 (minSdk 23).
        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                latitudeAtual = location.getLatitude();
                longitudeAtual = location.getLongitude();
                pararBuscaLocalizacao();
                atualizarExibicaoLocalizacao();
                Toast.makeText(RegistroActivity.this, R.string.msg_localizacao_obtida, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
            }
        };

        try {
            if (gpsAtivo) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 0L, 0f, locationListener
                );
            }
            if (redeAtiva) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER, 0L, 0f, locationListener
                );
            }
            // Se nenhum provedor responder dentro do tempo limite, tenta a última posição conhecida.
            handlerLocalizacao.postDelayed(timeoutLocalizacaoRunnable, TIMEOUT_LOCALIZACAO_MS);
        } catch (SecurityException e) {
            pararBuscaLocalizacao();
            atualizarExibicaoLocalizacao();
            Toast.makeText(this, R.string.permissao_localizacao_negada, Toast.LENGTH_LONG).show();
        }
    }

    private void tratarTimeoutLocalizacao() {
        pararBuscaLocalizacao();
        Location ultimaLocalizacao = obterUltimaLocalizacaoConhecida();
        if (ultimaLocalizacao != null) {
            latitudeAtual = ultimaLocalizacao.getLatitude();
            longitudeAtual = ultimaLocalizacao.getLongitude();
            atualizarExibicaoLocalizacao();
            Toast.makeText(this, R.string.msg_localizacao_cache_obtida, Toast.LENGTH_SHORT).show();
        } else {
            atualizarExibicaoLocalizacao();
            Toast.makeText(this, R.string.erro_localizacao_indisponivel, Toast.LENGTH_LONG).show();
        }
    }

    private Location obterUltimaLocalizacaoConhecida() {
        if (locationManager == null || !temPermissaoLocalizacao()) {
            return null;
        }
        Location melhor = null;
        try {
            if (temPermissaoLocalizacaoPrecisa()) {
                melhor = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            Location rede = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (melhor == null || (rede != null && rede.getTime() > melhor.getTime())) {
                melhor = rede;
            }
        } catch (SecurityException ignored) {
        }
        return melhor;
    }

    private void pararBuscaLocalizacao() {
        handlerLocalizacao.removeCallbacks(timeoutLocalizacaoRunnable);
        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (SecurityException ignored) {
            }
            locationListener = null;
        }
        if (btnObterLocalizacao != null) {
            btnObterLocalizacao.setEnabled(true);
        }
    }

    private void atualizarExibicaoLocalizacao() {
        if (latitudeAtual != null && longitudeAtual != null) {
            txtCoordenadas.setText(getString(R.string.status_coordenadas, latitudeAtual, longitudeAtual));
            btnObterLocalizacao.setText(R.string.btn_atualizar_localizacao);
        } else {
            txtCoordenadas.setText(R.string.status_sem_localizacao);
            btnObterLocalizacao.setText(R.string.btn_obter_localizacao);
        }
    }

    private void verificarPermissaoEGravarAudio() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            iniciarGravacaoAudio();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQ_PERMISSAO_AUDIO
            );
        }
    }

    @SuppressWarnings("deprecation")
    private MediaRecorder criarMediaRecorder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new MediaRecorder(this);
        }
        return new MediaRecorder();
    }

    private void iniciarGravacaoAudio() {
        if (gravandoAudio) {
            return;
        }
        if (reproduzindoAudio) {
            pararReproducaoAudio();
        }

        File diretorio = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
        if (diretorio == null) {
            Toast.makeText(this, R.string.erro_gravar_audio, Toast.LENGTH_SHORT).show();
            return;
        }

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File arquivoAudio = new File(diretorio, "AUDIO_" + timestamp + ".m4a");
        caminhoAudioTemporario = arquivoAudio.getAbsolutePath();

        try {
            mediaRecorder = criarMediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setOutputFile(caminhoAudioTemporario);
            mediaRecorder.prepare();
            mediaRecorder.start();

            gravandoAudio = true;
            atualizarExibicaoAudio();
            Toast.makeText(this, R.string.msg_gravacao_iniciada, Toast.LENGTH_SHORT).show();
        } catch (IOException | RuntimeException e) {
            liberarMediaRecorder();
            descartarAudioTemporario();
            gravandoAudio = false;
            atualizarExibicaoAudio();
            Toast.makeText(this, R.string.erro_gravar_audio, Toast.LENGTH_SHORT).show();
        }
    }

    private void pararAudioEmAndamento() {
        if (gravandoAudio) {
            pararGravacaoAudio(true);
        } else if (reproduzindoAudio) {
            pararReproducaoAudio();
        }
    }

    private void pararGravacaoAudio(boolean exibirMensagem) {
        if (!gravandoAudio || mediaRecorder == null) {
            return;
        }

        boolean gravacaoValida = false;
        try {
            // stop() pode lançar RuntimeException se o usuário parar rápido demais sem áudio gravado.
            mediaRecorder.stop();
            if (!TextUtils.isEmpty(caminhoAudioTemporario)) {
                File arquivo = new File(caminhoAudioTemporario);
                gravacaoValida = arquivo.exists() && arquivo.length() > 0;
            }
        } catch (RuntimeException ignored) {
            gravacaoValida = false;
        } finally {
            liberarMediaRecorder();
            gravandoAudio = false;
        }

        if (gravacaoValida) {
            caminhoAudioAtual = caminhoAudioTemporario;
            caminhoAudioTemporario = null;
            if (exibirMensagem) {
                Toast.makeText(this, R.string.msg_audio_salvo, Toast.LENGTH_SHORT).show();
            }
        } else {
            descartarAudioTemporario();
            if (exibirMensagem) {
                Toast.makeText(this, R.string.erro_audio_curto, Toast.LENGTH_SHORT).show();
            }
        }
        atualizarExibicaoAudio();
    }

    private void iniciarReproducaoAudio() {
        if (gravandoAudio || !temAudioValido()) {
            return;
        }

        pararReproducaoAudio();

        try {
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(caminhoAudioAtual);
            mediaPlayer.setOnCompletionListener(mp -> pararReproducaoAudio());
            mediaPlayer.prepare();
            mediaPlayer.start();

            reproduzindoAudio = true;
            atualizarExibicaoAudio();
        } catch (IOException | RuntimeException e) {
            liberarMediaPlayer();
            reproduzindoAudio = false;
            atualizarExibicaoAudio();
            Toast.makeText(this, R.string.erro_reproduzir_audio, Toast.LENGTH_SHORT).show();
        }
    }

    private void pararReproducaoAudio() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            liberarMediaPlayer();
        }
        reproduzindoAudio = false;
        atualizarExibicaoAudio();
    }

    private void liberarMediaRecorder() {
        if (mediaRecorder != null) {
            mediaRecorder.release();
            mediaRecorder = null;
        }
    }

    private void liberarMediaPlayer() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    private void descartarAudioTemporario() {
        if (!TextUtils.isEmpty(caminhoAudioTemporario)) {
            File arquivo = new File(caminhoAudioTemporario);
            if (arquivo.exists()) {
                arquivo.delete();
            }
            caminhoAudioTemporario = null;
        }
    }

    private boolean temAudioValido() {
        if (TextUtils.isEmpty(caminhoAudioAtual)) {
            return false;
        }
        File arquivo = new File(caminhoAudioAtual);
        return arquivo.exists() && arquivo.length() > 0;
    }

    private void atualizarExibicaoAudio() {
        boolean possuiAudio = temAudioValido();
        btnGravarAudio.setEnabled(!gravandoAudio && !reproduzindoAudio);
        btnPararAudio.setEnabled(gravandoAudio || reproduzindoAudio);
        btnOuvirAudio.setEnabled(!gravandoAudio && !reproduzindoAudio && possuiAudio);

        if (gravandoAudio) {
            txtStatusAudio.setText(R.string.status_gravando_audio);
        } else if (reproduzindoAudio) {
            txtStatusAudio.setText(R.string.status_reproduzindo_audio);
        } else if (possuiAudio) {
            File arquivo = new File(caminhoAudioAtual);
            txtStatusAudio.setText(getString(R.string.status_audio_salvo, arquivo.getName()));
        } else {
            txtStatusAudio.setText(R.string.status_sem_audio);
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
        if (gravandoAudio) {
            pararGravacaoAudio(false);
        }
        if (reproduzindoAudio) {
            pararReproducaoAudio();
        }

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
        registro.setLatitude(latitudeAtual);
        registro.setLongitude(longitudeAtual);
        registro.setCaminhoAudio(caminhoAudioAtual);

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
