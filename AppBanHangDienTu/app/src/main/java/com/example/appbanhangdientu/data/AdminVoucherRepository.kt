package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.Voucher
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

object AdminVoucherRepository {

    const val MAX_MONEY_VALUE = 1_000_000_000_000.0
    private val CODE_REGEX = Regex("^[A-Z0-9_-]{2,30}$")

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private val vouchers
        get() = db.collection("vouchers")

    fun validateVoucher(voucher: Voucher): String? {
        val cleanCode = voucher.code.trim().uppercase()
        if (cleanCode.isBlank()) {
            return "Mã giảm giá không được để trống"
        }
        if (!CODE_REGEX.matches(cleanCode)) {
            return "Mã giảm giá chỉ gồm chữ, số, '-' hoặc '_' (2-30 ký tự)"
        }

        val cleanDesc = voucher.description.trim()
        if (cleanDesc.isBlank()) {
            return "Mô tả không được để trống"
        }
        if (cleanDesc.length > 200) {
            return "Mô tả tối đa 200 ký tự"
        }

        if (!voucher.discountPercent.isFinite() ||
            !voucher.discountAmount.isFinite() ||
            !voucher.maxDiscount.isFinite() ||
            !voucher.minOrderValue.isFinite()
        ) {
            return "Giá trị số không hợp lệ"
        }

        if (voucher.discountPercent < 0.0 ||
            voucher.discountAmount < 0.0 ||
            voucher.maxDiscount < 0.0 ||
            voucher.minOrderValue < 0.0
        ) {
            return "Các giá trị giảm giá và đơn tối thiểu không được âm"
        }

        if (voucher.discountPercent > 0.0 && voucher.discountAmount > 0.0) {
            return "Chỉ nhập % giảm giá hoặc số tiền giảm trực tiếp (không nhập cả hai)"
        }

        if (voucher.discountPercent <= 0.0 && voucher.discountAmount <= 0.0) {
            return "Phải nhập % giảm giá hoặc số tiền giảm trực tiếp"
        }

        if (voucher.discountPercent > 100.0) {
            return "Phần trăm giảm giá phải từ 1% đến 100%"
        }

        if (voucher.discountAmount > MAX_MONEY_VALUE ||
            voucher.maxDiscount > MAX_MONEY_VALUE ||
            voucher.minOrderValue > MAX_MONEY_VALUE
        ) {
            return "Giá trị tiền vượt quá giới hạn cho phép"
        }

        return null
    }

    fun listenVouchers(
        onSuccess: (List<Voucher>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return vouchers.addSnapshotListener { snapshot, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }

            val items = snapshot?.documents?.mapNotNull { doc ->
                val code = doc.getStringSafe("code") ?: doc.id
                if (code.isBlank()) return@mapNotNull null

                Voucher(
                    code = code,
                    description = doc.getStringSafe("description") ?: "",
                    discountAmount = doc.getDoubleSafe("discountAmount") ?: 0.0,
                    discountPercent = doc.getDoubleSafe("discountPercent") ?: 0.0,
                    maxDiscount = doc.getDoubleSafe("maxDiscount") ?: 0.0,
                    minOrderValue = doc.getDoubleSafe("minOrderValue") ?: 0.0,
                    active = doc.getBooleanSafe("active") != false
                )
            }?.sortedBy { it.code } ?: emptyList()

            onSuccess(items)
        }
    }

    fun saveVoucher(
        voucher: Voucher,
        isEditing: Boolean,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val validationError = validateVoucher(voucher)
        if (validationError != null) {
            onError(IllegalArgumentException(validationError))
            return
        }

        val cleanCode = voucher.code.trim().uppercase()

        val data = hashMapOf<String, Any>(
            "code" to cleanCode,
            "description" to voucher.description.trim(),
            "discountAmount" to voucher.discountAmount,
            "discountPercent" to voucher.discountPercent,
            "maxDiscount" to voucher.maxDiscount,
            "minOrderValue" to voucher.minOrderValue,
            "active" to voucher.active,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val docRef = vouchers.document(cleanCode)

        if (!isEditing) {
            data["createdAt"] = FieldValue.serverTimestamp()
            db.runTransaction { transaction ->
                if (transaction.get(docRef).exists()) {
                    throw IllegalStateException("Mã giảm giá '$cleanCode' đã tồn tại")
                }
                transaction.set(docRef, data)
                Unit
            }.addOnSuccessListener {
                onSuccess()
            }.addOnFailureListener {
                onError(Exception(it.message ?: "Không thể tạo mã giảm giá"))
            }
        } else {
            docRef.update(data)
                .addOnSuccessListener { onSuccess() }
                .addOnFailureListener { onError(it) }
        }
    }

    fun updateVoucherStatus(
        code: String,
        active: Boolean,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        vouchers.document(code)
            .update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it) }
    }

    fun deleteVoucher(
        code: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        vouchers.document(code)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it) }
    }
}
