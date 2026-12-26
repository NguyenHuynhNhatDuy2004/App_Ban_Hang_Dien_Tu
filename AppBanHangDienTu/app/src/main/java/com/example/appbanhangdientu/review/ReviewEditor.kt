package com.example.appbanhangdientu.review

import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.appbanhangdientu.LoginActivity
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ReviewRepository
import com.example.appbanhangdientu.databinding.DialogWriteReviewBinding
import com.example.appbanhangdientu.model.ProductReview

/**
 * Mở hộp thoại viết / sửa / xoá đánh giá của người dùng hiện tại.
 * Dùng chung cho Chi tiết sản phẩm, Tất cả đánh giá và Chi tiết đơn hàng.
 */
class ReviewEditor(
    private val activity: AppCompatActivity,
    private val onChanged: () -> Unit = {}
) {

    private var isPreparing = false

    private var dialog: AlertDialog? = null

    fun open(productId: Int, productTitle: String) {
        if (isPreparing || dialog?.isShowing == true || productId <= 0) return

        if (!FirebaseManager.isLoggedIn()) {
            toast("Vui lòng đăng nhập để đánh giá")
            activity.startActivity(Intent(activity, LoginActivity::class.java))
            return
        }

        isPreparing = true

        ReviewRepository.getMyReview(
            productId = productId,
            onSuccess = { existing ->
                if (!isActivityValid()) return@getMyReview

                if (existing != null && existing.orderId.isNotBlank()) {
                    isPreparing = false
                    showDialog(productId, productTitle, existing.orderId, existing)
                } else {
                    checkEligibilityAndOpen(productId, productTitle, existing)
                }
            },
            onError = { error ->
                if (!isActivityValid()) return@getMyReview
                isPreparing = false
                toast(ReviewRepository.friendlyErrorMessage(error, "Không thể tải đánh giá"))
            }
        )
    }

    fun dismiss() {
        dialog?.dismiss()
        dialog = null
    }

    private fun checkEligibilityAndOpen(
        productId: Int,
        productTitle: String,
        existing: ProductReview?
    ) {
        ReviewRepository.checkEligibility(
            productId = productId,
            onResult = { eligibility ->
                if (!isActivityValid()) return@checkEligibility
                isPreparing = false

                val orderId = eligibility.orderId
                if (eligibility.canReview && orderId != null) {
                    showDialog(productId, productTitle, orderId, existing)
                } else {
                    AlertDialog.Builder(activity)
                        .setTitle("Chưa thể đánh giá")
                        .setMessage(eligibility.message)
                        .setPositiveButton("Đã hiểu", null)
                        .show()
                }
            },
            onError = { error ->
                if (!isActivityValid()) return@checkEligibility
                isPreparing = false
                toast(ReviewRepository.friendlyErrorMessage(error, "Không thể kiểm tra đơn hàng"))
            }
        )
    }

    private fun showDialog(
        productId: Int,
        productTitle: String,
        orderId: String,
        existing: ProductReview?
    ) {
        val binding = DialogWriteReviewBinding.inflate(activity.layoutInflater)
        val maxLength = ReviewRepository.MAX_COMMENT_LENGTH

        binding.productTitleTxt.text = productTitle
        binding.ratingBar.rating = (existing?.rating ?: 0).toFloat()
        binding.ratingLabelTxt.text = ReviewUi.ratingLabel(existing?.rating ?: 0)
        binding.commentEdt.setText(existing?.comment.orEmpty())
        binding.commentEdt.setSelection(binding.commentEdt.text.length)
        binding.counterTxt.text = "${binding.commentEdt.text.length}/$maxLength"

        binding.ratingBar.setOnRatingBarChangeListener { _, rating, _ ->
            binding.ratingLabelTxt.text = ReviewUi.ratingLabel(rating.toInt())
        }

        binding.commentEdt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.counterTxt.text = "${s?.length ?: 0}/$maxLength"
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val builder = AlertDialog.Builder(activity)
            .setTitle(if (existing != null) "Sửa đánh giá" else "Viết đánh giá")
            .setView(binding.root)
            .setPositiveButton(if (existing != null) "Cập nhật" else "Gửi đánh giá", null)
            .setNegativeButton("Hủy", null)

        if (existing != null) {
            builder.setNeutralButton("Xoá", null)
        }

        val alertDialog = builder.create()
        dialog = alertDialog
        alertDialog.setOnDismissListener { dialog = null }
        alertDialog.show()

        val positive = alertDialog.getButton(AlertDialog.BUTTON_POSITIVE)
        val negative = alertDialog.getButton(AlertDialog.BUTTON_NEGATIVE)
        val neutral = alertDialog.getButton(AlertDialog.BUTTON_NEUTRAL)
        neutral?.setTextColor(android.graphics.Color.parseColor("#DC2626"))

        fun setSaving(saving: Boolean) {
            positive.isEnabled = !saving
            negative.isEnabled = !saving
            neutral?.isEnabled = !saving
            binding.ratingBar.isEnabled = !saving
            binding.commentEdt.isEnabled = !saving
            binding.saveProgressBar.visibility = if (saving) View.VISIBLE else View.GONE
            alertDialog.setCancelable(!saving)
            alertDialog.setCanceledOnTouchOutside(!saving)
        }

        positive.setOnClickListener {
            val rating = binding.ratingBar.rating.toInt()
            val comment = binding.commentEdt.text.toString()

            ReviewRepository.validateReview(rating, comment)?.let {
                toast(it)
                return@setOnClickListener
            }

            setSaving(true)

            ReviewRepository.loadCurrentUserName { userName ->
                if (!isActivityValid()) return@loadCurrentUserName

                ReviewRepository.submitReview(
                    productId = productId,
                    orderId = orderId,
                    userName = userName,
                    rating = rating,
                    comment = comment,
                    onSuccess = { isNew ->
                        if (!isActivityValid()) return@submitReview
                        setSaving(false)
                        alertDialog.dismiss()
                        toast(if (isNew) "Cảm ơn bạn đã đánh giá!" else "Đã cập nhật đánh giá")
                        onChanged()
                    },
                    onError = { error ->
                        if (!isActivityValid()) return@submitReview
                        setSaving(false)
                        toast(ReviewRepository.friendlyErrorMessage(error, "Không thể gửi đánh giá"))
                    }
                )
            }
        }

        neutral?.setOnClickListener {
            AlertDialog.Builder(activity)
                .setTitle("Xoá đánh giá")
                .setMessage("Bạn có chắc muốn xoá đánh giá của mình cho sản phẩm này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xoá") { _, _ ->
                    setSaving(true)
                    ReviewRepository.deleteReview(
                        productId = productId,
                        onSuccess = {
                            if (!isActivityValid()) return@deleteReview
                            setSaving(false)
                            alertDialog.dismiss()
                            toast("Đã xoá đánh giá")
                            onChanged()
                        },
                        onError = { error ->
                            if (!isActivityValid()) return@deleteReview
                            setSaving(false)
                            toast(ReviewRepository.friendlyErrorMessage(error, "Không thể xoá đánh giá"))
                        }
                    )
                }
                .show()
        }
    }

    private fun isActivityValid(): Boolean =
        !activity.isFinishing && !activity.isDestroyed

    private fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }
}

