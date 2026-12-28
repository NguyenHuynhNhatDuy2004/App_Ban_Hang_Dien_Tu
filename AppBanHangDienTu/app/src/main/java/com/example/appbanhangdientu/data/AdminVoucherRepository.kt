package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.Voucher
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

object AdminVoucherRepository {

    private val db = FirebaseFirestore.getInstance()
    private val vouchers = db.collection("vouchers")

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
                val code = doc.getString("code") ?: doc.id
                if (code.isBlank()) return@mapNotNull null

                Voucher(
                    code = code,
                    description = doc.getString("description") ?: "",
                    discountAmount = doc.getDouble("discountAmount") ?: 0.0,
                    discountPercent = doc.getDouble("discountPercent") ?: 0.0,
                    maxDiscount = doc.getDouble("maxDiscount") ?: 0.0,
                    minOrderValue = doc.getDouble("minOrderValue") ?: 0.0,
                    active = doc.getBoolean("active") != false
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
        val cleanCode = voucher.code.trim().uppercase()
        if (cleanCode.isBlank()) {
            onError(IllegalArgumentException("Mã giảm giá không được để trống"))
            return
        }

        if (voucher.description.isBlank()) {
            onError(IllegalArgumentException("Mô tả không được để trống"))
            return
        }

        if (voucher.discountPercent <= 0 && voucher.discountAmount <= 0) {
            onError(IllegalArgumentException("Phải nhập % giảm giá hoặc số tiền giảm giá"))
            return
        }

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
