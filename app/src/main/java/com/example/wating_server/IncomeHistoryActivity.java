package com.example.wating_server;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IncomeHistoryActivity extends AppCompatActivity {
    private Spinner spinnerYear, spinnerMonth;
    private RecyclerView recyclerViewIncome;
    private TextView tvTotalIncome;
    private Button btnShowGraph, btnClose;
    private IncomeAdapter adapter;
    private boolean isMonthView = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_income_history);

        initializeViews();
        setupSpinners();
        setupRecyclerView();
        setupButtons();
    }

    private void initializeViews() {
        spinnerYear = findViewById(R.id.spinnerYear);
        spinnerMonth = findViewById(R.id.spinnerMonth);
        recyclerViewIncome = findViewById(R.id.recyclerViewIncome);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        btnShowGraph = findViewById(R.id.btnShowGraph);
        btnClose = findViewById(R.id.btnClose);
    }

    private void setupSpinners() {
        // 연도 스피너 설정
        DatabaseReference yearRef = FirebaseDatabase.getInstance().getReference()
                .child("3_Manage")
                .child("2_dailyincome");

        yearRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> years = new ArrayList<>();
                for (DataSnapshot yearSnapshot : snapshot.getChildren()) {
                    years.add(yearSnapshot.getKey());
                }
                Collections.sort(years, Collections.reverseOrder());

                ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(
                        IncomeHistoryActivity.this,
                        R.layout.spinner_item,
                        years
                );
                yearAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
                spinnerYear.setAdapter(yearAdapter);

                // 현재 연도 선택
                String currentYear = String.valueOf(Calendar.getInstance().get(Calendar.YEAR));
                int yearPosition = years.indexOf(currentYear);
                if (yearPosition != -1) {
                    spinnerYear.setSelection(yearPosition);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(IncomeHistoryActivity.this, "연도 데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });

        // 월 스피너 설정
        List<String> months = new ArrayList<>();
        months.add("전체");
        for (int i = 4; i <= 10; i++) {
            months.add(String.valueOf(i));
        }

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_item,
                months
        );
        monthAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        // 현재 월이 4~10월 사이면 해당 월 선택, 아니면 "전체" 선택
        int currentMonth = Calendar.getInstance().get(Calendar.MONTH) + 1;
        if (currentMonth >= 4 && currentMonth <= 10) {
            spinnerMonth.setSelection(months.indexOf(String.valueOf(currentMonth)));
        } else {
            spinnerMonth.setSelection(0);
        }

        // 스피너 선택 리스너
        spinnerYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadIncomeData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadIncomeData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupRecyclerView() {
        adapter = new IncomeAdapter(item -> showDetailDialog(item), isMonthView);
        recyclerViewIncome.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewIncome.setAdapter(adapter);
    }

    private void setupButtons() {
        btnShowGraph.setOnClickListener(v -> {
            Intent intent = new Intent(this, IncomeGraphActivity.class);
            startActivity(intent);
        });

        btnClose.setOnClickListener(v -> finish());
    }
    private void loadIncomeData() {
        Object yearItem = spinnerYear.getSelectedItem();
        Object monthItem = spinnerMonth.getSelectedItem();
        
        if (yearItem == null || monthItem == null) {
            Toast.makeText(this, "데이터를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show();
            return;
        }

        String selectedYear = yearItem.toString();
        String selectedMonth = monthItem.toString();
        
        // isMonthView 값을 설정
        isMonthView = selectedMonth.equals("전체");
        adapter.setMonthView(isMonthView);
        
        DatabaseReference incomeRef = FirebaseDatabase.getInstance().getReference()
                .child("3_Manage")
                .child("2_dailyincome")
                .child(selectedYear);

        if (isMonthView) {
            loadYearlyData(incomeRef);
        } else {
            loadMonthlyData(incomeRef, selectedMonth);
        }
    }

    private void loadYearlyData(DatabaseReference yearRef) {
        yearRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<IncomeItem> incomeItems = new ArrayList<>();
                int yearTotalIncome = 0;

                // 4월부터 10월까지의 데이터만 처리
                for (int month = 4; month <= 10; month++) {
                    DataSnapshot monthSnapshot = snapshot.child(String.valueOf(month));
                    if (monthSnapshot.exists()) {
                        IncomeItem monthItem = new IncomeItem(String.valueOf(month));
                        int monthTotal = 0;
                        int monthCustomers = 0;

                        for (DataSnapshot daySnapshot : monthSnapshot.getChildren()) {
                            // 메뉴별 판매량 합산
                            addMenuCount(daySnapshot, "mill", monthItem.getMenuCounts());
                            addMenuCount(daySnapshot, "bibim", monthItem.getMenuCounts());
                            addMenuCount(daySnapshot, "mandoo", monthItem.getMenuCounts());
                            addMenuCount(daySnapshot, "sari", monthItem.getMenuCounts());
                            addMenuCount(daySnapshot, "sojoo", monthItem.getMenuCounts());
                            addMenuCount(daySnapshot, "beer", monthItem.getMenuCounts());
                            addMenuCount(daySnapshot, "soda", monthItem.getMenuCounts());

                            // 일별 매출 합산
                            Integer dayIncome = getIntValue(daySnapshot, "total_income");
                            if (dayIncome != null) {
                                monthTotal += dayIncome;
                            }
                        }

                        // 총 방문객 수 계산 (냉면류 합계)
                        monthCustomers = monthItem.getMenuCounts().getOrDefault("mill", 0) +
                                monthItem.getMenuCounts().getOrDefault("bibim", 0);

                        monthItem.setTotalCustomers(monthCustomers);
                        monthItem.setTotalIncome(monthTotal);
                        yearTotalIncome += monthTotal;

                        if (monthTotal > 0) {
                            incomeItems.add(monthItem);
                        }
                    }
                }

                // 정렬 (월 기준)
                Collections.sort(incomeItems, (a, b) ->
                        Integer.parseInt(a.getDate()) - Integer.parseInt(b.getDate()));

                adapter.setItems(incomeItems);
                tvTotalIncome.setText(String.format("%s년 총 매출: %,d원",
                        spinnerYear.getSelectedItem().toString(), yearTotalIncome));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(IncomeHistoryActivity.this, "데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMonthlyData(DatabaseReference yearRef, String month) {
        yearRef.child(month).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<IncomeItem> incomeItems = new ArrayList<>();
                int monthTotalIncome = 0;

                for (DataSnapshot daySnapshot : snapshot.getChildren()) {
                    IncomeItem dayItem = calculateDailyIncome(daySnapshot, daySnapshot.getKey());
                    incomeItems.add(dayItem);
                    monthTotalIncome += dayItem.getTotalIncome();
                }

                // 정렬 (일자 기준)
                Collections.sort(incomeItems, (a, b) ->
                        Integer.parseInt(a.getDate()) - Integer.parseInt(b.getDate()));

                adapter.setItems(incomeItems);
                tvTotalIncome.setText(String.format("%s월 총 매출: %,d원", month, monthTotalIncome));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(IncomeHistoryActivity.this, "데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private IncomeItem calculateDailyIncome(DataSnapshot daySnapshot, String day) {
        IncomeItem item = new IncomeItem(day);
        Map<String, Integer> menuCounts = new HashMap<>();

        // 각 메뉴의 판매량
        addMenuCount(daySnapshot, "mill", menuCounts);
        addMenuCount(daySnapshot, "bibim", menuCounts);
        addMenuCount(daySnapshot, "mandoo", menuCounts);
        addMenuCount(daySnapshot, "sari", menuCounts);
        addMenuCount(daySnapshot, "sojoo", menuCounts);
        addMenuCount(daySnapshot, "beer", menuCounts);
        addMenuCount(daySnapshot, "soda", menuCounts);

        // 총 방문객 수 계산 (냉면류 합계)
        int totalCustomers = menuCounts.getOrDefault("mill", 0) +
                menuCounts.getOrDefault("bibim", 0);

        item.setTotalCustomers(totalCustomers);
        item.setTotalIncome(getIntValue(daySnapshot, "total_income"));
        item.getMenuCounts().putAll(menuCounts);

        return item;
    }

    private void addMenuCount(DataSnapshot snapshot, String menuKey, Map<String, Integer> menuCounts) {
        Integer count = getIntValue(snapshot, menuKey);
        if (count != null && count > 0) {
            menuCounts.put(menuKey, menuCounts.getOrDefault(menuKey, 0) + count);
        }
    }

    private Integer getIntValue(DataSnapshot snapshot, String key) {
        if (snapshot.hasChild(key)) {
            try {
                Object value = snapshot.child(key).getValue();
                if (value instanceof Long) {
                    return ((Long) value).intValue();
                } else if (value instanceof Integer) {
                    return (Integer) value;
                } else if (value instanceof Double) {
                    return ((Double) value).intValue();
                }
            } catch (Exception e) {
                Log.e("IncomeHistory", "Value conversion error: " + e.getMessage());
            }
        }
        return 0;
    }

    private void showDetailDialog(IncomeItem item) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_income_detail, null);
        builder.setView(dialogView);

        TextView tvDetailDate = dialogView.findViewById(R.id.tvDetailDate);
        LinearLayout menuItemsContainer = dialogView.findViewById(R.id.menuItemsContainer);
        TextView tvDetailTotalCustomers = dialogView.findViewById(R.id.tvDetailTotalCustomers);
        TextView tvDetailTotalIncome = dialogView.findViewById(R.id.tvDetailTotalIncome);
        Button btnDetailClose = dialogView.findViewById(R.id.btnDetailClose);

        // 날짜 표시
        String selectedYear = spinnerYear.getSelectedItem().toString();
        String selectedMonth = spinnerMonth.getSelectedItem().toString();

        if (selectedMonth.equals("전체")) {
            tvDetailDate.setText(String.format("%s년 %s월", selectedYear, item.getDate()));
        } else {
            tvDetailDate.setText(String.format("%s년 %s월 %s일", selectedYear, selectedMonth, item.getDate()));
        }

        // 메뉴 항목 표시
        addMenuDetailItem(menuItemsContainer, "대추밀냉면", item.getMenuCounts().get("mill"), 9000);
        addMenuDetailItem(menuItemsContainer, "대추비빔면", item.getMenuCounts().get("bibim"), 9000);
        addMenuDetailItem(menuItemsContainer, "수제찐만두", item.getMenuCounts().get("mandoo"), 6000);
        addMenuDetailItem(menuItemsContainer, "면사리", item.getMenuCounts().get("sari"), 3500);
        addMenuDetailItem(menuItemsContainer, "소주", item.getMenuCounts().get("sojoo"), 4000);
        addMenuDetailItem(menuItemsContainer, "맥주", item.getMenuCounts().get("beer"), 4000);
        addMenuDetailItem(menuItemsContainer, "음료수", item.getMenuCounts().get("soda"), 3000);

        // 총계 표시
        tvDetailTotalCustomers.setText(String.format("총 방문객: %d명", item.getTotalCustomers()));
        tvDetailTotalIncome.setText(String.format("총 매출: %,d원", item.getTotalIncome()));

        AlertDialog dialog = builder.create();

        // 다이얼로그 크기 설정
//        dialog.setOnShowListener(dialogInterface -> {
//            Window window = dialog.getWindow();
//            if (window != null) {
//                WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams();
//                layoutParams.copyFrom(window.getAttributes());
//                layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT;
//                layoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
//                window.setAttributes(layoutParams);
//            }
//        });

        // 확인 버튼 클릭 리스너
        btnDetailClose.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void addMenuDetailItem(LinearLayout container, String menuName, Integer count, int price) {
        if (count == null || count == 0) return;

        View itemView = getLayoutInflater().inflate(R.layout.item_menu_detail, container, false);
        TextView tvMenuName = itemView.findViewById(R.id.tvMenuName);
        TextView tvMenuCount = itemView.findViewById(R.id.tvMenuCount);
        TextView tvMenuIncome = itemView.findViewById(R.id.tvMenuIncome);

        tvMenuName.setText(menuName);
        tvMenuCount.setText(String.format("%d개", count));
        tvMenuIncome.setText(String.format("%,d원", count * price));

        container.addView(itemView);
    }
}