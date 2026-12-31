package com.example.sevenwondersscore;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    ImageButton btn7Wonders, btn7WondersDuel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        SyncPrompt.bind(this);

        ConnectionStatus.bind(this);
        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        btn7Wonders = findViewById(R.id.btn7Wonders);
        btn7WondersDuel = findViewById(R.id.btn7WondersDuel);

        // Bottone 7 Wonders
        btn7Wonders.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, GameMenuActivity.class);
            intent.putExtra("gameType", "7wonders");
            startActivity(intent);
        });

        // Bottone 7 Wonders Duel
        btn7WondersDuel.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, GameMenuActivity.class);
            intent.putExtra("gameType", "7wondersduel");
            startActivity(intent);
        });
    }
}
