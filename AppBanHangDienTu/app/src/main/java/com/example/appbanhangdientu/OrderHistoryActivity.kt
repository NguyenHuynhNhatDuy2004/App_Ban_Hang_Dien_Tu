package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.OrderHistoryAdapter
import com.example.appbanhangdientu.data.AdminMockData
import com.example.appbanhangdientu.databinding.ActivityOrderHistoryBinding

class OrderHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderHistoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val orders = AdminMockData.orders
        val adapter = OrderHistoryAdapter(orders) { order ->
            Toast.makeText(
                this,
                "Đơn hàng ${order.id}: Trạng thái '${order.status}'",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.rvOrderHistory.apply {
            layoutManager = LinearLayoutManager(this@OrderHistoryActivity)
            this.adapter = adapter
        }
    }
}
