package com.example.banhang;

import android.Manifest;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class InvoiceDialogFragment extends DialogFragment {

    private String orderId;
    private View receiptView;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    public static InvoiceDialogFragment newInstance(String orderId) {
        InvoiceDialogFragment fragment = new InvoiceDialogFragment();
        Bundle args = new Bundle();
        args.putString("orderId", orderId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            orderId = getArguments().getString("orderId");
        }
        
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                saveReceiptAsImage();
            } else {
                Toast.makeText(getContext(), "Từ chối quyền! Không thể lưu hóa đơn.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Order order = OrderManager.getInstance().getOrderById(orderId);
        if (order == null) return null;

        LinearLayout masterLayout = new LinearLayout(getContext());
        masterLayout.setOrientation(LinearLayout.VERTICAL);
        masterLayout.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Nạp Template
        receiptView = inflater.inflate(R.layout.receipt_template, masterLayout, false);
        masterLayout.addView(receiptView);

        // Nút Lưu Ảnh
        Button btnSave = new Button(getContext());
        btnSave.setText("LƯU HÓA ĐƠN RA ẢNH");
        btnSave.setBackgroundColor(Color.parseColor("#1976D2"));
        btnSave.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        btnParams.setMargins(0, 16, 0, 0);
        btnSave.setLayoutParams(btnParams);
        btnSave.setOnClickListener(v -> checkPermissionAndSave());
        masterLayout.addView(btnSave);

        // Ánh Xạ Logic
        TextView tvStoreName = receiptView.findViewById(R.id.tvReceiptStoreName);
        TextView tvStoreAddress = receiptView.findViewById(R.id.tvReceiptStoreAddress);
        TextView tvStorePhone = receiptView.findViewById(R.id.tvReceiptStorePhone);
        
        TextView tvOrderId = receiptView.findViewById(R.id.tvReceiptOrderId);
        TextView tvDate = receiptView.findViewById(R.id.tvReceiptDate);
        TextView tvBase = receiptView.findViewById(R.id.tvReceiptBase);
        TextView tvTax = receiptView.findViewById(R.id.tvReceiptTax);
        TextView tvGrand = receiptView.findViewById(R.id.tvReceiptGrand);
        TextView tvNote = receiptView.findViewById(R.id.tvReceiptNote);
        LinearLayout llItems = receiptView.findViewById(R.id.llReceiptItems);

        // Kéo Database Lặng Từ SharedPreferences
        StoreConfigManager config = new StoreConfigManager(requireContext());
        tvStoreName.setText(config.getStoreName().toUpperCase());
        tvStoreAddress.setText("Địa chỉ: " + config.getStoreAddress());
        tvStorePhone.setText("SĐT: " + config.getStorePhone());

        // Bộ Format Dấu Chấm Việt Nam Hoàn Hảo Bảo Vệ Trên Mọi Locale
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,### đ", symbols);

        tvOrderId.setText("HÓA ĐƠN: " + order.getOrderId());
        tvDate.setText("Ngày: " + order.getOrderDate());
        tvBase.setText(df.format(order.getBaseTotal()));
        tvTax.setText(df.format(order.getTaxAmount()));
        tvGrand.setText(df.format(order.getGrandTotal()));

        if (order.getDiscountAmount() > 0) {
            View rlReceiptDiscount = receiptView.findViewById(R.id.rlReceiptDiscount);
            TextView tvReceiptDiscountLabel = receiptView.findViewById(R.id.tvReceiptDiscountLabel);
            TextView tvReceiptDiscount = receiptView.findViewById(R.id.tvReceiptDiscount);
            if (rlReceiptDiscount != null) {
                rlReceiptDiscount.setVisibility(View.VISIBLE);
                tvReceiptDiscountLabel.setText("Chiết khấu hạng " + order.getCustomerTier() + ":");
                tvReceiptDiscount.setText("-" + df.format(order.getDiscountAmount()));
            }
        }
        
        if (order.getCustomerPoints() > 0) {
            View rlReceiptPoints = receiptView.findViewById(R.id.rlReceiptPoints);
            TextView tvReceiptPoints = receiptView.findViewById(R.id.tvReceiptPoints);
            if (rlReceiptPoints != null) {
                rlReceiptPoints.setVisibility(View.VISIBLE);
                tvReceiptPoints.setText(String.format(Locale.getDefault(), "%,.0f", order.getCustomerPoints()));
            }
        }

        if (order.getNote() != null && !order.getNote().trim().isEmpty()) {
            tvNote.setVisibility(View.VISIBLE);
            tvNote.setText("Ghi chú: " + order.getNote());
        } else {
            tvNote.setVisibility(View.GONE);
        }

        // Sinh Layout Bằng Vòng Lặp Java Tránh Tải Chậm (Với Khuôn 5-1-3)
        for (CartItem item : order.getPurchasedItems()) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setWeightSum(9); // Tổng 9 phần
            row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8); // Tách dọc mỗi dòng

            // Cột Tên (5 Phần)
            TextView tName = new TextView(getContext());
            tName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 5f));
            tName.setText(item.getProduct().getName());
            tName.setTextColor(Color.BLACK);
            tName.setTextSize(12f);
            tName.setGravity(android.view.Gravity.START);

            // Cột SL (1 Phần)
            TextView tQty = new TextView(getContext());
            tQty.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tQty.setText(String.valueOf(item.getQuantity()));
            tQty.setTextColor(Color.BLACK);
            tQty.setGravity(android.view.Gravity.CENTER);
            tQty.setTextSize(12f);

            // Cột Tổng (3 Phần)
            TextView tTotal = new TextView(getContext());
            tTotal.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 3f));
            tTotal.setText(df.format(item.getTotalPrice()));
            tTotal.setTextColor(Color.BLACK);
            tTotal.setGravity(android.view.Gravity.END);
            tTotal.setTextSize(12f);

            row.addView(tName);
            row.addView(tQty);
            row.addView(tTotal);
            llItems.addView(row);
        }

        return masterLayout;
    }

    private void checkPermissionAndSave() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveReceiptAsImage();
        } else {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                saveReceiptAsImage();
            } else {
                requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }
    }

    private void saveReceiptAsImage() {
        receiptView.measure(
            View.MeasureSpec.makeMeasureSpec(receiptView.getWidth(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        receiptView.layout(0, 0, receiptView.getMeasuredWidth(), receiptView.getMeasuredHeight());

        Bitmap bitmap = Bitmap.createBitmap(receiptView.getMeasuredWidth(), receiptView.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        receiptView.draw(canvas);

        OutputStream fos = null;
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, orderId + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            
            Uri collection;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
                collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            } else {
                collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            }

            Uri imageUri = requireContext().getContentResolver().insert(collection, values);
            if (imageUri != null) {
                fos = requireContext().getContentResolver().openOutputStream(imageUri);
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
                if (fos != null) fos.close();
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear();
                    values.put(MediaStore.Images.Media.IS_PENDING, 0);
                    requireContext().getContentResolver().update(imageUri, values, null, null);
                }
                
                Toast.makeText(getContext(), "Đã lưu hóa đơn!", Toast.LENGTH_SHORT).show();
                
                try {
                    File cachePath = new File(requireContext().getCacheDir(), "images");
                    cachePath.mkdirs();
                    File imageFile = new File(cachePath, orderId + "_share.jpg");
                    FileOutputStream stream = new FileOutputStream(imageFile);
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream);
                    stream.close();

                    Uri contentUri = FileProvider.getUriForFile(requireContext(), "com.example.banhang.fileprovider", imageFile);

                    if (contentUri != null) {
                        Intent shareIntent = new Intent();
                        shareIntent.setAction(Intent.ACTION_SEND);
                        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        shareIntent.setDataAndType(contentUri, "image/jpeg");
                        shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                        startActivity(Intent.createChooser(shareIntent, "Gửi Hóa Đơn Qua..."));
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    Toast.makeText(getContext(), "Không thể chia sẻ: " + ex.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
            dismiss();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Bị kẹt dao cắt: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
