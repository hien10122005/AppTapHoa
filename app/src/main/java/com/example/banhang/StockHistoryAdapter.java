package com.example.banhang;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class StockHistoryAdapter extends RecyclerView.Adapter<StockHistoryAdapter.ViewHolder> {

    private List<StockLog> logList;

    public StockHistoryAdapter(List<StockLog> logList) {
        this.logList = logList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_stock_log, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StockLog log = logList.get(position);
        holder.tvDate.setText(log.getDate());
        holder.tvQuantity.setText("+ " + log.getQuantityAdded());
        holder.tvCost.setText(String.format(Locale.getDefault(), "Vốn: %,.0f đ", log.getEntryPrice()));
    }

    @Override
    public int getItemCount() {
        return logList == null ? 0 : logList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvQuantity, tvCost;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvStockLogDate);
            tvQuantity = itemView.findViewById(R.id.tvStockLogQuantity);
            tvCost = itemView.findViewById(R.id.tvStockLogCost);
        }
    }
}
