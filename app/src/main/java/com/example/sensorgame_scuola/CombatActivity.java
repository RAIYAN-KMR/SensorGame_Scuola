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

    // Elementi UI
    private ImageView enemyImage;
    private TextView turnIndicator;
    private ProgressBar enemyHealthBar, heroHealthBar;
    private TextView enemyHealthText, heroHealthText;
    private Button attackButton, superAttackButton;

    // Stato del combattimento
    private int enemyIndex;
    private int enemyHealth = 100;
    private int heroHealth = 100;
    private boolean isPlayerTurn = true; // TRUE = turno tuo, FALSE = turno nemico

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_combat);

        // 1. Prendi l'indice del nemico dalla mappa
        enemyIndex = getIntent().getIntExtra("ENEMY_INDEX", 0);

        // 2. Collega tutti gli elementi del layout
        enemyImage = findViewById(R.id.enemyImage);
        turnIndicator = findViewById(R.id.turnIndicator);
        enemyHealthBar = findViewById(R.id.enemyHealthBar);
        enemyHealthText = findViewById(R.id.enemyHealthText);
        heroHealthBar = findViewById(R.id.heroHealthBar);
        heroHealthText = findViewById(R.id.heroHealthText);
        attackButton = findViewById(R.id.attackButton);
        superAttackButton = findViewById(R.id.superAttackButton);

        // 3. Carica l'immagine corretta del nemico
        if (enemyIndex == 0) {
            enemyImage.setImageResource(R.drawable.reddemon);
        } else if (enemyIndex == 1) {
            enemyImage.setImageResource(R.drawable.slimedemon);
        } else if (enemyIndex == 2) {
            enemyImage.setImageResource(R.drawable.blackdemon);
        }

        // 4. Imposta il turno iniziale
        turnIndicator.setText("TUO TURNO");

        // 5. Imposta i listener dei bottoni
        attackButton.setOnClickListener(v -> {
            if (isPlayerTurn) {
                playerAttack(25); // Attacco normale: 25 danni
            }
        });

        superAttackButton.setOnClickListener(v -> {
            if (isPlayerTurn) {
                playerAttack(50); // Super attacco: 50 danni
            }
        });
    }

    // ATTACCO DEL GIOCATORE
    private void playerAttack(int damage) {
        // 1. Nemico prende danno
        enemyHealth -= damage;
        if (enemyHealth < 0) enemyHealth = 0;

        // 2. Aggiorna la barra della vita
        updateHealthBars();

        // 3. Controlla se il nemico è morto
        if (enemyHealth <= 0) {
            endBattle(true); // VITTORIA
            return;
        }

        // 4. Passa il turno al nemico
        isPlayerTurn = false;
        turnIndicator.setText("TURNO NEMICO");
        attackButton.setEnabled(false);
        superAttackButton.setEnabled(false);

        // 5. Dopo 1 secondo, il nemico attacca
        new Handler().postDelayed(this::enemyAttack, 1000);
    }

    // ATTACCO DEL NEMICO (automatico)
    private void enemyAttack() {
        // 1. Danno casuale tra 10-20
        int damage = 10 + (int)(Math.random() * 11);
        heroHealth -= damage;
        if (heroHealth < 0) heroHealth = 0;

        // 2. Aggiorna la barra della vita
        updateHealthBars();

        // 3. Controlla se l'eroe è morto
        if (heroHealth <= 0) {
            endBattle(false); // SCONFITTA
            return;
        }

        // 4. Ripassa il turno al giocatore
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

    // FINE BATTAGLIA
    private void endBattle(boolean playerWon) {
        attackButton.setEnabled(false);
        superAttackButton.setEnabled(false);

        if (playerWon) {
            turnIndicator.setText("VITTORIA!");

            // PREPARA IL RISULTATO DA MANDARE ALLA MAPPA
            Intent resultIntent = new Intent();
            resultIntent.putExtra("DEFEATED_ENEMY_INDEX", enemyIndex);

            // DICE ALLA MAPPA: "OK, HO VINTO, QUESTO NEMICO È MORTO"
            setResult(RESULT_OK, resultIntent);

        } else {
            turnIndicator.setText("SCONFITTA...");

            // DICE ALLA MAPPA: "CANCELLATO, IL NEMICO È SOPRAVVISSUTO"
            setResult(RESULT_CANCELED);
        }

        // Torna alla mappa dopo 2 secondi
        new Handler().postDelayed(() -> finish(), 2000);
    }
}