package com.example.wating_server;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class IncomeAdapter extends RecyclerView.Adapter<IncomeAdapter.IncomeViewHolder> {
    private List<IncomeItem> items = new ArrayList<>();
    private OnItemClickListener listener;
    private boolean isMonthView; // true: 월별 보기, false: 일별 보기

    public interface OnItemClickListener {
        void onItemClick(IncomeItem item);
    }

    public IncomeAdapter(OnItemClickListener listener, boolean isMonthView) {
        this.listener = listener;
        this.isMonthView = isMonthView;
    }

    @NonNull
    @Override
    public IncomeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_income, parent, false);
        return new IncomeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IncomeViewHolder holder, int position) {
        IncomeItem item = items.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void setItems(List<IncomeItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    public void setMonthView(boolean isMonthView) {
        this.isMonthView = isMonthView;
        notifyDataSetChanged();
    }

    class IncomeViewHolder extends RecyclerView.ViewHolder {
        private TextView tvDate;
        private TextView tvCustomers;
        private TextView tvIncome;

        public IncomeViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvCustomers = itemView.findViewById(R.id.tvCustomers);
            tvIncome = itemView.findViewById(R.id.tvIncome);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onItemClick(items.get(position));
                }
            });
        }

        public void bind(IncomeItem item) {
            String dateText = isMonthView ? 
                item.getDate() + "월" : 
                item.getDate() + "일";
            tvDate.setText(dateText);
            tvCustomers.setText(String.format("방문객: %d명", item.getTotalCustomers()));
            tvIncome.setText(String.format("%,d원", item.getTotalIncome()));
        }
    }
}
