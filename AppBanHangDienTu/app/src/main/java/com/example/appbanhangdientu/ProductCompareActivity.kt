package com.example.appbanhangdientu

import android.R
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.appbanhangdientu.data.MockProductData
import com.example.appbanhangdientu.databinding.ActivityProductCompareBinding
import com.example.appbanhangdientu.model.AiProduct
import java.text.DecimalFormat

class ProductCompareActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductCompareBinding
    private val products = MockProductData.products

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductCompareBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupSpinners()
    }

    private fun setupSpinners() {
        val productNames = products.map { "${it.name} (${it.category})" }
        val adapter = ArrayAdapter(this, R.layout.simple_spinner_dropdown_item, productNames)

        binding.spinnerProduct1.adapter = adapter
        binding.spinnerProduct2.adapter = adapter

        // Set default selections
        binding.spinnerProduct1.setSelection(0)
        binding.spinnerProduct2.setSelection(1.coerceAtMost(products.size - 1))

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateComparison()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerProduct1.onItemSelectedListener = listener
        binding.spinnerProduct2.onItemSelectedListener = listener

        updateComparison()
    }

    private fun updateComparison() {
        val pos1 = binding.spinnerProduct1.selectedItemPosition
        val pos2 = binding.spinnerProduct2.selectedItemPosition

        val p1 = products.getOrNull(pos1) ?: return
        val p2 = products.getOrNull(pos2) ?: return

        val formatter = DecimalFormat("#,###")

        with(binding) {
            tvTitle1.text = p1.name
            tvPrice1.text = "${formatter.format(p1.price)} VNĐ"
            tvCategory1.text = p1.category
            tvRating1.text = "🏷️ Tags: ${p1.tags}"
            tvDesc1.text = p1.specs

            tvTitle2.text = p2.name
            tvPrice2.text = "${formatter.format(p2.price)} VNĐ"
            tvCategory2.text = p2.category
            tvRating2.text = "🏷️ Tags: ${p2.tags}"
            tvDesc2.text = p2.specs
        }
    }
}
