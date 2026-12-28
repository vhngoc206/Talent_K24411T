package com.example.talent_k24411t;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.transition.TransitionManager;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final double MIN_BMI_SCALE = 15.0;
    private static final double MAX_BMI_SCALE = 40.0;
    private static final double KG_TO_LB = 2.2046226218;
    private static final double CM_TO_IN = 0.3937007874;

    private LinearLayout contentContainer;
    private MaterialButtonToggleGroup toggleUnitGroup;
    private TextInputLayout tilWeight;
    private TextInputLayout tilHeight;
    private TextInputEditText etWeight;
    private TextInputEditText etHeight;
    private MaterialButton btnCalculate;
    private MaterialButton btnReset;

    private MaterialCardView cardResult;
    private TextView tvBmiValue;
    private MaterialCardView cardCategoryBadge;
    private TextView tvBmiCategory;
    private LinearProgressIndicator bmiProgressBar;
    private TextView tvHealthyRange;
    private TextView tvBmiAdvice;

    private boolean isMetric = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        bindViews();
        setupListeners();
    }

    private void bindViews() {
        contentContainer = findViewById(R.id.contentContainer);
        toggleUnitGroup = findViewById(R.id.toggleUnitGroup);
        tilWeight = findViewById(R.id.tilWeight);
        tilHeight = findViewById(R.id.tilHeight);
        etWeight = findViewById(R.id.etWeight);
        etHeight = findViewById(R.id.etHeight);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnReset = findViewById(R.id.btnReset);

        cardResult = findViewById(R.id.cardResult);
        tvBmiValue = findViewById(R.id.tvBmiValue);
        cardCategoryBadge = findViewById(R.id.cardCategoryBadge);
        tvBmiCategory = findViewById(R.id.tvBmiCategory);
        bmiProgressBar = findViewById(R.id.bmiProgressBar);
        tvHealthyRange = findViewById(R.id.tvHealthyRange);
        tvBmiAdvice = findViewById(R.id.tvBmiAdvice);
    }

    private void setupListeners() {
        toggleUnitGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            boolean newIsMetric = (checkedId == R.id.btnMetric);
            if (newIsMetric != isMetric) {
                convertInputs(newIsMetric);
                isMetric = newIsMetric;
                updateUnitSuffixes();
                if (cardResult.getVisibility() == View.VISIBLE) {
                    calculateAndDisplayBmi();
                }
            }
        });

        etWeight.addTextChangedListener(createErrorClearingWatcher(tilWeight));
        etHeight.addTextChangedListener(createErrorClearingWatcher(tilHeight));

        etHeight.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                calculateAndDisplayBmi();
                return true;
            }
            return false;
        });

        btnCalculate.setOnClickListener(v -> calculateAndDisplayBmi());
        btnReset.setOnClickListener(v -> resetAll());
    }

    private TextWatcher createErrorClearingWatcher(TextInputLayout layout) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (layout.getError() != null) {
                    layout.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
    }

    private void updateUnitSuffixes() {
        tilWeight.setSuffixText(getString(isMetric ? R.string.suffix_kg : R.string.suffix_lb));
        tilHeight.setSuffixText(getString(isMetric ? R.string.suffix_cm : R.string.suffix_in));
    }

    private void convertInputs(boolean toMetric) {
        Double weight = parsePositiveDouble(etWeight);
        if (weight != null) {
            double convertedWeight = toMetric ? (weight / KG_TO_LB) : (weight * KG_TO_LB);
            etWeight.setText(String.format(Locale.US, "%.1f", convertedWeight));
        }

        Double height = parsePositiveDouble(etHeight);
        if (height != null) {
            double convertedHeight = toMetric ? (height / CM_TO_IN) : (height * CM_TO_IN);
            etHeight.setText(String.format(Locale.US, "%.1f", convertedHeight));
        }
    }

    private void calculateAndDisplayBmi() {
        Double weight = validateInput(etWeight, tilWeight,
                R.string.error_empty_weight, R.string.error_invalid_weight);
        Double height = validateInput(etHeight, tilHeight,
                R.string.error_empty_height, R.string.error_invalid_height);

        if (weight == null || height == null) {
            return;
        }

        hideKeyboard();

        double bmi;
        double minHealthyWeight;
        double maxHealthyWeight;
        String unitLabel;

        if (isMetric) {
            double heightMeters = height / 100.0;
            bmi = weight / (heightMeters * heightMeters);
            minHealthyWeight = 18.5 * heightMeters * heightMeters;
            maxHealthyWeight = 24.9 * heightMeters * heightMeters;
            unitLabel = getString(R.string.suffix_kg);
        } else {
            bmi = (weight * 703.0) / (height * height);
            minHealthyWeight = (18.5 * height * height) / 703.0;
            maxHealthyWeight = (24.9 * height * height) / 703.0;
            unitLabel = getString(R.string.suffix_lb);
        }

        showResult(bmi, minHealthyWeight, maxHealthyWeight, unitLabel);
    }

    private void showResult(double bmi, double minHealthy, double maxHealthy, String unitLabel) {
        TransitionManager.beginDelayedTransition(contentContainer);
        cardResult.setVisibility(View.VISIBLE);

        tvBmiValue.setText(String.format(Locale.US, "%.1f", bmi));

        int categoryRes;
        int adviceRes;
        int colorRes;
        int bgColorRes;

        if (bmi < 18.5) {
            categoryRes = R.string.category_underweight;
            adviceRes = R.string.advice_underweight;
            colorRes = R.color.bmi_underweight;
            bgColorRes = R.color.bmi_underweight_bg;
        } else if (bmi < 25.0) {
            categoryRes = R.string.category_normal;
            adviceRes = R.string.advice_normal;
            colorRes = R.color.bmi_normal;
            bgColorRes = R.color.bmi_normal_bg;
        } else if (bmi < 30.0) {
            categoryRes = R.string.category_overweight;
            adviceRes = R.string.advice_overweight;
            colorRes = R.color.bmi_overweight;
            bgColorRes = R.color.bmi_overweight_bg;
        } else {
            categoryRes = R.string.category_obese;
            adviceRes = R.string.advice_obese;
            colorRes = R.color.bmi_obese;
            bgColorRes = R.color.bmi_obese_bg;
        }

        int accentColor = ContextCompat.getColor(this, colorRes);
        int badgeBgColor = ContextCompat.getColor(this, bgColorRes);

        tvBmiCategory.setText(categoryRes);
        tvBmiCategory.setTextColor(accentColor);
        cardCategoryBadge.setCardBackgroundColor(badgeBgColor);

        bmiProgressBar.setIndicatorColor(accentColor);
        int progress = (int) Math.round(
                ((bmi - MIN_BMI_SCALE) / (MAX_BMI_SCALE - MIN_BMI_SCALE)) * 100.0
        );
        progress = Math.max(2, Math.min(100, progress));
        bmiProgressBar.setProgressCompat(progress, true);

        String minFormatted = String.format(Locale.US, "%.1f", minHealthy);
        String maxFormatted = String.format(Locale.US, "%.1f", maxHealthy);
        tvHealthyRange.setText(
                getString(R.string.result_healthy_range_format, minFormatted, maxFormatted, unitLabel)
        );
        tvBmiAdvice.setText(adviceRes);
    }

    private void resetAll() {
        etWeight.setText("");
        etHeight.setText("");
        tilWeight.setError(null);
        tilHeight.setError(null);

        TransitionManager.beginDelayedTransition(contentContainer);
        cardResult.setVisibility(View.GONE);
        hideKeyboard();
    }

    private Double validateInput(TextInputEditText editText, TextInputLayout layout,
                                 int emptyErrorRes, int invalidErrorRes) {
        String text = editText.getText() != null ? editText.getText().toString().trim() : "";
        if (text.isEmpty()) {
            layout.setError(getString(emptyErrorRes));
            return null;
        }
        Double value = parsePositiveDouble(text);
        if (value == null) {
            layout.setError(getString(invalidErrorRes));
            return null;
        }
        return value;
    }

    private Double parsePositiveDouble(TextInputEditText editText) {
        if (editText.getText() == null) {
            return null;
        }
        return parsePositiveDouble(editText.getText().toString().trim());
    }

    private Double parsePositiveDouble(String value) {
        if (value.isEmpty()) {
            return null;
        }
        try {
            double parsed = Double.parseDouble(value);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void hideKeyboard() {
        View currentFocus = getCurrentFocus();
        if (currentFocus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
            }
            currentFocus.clearFocus();
        }
    }
}
