package br.com.joao.diariodeviagens;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

// Tela inicial do aplicativo "Meu Diário de Viagens".
// Neste primeiro commit ela apenas carrega o layout base para validar o projeto.
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Associa esta Activity ao layout XML activity_main.xml
        setContentView(R.layout.activity_main);
    }
}
