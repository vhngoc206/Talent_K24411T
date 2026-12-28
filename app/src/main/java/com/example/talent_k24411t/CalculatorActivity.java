package com.example.talent_k24411t;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Locale;

public class CalculatorActivity extends AppCompatActivity {

    static final int MAX_LENGTH = 15;
    static final double MAX_RESULT = 1e15;

    TextView txtHistory;
    TextView txtFormula;
    TextView txtMC;
    TextView txtMR;
    TextView txtM;

    //symbols come from strings.xml, same as the text on the buttons
    char plus;
    char minus;
    char multiply;
    char divide;
    char comma;

    double memory = 0;
    boolean hasMemory = false;
    //true when the last number was calculated, so typing a digit replaces it
    boolean isCalculated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_calculator);
        //dark icons on the light background
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), findViewById(R.id.main));
        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        addViews();
        if (savedInstanceState != null) {
            txtHistory.setText(savedInstanceState.getString("history"));
            txtFormula.setText(savedInstanceState.getString("formula"));
            memory = savedInstanceState.getDouble("memory");
            hasMemory = savedInstanceState.getBoolean("hasMemory");
            isCalculated = savedInstanceState.getBoolean("isCalculated");
        }
        updateMemoryButtons();
    }

    //keep data when rotating the screen
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("history", txtHistory.getText().toString());
        outState.putString("formula", txtFormula.getText().toString());
        outState.putDouble("memory", memory);
        outState.putBoolean("hasMemory", hasMemory);
        outState.putBoolean("isCalculated", isCalculated);
    }

    private void addViews() {
        //assign cell memory on RAM for the views
        txtHistory = findViewById(R.id.txtHistory);
        txtFormula = findViewById(R.id.txtFormula);
        txtMC = findViewById(R.id.txtMC);
        txtMR = findViewById(R.id.txtMR);
        txtM = findViewById(R.id.txtM);

        plus = getString(R.string.str_calc_plus).charAt(0);
        minus = getString(R.string.str_calc_minus).charAt(0);
        multiply = getString(R.string.str_calc_multiply).charAt(0);
        divide = getString(R.string.str_calc_divide).charAt(0);
        comma = getString(R.string.str_calc_comma).charAt(0);
    }

    // ---------- Input ----------

    public void inputData(View view) {
        Button btnClicked = (Button) view;
        StringBuilder builder = new StringBuilder();
        //get existing data from Formula
        builder.append(txtFormula.getText());
        int start = getLastNumberStart(builder.toString());
        String number = builder.substring(start);
        if (isCalculated) {
            builder.delete(start, builder.length());
        } else if (number.length() >= MAX_LENGTH) {
            return;
        } else if (number.equals("0") || number.equals(minus + "0")) {
            //no leading zero, e.g. 05 -> 5
            builder.deleteCharAt(builder.length() - 1);
        }
        builder.append(btnClicked.getText());
        //re-assign formula
        txtFormula.setText(builder.toString());
        isCalculated = false;
    }

    public void inputOperator(View view) {
        Button btnClicked = (Button) view;
        String operator = btnClicked.getText().toString();
        StringBuilder builder = new StringBuilder();
        //replace the old operator, e.g. 5+ -> 5x
        builder.append(removeLastOperator(txtFormula.getText().toString()));
        //only the minus sign can stand first, e.g. -5
        if (builder.length() == 0 && operator.charAt(0) != minus) {
            return;
        }
        builder.append(operator);
        txtFormula.setText(builder.toString());
        isCalculated = false;
    }

    public void inputComma(View view) {
        StringBuilder builder = new StringBuilder();
        builder.append(txtFormula.getText());
        int start = getLastNumberStart(builder.toString());
        if (isCalculated) {
            builder.delete(start, builder.length());
        }
        //one number has only one comma
        if (builder.indexOf(String.valueOf(comma), start) >= 0) {
            return;
        }
        if (!hasLastNumber(builder.toString())) {
            builder.append("0");
        }
        builder.append(comma);
        txtFormula.setText(builder.toString());
        isCalculated = false;
    }

    // ---------- Delete ----------

    public void clearData(View view) {
        txtFormula.setText("");
        txtHistory.setText("");
        isCalculated = false;
    }

    //CE: only remove the last number, e.g. 12+34 -> 12+
    public void clearEntry(View view) {
        String formula = txtFormula.getText().toString();
        txtFormula.setText(formula.substring(0, getLastNumberStart(formula)));
        isCalculated = false;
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
        isCalculated = false;
    }

    // ---------- Functions on the last number ----------

    public void changeSign(View view) {
        StringBuilder builder = new StringBuilder();
        builder.append(txtFormula.getText());
        if (!hasLastNumber(builder.toString())) {
            return;
        }
        int start = getLastNumberStart(builder.toString());
        if (builder.charAt(start) == minus) {
            builder.deleteCharAt(start);
        } else {
            builder.insert(start, minus);
        }
        txtFormula.setText(builder.toString());
    }

    public void doInverse(View view) {
        String formula = txtFormula.getText().toString();
        if (hasLastNumber(formula)) {
            replaceLastNumber(1 / getLastNumber(formula));
        }
    }

    public void doSquare(View view) {
        String formula = txtFormula.getText().toString();
        if (hasLastNumber(formula)) {
            double number = getLastNumber(formula);
            replaceLastNumber(number * number);
        }
    }

    public void doSquareRoot(View view) {
        String formula = txtFormula.getText().toString();
        if (!hasLastNumber(formula)) {
            return;
        }
        double number = getLastNumber(formula);
        if (number < 0) {
            showMessage(getString(R.string.str_calc_error_sqrt));
            return;
        }
        replaceLastNumber(Math.sqrt(number));
    }

    //200+10% -> 200+20, 200x10% -> 200x0.1
    public void doPercent(View view) {
        String formula = txtFormula.getText().toString();
        if (!hasLastNumber(formula)) {
            return;
        }
        double number = getLastNumber(formula) / 100;
        int start = getLastNumberStart(formula);
        if (start > 0) {
            char operator = formula.charAt(start - 1);
            if (operator == plus || operator == minus) {
                number = number * calculate(formula.substring(0, start - 1));
            }
        }
        replaceLastNumber(number);
    }

    // ---------- Result ----------

    public void doEquals(View view) {
        String formula = removeLastOperator(txtFormula.getText().toString());
        if (formula.isEmpty()) {
            return;
        }
        double result = calculate(formula);
        if (isValid(result)) {
            txtHistory.setText(getString(R.string.str_calc_history, formula));
            txtFormula.setText(format(result));
            isCalculated = true;
        }
    }

    private double calculate(String formula) {
        ArrayList<Double> numbers = new ArrayList<>();
        ArrayList<Character> operators = new ArrayList<>();
        //split 5+3x2 into numbers (5, 3, 2) and operators (+, x)
        int start = 0;
        for (int i = 1; i < formula.length(); i++) {
            //minus after another operator is a sign, e.g. 5x-3
            if (isOperator(formula.charAt(i)) && !isOperator(formula.charAt(i - 1))) {
                numbers.add(toNumber(formula.substring(start, i)));
                operators.add(formula.charAt(i));
                start = i + 1;
            }
        }
        numbers.add(toNumber(formula.substring(start)));

        //multiply and divide first
        int i = 0;
        while (i < operators.size()) {
            char operator = operators.get(i);
            if (operator == multiply || operator == divide) {
                double left = numbers.get(i);
                double right = numbers.remove(i + 1);
                numbers.set(i, operator == multiply ? left * right : left / right);
                operators.remove(i);
            } else {
                i++;
            }
        }

        //then plus and minus
        double result = numbers.get(0);
        for (i = 0; i < operators.size(); i++) {
            if (operators.get(i) == plus) {
                result += numbers.get(i + 1);
            } else {
                result -= numbers.get(i + 1);
            }
        }
        return result;
    }

    // ---------- Memory ----------

    public void clearMemory(View view) {
        memory = 0;
        hasMemory = false;
        updateMemoryButtons();
    }

    public void recallMemory(View view) {
        replaceLastNumber(memory);
    }

    public void addMemory(View view) {
        saveMemory(memory + getCurrentValue());
    }

    public void subtractMemory(View view) {
        saveMemory(memory - getCurrentValue());
    }

    public void storeMemory(View view) {
        saveMemory(getCurrentValue());
    }

    public void showMemory(View view) {
        showMessage(getString(R.string.str_calc_memory, format(memory)));
    }

    private void saveMemory(double value) {
        if (isValid(value)) {
            memory = value;
            hasMemory = true;
            updateMemoryButtons();
        }
    }

    private double getCurrentValue() {
        String formula = removeLastOperator(txtFormula.getText().toString());
        return formula.isEmpty() ? 0 : calculate(formula);
    }

    //MC, MR, M only work when there is something in memory
    private void updateMemoryButtons() {
        for (TextView textView : new TextView[]{txtMC, txtMR, txtM}) {
            textView.setEnabled(hasMemory);
            textView.setAlpha(hasMemory ? 1f : 0.4f);
        }
    }

    // ---------- Helpers ----------

    private boolean isOperator(char c) {
        return c == plus || c == minus || c == multiply || c == divide;
    }

    private String removeLastOperator(String formula) {
        while (!formula.isEmpty() && isOperator(formula.charAt(formula.length() - 1))) {
            formula = formula.substring(0, formula.length() - 1);
        }
        return formula;
    }

    //position of the last number in formula, including its minus sign
    private int getLastNumberStart(String formula) {
        int start = formula.length();
        while (start > 0 && !isOperator(formula.charAt(start - 1))) {
            start--;
        }
        if (start > 0 && formula.charAt(start - 1) == minus
                && (start == 1 || isOperator(formula.charAt(start - 2)))) {
            start--;
        }
        return start;
    }

    private boolean hasLastNumber(String formula) {
        return !formula.isEmpty() && !isOperator(formula.charAt(formula.length() - 1));
    }

    private double getLastNumber(String formula) {
        return toNumber(formula.substring(getLastNumberStart(formula)));
    }

    private void replaceLastNumber(double value) {
        if (isValid(value)) {
            StringBuilder builder = new StringBuilder();
            builder.append(txtFormula.getText());
            builder.delete(getLastNumberStart(builder.toString()), builder.length());
            builder.append(format(value));
            txtFormula.setText(builder.toString());
            isCalculated = true;
        }
    }

    private boolean isValid(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            showMessage(getString(R.string.str_calc_error_divide));
            return false;
        }
        if (Math.abs(value) >= MAX_RESULT) {
            showMessage(getString(R.string.str_calc_error_big));
            return false;
        }
        return true;
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private double toNumber(String text) {
        return Double.parseDouble(text.replace(minus, '-').replace(comma, '.'));
    }

    private String format(double value) {
        DecimalFormat decimalFormat = new DecimalFormat("0.##########",
                DecimalFormatSymbols.getInstance(Locale.US));
        String text = decimalFormat.format(value);
        if (text.equals("-0")) {
            text = "0";
        }
        return text.replace('-', minus).replace('.', comma);
    }
}
