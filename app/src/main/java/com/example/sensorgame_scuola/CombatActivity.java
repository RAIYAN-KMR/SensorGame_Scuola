package com.example.sensorgame_scuola;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class CombatActivity extends AppCompatActivity {

    // elementi UI
    private ImageView enemyImage;
    private TextView turnIndicator;
    private ProgressBar enemyHealthBar, heroHealthBar;
    private TextView enemyHealthText, heroHealthText;
    private Button attackButton, superAttackButton;

    // stato del combattimento
    private int enemyIndex;
    private int enemyHealth = 100;
    private int heroHealth = 100;
    private boolean isPlayerTurn = true; // TRUE = turno tuo, FALSE = turno nemico

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_combat);

        //prendi l'indice del nemico dalla mappa
        enemyIndex = getIntent().getIntExtra("ENEMY_INDEX", 0);

        //cccollega tutti gli elementi del layout
        enemyImage = findViewById(R.id.enemyImage);
        turnIndicator = findViewById(R.id.turnIndicator);
        enemyHealthBar = findViewById(R.id.enemyHealthBar);
        enemyHealthText = findViewById(R.id.enemyHealthText);
        heroHealthBar = findViewById(R.id.heroHealthBar);
        heroHealthText = findViewById(R.id.heroHealthText);
        attackButton = findViewById(R.id.attackButton);
        superAttackButton = findViewById(R.id.superAttackButton);

        //carica l'immagine corretta del nemico
        if (enemyIndex == 0) {
            enemyImage.setImageResource(R.drawable.reddemon);
        } else if (enemyIndex == 1) {
            enemyImage.setImageResource(R.drawable.slimedemon);
        } else if (enemyIndex == 2) {
            enemyImage.setImageResource(R.drawable.blackdemon);
        }


        turnIndicator.setText("TUO TURNO");


        attackButton.setOnClickListener(v -> {
            if (isPlayerTurn) {
                playerAttack(25); //attacco normale: 25 danni
            }
        });

        superAttackButton.setOnClickListener(v -> {
            if (isPlayerTurn) {
                playerAttack(50); //super attacco: 50 danni
            }
        });
    }


    private void playerAttack(int damage) {

        enemyHealth -= damage;
        if (enemyHealth < 0) enemyHealth = 0;


        updateHealthBars();


        if (enemyHealth <= 0) {
            endBattle(true); // victory!!!!!! re:0 ref
            return;
        }


        isPlayerTurn = false;
        turnIndicator.setText("TURNO NEMICO");
        attackButton.setEnabled(false);
        superAttackButton.setEnabled(false);


        new Handler().postDelayed(this::enemyAttack, 1000);
    }

    // automatico nemico
    private void enemyAttack() {

        int damage = 10 + (int)(Math.random() * 11);
        heroHealth -= damage;
        if (heroHealth < 0) heroHealth = 0;


        updateHealthBars();


        if (heroHealth <= 0) {
            endBattle(false); // SCONFITTA quack quack quack
            return;
        }


        isPlayerTurn = true;
        turnIndicator.setText("TUO TURNO");
        attackButton.setEnabled(true);
        superAttackButton.setEnabled(true);
    }

    // AGGIORNA LE BARRE DELLA VITA
    private void updateHealthBars() {
        enemyHealthBar.setProgress(enemyHealth);
        enemyHealthText.setText("HP: " + enemyHealth + "/100");
        heroHealthBar.setProgress(heroHealth);
        heroHealthText.setText("HP: " + heroHealth + "/100");
    }

    // fin BATTAGLIA
    private void endBattle(boolean playerWon) {
        attackButton.setEnabled(false);
        superAttackButton.setEnabled(false);

        if (playerWon) {
            turnIndicator.setText("VITTORIA!");

            // RISULTATO DA MANDARE ALLA MAPPA
            Intent resultIntent = new Intent();
            resultIntent.putExtra("DEFEATED_ENEMY_INDEX", enemyIndex);

            //QUESTO NEMICO È MORTO true power fantasy
            setResult(RESULT_OK, resultIntent);

        } else {
            turnIndicator.setText("SCONFITTA...");

            //IL NEMICO È SOPRAVVISSUTO
            setResult(RESULT_CANCELED);
        }


        new Handler().postDelayed(() -> finish(), 2000);
    }
}