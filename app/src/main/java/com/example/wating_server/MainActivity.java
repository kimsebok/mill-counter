package com.example.wating_server;

import android.graphics.Color;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // Firebase Realtime Database 테이블
    private FirebaseDatabase database;
    private DatabaseReference tableRef;

    // 테이블 버튼
    private AppCompatButton btnT1, btnT2, btnT3, btnT4, btnT5, btnT6, btnT7, btnT8, btnT9;

    // 테이블 버튼 배열
    private AppCompatButton[] tableButtons;

    // 테이블 상태를 저장할 Map
    private Map<String, Boolean> tableStates = new HashMap<>();

    // 메뉴 가격 상수
    private static final int PRICE_MILL = 9000;   // 대추밀냉면
    private static final int PRICE_BIBIM = 9000;  // 대추비빔면
    private static final int PRICE_MANDOO = 6000;  // 수제찐만두
    private static final int PRICE_SARI = 3500;    // 면사리
    private static final int PRICE_SOJOO = 4000;   // 소주
    private static final int PRICE_BEER = 4000;    // 맥주
    private static final int PRICE_SODA = 3000;    // 음료수
    private static final int PRICE_RICE = 1000;    // 공기밥

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 상태바 제거
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Firebase 초기화
        database = FirebaseDatabase.getInstance();
        tableRef = database.getReference("1_TABLE_ORDERED");

        // 테이블 버튼 초기화
        btnT1 = findViewById(R.id.btnT1);
        btnT2 = findViewById(R.id.btnT2);
        btnT3 = findViewById(R.id.btnT3);
        btnT4 = findViewById(R.id.btnT4);
        btnT5 = findViewById(R.id.btnT5);
        btnT6 = findViewById(R.id.btnT6);
        btnT7 = findViewById(R.id.btnT7);
        btnT8 = findViewById(R.id.btnT8);
        //btnT9 = findViewById(R.id.btnT9);

        // 테이블 버튼 배열 초기화
        //tableButtons = new AppCompatButton[]{btnT1, btnT2, btnT3, btnT4, btnT5, btnT6, btnT7, btnT8, btnT9};
        tableButtons = new AppCompatButton[]{btnT1, btnT2, btnT3, btnT4, btnT5, btnT6, btnT7, btnT8};

        // 테이블 상태 업데이트
        updateTableStatus();

        // 테이블 버튼 클릭 리스너 설정
        setTableButtonClickListener();

        findViewById(R.id.btnTodayTotalIncome).setOnClickListener(v -> showTodayIncomeDialog());
        findViewById(R.id.btnTotalIncomeHistory).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, IncomeHistoryActivity.class);
            startActivity(intent);
        });
    }

    //////////////////// 테이블 상태 업데이트///////////////////////////////////////////
    private void updateTableStatus() {
        DatabaseReference tableStateRef = FirebaseDatabase.getInstance().getReference()
                .child("1_TABLE_ORDERED")
                .child("1_TABLE_STATE");

        // 실시간 리스너 설정
        tableStateRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (int i = 0; i < tableButtons.length; i++) {
                    String tableKey = "t" + (i + 1);
                    DataSnapshot tableSnapshot = snapshot.child(tableKey);

                    if (tableSnapshot.exists()) {
                        Boolean isOccupied = tableSnapshot.getValue(Boolean.class);
                        if (isOccupied != null) {
                            Button button = tableButtons[i];
                            int backgroundRes = isOccupied ?
                                    R.drawable.btn_cancel_background :
                                    R.drawable.btn_call_background;
                            button.setBackground(ContextCompat.getDrawable(MainActivity.this, backgroundRes));
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "테이블 상태 업데이트 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    ////////////// 테이블 버튼 클릭 리스너 설정//////////////////////////////////////
    private void setTableButtonClickListener() {
        for (int i = 0; i < tableButtons.length; i++) {
            final String tableId = String.valueOf(i + 1); // 테이블 ID는 1부터 시작
            tableButtons[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showTableDialog(tableId);
                }
            });
        }
    }

    ///////////////////// 테이블 주문 현황, 자리비우기, 매출 업데이트  ///////////////////////////////////
    private void showTableDialog(String tableId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_table_management, null);
        builder.setView(dialogView);

        TextView tvTableNumber = dialogView.findViewById(R.id.tvTableNumber);
        TextView tvTotalAmount = dialogView.findViewById(R.id.tvTotalAmount);
        LinearLayout orderContainer = dialogView.findViewById(R.id.orderContainer);

        tvTableNumber.setText(tableId + "번 테이블");

        // Firebase 참조 경로 수정 ("t" + tableId)
        DatabaseReference orderRef = FirebaseDatabase.getInstance().getReference()
                .child("1_TABLE_ORDERED")
                .child("2_ORDER_STATE")
                .child("t" + tableId);  // "t" 접두어 추가

        AlertDialog dialog = builder.create();

        orderRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int totalAmount = 0;
                Map<String, MenuInfo> menuMap = new HashMap<>();
                menuMap.put("01_mill", new MenuInfo("대추밀냉면", PRICE_MILL));
                menuMap.put("03_bibim", new MenuInfo("대추비빔면", PRICE_BIBIM));
                menuMap.put("05_mandoo", new MenuInfo("수제찐만두", PRICE_MANDOO));
                menuMap.put("04_sari", new MenuInfo("면사리", PRICE_SARI));
                menuMap.put("10_sojoo", new MenuInfo("소주", PRICE_SOJOO));
                menuMap.put("11_beer", new MenuInfo("맥주", PRICE_BEER));
                menuMap.put("12_soda", new MenuInfo("음료수", PRICE_SODA));
                menuMap.put("22_rice", new MenuInfo("공기밥", PRICE_RICE));

                // 디버깅을 위한 로그 추가
                Log.d("TableDialog", "Snapshot exists: " + snapshot.exists());
                Log.d("TableDialog", "Snapshot children count: " + snapshot.getChildrenCount());

                // 음료수 총 수량을 저장할 변수
                int totalSodaQuantity = 0;

                for (DataSnapshot menuSnapshot : snapshot.getChildren()) {
                    String menuKey = menuSnapshot.getKey();
                    // 타입 안전 처리 추가
                    int quantity = 0;
                    try {
                        if (menuSnapshot.getValue() != null) {
                            // Long이나 Integer로 변환 가능한 경우
                            if (menuSnapshot.getValue() instanceof Long) {
                                quantity = ((Long) menuSnapshot.getValue()).intValue();
                            } else if (menuSnapshot.getValue() instanceof Integer) {
                                quantity = (Integer) menuSnapshot.getValue();
                            }
                        }
                    } catch (Exception e) {
                        Log.e("TableDialog", "Value conversion error for " + menuKey + ": " + e.getMessage());
                        continue;
                    }
                    
                    // 음료수 수량 합산
                    if (menuKey.equals("18_coke") || menuKey.equals("19_sidar") || menuKey.equals("20_fanta")) {
                        totalSodaQuantity += quantity;
                        continue;
                    }
                    // 51_frozen_food는 별도 처리 (경로에 음식이름·가격 있음, 없을 수도 있음)
                    if (menuKey.equals("51_frozen_food")) {
                        continue;
                    }
                    
                    if (menuMap.containsKey(menuKey) && quantity > 0) {
                        MenuInfo menuInfo = menuMap.get(menuKey);
                        int itemTotal = quantity * menuInfo.price;
                        totalAmount += itemTotal;

                        // 주문 항목 뷰 추가
                        View orderItemView = getLayoutInflater().inflate(R.layout.item_order, null);
                        TextView tvMenuName = orderItemView.findViewById(R.id.tvMenuName);
                        TextView tvQuantity = orderItemView.findViewById(R.id.tvQuantity);
                        TextView tvPrice = orderItemView.findViewById(R.id.tvPrice);

                        tvMenuName.setText(menuInfo.name);
                        tvQuantity.setText(quantity + "개");
                        tvPrice.setText(String.format("%,d원", itemTotal));

                        orderContainer.addView(orderItemView);
                    }
                }

                // 합산된 음료수 주문 내역 추가
                if (totalSodaQuantity > 0) {
                    MenuInfo sodaInfo = menuMap.get("12_soda");
                    int sodaTotal = totalSodaQuantity * PRICE_SODA;
                    totalAmount += sodaTotal;

                    View orderItemView = getLayoutInflater().inflate(R.layout.item_order, null);
                    TextView tvMenuName = orderItemView.findViewById(R.id.tvMenuName);
                    TextView tvQuantity = orderItemView.findViewById(R.id.tvQuantity);
                    TextView tvPrice = orderItemView.findViewById(R.id.tvPrice);

                    tvMenuName.setText(sodaInfo.name);
                    tvQuantity.setText(totalSodaQuantity + "개");
                    tvPrice.setText(String.format("%,d원", sodaTotal));

                    orderContainer.addView(orderItemView);
                }

                // 51_frozen_food: 냉동식품 → 음료수 아래(가장 아래)에 표시
                DataSnapshot frozenFoodSnapshot = snapshot.child("51_frozen_food");
                if (frozenFoodSnapshot.exists()) {
                    int frozenTotalSum = 0;
                    // 단일 항목 구조: 51_frozen_food = { name, price }
                    if (frozenFoodSnapshot.hasChild("name") && frozenFoodSnapshot.hasChild("price")) {
                        try {
                            String frozenName = String.valueOf(frozenFoodSnapshot.child("name").getValue());
                            Object p = frozenFoodSnapshot.child("price").getValue();
                            int frozenPrice = p instanceof Long ? ((Long) p).intValue() : (Integer) p;
                            if (frozenName != null && !frozenName.isEmpty() && frozenPrice > 0) {
                                frozenTotalSum += frozenPrice;
                                View orderItemView = getLayoutInflater().inflate(R.layout.item_order, null);
                                TextView tvMenuName = orderItemView.findViewById(R.id.tvMenuName);
                                TextView tvQuantity = orderItemView.findViewById(R.id.tvQuantity);
                                TextView tvPrice = orderItemView.findViewById(R.id.tvPrice);
                                tvMenuName.setText(frozenName);
                                tvQuantity.setText("-");
                                tvPrice.setText(String.format("%,d원", frozenPrice));
                                int navyColor = Color.parseColor("#000080");
                                tvMenuName.setTextColor(navyColor);
                                tvQuantity.setTextColor(navyColor);
                                tvPrice.setTextColor(navyColor);
                                orderContainer.addView(orderItemView);
                            }
                        } catch (Exception e) {
                            Log.e("TableDialog", "51_frozen_food parse error: " + e.getMessage());
                        }
                    } else {
                        // 복수 항목: "0":{ name, price } 형태 또는 "냉동닭":6000 처럼 키=이름·값=가격 형태
                        for (DataSnapshot itemSnapshot : frozenFoodSnapshot.getChildren()) {
                            String frozenName = null;
                            int frozenPrice = 0;
                            try {
                                if (itemSnapshot.hasChild("price")) {
                                    // { name, price } 객체 형태
                                    if (itemSnapshot.child("name").getValue() != null) {
                                        frozenName = String.valueOf(itemSnapshot.child("name").getValue());
                                    }
                                    Object p = itemSnapshot.child("price").getValue();
                                    frozenPrice = p instanceof Long ? ((Long) p).intValue() : (Integer) p;
                                } else if (itemSnapshot.getValue() != null) {
                                    // 키=음식명, 값=가격 형태 (예: "냉동닭": 6000, "만두": 5000)
                                    frozenName = itemSnapshot.getKey() != null ? itemSnapshot.getKey() : "";
                                    Object p = itemSnapshot.getValue();
                                    if (p instanceof Long) {
                                        frozenPrice = ((Long) p).intValue();
                                    } else if (p instanceof Integer) {
                                        frozenPrice = (Integer) p;
                                    } else if (p instanceof Double) {
                                        frozenPrice = ((Double) p).intValue();
                                    }
                                }
                            } catch (Exception e) {
                                Log.e("TableDialog", "51_frozen_food item parse error: " + e.getMessage());
                                continue;
                            }
                            if (frozenName == null) frozenName = "";
                            if (frozenPrice > 0) {
                                frozenTotalSum += frozenPrice;
                                View orderItemView = getLayoutInflater().inflate(R.layout.item_order, null);
                                TextView tvMenuName = orderItemView.findViewById(R.id.tvMenuName);
                                TextView tvQuantity = orderItemView.findViewById(R.id.tvQuantity);
                                TextView tvPrice = orderItemView.findViewById(R.id.tvPrice);
                                tvMenuName.setText(frozenName.isEmpty() ? "냉동식품" : frozenName);
                                tvQuantity.setText("-");
                                tvPrice.setText(String.format("%,d원", frozenPrice));
                                int navyColor = Color.parseColor("#000080");
                                tvMenuName.setTextColor(navyColor);
                                tvQuantity.setTextColor(navyColor);
                                tvPrice.setTextColor(navyColor);
                                orderContainer.addView(orderItemView);
                            }
                        }
                    }
                    totalAmount += frozenTotalSum;
                }

                // 총 금액 표시
                tvTotalAmount.setText(String.format("총 금액: %,d원", totalAmount));

                // 50_rfid_status가 false면 버튼 텍스트 "카드없음" + 빨간 배경
                Boolean rfidStatus = snapshot.child("50_rfid_status").getValue(Boolean.class);
                Button btnClearTable = dialogView.findViewById(R.id.btnDialogClearTable);
                if (Boolean.FALSE.equals(rfidStatus)) {
                    btnClearTable.setText("카드없음");
                    btnClearTable.setBackground(ContextCompat.getDrawable(MainActivity.this, R.drawable.btn_cancel_background));
                    ViewCompat.setBackgroundTintList(btnClearTable, null); // tint 제거해 빨간색이 그대로 보이도록
                }
                // 자리비우기/카드없음 버튼 클릭: rfid false일 때는 확인 다이얼로그 후 진행
                btnClearTable.setOnClickListener(v -> {
                    if (Boolean.FALSE.equals(rfidStatus)) {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("카드반납")
                                .setMessage("카드가 반납이 안됨. 계산 할까요?")
                                .setNegativeButton("아니오", null)
                                .setPositiveButton("예", (d, w) -> {
                                    clearTable(tableId, orderContainer, dialog);
                                    dialog.dismiss();
                                })
                                .show();
                    } else {
                        clearTable(tableId, orderContainer, dialog);
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "데이터 로드 실패", Toast.LENGTH_SHORT).show();
                Log.e("TableDialog", "Database error: " + error.getMessage());  // 에러 로그
            }
        });

        // 취소 버튼
        dialogView.findViewById(R.id.btnDialogCancel).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void clearTable(String tableId, LinearLayout orderContainer, AlertDialog dialog) {
        DatabaseReference orderStateRef = FirebaseDatabase.getInstance().getReference()
                .child("1_TABLE_ORDERED")
                .child("2_ORDER_STATE")
                .child("t" + tableId);

        orderStateRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Calendar calendar = Calendar.getInstance();
                String year = String.valueOf(calendar.get(Calendar.YEAR));
                String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
                String day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));

                DatabaseReference dailyIncomeRef = FirebaseDatabase.getInstance().getReference()
                        .child("3_Manage")
                        .child("2_dailyincome")
                        .child(year)
                        .child(month)
                        .child(day);

                Map<String, Integer> updates = new HashMap<>();
                int totalIncome = 0;

                for (DataSnapshot menuSnapshot : snapshot.getChildren()) {
                    String menuKey = menuSnapshot.getKey();
                    // 51_frozen_food는 아래에서 별도 처리
                    if ("51_frozen_food".equals(menuKey)) {
                        continue;
                    }
                    int quantity = 0;
                    
                    try {
                        if (menuSnapshot.getValue() != null) {
                            if (menuSnapshot.getValue() instanceof Long) {
                                quantity = ((Long) menuSnapshot.getValue()).intValue();
                            } else if (menuSnapshot.getValue() instanceof Integer) {
                                quantity = (Integer) menuSnapshot.getValue();
                            } else if (menuSnapshot.getValue() instanceof Double) {
                                quantity = ((Double) menuSnapshot.getValue()).intValue();
                            }
                        }
                    } catch (Exception e) {
                        Log.e("ClearTable", "Value conversion error: " + e.getMessage());
                        continue;
                    }

                    if (quantity > 0) {
                        switch (menuKey) {
                            case "01_mill":
                                updates.put("mill", quantity);
                                totalIncome += quantity * PRICE_MILL;
                                break;
                            case "03_bibim":
                                updates.put("bibim", quantity);
                                totalIncome += quantity * PRICE_BIBIM;
                                break;
                            case "04_sari":
                                updates.put("sari", quantity);
                                totalIncome += quantity * PRICE_SARI;
                                break;
                            case "05_mandoo":
                                updates.put("mandoo", quantity);
                                totalIncome += quantity * PRICE_MANDOO;
                                break;
                            case "10_sojoo":
                                updates.put("sojoo", quantity);
                                totalIncome += quantity * PRICE_SOJOO;
                                break;
                            case "11_beer":
                                updates.put("beer", quantity);
                                totalIncome += quantity * PRICE_BEER;
                                break;
                            case "12_soda":
                                updates.put("soda", quantity);
                                totalIncome += quantity * PRICE_SODA;
                                break;
                            case "22_rice":
                                updates.put("rice", quantity);
                                totalIncome += quantity * PRICE_RICE;
                                break;
                        }
                    }
                }

                // 51_frozen_food 존재 시: 여러 종류 냉동식품 가격 합산 후 일일 매출에 반영
                DataSnapshot frozenFoodSnapshot = snapshot.child("51_frozen_food");
                if (frozenFoodSnapshot.exists()) {
                    int frozenTotalSum = 0;
                    if (frozenFoodSnapshot.hasChild("name") && frozenFoodSnapshot.hasChild("price")) {
                        try {
                            Object p = frozenFoodSnapshot.child("price").getValue();
                            int price = p instanceof Long ? ((Long) p).intValue() : (Integer) p;
                            if (price > 0) frozenTotalSum = price;
                        } catch (Exception e) {
                            Log.e("ClearTable", "51_frozen_food price error: " + e.getMessage());
                        }
                    } else {
                        for (DataSnapshot itemSnapshot : frozenFoodSnapshot.getChildren()) {
                            try {
                                if (itemSnapshot.hasChild("price") && itemSnapshot.child("price").getValue() != null) {
                                    Object p = itemSnapshot.child("price").getValue();
                                    int price = p instanceof Long ? ((Long) p).intValue() : (Integer) p;
                                    if (price > 0) frozenTotalSum += price;
                                } else if (itemSnapshot.getValue() != null) {
                                    // 키=음식명·값=가격 형태 (예: "냉동닭": 6000)
                                    Object p = itemSnapshot.getValue();
                                    if (p instanceof Long) {
                                        int price = ((Long) p).intValue();
                                        if (price > 0) frozenTotalSum += price;
                                    } else if (p instanceof Integer) {
                                        int price = (Integer) p;
                                        if (price > 0) frozenTotalSum += price;
                                    } else if (p instanceof Double) {
                                        int price = ((Double) p).intValue();
                                        if (price > 0) frozenTotalSum += price;
                                    }
                                }
                            } catch (Exception e) {
                                Log.e("ClearTable", "51_frozen_food item price error: " + e.getMessage());
                            }
                        }
                    }
                    if (frozenTotalSum > 0) {
                        updates.put("frozen_food", frozenTotalSum);
                        totalIncome += frozenTotalSum;
                    }
                }

                updates.put("total_income", totalIncome);

                // 일일 매출 업데이트
                dailyIncomeRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Map<String, Integer> finalUpdates = new HashMap<>();
                        
                        // 각 항목별로 기존 값에 새로운 값 더하기
                        for (Map.Entry<String, Integer> entry : updates.entrySet()) {
                            String key = entry.getKey();
                            Integer newValue = entry.getValue();
                            
                            if (snapshot.hasChild(key)) {
                                // 안전한 타입 변환
                                int existingValue = 0;
                                try {
                                    DataSnapshot childSnapshot = snapshot.child(key);
                                    if (childSnapshot.getValue() != null) {
                                        if (childSnapshot.getValue() instanceof Long) {
                                            existingValue = ((Long) childSnapshot.getValue()).intValue();
                                        } else if (childSnapshot.getValue() instanceof Integer) {
                                            existingValue = (Integer) childSnapshot.getValue();
                                        } else if (childSnapshot.getValue() instanceof Double) {
                                            existingValue = ((Double) childSnapshot.getValue()).intValue();
                                        }
                                    }
                                } catch (Exception e) {
                                    Log.e("ClearTable", "Existing value conversion error: " + e.getMessage());
                                }
                                finalUpdates.put(key, existingValue + newValue);
                            } else {
                                finalUpdates.put(key, newValue);
                            }
                        }

                        // 매출 데이터 업데이트
                        dailyIncomeRef.updateChildren(new HashMap<>(finalUpdates))
                            .addOnSuccessListener(aVoid -> {
                                dialog.dismiss();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(MainActivity.this, "매출 업데이트 실패", Toast.LENGTH_SHORT).show();
                            });

                        // 테이블 상태 초기화 먼저 실행
                        clearTableState(tableId, orderStateRef);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(MainActivity.this, "매출 업데이트 실패", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "주문 데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateIncome(Map<String, Integer> updates, String key, int amount) {
        updates.put(key, amount);
    }

    private void clearTableState(String tableId, DatabaseReference orderStateRef) {
        // 테이블 상태를 false로 설정
        DatabaseReference tableStateRef = FirebaseDatabase.getInstance().getReference()
                .child("1_TABLE_ORDERED")
                .child("1_TABLE_STATE")
                .child("t" + tableId);
        tableStateRef.setValue(false);

        // 주문 상태 초기화
        Map<String, Object> clearOrders = new HashMap<>();
        clearOrders.put("01_mill", 0);
        clearOrders.put("03_bibim", 0);
        clearOrders.put("05_mandoo", 0);
        clearOrders.put("04_sari", 0);
        clearOrders.put("10_sojoo", 0);
        clearOrders.put("11_beer", 0);
        clearOrders.put("12_soda", 0);
        clearOrders.put("18_coke", 0);
        clearOrders.put("19_sidar", 0);
        clearOrders.put("20_fanta", 0);
        clearOrders.put("22_rice", 0);
        clearOrders.put("15_order_done", false);
        clearOrders.put("17_temp_id", "");
        // 51_frozen_food 삭제 (null = 해당 키 제거)
        clearOrders.put("51_frozen_food", null);

        orderStateRef.updateChildren(clearOrders);
    }

    // 메뉴 정보를 저장하기 위한 내부 클래스
    private static class MenuInfo {
        String name;
        int price;
        int quantity = 0;

        MenuInfo(String name, int price) {
            this.name = name;
            this.price = price;
        }
    }

    ///////////////////////////////오늘 현황 버튼 ///////////////////////////////////////////
    private void showTodayIncomeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_today_income, null);
        builder.setView(dialogView);
    
        TextView tvDate = dialogView.findViewById(R.id.tvDate);
        LinearLayout menuItemsContainer = dialogView.findViewById(R.id.menuItemsContainer);
        TextView tvTotalCustomers = dialogView.findViewById(R.id.tvTotalCustomers);
        TextView tvTotalIncome = dialogView.findViewById(R.id.tvTotalIncome);
    
        // 현재 날짜 설정
        Calendar calendar = Calendar.getInstance();
        String year = String.valueOf(calendar.get(Calendar.YEAR));
        String month = String.valueOf(calendar.get(Calendar.MONTH) + 1);
        String day = String.valueOf(calendar.get(Calendar.DAY_OF_MONTH));
        tvDate.setText(String.format("%s년 %s월 %s일", year, month, day));
    
        // Firebase에서 데이터 가져오기
        DatabaseReference dailyIncomeRef = FirebaseDatabase.getInstance().getReference()
                .child("3_Manage")
                .child("2_dailyincome")
                .child(year)
                .child(month)
                .child(day);
    
        dailyIncomeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int totalCustomers = 0;
                
                // 메뉴 항목 표시
                addMenuItem(menuItemsContainer, "대추밀냉면", snapshot, "mill", PRICE_MILL);
                addMenuItem(menuItemsContainer, "대추비빔면", snapshot, "bibim", PRICE_BIBIM);
                addMenuItem(menuItemsContainer, "수제찐만두", snapshot, "mandoo", PRICE_MANDOO);
                addMenuItem(menuItemsContainer, "면사리", snapshot, "sari", PRICE_SARI);
                addMenuItem(menuItemsContainer, "소주", snapshot, "sojoo", PRICE_SOJOO);
                addMenuItem(menuItemsContainer, "맥주", snapshot, "beer", PRICE_BEER);
                addMenuItem(menuItemsContainer, "음료수", snapshot, "soda", PRICE_SODA);
                addMenuItem(menuItemsContainer, "공기밥", snapshot, "rice", PRICE_RICE);
    
                // 총 방문 손님 수 계산 (냉면 + 비빔면)
                int millCount = getIntValue(snapshot, "mill");
                int bibimCount = getIntValue(snapshot, "bibim");
                totalCustomers = millCount + bibimCount;
                tvTotalCustomers.setText(String.format("총 방문 손님 수: %d명", totalCustomers));
    
                // 총 매출 표시
                int totalIncome = getIntValue(snapshot, "total_income");
                tvTotalIncome.setText(String.format("총 매출: %,d원", totalIncome));
            }
    
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "데이터 로드 실패", Toast.LENGTH_SHORT).show();
            }
        });
    
        AlertDialog dialog = builder.create();
    
        // 확인 버튼 클릭 리스너
        dialogView.findViewById(R.id.btnConfirm).setOnClickListener(v -> dialog.dismiss());
    
        // 다이얼로그 크기 설정
        dialog.setOnShowListener(dialogInterface -> {
            Window window = dialog.getWindow();
            if (window != null) {
                WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams();
                layoutParams.copyFrom(window.getAttributes());
                layoutParams.width = WindowManager.LayoutParams.WRAP_CONTENT;
                layoutParams.height = WindowManager.LayoutParams.MATCH_PARENT;
                window.setAttributes(layoutParams);
            }
        });
    
        dialog.show();
    }
    
    // 메뉴 항목 추가 헬퍼 메소드
    private void addMenuItem(LinearLayout container, String menuName, DataSnapshot snapshot, String key, int price) {
        int quantity = getIntValue(snapshot, key);
        int income = quantity * price;
        
        if (quantity > 0) {
            TextView menuItem = new TextView(this);
            menuItem.setTextSize(26);
            menuItem.setPadding(0, 10, 0, 10);
            menuItem.setText(String.format("%s: %d개 (%,d원)", menuName, quantity, income));
            container.addView(menuItem);
        }
    }
    
    // 안전한 정수값 가져오기 헬퍼 메소드
    private int getIntValue(DataSnapshot snapshot, String key) {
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
                Log.e("TodayIncome", "Value conversion error: " + e.getMessage());
            }
        }
        return 0;
    }
}