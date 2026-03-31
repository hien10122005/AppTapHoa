package com.example.banhang;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AutoCompleteTextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class InventoryFragment extends Fragment {

    private RecyclerView recyclerView;
    private TextView tvEmptyInventory;
    private InventoryAdapter adapter;
    private List<Product> productList;
    private boolean isLowStockFilterActive = false;
    private com.google.android.material.chip.ChipGroup chipGroupCategory;
    private String selectedCategory = "Tất cả";
    private EditText etSearch;
    
    private String tempImageUri = null;
    private ImageView imgPreview;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) openGallery();
                else Toast.makeText(getContext(), "Cần cấp quyền truy cập ảnh!", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<Intent> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
                    Uri selectedImage = result.getData().getData();
                    if (selectedImage != null) {
                        tempImageUri = selectedImage.toString();
                        if (imgPreview != null) {
                            Glide.with(this).load(selectedImage).into(imgPreview);
                        }
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_inventory, container, false);
        
        recyclerView = view.findViewById(R.id.recyclerViewInventory);
        tvEmptyInventory = view.findViewById(R.id.tvEmptyInventory);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        productList = OrderManager.getInstance().getGlobalInventory();
        adapter = new InventoryAdapter(productList, new InventoryAdapter.OnProductClickListener() {
            @Override
            public void onProductClick(Product product, int position) {
                showProductDialog(product, position);
            }
            @Override
            public void onQuickStockInClick(Product product, int position) {
                showQuickStockInDialog(product);
            }
            @Override
            public void onProductLongClick(Product product, int position) {
                showStockHistoryDialog(product);
            }
        });
        adapter.setTopBestSellers(OrderManager.getInstance().getTop5BestSellers());
        recyclerView.setAdapter(adapter);
        checkEmptyState();

        int lowStockCount = 0;
        for (Product p : productList) {
            if (p.getStockQuantity() < 5) lowStockCount++;
        }
        if (lowStockCount > 0) {
            com.google.android.material.snackbar.Snackbar.make(view, "Bạn có " + lowStockCount + " sản phẩm sắp hết hàng, hãy kiểm tra ngay!", com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                .setBackgroundTint(android.graphics.Color.parseColor("#F44336"))
                .show();
        }

        ImageButton btnFilterLowStock = view.findViewById(R.id.btnFilterLowStock);
        btnFilterLowStock.setOnClickListener(v -> {
            isLowStockFilterActive = !isLowStockFilterActive;
            if (isLowStockFilterActive) {
                btnFilterLowStock.setBackgroundColor(android.graphics.Color.parseColor("#FFCDD2"));
            } else {
                btnFilterLowStock.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            }
            if (etSearch != null) {
                filterProductList(etSearch.getText().toString());
            } else {
                filterProductList("");
            }
        });

        chipGroupCategory = view.findViewById(R.id.chipGroupCategory);
        setupCategoryChips();

        // Đổ Khí Động Học Mạng Lưới Nhện Tìm Kiếm Cho Inventory
        etSearch = view.findViewById(R.id.etSearchInventory);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterProductList(s.toString());
            }
        });

        ImageButton btnManageCategory = view.findViewById(R.id.btnManageCategory);
        if (btnManageCategory != null) {
            btnManageCategory.setOnClickListener(v -> {
                CategoryManagerDialog dialog = new CategoryManagerDialog();
                dialog.show(requireActivity().getSupportFragmentManager(), "CategoryManager");
            });
        }

        // Động cơ Vuốt Đích Thực Hủy Diệt (Swipe To Delete)
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false; // Tính năng Không Cho Kéo Giữ Sắp Xếp Trọng Lượng
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Product productToDelete = adapter.getProductAt(position);
                    if (productToDelete != null) {
                        new AlertDialog.Builder(getContext())
                            .setTitle("Cảnh Báo Vuốt Xóa")
                            .setMessage("Bạn có dứt khoát xóa sạch Dấu Vết của \n\n[" + productToDelete.getName() + "]\n\nvĩnh viễn không?")
                            .setPositiveButton("Khẳng Định", (d, w) -> {
                                OrderManager.getInstance().deleteProductInfo(productToDelete);
                                filterProductList(etSearch != null ? etSearch.getText().toString() : "");
                                checkEmptyState();
                                Toast.makeText(getContext(), "Đã Tiễn Đưa " + productToDelete.getName(), Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Hủy", (d, w) -> {
                                // Lão Hóa Khôi Phục: Bắn Thẻ Nẩy Về Chống Trượt
                                adapter.notifyItemChanged(position);
                            })
                            // Né Văng Vuột nếu User Không Ấn gì
                            .setOnCancelListener(dialog -> {
                                adapter.notifyItemChanged(position);
                            })
                            .setCancelable(true)
                            .show();
                    }
                }
            }
        };
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(recyclerView);

        FloatingActionButton fab = view.findViewById(R.id.fabAddProduct);
        fab.setOnClickListener(v -> showProductDialog(null, -1));

        return view;
    }
    
    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            String currentSearch = "";
            if (etSearch != null && etSearch.getText() != null) {
                currentSearch = etSearch.getText().toString();
            }
            filterProductList(currentSearch);
        }
    }

    private void checkEmptyState() {
        if (adapter == null || adapter.getItemCount() == 0) {
            if (tvEmptyInventory != null) tvEmptyInventory.setVisibility(View.VISIBLE);
            if (recyclerView != null) recyclerView.setVisibility(View.GONE);
        } else {
            if (tvEmptyInventory != null) tvEmptyInventory.setVisibility(View.GONE);
            if (recyclerView != null) recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void setupCategoryChips() {
        if (chipGroupCategory == null || getContext() == null) return;
        chipGroupCategory.removeAllViews();
        
        com.google.android.material.chip.Chip chipAll = new com.google.android.material.chip.Chip(getContext());
        chipAll.setText("Tất cả");
        chipAll.setCheckable(true);
        chipAll.setChecked(selectedCategory.equals("Tất cả"));
        chipGroupCategory.addView(chipAll);
        
        java.util.Set<String> categories = new java.util.HashSet<>();
        if (productList != null) {
            for (Product p : productList) {
                if (p.getCategory() != null && !p.getCategory().trim().isEmpty() && !p.getCategory().equals("Chưa phân loại")) {
                    categories.add(p.getCategory().trim());
                }
            }
        }
        
        List<String> catList = new ArrayList<>(categories);
        java.util.Collections.sort(catList);
        
        for (String cat : catList) {
            com.google.android.material.chip.Chip c = new com.google.android.material.chip.Chip(getContext());
            c.setText(cat);
            c.setCheckable(true);
            if (selectedCategory.equals(cat)) {
                c.setChecked(true);
            }
            chipGroupCategory.addView(c);
        }
        
        chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategory = "Tất cả";
                chipAll.setChecked(true);
            } else {
                com.google.android.material.chip.Chip selectedChip = group.findViewById(checkedIds.get(0));
                if (selectedChip != null) {
                    selectedCategory = selectedChip.getText().toString();
                }
            }
            String query = "";
            if (etSearch != null && etSearch.getText() != null) {
                query = etSearch.getText().toString();
            }
            filterProductList(query);
        });
    }

    private void filterProductList(String text) {
        List<Product> filteredList = new ArrayList<>();
        List<Product> baseList = OrderManager.getInstance().getGlobalInventory();
        
        for (Product p : baseList) {
            boolean matchesSearch = true;
            if (text != null && !text.trim().isEmpty()) {
                matchesSearch = p.getName().toLowerCase().contains(text.toLowerCase().trim());
            }
            boolean matchesLowStock = !isLowStockFilterActive || p.getStockQuantity() < 5;
            boolean matchesCategory = selectedCategory.equals("Tất cả") || 
                (p.getCategory() != null && p.getCategory().trim().equals(selectedCategory)) ||
                (selectedCategory.equals("Chưa phân loại") && (p.getCategory() == null || p.getCategory().trim().isEmpty()));
            
            if (matchesSearch && matchesLowStock && matchesCategory) {
                filteredList.add(p);
            }
        }
        
        adapter.updateList(filteredList);
        checkEmptyState();
    }

    private void checkPermissionAndOpenGallery() {
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? 
                Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;
                
        if (ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickImageLauncher.launch(intent);
    }

    private void showProductDialog(@Nullable Product existingProduct, int position) {
        tempImageUri = existingProduct != null ? existingProduct.getImageUri() : null;
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_product, null);
        
        TextView tvTitle = dialogView.findViewById(R.id.tvDialogTitle);
        ImageButton btnClose = dialogView.findViewById(R.id.btnCloseDialog);
        imgPreview = dialogView.findViewById(R.id.imgAddProduct);
        TextInputEditText etName = dialogView.findViewById(R.id.etProductName);
        TextInputEditText etCostPrice = dialogView.findViewById(R.id.etProductCostPrice);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etProductPrice);
        TextInputEditText etQuantity = dialogView.findViewById(R.id.etProductQuantity);
        AutoCompleteTextView etCat = dialogView.findViewById(R.id.etProductCategory);

        List<Category> allCats = OrderManager.getInstance().getAllCategories();
        List<String> catList = new ArrayList<>();
        for (Category c : allCats) {
            catList.add(c.getName());
        }
        if (catList.isEmpty()) {
            catList.add("Chưa phân loại");
        }
        
        if (getContext() != null) {
            android.widget.ArrayAdapter<String> catAdapter = new android.widget.ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, catList);
            etCat.setAdapter(catAdapter);
        }
        
        Button btnDelete = dialogView.findViewById(R.id.btnDeleteProduct);
        Button btnCancel = dialogView.findViewById(R.id.btnCancelProduct);
        Button btnSave = dialogView.findViewById(R.id.btnSaveProduct);

        if (existingProduct != null) {
            tvTitle.setText("Chỉnh Sửa Sản Phẩm");
            etName.setText(existingProduct.getName());
            if (etCostPrice != null) etCostPrice.setText(String.valueOf((int)existingProduct.getCostPrice()));
            etPrice.setText(String.valueOf((int)existingProduct.getPrice()));
            etQuantity.setText(String.valueOf(existingProduct.getStockQuantity()));
            if (existingProduct.getCategory() != null && !existingProduct.getCategory().equals("Chưa phân loại")) {
                etCat.setText(existingProduct.getCategory(), false);
            }
            
            btnSave.setText("CẬP NHẬT");
            btnDelete.setVisibility(View.VISIBLE);
            
            if (tempImageUri != null) {
                Glide.with(this).load(Uri.parse(tempImageUri)).into(imgPreview);
            }
        }

        imgPreview.setOnClickListener(v -> checkPermissionAndOpenGallery());

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(dialogView)
                .setCancelable(false)
                .create();

        // Nút tắt Nhanh X trên Đỉnh
        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(getContext())
                .setTitle("Cảnh Báo Tử Thần")
                .setMessage("Bạn có dứt khoát xóa sạch Dấu Vết của \n\n[" + existingProduct.getName() + "]\n\nvĩnh viễn không?")
                .setPositiveButton("Khẳng Định", (d, w) -> {
                    OrderManager.getInstance().deleteProductInfo(existingProduct);
                    filterProductList(etSearch != null ? etSearch.getText().toString() : "");
                    Toast.makeText(getContext(), "Đã Tiễn Đưa " + existingProduct.getName(), Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
        });

        btnSave.setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String costPriceStr = (etCostPrice != null && etCostPrice.getText() != null) ? etCostPrice.getText().toString().trim() : "0";
            String priceStr = etPrice.getText() != null ? etPrice.getText().toString().trim() : "";
            String qtyStr = etQuantity.getText() != null ? etQuantity.getText().toString().trim() : "";
            String catValue = etCat.getText() != null ? etCat.getText().toString().trim() : "Chưa phân loại";
            if (catValue.isEmpty()) catValue = "Chưa phân loại";

            if (name.isEmpty() || priceStr.isEmpty() || qtyStr.isEmpty() || costPriceStr.isEmpty()) {
                Toast.makeText(getContext(), "Cần Điền Sạch Các Lỗ Trống", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double costPrice = Double.parseDouble(costPriceStr);
                double price = Double.parseDouble(priceStr);
                int quantity = Integer.parseInt(qtyStr);
                
                if (existingProduct == null) {
                    String newId = "P-" + UUID.randomUUID().toString().substring(0, 5);
                    Product newProduct = new Product(newId, name, costPrice, price, quantity, catValue, tempImageUri);
                    OrderManager.getInstance().addNewProduct(newProduct);
                    Toast.makeText(getContext(), "Đã Phóng " + name + " Vào Kho", Toast.LENGTH_SHORT).show();
                } else {
                    existingProduct.setName(name);
                    existingProduct.setCostPrice(costPrice);
                    existingProduct.setPrice(price);
                    existingProduct.setStockQuantity(quantity);
                    existingProduct.setCategory(catValue);
                    existingProduct.setImageUri(tempImageUri);
                    OrderManager.getInstance().updateProductInfo(existingProduct);
                    android.widget.Toast.makeText(getContext(), "Cứu rỗi Dữ Liệu Thành Công!", android.widget.Toast.LENGTH_SHORT).show();
                }
                
                dialog.dismiss();
                productList = OrderManager.getInstance().getGlobalInventory();
                filterProductList(etSearch != null ? etSearch.getText().toString() : ""); // Tự động load lại
                setupCategoryChips(); // Refresh
                checkEmptyState();
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "Tiền hoặc Số gõ Kí Tự Hỏng", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private void showQuickStockInDialog(Product product) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_quick_stock_in, null);
        
        TextInputEditText etQty = dialogView.findViewById(R.id.etStockInQuantity);
        TextInputEditText etCost = dialogView.findViewById(R.id.etStockInCostPrice);
        Button btnSave = dialogView.findViewById(R.id.btnSaveStockIn);
        Button btnCancel = dialogView.findViewById(R.id.btnCancelStockIn);
        
        etCost.setText(String.valueOf((int)product.getCostPrice()));

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(dialogView)
                .setCancelable(false)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String qStr = etQty.getText() != null ? etQty.getText().toString().trim() : "";
            String cStr = etCost.getText() != null ? etCost.getText().toString().trim() : "";
            
            if (qStr.isEmpty() || cStr.isEmpty()) {
                Toast.makeText(getContext(), "Nhập Thiếu Thông Tin!", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                int addQ = Integer.parseInt(qStr);
                double newCost = Double.parseDouble(cStr);
                
                if (addQ <= 0) {
                    Toast.makeText(getContext(), "Máy Không Nhận Số Âm / Không", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Update Product
                product.setStockQuantity(product.getStockQuantity() + addQ);
                product.setCostPrice(newCost);
                OrderManager.getInstance().updateProductInfo(product);
                
                // Save Log
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
                String dateStr = sdf.format(new java.util.Date());
                String logId = "SL-" + UUID.randomUUID().toString().substring(0, 5);
                StockLog log = new StockLog(logId, product.getId(), addQ, newCost, dateStr);
                OrderManager.getInstance().addStockLog(log);
                
                Toast.makeText(getContext(), "Đã Bơm Thêm " + addQ + " Món Vào Kho!", Toast.LENGTH_SHORT).show();
                filterProductList(etSearch != null ? etSearch.getText().toString() : "");
                dialog.dismiss();
            } catch (Exception e) {
                Toast.makeText(getContext(), "Lỗi Định Dạng Số", Toast.LENGTH_SHORT).show();
            }
        });
        
        dialog.show();
    }

    private void showStockHistoryDialog(Product product) {
        List<StockLog> logs = OrderManager.getInstance().getStockLogs(product.getId());
        
        if (logs == null || logs.isEmpty()) {
            Toast.makeText(getContext(), "Chưa ghi nhận mãng nhập kho nào cho sản phẩm này!", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_stock_history, null);
        
        TextView tvTitle = dialogView.findViewById(R.id.tvStockHistoryTitle);
        tvTitle.setText("LỊCH SỬ KHO: " + product.getName().toUpperCase());
        
        RecyclerView rvLogs = dialogView.findViewById(R.id.recyclerViewStockHistory);
        rvLogs.setLayoutManager(new LinearLayoutManager(getContext()));
        rvLogs.setAdapter(new StockHistoryAdapter(logs));
        
        Button btnClose = dialogView.findViewById(R.id.btnStockHistoryClose);

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();

        btnClose.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }
}
