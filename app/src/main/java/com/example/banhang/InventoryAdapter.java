package com.example.banhang;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.ViewHolder> {

    private List<Product> productList;
    private List<String> top5BestSellers = new ArrayList<>();
    private OnProductClickListener listener;

    public void updateList(List<Product> filteredList) {
    }

    public interface OnProductClickListener {
        void onProductClick(Product product, int position);
        void onQuickStockInClick(Product product, int position);
        void onProductLongClick(Product product, int position);
    }

    public InventoryAdapter(List<Product> productList, OnProductClickListener listener) {
        this.productList = productList;
        this.listener = listener;
    }

    public void setTopBestSellers(List<String> top5) {
        this.top5BestSellers = top5 != null ? top5 : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void filterList(List<Product> filteredList) {
        this.productList = filteredList;
        notifyDataSetChanged();
    }
    
    public Product getProductAt(int position) {
        if (productList != null && position >= 0 && position < productList.size()) {
            return productList.get(position);
        }
        return null;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.tvName.setText(product.getName());
        holder.tvPrice.setText(String.format(Locale.getDefault(), "%,.0f đ", product.getPrice()));
        holder.tvQuantity.setText("Kho: " + product.getStockQuantity());
        
        // Cảnh báo Đỏ Rực nếu Tồn kho dưới 5
        if (product.getStockQuantity() < 5) {
            holder.tvQuantity.setTextColor(android.graphics.Color.parseColor("#F44336"));
            holder.tvQuantity.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            holder.tvQuantity.setTextColor(android.graphics.Color.parseColor("#757575"));
            holder.tvQuantity.setTypeface(null, android.graphics.Typeface.NORMAL);
        }
        
        if (top5BestSellers.contains(product.getId())) {
            holder.tvBestSellerBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvBestSellerBadge.setVisibility(View.GONE);
        }
        
        if (product.getImageUri() != null) {
            Glide.with(holder.itemView.getContext())
                 .load(Uri.parse(product.getImageUri()))
                 .centerCrop()
                 .into(holder.ivImage);
        } else {
            holder.ivImage.setImageResource(R.mipmap.ic_launcher);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                int currentPos = holder.getAdapterPosition();
                if (currentPos != RecyclerView.NO_POSITION) {
                    listener.onProductClick(product, currentPos);
                }
            }
        });
        
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                int currentPos = holder.getAdapterPosition();
                if (currentPos != RecyclerView.NO_POSITION) {
                    listener.onProductLongClick(product, currentPos);
                    return true;
                }
            }
            return false;
        });
        
        if (holder.btnQuickStockIn != null) {
            holder.btnQuickStockIn.setOnClickListener(v -> {
                if (listener != null) {
                    int currentPos = holder.getAdapterPosition();
                    if (currentPos != RecyclerView.NO_POSITION) {
                        listener.onQuickStockInClick(product, currentPos);
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return productList == null ? 0 : productList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvName, tvPrice, tvQuantity, tvBestSellerBadge;
        android.widget.ImageButton btnQuickStockIn;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.imgProduct);
            tvName = itemView.findViewById(R.id.tvProductName);
            tvPrice = itemView.findViewById(R.id.tvProductPrice);
            tvQuantity = itemView.findViewById(R.id.tvProductQuantity);
            tvBestSellerBadge = itemView.findViewById(R.id.tvBestSellerBadge);
            btnQuickStockIn = itemView.findViewById(R.id.btnQuickStockIn);
        }
    }
}
