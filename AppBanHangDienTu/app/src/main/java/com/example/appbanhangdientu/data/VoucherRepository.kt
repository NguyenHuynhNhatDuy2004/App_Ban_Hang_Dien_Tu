package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.Voucher
import java.text.DecimalFormat

object VoucherRepository {

    fun getVoucherByCode(
        code: String,
        onSuccess: (Voucher?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val cleanCode = code.trim()
        if (cleanCode.isEmpty()) {
            onSuccess(null)
            return
        }

        FirebaseManager.db.collection("vouchers")
            .get()
            .addOnSuccessListener { snapshot ->
                val doc = snapshot.documents.firstOrNull {
                    it.getString("code")?.equals(cleanCode, ignoreCase = true) == true ||
                            it.id.equals(cleanCode, ignoreCase = true)
                }

                if (doc != null && doc.exists()) {
                    val active = doc.getBoolean("active") ?: true
                    val voucher = Voucher(
                        code = doc.getString("code") ?: cleanCode,
                        description = doc.getString("description") ?: "",
                        discountAmount = doc.getDouble("discountAmount") ?: 0.0,
                        discountPercent = doc.getDouble("discountPercent") ?: 0.0,
                        maxDiscount = doc.getDouble("maxDiscount") ?: 0.0,
                        minOrderValue = doc.getDouble("minOrderValue") ?: 0.0,
                        active = active
                    )
                    onSuccess(voucher)
                } else {
                    onSuccess(null)
                }
            }
            .addOnFailureListener { error ->
                onError(error)
            }
    }

    fun calculateDiscount(voucher: Voucher, subtotal: Double): Double {
        if (!voucher.active || subtotal < voucher.minOrderValue) return 0.0

        var discount = 0.0
        if (voucher.discountPercent > 0) {
            discount = subtotal * (voucher.discountPercent / 100.0)
            if (voucher.maxDiscount > 0 && discount > voucher.maxDiscount) {
                discount = voucher.maxDiscount
            }
        } else if (voucher.discountAmount > 0) {
            discount = voucher.discountAmount
        }

        return discount.coerceAtMost(subtotal)
    }

    fun validateVoucher(voucher: Voucher, subtotal: Double): String? {
        if (!voucher.active) {
            return "Mã giảm giá này hiện không còn hoạt động"
        }
        if (subtotal < voucher.minOrderValue) {
            val formatter = DecimalFormat("#,###")
            return "Đơn hàng phải từ ${formatter.format(voucher.minOrderValue)} VNĐ để dùng mã này"
        }
        val discount = calculateDiscount(voucher, subtotal)
        if (discount <= 0) {
            return "Mã giảm giá không phù hợp với đơn hàng hiện tại"
        }
        return null
    }
}
