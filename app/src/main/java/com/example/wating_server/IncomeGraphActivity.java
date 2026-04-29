package com.example.wating_server;

import android.app.ProgressDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.IAxisValueFormatter;
import com.github.mikephil.charting.formatter.IValueFormatter;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.github.mikephil.charting.utils.ViewPortHandler;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;

public class IncomeGraphActivity extends AppCompatActivity {
    private BarChart barChart;
    private HorizontalScrollView monthButtonsScroll;
    private LinearLayout monthButtonsContainer;
    private Button btnYearCompare, btnMonthCompare;
    private ArrayList<Button> monthButtons = new ArrayList<>();
    private int selectedMonth = -1;

    private static final int[] GRAPH_COLORS = {
            Color.rgb(64, 89, 128),
            Color.rgb(149, 165, 124),
            Color.rgb(217, 184, 162),
            Color.rgb(191, 134, 134),
            Color.rgb(179, 48, 80)
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_income_graph);

        initializeViews();
        setupButtons();
        setupChart();

        // 기본적으로 연도별 비교 표시
        loadYearlyComparison();
    }

    private void initializeViews() {
        barChart = findViewById(R.id.barChart);
        monthButtonsScroll = findViewById(R.id.monthButtonsScroll);
        monthButtonsContainer = findViewById(R.id.monthButtonsContainer);
        btnYearCompare = findViewById(R.id.btnYearCompare);
        btnMonthCompare = findViewById(R.id.btnMonthCompare);

        findViewById(R.id.btnClose).setOnClickListener(v -> finish());
    }

    private void setupButtons() {
        btnYearCompare.setOnClickListener(v -> {
            monthButtonsScroll.setVisibility(View.GONE);
            loadYearlyComparison();
        });

        btnMonthCompare.setOnClickListener(v -> {
            monthButtonsScroll.setVisibility(View.VISIBLE);
            setupMonthButtons();
        });
    }

    private void setupMonthButtons() {
        monthButtonsContainer.removeAllViews();
        monthButtons.clear();

        for (int month = 4; month <= 10; month++) {
            Button monthButton = new Button(this);
            monthButton.setText(month + "월");
            monthButton.setTextSize(16);
            monthButton.setBackground(ContextCompat.getDrawable(this, R.drawable.btn_month_selector));
            monthButton.setTextColor(Color.parseColor("#4057A0"));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(16, 0, 16, 0);
            monthButton.setLayoutParams(params);

            final int finalMonth = month;
            monthButton.setOnClickListener(v -> {
                updateMonthButtonSelection(monthButtons.indexOf(monthButton));
                loadMonthlyComparison(finalMonth);
            });

            monthButtons.add(monthButton);
            monthButtonsContainer.addView(monthButton);
        }
    }

    private void updateMonthButtonSelection(int selectedIndex) {
        for (int i = 0; i < monthButtons.size(); i++) {
            Button button = monthButtons.get(i);
            button.setSelected(i == selectedIndex);
            button.setTextColor(i == selectedIndex ? Color.WHITE : Color.parseColor("#4057A0"));
        }
    }

    private void setupChart() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setDrawBarShadow(false);
        barChart.setHighlightFullBarEnabled(false);
        barChart.setExtraOffsets(10f, 10f, 10f, 20f);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextSize(14f);
        xAxis.setTextColor(Color.BLACK);

        YAxis leftAxis = barChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setSpaceTop(35f);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextSize(14f);
        leftAxis.setTextColor(Color.BLACK);
        leftAxis.setValueFormatter(new IAxisValueFormatter() {
            @Override
            public String getFormattedValue(float value, AxisBase axis) {
                return String.format("%,d만", (int)value / 10000);
            }
        });

        YAxis rightAxis = barChart.getAxisRight();
        rightAxis.setEnabled(false);

        Legend legend = barChart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setDrawInside(true);
        legend.setTextSize(14f);
        legend.setXOffset(10f);
        legend.setYOffset(10f);

        barChart.setHighlightPerTapEnabled(true);
        barChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                float value = e.getY();
                Toast.makeText(IncomeGraphActivity.this,
                        String.format("%,d원", (int)value),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected() {}
        });
    }

    private void loadYearlyComparison() {
        ProgressDialog progressDialog = showLoading();
        DatabaseReference incomeRef = FirebaseDatabase.getInstance().getReference()
                .child("3_Manage")
                .child("2_dailyincome");

        incomeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ArrayList<BarEntry> entries = new ArrayList<>();
                ArrayList<String> years = new ArrayList<>();

                int index = 0;
                for (DataSnapshot yearSnapshot : snapshot.getChildren()) {
                    String year = yearSnapshot.getKey();
                    int yearTotal = calculateYearTotal(yearSnapshot);

                    if (yearTotal > 0) {
                        entries.add(new BarEntry(index, yearTotal));
                        years.add(year);
                        index++;
                    }
                }

                updateChart(entries, years, "연도별 매출 비교");
                progressDialog.dismiss();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressDialog.dismiss();
                Toast.makeText(IncomeGraphActivity.this, "데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMonthlyComparison(int month) {
        ProgressDialog progressDialog = showLoading();
        DatabaseReference incomeRef = FirebaseDatabase.getInstance().getReference()
                .child("3_Manage")
                .child("2_dailyincome");

        incomeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ArrayList<BarEntry> entries = new ArrayList<>();
                ArrayList<String> years = new ArrayList<>();

                int index = 0;
                for (DataSnapshot yearSnapshot : snapshot.getChildren()) {
                    String year = yearSnapshot.getKey();
                    int monthTotal = calculateMonthTotal(yearSnapshot.child(String.valueOf(month)));

                    if (monthTotal > 0) {
                        entries.add(new BarEntry(index, monthTotal));
                        years.add(year);
                        index++;
                    }
                }

                updateChart(entries, years, month + "월 연도별 매출 비교");
                progressDialog.dismiss();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressDialog.dismiss();
                Toast.makeText(IncomeGraphActivity.this, "데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateChart(ArrayList<BarEntry> entries, ArrayList<String> labels, String label) {
        BarDataSet dataSet = new BarDataSet(entries, label);
        dataSet.setColors(GRAPH_COLORS);
        dataSet.setValueTextSize(14f);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueFormatter(new IValueFormatter() {
            @Override
            public String getFormattedValue(float value, Entry entry, int dataSetIndex, ViewPortHandler viewPortHandler) {
                return String.format("%,d만", (int)value / 10000);
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.7f);
        barChart.setData(barData);

        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.animateY(1000);

        float maxY = 0f;
        for (BarEntry entry : entries) {
            maxY = Math.max(maxY, entry.getY());
        }
        barChart.getAxisLeft().setAxisMaximum(maxY * 1.2f);

        barChart.invalidate();
    }

    private int calculateYearTotal(DataSnapshot yearSnapshot) {
        int total = 0;
        for (int month = 4; month <= 10; month++) {
            DataSnapshot monthSnapshot = yearSnapshot.child(String.valueOf(month));
            total += calculateMonthTotal(monthSnapshot);
        }
        return total;
    }

    private int calculateMonthTotal(DataSnapshot monthSnapshot) {
        int total = 0;
        for (DataSnapshot daySnapshot : monthSnapshot.getChildren()) {
            // 각 메뉴의 가격을 곱해서 합산
            int millTotal = getMenuTotal(daySnapshot, "mill", 9000);
            int bibimTotal = getMenuTotal(daySnapshot, "bibim", 9000);
            int mandooTotal = getMenuTotal(daySnapshot, "mandoo", 6000);
            int sariTotal = getMenuTotal(daySnapshot, "sari", 3500);
            int sojooTotal = getMenuTotal(daySnapshot, "sojoo", 4000);
            int beerTotal = getMenuTotal(daySnapshot, "beer", 4000);
            int sodaTotal = getMenuTotal(daySnapshot, "soda", 3000);

            total += millTotal + bibimTotal + mandooTotal + sariTotal + sojooTotal + beerTotal + sodaTotal;
        }
        return total;
    }

    private int getMenuTotal(DataSnapshot daySnapshot, String menuKey, int price) {
        Integer count = daySnapshot.child(menuKey).getValue(Integer.class);
        return count != null ? count * price : 0;
    }

    private ProgressDialog showLoading() {
        ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("데이터를 불러오는 중...");
        progressDialog.setCancelable(false);
        progressDialog.show();
        return progressDialog;
    }
}
