package com.example.talent_k24411t;

import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class AmountTaxActivity extends AppCompatActivity {

    // Đơn vị của mọi số tiền: triệu đồng/tháng

    // Biểu thuế lũy tiến 5 bậc (Luật Thuế TNCN 109/2025/QH15, áp dụng từ kỳ tính thuế 2026)
    static final double[] BRACKET_LIMITS = {10, 30, 60, 100, Double.MAX_VALUE};
    static final int[] BRACKET_RATES = {5, 10, 20, 30, 35};

    // Giảm trừ gia cảnh (Nghị quyết 110/2025/UBTVQH15)
    static final double PERSONAL_DEDUCTION = 15.5;
    static final double DEPENDENT_DEDUCTION = 6.2;

    // Bảo hiểm phần người lao động đóng: BHXH 8%, BHYT 1,5%, BHTN 1%
    static final double SOCIAL_RATE = 0.08;
    static final double HEALTH_RATE = 0.015;
    static final double UNEMPLOYMENT_RATE = 0.01;

    // Trần lương đóng BHXH, BHYT = 20 x 2,53 triệu (từ 01/07/2026)
    static final double SOCIAL_HEALTH_CAP = 20 * 2.53;
    // Trần lương đóng BHTN = 20 x lương tối thiểu vùng I, II, III, IV
    static final double[] REGION_MIN_WAGE = {5.31, 4.73, 4.14, 3.70};

    static final int MAX_DEPENDENTS = 20;
    static final double MAX_AMOUNT = 100000;

    EditText edtSalary;
    EditText edtInsuranceSalary;
    EditText edtOther;
    TextView txtNetSalary;
    TextView txtAmountTax;
    TextView txtDependents;
    MaterialSwitch swInsurance;
    MaterialButtonToggleGroup toggleRegion;
    View cardResult;
    View cardDetail;
    LinearLayout layoutDetail;
    Button btnReset;
    Button btnClose;

    int dependents = 0;
    // Cách tính gần nhất: 0 chưa tính, 1 Tax Simple, 2 Tax Full
    int lastTax = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_amount_tax);
        // Nền sáng nên icon hệ thống phải màu tối
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), findViewById(R.id.main));
        controller.setAppearanceLightStatusBars(true);
        controller.setAppearanceLightNavigationBars(true);
        addViews();
        addEvents();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    // Giữ dữ liệu khi xoay màn hình
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("dependents", dependents);
        outState.putInt("lastTax", lastTax);
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        dependents = savedInstanceState.getInt("dependents");
        txtDependents.setText(String.valueOf(dependents));
        int tax = savedInstanceState.getInt("lastTax");
        if (tax == 1) {
            doTaxSimple(null);
        } else if (tax == 2) {
            doTaxFull(null);
        }
    }

    private void addEvents() {
        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                processReset();
            }
        });

        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                processCloseActivity();
            }
        });

        // Tắt bảo hiểm thì ẩn các ô liên quan
        View layoutInsurance = findViewById(R.id.layoutInsurance);
        swInsurance.setOnCheckedChangeListener((button, isChecked) ->
                layoutInsurance.setVisibility(isChecked ? View.VISIBLE : View.GONE));
    }

    /** Đưa màn hình về như lúc mới mở. */
    private void processReset() {
        for (EditText editText : new EditText[]{edtSalary, edtInsuranceSalary, edtOther}) {
            editText.setText("");
            editText.setError(null);
        }
        dependents = 0;
        txtDependents.setText(String.valueOf(dependents));
        swInsurance.setChecked(true);
        toggleRegion.check(R.id.btnRegion1);

        lastTax = 0;
        txtNetSalary.setText(R.string.str_not_calculated);
        txtAmountTax.setText(R.string.str_not_calculated);
        layoutDetail.removeAllViews();
        cardDetail.setVisibility(View.GONE);
        edtSalary.requestFocus();
    }

    private void processCloseActivity() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage(getResources().getText(R.string.str_ask_for_close));
        builder.setPositiveButton(R.string.str_say_yes, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                finish();
            }
        });
        builder.setNegativeButton(R.string.str_say_no, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                dialogInterface.cancel();
            }
        });
        // Phải có tiêu đề thì icon mới hiện
        builder.setTitle(R.string.str_close);
        builder.setIcon(android.R.drawable.ic_dialog_alert);
        AlertDialog dialog = builder.create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    private void addViews() {
        edtSalary = findViewById(R.id.edtSalary);
        edtInsuranceSalary = findViewById(R.id.edtInsuranceSalary);
        edtOther = findViewById(R.id.edtOther);
        txtNetSalary = findViewById(R.id.txtNetSalary);
        txtAmountTax = findViewById(R.id.txtTaxAmount);
        txtDependents = findViewById(R.id.txtDependents);
        swInsurance = findViewById(R.id.swInsurance);
        toggleRegion = findViewById(R.id.toggleRegion);
        cardResult = findViewById(R.id.cardResult);
        cardDetail = findViewById(R.id.cardDetail);
        layoutDetail = findViewById(R.id.layoutDetail);
        btnReset = findViewById(R.id.btnReset);
        btnClose = findViewById(R.id.btnClose);
    }

    public void decreaseDependents(View view) {
        if (dependents > 0) {
            dependents--;
        }
        txtDependents.setText(String.valueOf(dependents));
    }

    public void increaseDependents(View view) {
        if (dependents < MAX_DEPENDENTS) {
            dependents++;
        }
        txtDependents.setText(String.valueOf(dependents));
    }

    /** Tax Simple: tính thuế thẳng trên lương, không trừ bảo hiểm và gia cảnh. */
    public void doTaxSimple(View view) {
        double salary = readAmount(edtSalary, true);
        if (salary < 0) {
            return;
        }
        double tax = getAmountTax(salary);
        lastTax = 1;

        layoutDetail.removeAllViews();
        showBrackets(salary, tax);
        showResult(salary - tax, tax);
    }

    /** Tax Full: trừ bảo hiểm, giảm trừ gia cảnh và giảm trừ khác rồi mới tính thuế. */
    public void doTaxFull(View view) {
        double salary = readAmount(edtSalary, true);
        double other = readAmount(edtOther, false);
        if (salary < 0 || other < 0) {
            return;
        }

        double social = 0;
        double health = 0;
        double unemployment = 0;
        if (swInsurance.isChecked()) {
            double insuranceSalary = readAmount(edtInsuranceSalary, false);
            if (insuranceSalary < 0) {
                return;
            }
            if (edtInsuranceSalary.getText().toString().trim().isEmpty()) {
                insuranceSalary = salary;
            }
            social = getSocial(insuranceSalary);
            health = getHealth(insuranceSalary);
            unemployment = getUnemployment(insuranceSalary, getSelectedRegion());
        }
        double insurance = social + health + unemployment;
        double dependentDeduction = dependents * DEPENDENT_DEDUCTION;
        double taxable = getTaxableIncome(salary, insurance, dependents, other);
        double tax = getAmountTax(taxable);
        lastTax = 2;

        layoutDetail.removeAllViews();
        if (swInsurance.isChecked()) {
            addRow(getString(R.string.str_row_social), minus(social), false);
            addRow(getString(R.string.str_row_health), minus(health), false);
            addRow(getString(R.string.str_row_unemployment), minus(unemployment), false);
        }
        addRow(getString(R.string.str_row_personal), minus(PERSONAL_DEDUCTION), false);
        if (dependents > 0) {
            addRow(getString(R.string.str_row_dependents, dependents), minus(dependentDeduction), false);
        }
        if (other > 0) {
            addRow(getString(R.string.str_row_other), minus(other), false);
        }
        showBrackets(taxable, tax);
        // Giảm trừ gia cảnh chỉ để tính thuế, không bị trừ khỏi tiền thực nhận
        showResult(salary - insurance - tax, tax);
    }

    // ---------- Công thức ----------

    static double getSocial(double insuranceSalary) {
        return Math.min(insuranceSalary, SOCIAL_HEALTH_CAP) * SOCIAL_RATE;
    }

    static double getHealth(double insuranceSalary) {
        return Math.min(insuranceSalary, SOCIAL_HEALTH_CAP) * HEALTH_RATE;
    }

    static double getUnemployment(double insuranceSalary, int region) {
        return Math.min(insuranceSalary, 20 * REGION_MIN_WAGE[region]) * UNEMPLOYMENT_RATE;
    }

    static double getTaxableIncome(double salary, double insurance, int dependents, double other) {
        double taxable = salary - insurance - PERSONAL_DEDUCTION
                - dependents * DEPENDENT_DEDUCTION - other;
        return Math.max(taxable, 0);
    }

    /** Tiền thuế của riêng một bậc (index từ 0). */
    static double getBracketTax(double taxable, int index) {
        double from = index == 0 ? 0 : BRACKET_LIMITS[index - 1];
        double part = Math.min(taxable, BRACKET_LIMITS[index]) - from;
        return Math.max(part, 0) * BRACKET_RATES[index] / 100;
    }

    /** Tổng thuế = cộng tiền thuế của từng bậc. */
    static double getAmountTax(double taxable) {
        double tax = 0;
        for (int i = 0; i < BRACKET_RATES.length; i++) {
            tax += getBracketTax(taxable, i);
        }
        return tax;
    }

    // ---------- Đọc dữ liệu và hiển thị ----------

    /** Đọc số từ ô nhập. Trả về -1 nếu sai; ô không bắt buộc mà để trống thì là 0. */
    private double readAmount(EditText editText, boolean required) {
        String text = editText.getText().toString().trim().replace(',', '.');
        editText.setError(null);
        if (text.isEmpty() && !required) {
            return 0;
        }
        try {
            double value = Double.parseDouble(text);
            if (value > MAX_AMOUNT) {
                showError(editText, R.string.str_error_unit);
                return -1;
            }
            return value;
        } catch (NumberFormatException e) {
            showError(editText, R.string.str_error_number);
            return -1;
        }
    }

    private void showError(EditText editText, int message) {
        editText.setError(getString(message));
        editText.requestFocus();
    }

    private int getSelectedRegion() {
        int id = toggleRegion.getCheckedButtonId();
        if (id == R.id.btnRegion2) return 1;
        if (id == R.id.btnRegion3) return 2;
        if (id == R.id.btnRegion4) return 3;
        return 0;
    }

    private void showBrackets(double taxable, double tax) {
        addRow(getString(R.string.str_row_taxable), format(taxable), true);
        for (int i = 0; i < BRACKET_RATES.length; i++) {
            double bracketTax = getBracketTax(taxable, i);
            if (bracketTax > 0) {
                addRow(getString(R.string.str_row_bracket, i + 1, BRACKET_RATES[i]),
                        format(bracketTax), false);
            }
        }
        addRow(getString(R.string.str_row_total_tax), format(tax), true);
    }

    private void showResult(double netSalary, double tax) {
        txtNetSalary.setText(getString(R.string.str_amount_million, format(netSalary)));
        txtAmountTax.setText(getString(R.string.str_amount_million, format(tax)));
        cardDetail.setVisibility(View.VISIBLE);

        // Ẩn bàn phím rồi cuộn tới kết quả
        WindowCompat.getInsetsController(getWindow(), edtSalary).hide(WindowInsetsCompat.Type.ime());
        ScrollView main = findViewById(R.id.main);
        main.postDelayed(() -> main.smoothScrollTo(0, cardResult.getTop() - 24), 200);
    }

    /** Thêm một dòng "nhãn ....... số tiền" vào phần chi tiết. */
    private void addRow(String label, String value, boolean bold) {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, 12, 0, 12);

        TextView txtLabel = new TextView(this);
        txtLabel.setText(label);
        TextView txtValue = new TextView(this);
        txtValue.setText(value);

        int color = ContextCompat.getColor(this,
                bold ? R.color.bmi_text_primary : R.color.bmi_text_secondary);
        for (TextView textView : new TextView[]{txtLabel, txtValue}) {
            textView.setTextSize(15);
            textView.setTextColor(color);
            textView.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        }

        row.addView(txtLabel, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(txtValue);
        layoutDetail.addView(row);
    }

    private String minus(double value) {
        return getString(R.string.str_amount_minus, format(value));
    }

    /** Lấy tối đa 3 số lẻ, tức chính xác đến nghìn đồng. */
    private String format(double value) {
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        return new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(locale)).format(value);
    }
}
