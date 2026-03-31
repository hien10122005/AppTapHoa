package com.example.banhang;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import java.util.UUID;

public class CategoryManagerDialog extends DialogFragment {

    private RecyclerView rvCategories;
    private CategoryAdapter adapter;
    private TextInputEditText etNewCategoryName;

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_category_manager, container, false);
        
        view.findViewById(R.id.btnCloseCategoryManager).setOnClickListener(v -> dismiss());
        etNewCategoryName = view.findViewById(R.id.etNewCategoryName);
        rvCategories = view.findViewById(R.id.rvCategories);
        rvCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        
        loadCategories();

        view.findViewById(R.id.btnAddCategory).setOnClickListener(v -> {
            String newCatName = etNewCategoryName.getText() != null ? etNewCategoryName.getText().toString().trim() : "";
            if (newCatName.isEmpty()) {
                Toast.makeText(getContext(), "Không được để trống Tên nhóm!", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Xử lý thêm
            String newId = "CAT-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
            Category newCategory = new Category(newId, newCatName);
            try {
                OrderManager.getInstance().addCategory(newCategory);
                etNewCategoryName.setText(""); // Xóa trắng
                loadCategories();
                Toast.makeText(getContext(), "Đã thêm Nhóm mới: " + newCatName, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                // Có thể lỗi do trùng lặp Tên nhóm (Unique Constraint)
                Toast.makeText(getContext(), "Thất bại: Nhóm hàng này có thể đã tồn tại!", Toast.LENGTH_LONG).show();
            }
        });

        return view;
    }

    private void loadCategories() {
        if (getContext() == null) return;
        List<Category> categoryList = OrderManager.getInstance().getAllCategories();
        
        if (adapter == null) {
            adapter = new CategoryAdapter(categoryList, category -> {
                // Kiểm tra điều kiện tồn kho
                boolean inUse = OrderManager.getInstance().hasProductsInCategory(category.getName());
                if (inUse) {
                    new AlertDialog.Builder(getContext())
                            .setTitle("Từ Chối Xóa Nhóm")
                            .setMessage("Nhóm [" + category.getName() + "] đang có chứa sản phẩm trong Kho. \nVui lòng chuyển nhóm hoặc xóa hết sản phẩm liên quan trước!")
                            .setPositiveButton("Đã Rõ", null)
                            .show();
                } else {
                    new AlertDialog.Builder(getContext())
                            .setTitle("Xác Nhận Xóa")
                            .setMessage("Khẳng định Xóa vĩnh viễn nhóm [" + category.getName() + "]?")
                            .setPositiveButton("Xóa Bỏ", (d, w) -> {
                                OrderManager.getInstance().deleteCategory(category);
                                loadCategories();
                                Toast.makeText(getContext(), "Đã Xóa " + category.getName(), Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Giữ Lại", null)
                            .show();
                }
            });
            rvCategories.setAdapter(adapter);
        } else {
            adapter.updateList(categoryList);
        }
    }
}
