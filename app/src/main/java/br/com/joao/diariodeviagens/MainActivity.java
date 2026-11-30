package br.com.joao.diariodeviagens;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Associa esta Activity ao layout XML activity_main.xml
        setContentView(R.layout.activity_main);
    }
}
