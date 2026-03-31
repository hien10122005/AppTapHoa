package com.example.banhang;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class PosFragment extends Fragment {

    private RecyclerView rvProducts;
    private RecyclerView rvCart;
    private TextView tvEmptyPos;
    private PosProductAdapter productAdapter;
    private CartAdapter cartAdapter;
    
    private List<Product> productList;
    private List<CartItem> cartList;
    
    private TextView tvTotalItems, tvTax, tvFinalTotal;
    private TextView tvPosSelectedCustomer;
    
    private Customer selectedCustomer = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pos, container, false);
        
        rvProducts = view.findViewById(R.id.rvPosProducts);
        rvCart = view.findViewById(R.id.rvCart);
        tvEmptyPos = view.findViewById(R.id.tvEmptyPos);
        
        tvTotalItems = view.findViewById(R.id.tvTotalItems);
        tvTax = view.findViewById(R.id.tvTax);
        tvFinalTotal = view.findViewById(R.id.tvFinalTotal);
        tvPosSelectedCustomer = view.findViewById(R.id.tvPosSelectedCustomer);

        tvPosSelectedCustomer.setOnClickListener(v -> showCustomerPicker());

        EditText etSearch = view.findViewById(R.id.etSearchPos);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterPosProducts(s.toString());
            }
        });
        
        checkEmptyState();

        view.findViewById(R.id.btnCheckoutCash).setOnClickListener(v -> handleCheckout(true));
        view.findViewById(R.id.btnCheckoutDebt).setOnClickListener(v -> handleCheckout(false));

        initData();
        setupRecyclerViews();
        calculateTotal();

        return view;
    }
    
    private void showCustomerPicker() {
        List<Customer> customers = OrderManager.getInstance().getCustomers();
        
        java.util.Collections.sort(customers, (c1, c2) -> 
            Double.compare(c2.getPoints() + c2.getDebt(), c1.getPoints() + c1.getDebt())
        );
        
        String[] names = new String[customers.size() + 1];
        names[0] = "[+] THÊM KHÁCH MỚI";
        for (int i = 0; i < customers.size(); i++) {
            if (i == 0 && (customers.get(i).getPoints() > 0 || customers.get(i).getDebt() > 0)) {
                names[i + 1] = "[⭐ VIP] " + customers.get(i).getName() + " - " + customers.get(i).getPhone();
            } else {
                names[i + 1] = "Khách: " + customers.get(i).getName() + " - " + customers.get(i).getPhone();
            }
        }

        new android.app.AlertDialog.Builder(getContext())
            .setTitle("Bắt Tín Hiệu Khách Hàng")
            .setItems(names, (dialog, which) -> {
                if (which == 0) {
                    showQuickAddCustomerDialog();
                } else {
                    selectedCustomer = customers.get(which - 1);
                    tvPosSelectedCustomer.setText("🕵️ " + selectedCustomer.getName());
                    calculateTotal(); // Update discount immediately
                }
            })
            .setNegativeButton("Hủy Bỏ", null)
            .show();
    }

    private void showQuickAddCustomerDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        builder.setTitle("Thêm Khách Mới");

        android.widget.LinearLayout layout = new android.widget.LinearLayout(getContext());
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        final EditText etName = new EditText(getContext());
        etName.setHint("Tên khách hàng");
        layout.addView(etName);

        final EditText etPhone = new EditText(getContext());
        etPhone.setHint("Số điện thoại");
        etPhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        layout.addView(etPhone);

        builder.setView(layout);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            if (!name.isEmpty() && !phone.isEmpty()) {
                String newId = "CUS-" + System.currentTimeMillis();
                Customer newCustomer = new Customer(newId, name, phone, 0, 0, 0);
                OrderManager.getInstance().addCustomer(newCustomer);
                
                selectedCustomer = newCustomer;
                tvPosSelectedCustomer.setText("🕵️ " + newCustomer.getName());
                calculateTotal(); // Update discount immediately
                Toast.makeText(getContext(), "Đã thêm khách và chọn thành công!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Vui lòng nhập đủ thông tin!", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    private void handleCheckout(boolean isCash) {
        if (cartList.isEmpty()) {
            Toast.makeText(getContext(), "Giỏ hàng rỗng tếch! Hãy nhập Món trước khi đập máy.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isCash && selectedCustomer == null) {
            Toast.makeText(getContext(), "Máy Chém Gọi: Muốn Ký Nợ Phải Nêu Tên Khách Hàng!", Toast.LENGTH_LONG).show();
            return;
        }

        double totalItems = 0;
        double totalProfit = 0;
        for (CartItem item : cartList) {
            totalItems += item.getTotalPrice();
            totalProfit += (item.getProduct().getPrice() - item.getProduct().getCostPrice()) * item.getQuantity();
        }
        
        double discountAmount = 0;
        String customerTier = "";
        double customerPoints = 0;
        if (selectedCustomer != null) {
            customerTier = selectedCustomer.getMembershipTier();
            customerPoints = selectedCustomer.getPoints();
            
            StoreConfigManager config = new StoreConfigManager(requireContext());
            double rate = 0.0;
            if (customerTier.equals("KIM CƯƠNG")) rate = config.getTierDiamondDiscount() / 100.0;
            else if (customerTier.equals("VÀNG")) rate = config.getTierGoldDiscount() / 100.0;
            else if (customerTier.equals("BẠC")) rate = config.getTierSilverDiscount() / 100.0;
            
            discountAmount = totalItems * rate;
        }
        
        double tax = (totalItems - discountAmount) * 0.08;
        double finalTotal = (totalItems - discountAmount) + tax;
        
        String orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        String orderDate = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date());

        EditText etNote = getView() != null ? getView().findViewById(R.id.etOrderNote) : null;
        String note = (etNote != null) ? etNote.getText().toString().trim() : "";

        Order newOrder = new Order(orderId, orderDate, totalItems, tax, finalTotal, discountAmount, customerTier, customerPoints, new ArrayList<>(cartList), note);
        OrderManager.getInstance().addOrder(newOrder);

        // Trừ tồn kho mượt mà vĩnh cửu
        for (CartItem item : cartList) {
            OrderManager.getInstance().updateProductStock(item.getProduct().getId(), item.getQuantity());
        }

        if (selectedCustomer != null) {
            if (isCash) {
                double pointsEarned = finalTotal * 0.01;
                selectedCustomer.setPoints(selectedCustomer.getPoints() + pointsEarned);
                selectedCustomer.setTotalProfit(selectedCustomer.getTotalProfit() + totalProfit);
                OrderManager.getInstance().updateCustomer(selectedCustomer);
                Toast.makeText(getContext(), "Thanh Toán Mặt: Chuyển " + String.format(Locale.getDefault(), "%,.0f đ", pointsEarned) + " Điểm Tích Lũy Bền Vững!", Toast.LENGTH_LONG).show();
            } else {
                selectedCustomer.setDebt(selectedCustomer.getDebt() + finalTotal);
                selectedCustomer.setPoints(selectedCustomer.getPoints() + (finalTotal * 0.01)); // Vẫn tích điểm khi nợ cho máu
                selectedCustomer.setTotalProfit(selectedCustomer.getTotalProfit() + totalProfit);
                OrderManager.getInstance().updateCustomer(selectedCustomer);
                Toast.makeText(getContext(), "Đã Phóng " + String.format(Locale.getDefault(), "%,.0f đ", finalTotal) + " Vào Lưới Nợ Vĩnh Viễn!", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(getContext(), "Phát Lệnh Tiền Mặt Mượt Mà Sang Trọng!", Toast.LENGTH_SHORT).show();
        }

        cartList.clear();
        cartAdapter.notifyDataSetChanged();
        checkEmptyState();
        
        selectedCustomer = null;
        tvPosSelectedCustomer.setText("[🕵️ CHƯA CHỌN KHÁCH]");
        
        if (getView() != null) {
            EditText etSearch = getView().findViewById(R.id.etSearchPos);
            filterPosProducts(etSearch.getText().toString());
            if (etNote != null) etNote.setText("");
            
            View llPosDiscount = getView().findViewById(R.id.llPosDiscount);
            if (llPosDiscount != null) llPosDiscount.setVisibility(View.GONE);
        }
        
        calculateTotal();
    }
    
    @Override
    public void onResume() {
        super.onResume();
        if (productAdapter != null) {
            View v = getView();
            String currentSearch = "";
            if (v != null) {
                EditText et = v.findViewById(R.id.etSearchPos);
                currentSearch = et.getText().toString();
            }
            filterPosProducts(currentSearch);
        }
    }

    private void filterPosProducts(String text) {
        List<Product> filteredList = new ArrayList<>();
        List<Product> baseList = OrderManager.getInstance().getGlobalInventory();
        
        if (text == null || text.trim().isEmpty()) {
            filteredList.addAll(baseList);
        } else {
            String q = text.toLowerCase().trim();
            for (Product p : baseList) {
                if (p.getName().toLowerCase().contains(q)) {
                    filteredList.add(p);
                }
            }
        }
        productAdapter.filterList(filteredList);
        checkEmptyState();
    }

    private void initData() {
        productList = OrderManager.getInstance().getGlobalInventory();
        cartList = new ArrayList<>();
    }

    private void setupRecyclerViews() {
        rvProducts.setLayoutManager(new GridLayoutManager(getContext(), 2));
        productAdapter = new PosProductAdapter(productList, product -> {
            addToCart(product);
        });
        rvProducts.setAdapter(productAdapter);
        checkEmptyState();

        rvCart.setLayoutManager(new LinearLayoutManager(getContext()));
        cartAdapter = new CartAdapter(cartList, new CartAdapter.OnCartChangeListener() {
            @Override
            public void onQuantityChanged(int position, int newQuantity) {
                cartList.get(position).setQuantity(newQuantity);
                cartAdapter.notifyItemChanged(position);
                calculateTotal();
            }

            @Override
            public void onItemRemoved(int position) {
                cartList.remove(position);
                cartAdapter.notifyItemRemoved(position);
                cartAdapter.notifyItemRangeChanged(position, cartList.size());
                calculateTotal();
            }
        });
        rvCart.setAdapter(cartAdapter);
    }

    private void addToCart(Product product) {
        if (product.getStockQuantity() <= 0) {
            Toast.makeText(getContext(), "Chóe Sạch! Không Còn Hàng Thổ Nhả Được!", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean found = false;
        for (int i = 0; i < cartList.size(); i++) {
            CartItem item = cartList.get(i);
            if (item.getProduct().getId().equals(product.getId())) {
                if (item.getQuantity() + 1 > product.getStockQuantity()) {
                    Toast.makeText(getContext(), "Chặn Cửa Giam Giữ: Vượt Khoan!", Toast.LENGTH_SHORT).show();
                    return;
                }
                item.setQuantity(item.getQuantity() + 1);
                cartAdapter.notifyItemChanged(i);
                found = true;
                break;
            }
        }
        
        if (!found) {
            cartList.add(new CartItem(product, 1));
            cartAdapter.notifyItemInserted(cartList.size() - 1);
            rvCart.scrollToPosition(cartList.size() - 1);
        }
        
        calculateTotal();
    }

    private void calculateTotal() {
        double totalItems = 0;
        for (CartItem item : cartList) {
            totalItems += item.getTotalPrice();
        }
        
        double discountAmount = 0;
        if (selectedCustomer != null) {
            String tier = selectedCustomer.getMembershipTier();
            StoreConfigManager config = new StoreConfigManager(requireContext());
            double rate = 0.0;
            if (tier.equals("KIM CƯƠNG")) rate = config.getTierDiamondDiscount() / 100.0;
            else if (tier.equals("VÀNG")) rate = config.getTierGoldDiscount() / 100.0;
            else if (tier.equals("BẠC")) rate = config.getTierSilverDiscount() / 100.0;
            
            discountAmount = totalItems * rate;
        }
        
        double tax = (totalItems - discountAmount) * 0.08;
        double finalTotal = (totalItems - discountAmount) + tax;
        
        tvTotalItems.setText(String.format(Locale.getDefault(), "%,.0f đ", totalItems));
        tvTax.setText(String.format(Locale.getDefault(), "%,.0f đ", tax));
        tvFinalTotal.setText(String.format(Locale.getDefault(), "%,.0f đ", finalTotal));
        
        if (getView() != null) {
            View llPosDiscount = getView().findViewById(R.id.llPosDiscount);
            TextView tvPosDiscountLabel = getView().findViewById(R.id.tvPosDiscountLabel);
            TextView tvPosDiscountAmount = getView().findViewById(R.id.tvPosDiscountAmount);
            
            if (llPosDiscount != null && tvPosDiscountLabel != null && tvPosDiscountAmount != null) {
                if (discountAmount > 0) {
                    llPosDiscount.setVisibility(View.VISIBLE);
                    tvPosDiscountLabel.setText(String.format(Locale.getDefault(), "Chiết khấu (%s):", selectedCustomer.getMembershipTier()));
                    tvPosDiscountAmount.setText(String.format(Locale.getDefault(), "-%,.0f đ", discountAmount));
                } else {
                    llPosDiscount.setVisibility(View.GONE);
                }
            }
        }
    }
}
