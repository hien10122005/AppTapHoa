package com.example.banhang;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class HistoryFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);
        
        RecyclerView rvHistory = view.findViewById(R.id.rvHistory);
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        
        List<Order> originalList = OrderManager.getInstance().getOrders();
        List<Order> displayList = new java.util.ArrayList<>(originalList);
        java.util.Collections.reverse(displayList);
        
        OrderHistoryAdapter adapter = new OrderHistoryAdapter(displayList, order -> {
            InvoiceDialogFragment dialog = InvoiceDialogFragment.newInstance(order.getOrderId());
            dialog.show(requireActivity().getSupportFragmentManager(), "InvoiceDialog");
        });
        rvHistory.setAdapter(adapter);

        return view;
    }
}
