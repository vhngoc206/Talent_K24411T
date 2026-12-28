package com.example.talent_k24411t;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class AboutActivity extends AppCompatActivity {

    private MaterialCardView btnTopBack;
    private MaterialCardView cardProfileHero;
    private MaterialCardView cardBio;
    private MaterialCardView cardActivities;
    private MaterialCardView cardContact;
    private MaterialButton btnBack;
    private MaterialButton btnContact;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_about);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        bindViews();
        setupListeners();
        playStaggeredEntrance();
    }

    private void bindViews() {
        btnTopBack = findViewById(R.id.btnTopBack);
        cardProfileHero = findViewById(R.id.cardProfileHero);
        cardBio = findViewById(R.id.cardBio);
        cardActivities = findViewById(R.id.cardActivities);
        cardContact = findViewById(R.id.cardContact);
        btnBack = findViewById(R.id.btnBack);
        btnContact = findViewById(R.id.btnContact);
    }

    private void setupListeners() {
        View.OnClickListener closeListener = v -> finish();
        btnTopBack.setOnClickListener(closeListener);
        btnBack.setOnClickListener(closeListener);

        btnContact.setOnClickListener(v -> sendEmail());
    }

    private void playStaggeredEntrance() {
        View[] cards = {cardProfileHero, cardBio, cardActivities, cardContact};
        DecelerateInterpolator interpolator = new DecelerateInterpolator();

        for (int i = 0; i < cards.length; i++) {
            View card = cards[i];
            card.setAlpha(0f);
            card.setTranslationY(36f);
            card.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(i * 90L)
                    .setDuration(420L)
                    .setInterpolator(interpolator)
                    .start();
        }
    }

    private void sendEmail() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:" + getString(R.string.about_email)));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Hello from " + getString(R.string.app_name));
        try {
            startActivity(emailIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.about_no_email_app, Toast.LENGTH_SHORT).show();
        }
    }
}
