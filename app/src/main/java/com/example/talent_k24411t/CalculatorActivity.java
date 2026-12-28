package com.example.talent_k24411t;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class CalculatorActivity extends AppCompatActivity {

    TextView txtFormula;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_calculator);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        addViews();
    }

    private void addViews() {
        //assign cell memory on RAM for txtFormula
        txtFormula = findViewById(R.id.txtFormula);
    }

    public void inputData(View view) {
        Button btnClicked = (Button) view;
        StringBuilder builder = new StringBuilder();
        //get existing data from Formula
        builder.append(txtFormula.getText());
        builder.append(btnClicked.getText());
        //re-assign formula
        txtFormula.setText(builder.toString());
    }

    public void clearData(View view) {
        txtFormula.setText("");
    }

    public void deleteLast(View view) {
        StringBuilder builder = new StringBuilder();
        //get existing data from Formula
        builder.append(txtFormula.getText());
        //remove the last character, e.g. 567 -> 56
        if (builder.length() > 0) {
            builder.deleteCharAt(builder.length() - 1);
        }
        //re-assign formula
        txtFormula.setText(builder.toString());
    }
}
