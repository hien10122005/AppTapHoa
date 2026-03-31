package com.example.banhang;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.ViewHolder> {

    private List<Customer> customerList;
    private OnCustomerClickListener listener;

    public interface OnCustomerClickListener {
        void onCustomerClick(Customer customer, int position);
    }

    public CustomerAdapter(List<Customer> customerList, OnCustomerClickListener listener) {
        this.customerList = customerList;
        this.listener = listener;
    }

    public void filterList(List<Customer> filteredList) {
        this.customerList = filteredList;
        notifyDataSetChanged();
    }
    
    public Customer getCustomerAt(int position) {
        if (customerList != null && position >= 0 && position < customerList.size()) {
            return customerList.get(position);
        }
        return null;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_customer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Customer customer = customerList.get(position);
        holder.tvName.setText(customer.getName());
        holder.tvPhone.setText("SĐT: " + customer.getPhone());
        holder.tvPoints.setText(String.format(Locale.getDefault(), "Tích lũy: %,.0f đ", customer.getPoints()));
        
        holder.tvDebt.setText(String.format(Locale.getDefault(), "%,.0f đ", customer.getDebt()));
        
        // Render Badge Hạng Thành Viên
        String tier = customer.getMembershipTier();
        holder.tvTier.setText(tier);
        if (tier.equals("KIM CƯƠNG")) {
            holder.tvTier.setBackgroundColor(android.graphics.Color.parseColor("#9C27B0")); // Purple
        } else if (tier.equals("VÀNG")) {
            holder.tvTier.setBackgroundColor(android.graphics.Color.parseColor("#FFC107")); // Gold
        } else if (tier.equals("BẠC")) {
            holder.tvTier.setBackgroundColor(android.graphics.Color.parseColor("#2196F3")); // Blue
        } else {
            holder.tvTier.setBackgroundColor(android.graphics.Color.parseColor("#9E9E9E")); // Gray
        }

        // Rọi Đèn Đỏ Nợ
        if (customer.getDebt() > 0) {
            holder.tvDebt.setTextColor(android.graphics.Color.parseColor("#E53935"));
        } else {
            holder.tvDebt.setTextColor(android.graphics.Color.parseColor("#4CAF50"));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                int currentPos = holder.getAdapterPosition();
                if (currentPos != RecyclerView.NO_POSITION) {
                    listener.onCustomerClick(customer, currentPos);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return customerList == null ? 0 : customerList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPhone, tvPoints, tvDebt, tvTier;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCustomerName);
            tvTier = itemView.findViewById(R.id.tvCustomerTier);
            tvPhone = itemView.findViewById(R.id.tvCustomerPhone);
            tvPoints = itemView.findViewById(R.id.tvCustomerPoints);
            tvDebt = itemView.findViewById(R.id.tvCustomerDebt);
        }
    }
}
