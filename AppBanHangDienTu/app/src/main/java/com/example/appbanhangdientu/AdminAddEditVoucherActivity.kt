package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Toast
import com.example.appbanhangdientu.data.AdminVoucherRepository
import com.example.appbanhangdientu.databinding.ActivityAdminAddEditVoucherBinding
import com.example.appbanhangdientu.model.Voucher
import com.google.firebase.firestore.FirebaseFirestore

class AdminAddEditVoucherActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminAddEditVoucherBinding
    private var voucherCode: String? = null
    private var isEditing = false
    private var isSaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminAddEditVoucherBinding.inflate(layoutInflater)
        setContentView(binding.root)

        voucherCode = intent.getStringExtra("VOUCHER_CODE")
        isEditing = !voucherCode.isNullOrBlank()

        if (isEditing) {
            binding.titleTxt.text = "Chỉnh sửa mã giảm giá"
            binding.codeEdt.setText(voucherCode)
            binding.codeEdt.isEnabled = false
            loadVoucherDetails(voucherCode!!)
        } else {
            binding.titleTxt.text = "Thêm mã giảm giá"
        }

        setupListeners()
    }

    private fun loadVoucherDetails(code: String) {
        FirebaseFirestore.getInstance().collection("vouchers")
            .document(code)
            .get()
            .addOnSuccessListener { doc ->
                if (!isFinishing && !isDestroyed && doc.exists()) {
                    binding.descEdt.setText(doc.getString("description") ?: "")
                    val percent = doc.getDouble("discountPercent") ?: 0.0
                    if (percent > 0) {
                        binding.discountPercentEdt.setText(percent.toString())
                    }
                    val amount = doc.getDouble("discountAmount") ?: 0.0
                    if (amount > 0) {
                        binding.discountAmountEdt.setText(amount.toString())
                    }
                    val maxD = doc.getDouble("maxDiscount") ?: 0.0
                    if (maxD > 0) {
                        binding.maxDiscountEdt.setText(maxD.toString())
                    }
                    val minV = doc.getDouble("minOrderValue") ?: 0.0
                    if (minV > 0) {
                        binding.minOrderValueEdt.setText(minV.toString())
                    }
                    binding.activeSwitch.isChecked = doc.getBoolean("active") != false
                }
            }
            .addOnFailureListener {
                if (!isFinishing && !isDestroyed) {
                    Toast.makeText(this, "Không thể tải thông tin voucher", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun setupListeners() {
        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.saveVoucherBtn.setOnClickListener {
            saveVoucher()
        }
    }

    private fun saveVoucher() {
        if (isSaving) return

        val code = binding.codeEdt.text.toString().trim()
        val desc = binding.descEdt.text.toString().trim()
        val percentStr = binding.discountPercentEdt.text.toString().trim()
        val amountStr = binding.discountAmountEdt.text.toString().trim()
        val maxStr = binding.maxDiscountEdt.text.toString().trim()
        val minStr = binding.minOrderValueEdt.text.toString().trim()
        val active = binding.activeSwitch.isChecked

        if (code.isBlank()) {
            binding.codeEdt.error = "Vui lòng nhập mã giảm giá"
            binding.codeEdt.requestFocus()
            return
        }

        if (desc.isBlank()) {
            binding.descEdt.error = "Vui lòng nhập mô tả"
            binding.descEdt.requestFocus()
            return
        }

        val percent = percentStr.toDoubleOrNull() ?: 0.0
        val amount = amountStr.toDoubleOrNull() ?: 0.0
        val maxDiscount = maxStr.toDoubleOrNull() ?: 0.0
        val minOrderValue = minStr.toDoubleOrNull() ?: 0.0

        if (percent <= 0 && amount <= 0) {
            Toast.makeText(this, "Vui lòng nhập % giảm hoặc số tiền giảm", Toast.LENGTH_SHORT).show()
            return
        }

        val voucher = Voucher(
            code = code,
            description = desc,
            discountAmount = amount,
            discountPercent = percent,
            maxDiscount = maxDiscount,
            minOrderValue = minOrderValue,
            active = active
        )

        isSaving = true
        binding.saveVoucherBtn.isEnabled = false
        binding.saveVoucherBtn.text = "Đang lưu..."

        AdminVoucherRepository.saveVoucher(
            voucher = voucher,
            isEditing = isEditing,
            onSuccess = {
                if (!isFinishing && !isDestroyed) {
                    Toast.makeText(this, "Lưu mã giảm giá thành công", Toast.LENGTH_SHORT).show()
                    finish()
                }
            },
            onError = { error ->
                if (!isFinishing && !isDestroyed) {
                    isSaving = false
                    binding.saveVoucherBtn.isEnabled = true
                    binding.saveVoucherBtn.text = "Lưu mã giảm giá"
                    Toast.makeText(this, "Lỗi: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}
