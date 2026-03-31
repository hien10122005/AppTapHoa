package com.example.banhang;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomerFragment extends Fragment {

    private RecyclerView recyclerView;
    private CustomerAdapter adapter;
    private List<Customer> customerList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_customer, container, false);
        
        recyclerView = view.findViewById(R.id.recyclerViewCustomer);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        customerList = OrderManager.getInstance().getCustomers();
        adapter = new CustomerAdapter(customerList, (customer, position) -> {
            showCustomerDialog(customer, position);
        });
        recyclerView.setAdapter(adapter);

        EditText etSearch = view.findViewById(R.id.etSearchCustomer);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterCustomerList(s.toString());
            }
        });

        // Swipe To Delete Nắn Họng Dao Cạo Lưới
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false; 
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Customer cToDelete = adapter.getCustomerAt(position);
                    if (cToDelete != null) {
                        new AlertDialog.Builder(getContext())
                            .setTitle("Cảnh Báo Xóa Sạch Dấu Vết Khách")
                            .setMessage("Lệnh xóa " + cToDelete.getName() + " sẽ cắt đứt bộ nhớ Nợ và Điểm. Trảm?")
                            .setPositiveButton("Phê Chuẩn", (d, w) -> {
                                OrderManager.getInstance().deleteCustomer(cToDelete);
                                filterCustomerList(etSearch.getText().toString());
                                Toast.makeText(getContext(), "Đã Phi Tang " + cToDelete.getName(), Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Hủy", (d, w) -> {
                                adapter.notifyItemChanged(position);
                            })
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

        FloatingActionButton fab = view.findViewById(R.id.fabAddCustomer);
        fab.setOnClickListener(v -> showCustomerDialog(null, -1));

        return view;
    }
    
    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            View v = getView();
            String cs = "";
            if (v != null) {
                EditText et = v.findViewById(R.id.etSearchCustomer);
                cs = et.getText().toString();
            }
            filterCustomerList(cs);
        }
    }

    private void filterCustomerList(String text) {
        List<Customer> filteredList = new ArrayList<>();
        List<Customer> baseList = OrderManager.getInstance().getCustomers();
        
        if (text == null || text.trim().isEmpty()) {
            filteredList.addAll(baseList);
        } else {
            String q = text.toLowerCase().trim();
            for (Customer c : baseList) {
                if (c.getName().toLowerCase().contains(q) || c.getPhone().contains(q)) {
                    filteredList.add(c);
                }
            }
        }
        adapter.filterList(filteredList);
    }

    private void showCustomerDialog(@Nullable Customer existingCustomer, int position) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_customer, null);
        
        TextView tvTitle = dialogView.findViewById(R.id.tvDialogCustomerTitle);
        ImageButton btnClose = dialogView.findViewById(R.id.btnCloseCustomer);
        TextInputEditText etName = dialogView.findViewById(R.id.etCustomerName);
        TextInputEditText etPhone = dialogView.findViewById(R.id.etCustomerPhone);
        
        Button btnDelete = dialogView.findViewById(R.id.btnDeleteCustomer);
        Button btnCancel = dialogView.findViewById(R.id.btnCancelCustomer);
        Button btnSave = dialogView.findViewById(R.id.btnSaveCustomer);
        
        LinearLayout llDebtControl = dialogView.findViewById(R.id.llDebtControl);
        Button btnPayDebt = dialogView.findViewById(R.id.btnPayDebt);

        if (existingCustomer != null) {
            tvTitle.setText("HỒ SƠ KHÁCH HÀNG");
            etName.setText(existingCustomer.getName());
            etPhone.setText(existingCustomer.getPhone());
            
            btnSave.setText("CẬP NHẬT");
            btnDelete.setVisibility(View.VISIBLE);
            
            if (existingCustomer.getDebt() > 0) {
                llDebtControl.setVisibility(View.VISIBLE);
                btnPayDebt.setText("🔥 THU MÓN NỢ: " + String.format(java.util.Locale.US, "%,.0f đ", existingCustomer.getDebt()));
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(dialogView)
                .setCancelable(false)
                .create();

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        btnPayDebt.setOnClickListener(v -> {
            EditText etPay = new EditText(getContext());
            etPay.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            etPay.setHint("Nhập mệnh giá Khách Hàng Cầm Thu Nạp...");
            etPay.setPadding(40,40,40,40);
            
            new AlertDialog.Builder(getContext())
                .setTitle("Thu nợ Khách Mãi Mãi")
                .setView(etPay)
                .setPositiveButton("Cất Lịch Sử", (d, w) -> {
                    String val = etPay.getText().toString().trim();
                    if (!val.isEmpty()) {
                        try {
                            double payAmount = Double.parseDouble(val);
                            if (payAmount > existingCustomer.getDebt()) {
                                Toast.makeText(getContext(), "Máy Cấm: Định bòn lố Tiền của Khách à?", Toast.LENGTH_SHORT).show();
                            } else {
                                existingCustomer.setDebt(existingCustomer.getDebt() - payAmount);
                                OrderManager.getInstance().updateCustomer(existingCustomer);
                                Toast.makeText(getContext(), "Hạ Nợ Thành Công. Mạch Tiền Đã Cầm Cố!", Toast.LENGTH_SHORT).show();
                                filterCustomerList(((EditText) getView().findViewById(R.id.etSearchCustomer)).getText().toString());
                                dialog.dismiss();
                            }
                        } catch(Exception e){}
                    }
                })
                .setNegativeButton("Hủy Bỏ", null)
                .show();
        });

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(getContext())
                .setTitle("Xóa Khách Chìm")
                .setMessage("Dứt điểm cắt đôi dòng máu của Khách Hàng [" + existingCustomer.getName() + "]?")
                .setPositiveButton("Khẳng Định", (d, w) -> {
                    OrderManager.getInstance().deleteCustomer(existingCustomer);
                    filterCustomerList(((EditText) getView().findViewById(R.id.etSearchCustomer)).getText().toString());
                    Toast.makeText(getContext(), "Đã Bắn Khách Hàng Khỏi CSDL!", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Rút Lui", null)
                .show();
        });

        btnSave.setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(getContext(), "Hoàn Thành Đặc Tuyến Form Đi Quản Lý Ơi", Toast.LENGTH_SHORT).show();
                return;
            }

            if (existingCustomer == null) {
                String newId = "CUS-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
                Customer newC = new Customer(newId, name, phone, 0, 0, 0);
                OrderManager.getInstance().addCustomer(newC);
                Toast.makeText(getContext(), "Trạm Đã Đón Dòng Khách Trung Thành Mới", Toast.LENGTH_SHORT).show();
            } else {
                existingCustomer.setName(name);
                existingCustomer.setPhone(phone);
                OrderManager.getInstance().updateCustomer(existingCustomer);
                Toast.makeText(getContext(), "Khớp Nét Form Cứng!", Toast.LENGTH_SHORT).show();
            }
            
            filterCustomerList(((EditText) getView().findViewById(R.id.etSearchCustomer)).getText().toString());
            dialog.dismiss();
        });

        dialog.show();
    }
}
