package com.example.banhang;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class DashboardFragment extends Fragment {

    private TextView tvTotalOrders;
    private TextView tvTotalRevenue;
    private TextView tvTotalTax;
    private TextView tvTotalProfit;
    private PieChart pieChart;
    private BarChart barChart;
    private com.google.android.material.switchmaterial.SwitchMaterial switchChartMode;
    private ChipGroup chipGroupTimeFilter;
    private LinearLayout llTopProductsContainer;
    private LinearLayout llTopCustomersContainer;
    private LinearLayout llSlowMovingContainer;
    
    // Rổ Dữ Liệu Bộ Lọc Vĩnh Xóa Data Tạm
    private List<Order> currentFilteredOrders = new ArrayList<>();

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> backupLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    android.net.Uri uri = result.getData().getData();
                    if (uri != null && getContext() != null) {
                        boolean ok = BackupManager.backupDatabase(getContext(), uri);
                        if (ok) {
                            Toast.makeText(getContext(), "✅ Đã trích xuất Bản Sao Lưu CSDL thành công!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), "❌ Lỗi: Không thể xuất Dữ Liệu!", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> restoreLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    android.net.Uri uri = result.getData().getData();
                    if (uri != null && getContext() != null) {
                        boolean ok = BackupManager.restoreDatabase(getContext(), uri);
                        if (ok) {
                            Toast.makeText(getContext(), "🔄 Tái tạo Dữ Liệu Thành Công! Ứng dụng sẽ tự đóng để dọn dẹp bộ nhớ.", Toast.LENGTH_LONG).show();
                            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                                System.exit(0);
                            }, 2500);
                        } else {
                            Toast.makeText(getContext(), "❌ Lỗi Phục Hồi: File không hợp lệ hoặc hỏng!", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        tvTotalOrders = view.findViewById(R.id.tvTotalOrders);
        tvTotalRevenue = view.findViewById(R.id.tvTotalRevenue);
        tvTotalTax = view.findViewById(R.id.tvTotalTax);
        tvTotalProfit = view.findViewById(R.id.tvTotalProfit);
        pieChart = view.findViewById(R.id.pieChart);
        barChart = view.findViewById(R.id.barChart_revenue);
        switchChartMode = view.findViewById(R.id.switchChartMode);
        chipGroupTimeFilter = view.findViewById(R.id.chipGroupTimeFilter);
        llTopProductsContainer = view.findViewById(R.id.llTopProductsContainer);
        llTopCustomersContainer = view.findViewById(R.id.llTopCustomersContainer);
        llSlowMovingContainer = view.findViewById(R.id.llSlowMovingContainer);

        if (switchChartMode != null) {
            switchChartMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                drawRealBarChart(currentFilteredOrders);
            });
        }

        view.findViewById(R.id.btnViewHistory).setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, new HistoryFragment())
                .addToBackStack(null)
                .commit();
        });

        view.findViewById(R.id.btnSettings).setOnClickListener(v -> showSettingsDialog());

        // Kích Hoạt Nút Trạm Tàu Tròn Excel Xuất Khẩu
        view.findViewById(R.id.btnExportCSV).setOnClickListener(v -> exportCSV());

        view.findViewById(R.id.btnBackupData).setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.setType("application/octet-stream");
            intent.putExtra(android.content.Intent.EXTRA_TITLE, "banhang_backup.db");
            backupLauncher.launch(intent);
        });

        view.findViewById(R.id.btnRestoreData).setOnClickListener(v -> {
            android.widget.EditText input = new android.widget.EditText(getContext());
            input.setHint("Nhập DONG Y vào đây");
            input.setPadding(40, 40, 40, 40);
            
            android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(getContext())
                .setTitle("🚨 CẢNH BÁO TẠO HÓA")
                .setMessage("Dữ liệu cũ hiện tại sẽ bị xóa đè.\n\nHãy nhập chữ 'DONG Y' (không dấu) để Mở File Phục Hồi.")
                .setView(input)
                .setPositiveButton("TIẾN HÀNH đè", (d, w) -> {
                    // Backup dữ liệu trước khi Restore để còn đường lui
                    boolean ok = BackupManager.autoBackupBeforeRestore(requireContext());
                    if (ok) {
                        Toast.makeText(getContext(), "Đã tự động lưu sao lưu tạm thời tại thư mục Download", Toast.LENGTH_LONG).show();
                    }
                    
                    android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    restoreLauncher.launch(intent);
                })
                .setNegativeButton("Hủy Khẩn Cấp", null)
                .create();
            
            dialog.show();
            
            // Khóa nút Positive mặc định, bắt buộc nhập đúng DONG Y
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            
            input.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String str = s.toString().trim().toUpperCase();
                    dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setEnabled(str.equals("DONG Y"));
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });
        });

        setupPieChartBasic();
        setupBarChartBasic();
        
        // Mạch Lắng Nghe Máy Lọc ChipGroup Bắn Phễu Thời Gian
        chipGroupTimeFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            applyTimeFilter();
        });
        
        // Gắn Chip Mặc Định Load Data Toàn Thời Gian
        chipGroupTimeFilter.check(R.id.chipAll);

        return view;
    }

    private void showSettingsDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_store_settings, null);
        
        com.google.android.material.textfield.TextInputEditText etName = dialogView.findViewById(R.id.etStoreName);
        com.google.android.material.textfield.TextInputEditText etAddress = dialogView.findViewById(R.id.etStoreAddress);
        com.google.android.material.textfield.TextInputEditText etPhone = dialogView.findViewById(R.id.etStorePhone);
        
        com.google.android.material.textfield.TextInputEditText etTierSilver = dialogView.findViewById(R.id.etTierSilver);
        com.google.android.material.textfield.TextInputEditText etTierGold = dialogView.findViewById(R.id.etTierGold);
        com.google.android.material.textfield.TextInputEditText etTierDiamond = dialogView.findViewById(R.id.etTierDiamond);
        
        StoreConfigManager config = new StoreConfigManager(requireContext());
        etName.setText(config.getStoreName());
        etAddress.setText(config.getStoreAddress());
        etPhone.setText(config.getStorePhone());
        
        etTierSilver.setText(String.valueOf(config.getTierSilverDiscount()));
        etTierGold.setText(String.valueOf(config.getTierGoldDiscount()));
        etTierDiamond.setText(String.valueOf(config.getTierDiamondDiscount()));
        
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(getContext())
                .setView(dialogView)
                .setCancelable(false)
                .create();

        dialogView.findViewById(R.id.btnCloseSettings).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnCancelSettings).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btnSaveSettings).setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String address = etAddress.getText() != null ? etAddress.getText().toString().trim() : "";
            String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
            
            if (name.isEmpty() || address.isEmpty() || phone.isEmpty()) {
                android.widget.Toast.makeText(getContext(), "Cấm để lọt lỗ hổng khoảng trắng!", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            
            try {
                String strSilver = etTierSilver.getText() != null ? etTierSilver.getText().toString().trim() : "";
                String strGold = etTierGold.getText() != null ? etTierGold.getText().toString().trim() : "";
                String strDiamond = etTierDiamond.getText() != null ? etTierDiamond.getText().toString().trim() : "";
                
                if (!strSilver.isEmpty()) config.setTierSilverDiscount(Integer.parseInt(strSilver));
                if (!strGold.isEmpty()) config.setTierGoldDiscount(Integer.parseInt(strGold));
                if (!strDiamond.isEmpty()) config.setTierDiamondDiscount(Integer.parseInt(strDiamond));
            } catch (NumberFormatException e) {
                android.widget.Toast.makeText(getContext(), "Chiết khấu phải là số nguyên (%), vui lòng nhập lại!", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            
            config.setStoreName(name);
            config.setStoreAddress(address);
            config.setStorePhone(phone);
            
            android.widget.Toast.makeText(getContext(), "Đã Đóng Đinh Sự Cố Định Quán Mới!", android.widget.Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        
        dialog.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        applyTimeFilter();
    }
    
    // Động Cơ Lọc Thời Gian Toán Học Cực Gắt
    private void applyTimeFilter() {
        List<Order> allOrders = OrderManager.getInstance().getOrders();
        currentFilteredOrders.clear();
        
        int checkedId = chipGroupTimeFilter.getCheckedChipId();
        
        Calendar calNow = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        
        for (Order order : allOrders) {
            try {
                Date orderD = sdf.parse(order.getOrderDate());
                if (orderD == null) continue;
                
                Calendar calOrder = Calendar.getInstance();
                calOrder.setTime(orderD);
                
                if (checkedId == R.id.chipToday) {
                    if (calNow.get(Calendar.YEAR) == calOrder.get(Calendar.YEAR) &&
                        calNow.get(Calendar.DAY_OF_YEAR) == calOrder.get(Calendar.DAY_OF_YEAR)) {
                        currentFilteredOrders.add(order);
                    }
                } else if (checkedId == R.id.chip7Days) {
                    long diff = calNow.getTimeInMillis() - calOrder.getTimeInMillis();
                    long days = diff / (24 * 60 * 60 * 1000);
                    if (days <= 7 && days >= 0) {
                        currentFilteredOrders.add(order);
                    }
                } else if (checkedId == R.id.chipMonth) {
                    if (calNow.get(Calendar.YEAR) == calOrder.get(Calendar.YEAR) &&
                        calNow.get(Calendar.MONTH) == calOrder.get(Calendar.MONTH)) {
                        currentFilteredOrders.add(order);
                    }
                } else {
                    currentFilteredOrders.add(order);
                }
            } catch (Exception e) {
                // Nhét lén Các Data Lỗi Date Định Dạng Vào All Chống Đổ Nát Code Cũ
                if (checkedId == R.id.chipAll || checkedId == View.NO_ID) {
                    currentFilteredOrders.add(order);
                }
            }
        }
        
        // Bắt đầu Rải Bê Tông Sàn Phẳng Ra UI
        updateDashboardStatistics(currentFilteredOrders);
    }
    
    // Mũi Khoan Lõi 1: Tổng Số Hiển Hình
    private void updateDashboardStatistics(List<Order> orders) {
        double totalGrand = 0;
        double totalBase = 0;
        double totalTax = 0;
        double totalProfit = 0;
        
        Map<String, Integer> productSales = new HashMap<>(); // For Top 3
        Map<String, Float> categoryRevenue = new HashMap<>(); // For Pie Chart

        for (Order order : orders) {
            totalGrand += order.getGrandTotal();
            totalBase += order.getBaseTotal();
            totalTax += order.getTaxAmount();
            
            if (order.getPurchasedItems() != null) {
                for (CartItem item : order.getPurchasedItems()) {
                    String pName = item.getProduct().getName();
                    productSales.put(pName, productSales.getOrDefault(pName, 0) + item.getQuantity());
                    
                    String cat = item.getProduct().getCategory();
                    if (cat == null || cat.trim().isEmpty()) cat = "Chưa phân loại";
                    float rev = (float)(item.getProduct().getPrice() * item.getQuantity());
                    categoryRevenue.put(cat, categoryRevenue.getOrDefault(cat, 0f) + rev);
                    
                    totalProfit += (item.getProduct().getPrice() - item.getProduct().getCostPrice()) * item.getQuantity();
                }
            }
        }

        if (tvTotalOrders != null) tvTotalOrders.setText(String.format(Locale.getDefault(), "%,.0f đ", totalGrand));
        if (tvTotalRevenue != null) tvTotalRevenue.setText(String.format(Locale.getDefault(), "%,.0f đ", totalBase));
        if (tvTotalTax != null) tvTotalTax.setText(String.format(Locale.getDefault(), "%,.0f đ", totalTax));
        if (tvTotalProfit != null) tvTotalProfit.setText(String.format(Locale.getDefault(), "%,.0f đ", totalProfit));

        drawPieChart(categoryRevenue);
        drawRealBarChart(orders);
        renderTop3Products(productSales);
        renderTop3Customers();
        renderSlowMovingProducts(orders);
    }

    // Mũi Khoan Lõi 2: Thuật Toán Sort Ép Kiểu Map Ra Bảng Vàng
    private void renderTop3Products(Map<String, Integer> productSales) {
        llTopProductsContainer.removeAllViews();
        
        if (productSales.isEmpty()) {
            TextView tvEmpty = new TextView(getContext());
            tvEmpty.setText("Dòng Tiền Đang Nằm Bất Động...");
            tvEmpty.setTextColor(Color.GRAY);
            llTopProductsContainer.addView(tvEmpty);
            return;
        }

        List<Map.Entry<String, Integer>> sortedList = new ArrayList<>(productSales.entrySet());
        // Quét Quăng Đuôi Sort Giảm Dần Khẳng Định Cấp Bậc
        Collections.sort(sortedList, (a, b) -> b.getValue().compareTo(a.getValue()));

        int count = 0;
        String[] medals = {"🥇", "🥈", "🥉"};
        
        for (Map.Entry<String, Integer> entry : sortedList) {
            if (count >= 3) break;
            
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);
            
            TextView tvName = new TextView(getContext());
            tvName.setText(medals[count] + "   " + entry.getKey());
            tvName.setTextColor(Color.parseColor("#333333"));
            tvName.setTextSize(15f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            
            TextView tvQty = new TextView(getContext());
            tvQty.setText("Đã Bán: " + entry.getValue());
            tvQty.setTextColor(Color.parseColor("#E65100"));
            tvQty.setTextSize(14f);
            tvQty.setTypeface(null, android.graphics.Typeface.BOLD);
            
            row.addView(tvName);
            row.addView(tvQty);
            
            llTopProductsContainer.addView(row);
            
            count++;
        }
    }

    private void renderTop3Customers() {
        if (llTopCustomersContainer == null) return;
        llTopCustomersContainer.removeAllViews();
        List<Customer> allCust = OrderManager.getInstance().getCustomers();
        if (allCust == null || allCust.isEmpty()) return;
        
        List<Customer> validCust = new ArrayList<>();
        for (Customer c : allCust) {
            if (c.getTotalProfit() > 0) validCust.add(c);
        }
        
        if (validCust.isEmpty()) {
            TextView tvEmpty = new TextView(getContext());
            tvEmpty.setText("Chưa có Dòng Tiền Lợi Nhuận Từ Khách Hàng...");
            tvEmpty.setTextColor(Color.GRAY);
            llTopCustomersContainer.addView(tvEmpty);
            return;
        }
        
        Collections.sort(validCust, (a, b) -> Double.compare(b.getTotalProfit(), a.getTotalProfit()));
        
        int count = 0;
        String[] medals = {"🥇", "🥈", "🥉"};
        
        for (Customer c : validCust) {
            if (count >= 3) break;
            
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);
            
            TextView tvName = new TextView(getContext());
            tvName.setText(medals[count] + "   " + c.getName());
            tvName.setTextColor(Color.parseColor("#333333"));
            tvName.setTextSize(15f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            
            TextView tvProfit = new TextView(getContext());
            tvProfit.setText(String.format(Locale.getDefault(), "+ %,.0f đ", c.getTotalProfit()));
            tvProfit.setTextColor(Color.parseColor("#1B5E20"));
            tvProfit.setTextSize(14f);
            tvProfit.setTypeface(null, android.graphics.Typeface.BOLD);
            
            row.addView(tvName);
            row.addView(tvProfit);
            
            llTopCustomersContainer.addView(row);
            
            count++;
        }
    }

    private void renderSlowMovingProducts(List<Order> orders) {
        if (llSlowMovingContainer == null) return;
        llSlowMovingContainer.removeAllViews();
        
        List<Product> allProducts = OrderManager.getInstance().getGlobalInventory();
        if (allProducts == null || allProducts.isEmpty()) return;
        
        java.util.Set<String> soldProductIds = new java.util.HashSet<>();
        long thirtyDaysMs = 30L * 24 * 60 * 60 * 1000;
        long now = System.currentTimeMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        
        for (Order o : orders) {
            try {
                Date d = sdf.parse(o.getOrderDate());
                if (d != null) {
                    if (now - d.getTime() <= thirtyDaysMs) {
                        if (o.getPurchasedItems() != null) {
                            for (CartItem item : o.getPurchasedItems()) {
                                soldProductIds.add(item.getProduct().getId());
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        
        List<Product> slowItems = new ArrayList<>();
        for (Product p : allProducts) {
            if (p.getStockQuantity() > 0 && !soldProductIds.contains(p.getId())) {
                slowItems.add(p);
            }
        }
        
        if (slowItems.isEmpty()) {
            TextView tvEmpty = new TextView(getContext());
            tvEmpty.setText("Tuyệt vời! Không có mặt hàng nào ế trong 30 ngày qua.");
            tvEmpty.setTextColor(Color.parseColor("#388E3C"));
            tvEmpty.setTypeface(null, android.graphics.Typeface.ITALIC);
            llSlowMovingContainer.addView(tvEmpty);
            return;
        }
        
        Collections.sort(slowItems, (a, b) -> Integer.compare(b.getStockQuantity(), a.getStockQuantity()));
        
        for (Product p : slowItems) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 12, 0, 12);
            
            TextView tvName = new TextView(getContext());
            tvName.setText("⚠️ " + p.getName());
            tvName.setTextColor(Color.parseColor("#424242"));
            tvName.setTextSize(14f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            
            TextView tvQty = new TextView(getContext());
            tvQty.setText("Tồn: " + p.getStockQuantity());
            tvQty.setTextColor(Color.parseColor("#F44336"));
            tvQty.setTextSize(14f);
            tvQty.setTypeface(null, android.graphics.Typeface.BOLD);
            
            row.addView(tvName);
            row.addView(tvQty);
            
            llSlowMovingContainer.addView(row);
        }
    }

    // Mũi Khoan Lõi 3: Xuất Xưởng Lên Cụm Cổng Download File Csv
    private void exportCSV() {
        if (currentFilteredOrders.isEmpty()) {
            Toast.makeText(getContext(), "Thống Lỗi: Khống có File Hóa Đơn Trống để thả ra Excel!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Chỉ Đích Tới Cáp Tải Download Trên Máy Cục Bộ An Toàn
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            String timestamp = new SimpleDateFormat("dd_MM_yyyy__HH_mm", Locale.getDefault()).format(new Date());
            String fileName = "BaoCao_DoanhThu_BanHang_" + timestamp + ".csv";
            File file = new File(downloadsDir, fileName);

            FileWriter writer = new FileWriter(file);
            writer.append("Mã Đơn Tách,Ngày Khớp Nợ,Tổng Thu Mệnh Giá (VND),Tiền Thuế VAT (VND),Doanh Thu Ròng (VND),Tổng Giá Vốn (VND),Lợi Nhuận Thuần (VND)\n");

            for (Order o : currentFilteredOrders) {
                writer.append(o.getOrderId()).append(",");
                writer.append(o.getOrderDate()).append(",");
                writer.append(String.format(Locale.US, "%.0f", o.getGrandTotal())).append(",");
                writer.append(String.format(Locale.US, "%.0f", o.getTaxAmount())).append(",");
                writer.append(String.format(Locale.US, "%.0f", o.getBaseTotal())).append(",");
                
                double cost = 0;
                double profit = 0;
                if (o.getPurchasedItems() != null) {
                    for (CartItem item : o.getPurchasedItems()) {
                        cost += item.getProduct().getCostPrice() * item.getQuantity();
                        profit += (item.getProduct().getPrice() - item.getProduct().getCostPrice()) * item.getQuantity();
                    }
                }
                writer.append(String.format(Locale.US, "%.0f", cost)).append(",");
                writer.append(String.format(Locale.US, "%.0f", profit)).append("\n");
            }
            writer.flush();
            writer.close();

            Toast.makeText(getContext(), "✅ Tỏa Excel: Báo Cáo Kế Toán Đã Nhả An Toàn Vào Thư Mục Download!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Lỗi Tuột File: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // Cơ Giới Phần Đồ Hoạ Chart Bar Trực Diện
    private void setupBarChartBasic() {
        if (barChart == null) return;
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setDrawBarShadow(false);
        barChart.setDrawValueAboveBar(true);
        barChart.setPinchZoom(false);
        barChart.setDoubleTapToZoomEnabled(false);
        
        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        
        YAxis leftAxis = barChart.getAxisLeft();
        leftAxis.setDrawGridLines(false);
        leftAxis.setAxisMinimum(0f);
        
        barChart.getAxisRight().setEnabled(false);
        
        Legend legend = barChart.getLegend();
        legend.setEnabled(false);
    }

    private void drawRealBarChart(List<Order> orders) {
        if (barChart == null) return;
        if (orders.isEmpty()) {
            barChart.clear();
            return;
        }

        // Tạo Ống Lọc Ngày Không Điểm Số Lẫn Lộn
        Map<String, Double> dailyRevenue = new TreeMap<>();
        SimpleDateFormat sdfFull = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        SimpleDateFormat sdfKey = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        SimpleDateFormat sdfLabel = new SimpleDateFormat("dd/MM", Locale.getDefault());

        Map<String, String> keyToLabel = new HashMap<>();
        boolean isProfitMode = switchChartMode != null && switchChartMode.isChecked();

        for (Order o : orders) {
            try {
                Date d = sdfFull.parse(o.getOrderDate());
                if (d != null) {
                    String k = sdfKey.format(d);
                    String l = sdfLabel.format(d);
                    keyToLabel.put(k, l);
                    
                    double finalVal = isProfitMode ? 0 : o.getGrandTotal();
                    if (isProfitMode) {
                        if (o.getPurchasedItems() != null) {
                            for (CartItem item : o.getPurchasedItems()) {
                                finalVal += (item.getProduct().getPrice() - item.getProduct().getCostPrice()) * item.getQuantity();
                            }
                        }
                    }
                    dailyRevenue.put(k, dailyRevenue.getOrDefault(k, 0.0) + finalVal);
                }
            } catch (Exception ignored) {}
        }
        
        ArrayList<BarEntry> entries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        
        int i = 0;
        for (Map.Entry<String, Double> entry : dailyRevenue.entrySet()) {
            entries.add(new BarEntry(i, entry.getValue().floatValue()));
            labels.add(keyToLabel.get(entry.getKey()));
            i++;
        }

        BarDataSet dataSet = new BarDataSet(entries, isProfitMode ? "Lợi Nhuận Thực Tế" : "Doanh Thu Đơn Thực");
        dataSet.setColors(isProfitMode ? new int[]{Color.parseColor("#388E3C")} : ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(Color.DKGRAY);
        
        BarData data = new BarData(dataSet);
        data.setBarWidth(0.6f);
        
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.setData(data);
        barChart.animateY(1500);
        barChart.invalidate();
    }

    private void setupPieChartBasic() {
        pieChart.setUsePercentValues(false);
        pieChart.getDescription().setEnabled(false);
        pieChart.setExtraOffsets(5, 10, 5, 20);
        pieChart.setDragDecelerationFrictionCoef(0.95f);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setTransparentCircleColor(Color.WHITE);
        pieChart.setTransparentCircleAlpha(110);
        pieChart.setHoleRadius(40f);
        pieChart.setTransparentCircleRadius(45f);
        pieChart.setDrawCenterText(true);
        pieChart.setRotationAngle(0);
        pieChart.setRotationEnabled(true);
        pieChart.setHighlightPerTapEnabled(true);
        
        Legend legend = pieChart.getLegend();
        legend.setEnabled(true);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setWordWrapEnabled(true);
    }

    private void drawPieChart(Map<String, Float> categoryRevenue) {
        if (categoryRevenue.isEmpty()) {
            pieChart.clear();
            return;
        }

        ArrayList<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Float> entry : categoryRevenue.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);

        ArrayList<Integer> colors = new ArrayList<>();
        for (int c : ColorTemplate.PASTEL_COLORS) colors.add(c);
        for (int c : ColorTemplate.MATERIAL_COLORS) colors.add(c);
        dataSet.setColors(colors);

        PieData data = new PieData(dataSet);
        data.setValueTextSize(14f);
        data.setValueTextColor(Color.DKGRAY);
        data.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format(Locale.getDefault(), "%,.0f đ", value);
            }
        });
        
        pieChart.setData(data);
        pieChart.setCenterText("Nhóm Ngành");
        pieChart.setCenterTextSize(16f);
        pieChart.animateY(1000);
        pieChart.invalidate();
    }
}
