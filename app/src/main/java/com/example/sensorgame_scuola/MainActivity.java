package com.example.sensorgame_scuola;

import android.content.Intent;
import android.content.Context;
import android.content.DialogInterface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    // SENSORI
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private static final int REQUEST_CODE_COMBAT = 1;

    // DATI SENSORI
    private float[] lastAccelData = new float[3];
    private float[] lastMagnetData = new float[3];
    private boolean gotAccel = false;
    private boolean gotMagnet = false;

    // EROE
    private ImageView heroView;
    private TextView debugText;
    private float heroX = 0;
    private float heroY = 0;
    private float heroAngle = 0;
    private final float SPEED = 10f;

    // NEMICI
    private ImageView[] enemies;
    private boolean[] enemyAlive;
    private boolean[] enemyInCombatRadius; // raggio di un nemico
    private final int NUM_ENEMIES = 3;
    private final float COMBAT_RADIUS = 100f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // COLLEGAMENTO CON LAYOUT
        heroView = findViewById(R.id.heroView);
        debugText = findViewById(R.id.debugText);

        // IMPOSTA POSIZIONE INIZIALE
        heroView.post(() -> {
            heroX = heroView.getX();
            heroY = heroView.getY();
            debugText.setText("Debug:\nAngolo: 0°\nPos: (" + (int)heroX + "," + (int)heroY + ")");
        });

        // INIZIALIZZA I NEMICI
        enemies = new ImageView[NUM_ENEMIES];
        enemyAlive = new boolean[NUM_ENEMIES];
        enemyInCombatRadius = new boolean[NUM_ENEMIES];

        int[] enemyIds = {R.id.enemy1, R.id.enemy2, R.id.enemy3};
        for (int i = 0; i < NUM_ENEMIES; i++) {
            enemies[i] = findViewById(enemyIds[i]);
            enemyAlive[i] = true; // Tutti i nemici iniziano vivi
            enemyInCombatRadius[i] = false;
        }

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // AVVIA SENSORI
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
        if (magnetometer != null) {
            sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    // CHIAMATO OGNI VOLTA CHE UN SENSORE INVIA NUOVI DATI
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, lastAccelData, 0, event.values.length);
            gotAccel = true;
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, lastMagnetData, 0, event.values.length);
            gotMagnet = true;
        }

        // SOLO SE ABBIAMO DATI DA BOTH SENS
        if (gotAccel && gotMagnet) {
            updateHeroPositionAndRotation();
        }
    }

    // ROTAZIONE & MOVIMENTO
    private void updateHeroPositionAndRotation() {
        // ROTAZIONE
        float[] rotationMatrix = new float[9];
        if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccelData, lastMagnetData)) {
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);

            float azimuthRad = orientation[0];
            heroAngle = (float) Math.toDegrees(azimuthRad);

            // Converti in gradi 0-360
            if (heroAngle < 0) heroAngle += 360;

            heroView.setRotation(heroAngle);
        }

        // MOVIMENTO (INCLINAZIONE)
        float tiltForward = -lastAccelData[1];
        float deadZone = 1.0f;

        if (Math.abs(tiltForward) > deadZone) {
            // Calcola lo spostamento
            double angleRad = Math.toRadians(heroAngle);

            float moveX = (float) (Math.sin(angleRad) * tiltForward * SPEED);
            float moveY = (float) (-Math.cos(angleRad) * tiltForward * SPEED);

            heroX += moveX;
            heroY += moveY;

            // Mantieni l'eroe sullo schermo
            float maxX = findViewById(R.id.mapBackground).getWidth() - heroView.getWidth();
            float maxY = findViewById(R.id.mapBackground).getHeight() - heroView.getHeight();

            if (heroX < 0) heroX = 0;
            if (heroX > maxX) heroX = maxX;
            if (heroY < 0) heroY = 0;
            if (heroY > maxY) heroY = maxY;

            // posizione freccia
            heroView.setX(heroX);
            heroView.setY(heroY);
        }


        debugText.setText(String.format(
                "Debug:\nAngolo: %.0f°\nPos: (%.0f, %.0f)\nInclinazione: %.2f",
                heroAngle, heroX, heroY, tiltForward
        ));


        checkForCombat();
    }

    //  SE L'EROE È VICINO A UN NEMICO
    private void checkForCombat() {
        // Calcola il centro dell'eroe
        float heroCenterX = heroX + heroView.getWidth() / 2f;
        float heroCenterY = heroY + heroView.getHeight() / 2f;

        for (int i = 0; i < NUM_ENEMIES; i++) {
            if (!enemyAlive[i]) {
                continue; // Nemico già sconfitto
            }

            // Calcola il centro del nemico
            float enemyCenterX = enemies[i].getX() + enemies[i].getWidth() / 2f;
            float enemyCenterY = enemies[i].getY() + enemies[i].getHeight() / 2f;

            // Distanza tra i centri
            float distance = (float) Math.sqrt(
                    Math.pow(heroCenterX - enemyCenterX, 2) +
                            Math.pow(heroCenterY - enemyCenterY, 2)
            );

            // Se la distanza è minore del raggio di combattimento
            if (distance < COMBAT_RADIUS) {
                if (!enemyInCombatRadius[i]) {
                    //mostra popup
                    enemyInCombatRadius[i] = true;
                    showCombatDialog(i);
                }
                // Se sei già nel raggio  non fare niente
            } else {
                // Se esci dal raggio  resetta lo stato
                enemyInCombatRadius[i] = false;
            }
        }
    }

    // MOSTRA IL POPUP DI COMBATTIMENTO
    private void showCombatDialog(final int enemyIndex) {
        // Crea un AlertDialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚔️ Combattimento!");
        builder.setMessage("Vuoi combattere il nemico?");

        builder.setPositiveButton("Sì", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {

                Intent intent = new Intent(MainActivity.this, CombatActivity.class);


                intent.putExtra("ENEMY_INDEX", enemyIndex);


                intent.putExtra("HERO_X", heroX);
                intent.putExtra("HERO_Y", heroY);


                startActivityForResult(intent, REQUEST_CODE_COMBAT);


                enemyInCombatRadius[enemyIndex] = false; // Reset dello stato
            }
        });

        builder.setNegativeButton("No", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // Chiudi il dialog, il nemico rimane e puoi combatterlo di nuovo
                enemyInCombatRadius[enemyIndex] = false; // Reset per permettere nuovo popup
                dialog.dismiss();
            }
        });

        // Se il dialog viene chiuso per altri motivi, resetta comunque
        builder.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                enemyInCombatRadius[enemyIndex] = false; // Reset per sicurezza
            }
        });

        builder.show();
    }

    // METODO CHE GESTISCE IL RISULTATO DEL COMBATTIMENTO
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // Controlla se è il risultato del nostro combattimento
        if (requestCode == REQUEST_CODE_COMBAT) {
            if (resultCode == RESULT_OK && data != null) {
                // Prende l'indice del nemico sconfitto
                int defeatedEnemyIndex = data.getIntExtra("DEFEATED_ENEMY_INDEX", -1);

                if (defeatedEnemyIndex != -1 && defeatedEnemyIndex < NUM_ENEMIES) {
                    // 1. Lo segna come morto
                    enemyAlive[defeatedEnemyIndex] = false;

                    // 2. Lo fa sparire dalla mappa
                    enemies[defeatedEnemyIndex].setVisibility(android.view.View.INVISIBLE);

                    // 3. Resetta il raggio di combattimento
                    enemyInCombatRadius[defeatedEnemyIndex] = false;

                    // Debug: mostra che è stato rimosso
                    debugText.setText("Nemico " + (defeatedEnemyIndex + 1) + " eliminato!");
                }
            }
            // Se resultCode == RESULT_CANCELED, il nemico è sopravvissuto (sconfitta o ritirata)
            // Non fare nulla, il nemico rimane visibile
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Non ci serve per ora
    }
}