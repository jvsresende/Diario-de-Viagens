package br.com.joao.diariodeviagens;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import br.com.joao.diariodeviagens.DAO.RegistroDAO;
import br.com.joao.diariodeviagens.Model.RegistroModel;

public class MainActivity extends AppCompatActivity {

    private ListView listViewRegistros;
    private TextView txtListaVazia;
    private Button btnNovoRegistro;
    private Button btnAbrirMapa;

    private RegistroDAO registroDAO;
    private RegistroAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        registroDAO = new RegistroDAO(this);

        listViewRegistros = findViewById(R.id.listViewRegistros);
        txtListaVazia = findViewById(R.id.txtListaVazia);
        btnNovoRegistro = findViewById(R.id.btnNovoRegistro);
        btnAbrirMapa = findViewById(R.id.btnAbrirMapa);

        // Exibe automaticamente a mensagem de lista vazia quando o adapter não tiver itens.
        listViewRegistros.setEmptyView(txtListaVazia);

        adapter = new RegistroAdapter(this, new ArrayList<>());
        listViewRegistros.setAdapter(adapter);

        btnNovoRegistro.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegistroActivity.class);
            startActivity(intent);
        });

        btnAbrirMapa.setOnClickListener(v ->
                Toast.makeText(this, R.string.aviso_mapa_em_breve, Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recarrega do SQLite sempre que a tela volta ao foco para refletir cadastros e edições.
        carregarRegistros();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        registroDAO.close();
    }

    private void carregarRegistros() {
        List<RegistroModel> registros = registroDAO.listarTodos();
        adapter.atualizarLista(registros);
    }
}
