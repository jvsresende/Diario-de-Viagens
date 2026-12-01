package br.com.joao.diariodeviagens;

import android.app.DatePickerDialog;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import br.com.joao.diariodeviagens.DAO.RegistroDAO;
import br.com.joao.diariodeviagens.Model.RegistroModel;

public class RegistroActivity extends AppCompatActivity {

    public static final String EXTRA_REGISTRO = "extra_registro";

    private TextInputEditText edtTitulo;
    private TextInputEditText edtLocal;
    private TextInputEditText edtData;
    private TextInputEditText edtObservacoes;
    private RatingBar ratingAvaliacao;
    private Button btnSalvar;

    private RegistroDAO registroDAO;
    private RegistroModel registroEdicao;
    private final Calendar calendarioSelecionado = Calendar.getInstance();
    private final SimpleDateFormat formatoData = new SimpleDateFormat("dd/MM/yyyy", new Locale("pt", "BR"));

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

        edtData.setOnClickListener(v -> abrirSeletorData());
        btnSalvar.setOnClickListener(v -> salvarRegistro());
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
