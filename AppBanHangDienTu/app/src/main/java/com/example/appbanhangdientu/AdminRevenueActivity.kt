
package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Toast
import com.example.appbanhangdientu.databinding.ActivityAdminRevenueBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class AdminRevenueActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminRevenueBinding

    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminRevenueBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backBtn.setOnClickListener { finish() }
    }

    override fun onStart() {
        super.onStart()

        listener = FirebaseFirestore.getInstance()
            .collection("orders")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    Toast.makeText(
                        this,
                        "Lỗi: ${error.message}",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addSnapshotListener
                }

                val documents = snapshot?.documents ?: emptyList()

                val completedOrders = documents.filter {

                    it.getString("status") == "Hoàn thành" &&
                            it.getString("paymentStatus") == "Đã thanh toán"
                }

                val revenue = completedOrders.sumOf {
                    it.getDouble("totalPrice") ?: 0.0
                }

                val formatter = NumberFormat.getCurrencyInstance(
                    Locale("vi", "VN")
                )

                binding.totalRevenueTxt.text =
                    formatter.format(revenue)

                binding.totalOrdersTxt.text =
                    "${documents.size} Đơn"
            }
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }
}
