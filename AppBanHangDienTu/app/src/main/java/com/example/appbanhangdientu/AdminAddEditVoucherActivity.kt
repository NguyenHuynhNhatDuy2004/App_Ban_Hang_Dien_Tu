package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import com.example.appbanhangdientu.data.AdminVoucherRepository
import com.example.appbanhangdientu.data.getBooleanSafe
import com.example.appbanhangdientu.data.getDoubleSafe
import com.example.appbanhangdientu.data.getStringSafe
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

    private fun formatNumberInput(value: Double): String {
        return value.toBigDecimal().stripTrailingZeros().toPlainString()
    }

    private fun loadVoucherDetails(code: String) {
        FirebaseFirestore.getInstance().collection("vouchers")
            .document(code)
            .get()
            .addOnSuccessListener { doc ->
                if (!isFinishing && !isDestroyed && doc.exists()) {
                    binding.descEdt.setText(doc.getStringSafe("description") ?: "")
                    val percent = doc.getDoubleSafe("discountPercent") ?: 0.0
                    if (percent > 0) {
                        binding.discountPercentEdt.setText(formatNumberInput(percent))
                    }
                    val amount = doc.getDoubleSafe("discountAmount") ?: 0.0
                    if (amount > 0) {
                        binding.discountAmountEdt.setText(formatNumberInput(amount))
                    }
                    val maxD = doc.getDoubleSafe("maxDiscount") ?: 0.0
                    if (maxD > 0) {
                        binding.maxDiscountEdt.setText(formatNumberInput(maxD))
                    }
                    val minV = doc.getDoubleSafe("minOrderValue") ?: 0.0
                    if (minV > 0) {
                        binding.minOrderValueEdt.setText(formatNumberInput(minV))
                    }
                    binding.activeSwitch.isChecked = doc.getBooleanSafe("active") != false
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

    private fun parseOptionalNonNegative(editText: EditText): Double? {
        val raw = editText.text.toString().trim()
        if (raw.isEmpty()) return 0.0
        val value = raw.toDoubleOrNull()
        if (value == null || !value.isFinite()) {
            editText.error = "Giá trị số không hợp lệ"
            editText.requestFocus()
            return null
        }
        if (value < 0.0) {
            editText.error = "Không được nhập số âm"
            editText.requestFocus()
            return null
        }
        return value
    }

    private fun saveVoucher() {
        if (isSaving) return

        binding.codeEdt.error = null
        binding.descEdt.error = null
        binding.discountPercentEdt.error = null
        binding.discountAmountEdt.error = null
        binding.maxDiscountEdt.error = null
        binding.minOrderValueEdt.error = null

        val code = binding.codeEdt.text.toString().trim().uppercase()
        val desc = binding.descEdt.text.toString().trim()
        val active = binding.activeSwitch.isChecked

        if (code.isBlank()) {
            binding.codeEdt.error = "Vui lòng nhập mã giảm giá"
            binding.codeEdt.requestFocus()
            return
        }

        if (!Regex("^[A-Z0-9_-]{2,30}$").matches(code)) {
            binding.codeEdt.error = "Mã chỉ gồm chữ, số, '-' hoặc '_' (2-30 ký tự)"
            binding.codeEdt.requestFocus()
            return
        }

        if (desc.isBlank()) {
            binding.descEdt.error = "Vui lòng nhập mô tả"
            binding.descEdt.requestFocus()
            return
        }

        val percent = parseOptionalNonNegative(binding.discountPercentEdt) ?: return
        val amount = parseOptionalNonNegative(binding.discountAmountEdt) ?: return
        val maxDiscount = parseOptionalNonNegative(binding.maxDiscountEdt) ?: return
        val minOrderValue = parseOptionalNonNegative(binding.minOrderValueEdt) ?: return

        if (percent > 100.0) {
            binding.discountPercentEdt.error = "Phần trăm giảm giá phải từ 1% đến 100%"
            binding.discountPercentEdt.requestFocus()
            return
        }

        if (percent > 0.0 && amount > 0.0) {
            binding.discountAmountEdt.error = "Chỉ nhập % giảm hoặc số tiền giảm (không nhập cả hai)"
            binding.discountAmountEdt.requestFocus()
            return
        }

        if (percent <= 0.0 && amount <= 0.0) {
            binding.discountPercentEdt.error = "Nhập % giảm hoặc số tiền giảm"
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

        val validationError = AdminVoucherRepository.validateVoucher(voucher)
        if (validationError != null) {
            Toast.makeText(this, validationError, Toast.LENGTH_SHORT).show()
            return
        }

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
