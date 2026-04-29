package com.example.wating_server;

import java.util.HashMap;
import java.util.Map;

public class IncomeItem {
    private String date;          // "월" 또는 "일"
    private int totalCustomers;   // 총 방문객 수
    private int totalIncome;      // 총 매출
    private Map<String, Integer> menuCounts;  // 메뉴별 판매 수량
    private Map<String, Integer> menuIncomes; // 메뉴별 매출

    public IncomeItem(String date) {
        this.date = date;
        this.menuCounts = new HashMap<>();
        this.menuIncomes = new HashMap<>();
    }

    // Getters and Setters
    public String getDate() { return date; }
    public int getTotalCustomers() { return totalCustomers; }
    public int getTotalIncome() { return totalIncome; }
    public Map<String, Integer> getMenuCounts() { return menuCounts; }
    public Map<String, Integer> getMenuIncomes() { return menuIncomes; }

    public void setTotalCustomers(int totalCustomers) { this.totalCustomers = totalCustomers; }
    public void setTotalIncome(int totalIncome) { this.totalIncome = totalIncome; }
}
