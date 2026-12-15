package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.data.FavoriteRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.ProfileRepository
import com.example.appbanhangdientu.databinding.ActivityProfileBinding
import com.example.appbanhangdientu.databinding.DialogChangePasswordBinding
import com.example.appbanhangdientu.databinding.DialogEditProfileBinding
import com.example.appbanhangdientu.model.UserProfile
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityProfileBinding

    private var currentProfile: UserProfile? = null

    private var profileListener: ListenerRegistration? = null

    private var favoriteListener: ListenerRegistration? = null

    private var isSaving = false

    private var isLoadingOrders = false

    private var isNavigating = false

    private var editDialog: AlertDialog? = null

    private var passwordDialog: AlertDialog? = null

    private val formatter =
        NumberFormat.getCurrencyInstance(
            Locale("vi", "VN")
        )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityProfileBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        if (!FirebaseManager.isLoggedIn()) {

            logout()

            return
        }

        binding.profileEmailTxt.text =
            FirebaseManager.currentUser?.email ?: ""

        setProfileActionsEnabled(false)

        setupListeners()

        setupBottomNavigation()
    }

    override fun onStart() {

        super.onStart()

        if (!isFinishing &&
            FirebaseManager.isLoggedIn()
        ) {

            loadProfile()
            listenFavoriteCount()
        }
    }

    override fun onResume() {

        super.onResume()

        isNavigating = false
    }

    override fun onStop() {

        profileListener?.remove()

        profileListener = null

        favoriteListener?.remove()

        favoriteListener = null

        super.onStop()
    }

    override fun onDestroy() {

        editDialog?.dismiss()

        editDialog = null

        passwordDialog?.dismiss()

        passwordDialog = null

        super.onDestroy()
    }

    // ==========================================
    // TẢI THÔNG TIN TÀI KHOẢN
    // ==========================================

    private fun loadProfile() {

        profileListener?.remove()

        binding.progressBar.visibility =
            View.VISIBLE

        binding.statusTxt.visibility =
            View.GONE

        binding.retryBtn.visibility =
            View.GONE

        setProfileActionsEnabled(false)

        profileListener =
            ProfileRepository.listenProfile(

                onSuccess = { profile ->

                    if (isActivityValid()) {

                        if (profile.isLocked) {

                            showMessage(
                                "Tài khoản của bạn đã bị khóa"
                            )

                            logout()

                        } else {

                            currentProfile = profile

                            displayProfile(profile)

                            binding.progressBar.visibility =
                                View.GONE

                            binding.statusTxt.visibility =
                                View.GONE

                            binding.retryBtn.visibility =
                                View.GONE

                            setProfileActionsEnabled(!isSaving)
                        }
                    }
                },

                onError = { error ->

                    if (isActivityValid()) {

                        binding.progressBar.visibility =
                            View.GONE

                        binding.statusTxt.visibility =
                            View.VISIBLE

                        binding.statusTxt.text =
                            error.message
                                ?: "Không thể tải hồ sơ"

                        binding.retryBtn.visibility =
                            View.VISIBLE

                        setProfileActionsEnabled(false)
                    }
                }
            )
    }

    // ==========================================
    // HIỂN THỊ THÔNG TIN
    // ==========================================

    private fun displayProfile(
        profile: UserProfile
    ) {

        val fullName = profile.fullName.ifBlank {
            "Khách hàng TechStore"
        }

        binding.profileNameTxt.text =
            fullName

        binding.profileEmailTxt.text =
            profile.email

        binding.fullNameTxt.text =
            fullName

        binding.emailTxt.text =
            profile.email.ifBlank {
                "Chưa cập nhật"
            }

        binding.phoneTxt.text =
            profile.phone.ifBlank {
                "Chưa cập nhật"
            }

        binding.addressTxt.text =
            profile.address.ifBlank {
                "Chưa cập nhật"
            }

        val avatarLetter =
            fullName.trim()
                .split(Regex("\\s+"))
                .lastOrNull()
                ?.firstOrNull()
                ?.uppercaseChar()
                ?.toString()
                ?: "?"

        binding.avatarTxt.text =
            avatarLetter
    }

    private fun setProfileActionsEnabled(enabled: Boolean) {
        binding.editProfileBtn.isEnabled = enabled
        binding.changePasswordBtn.isEnabled = enabled
    }

    // ==========================================
    // CHỈNH SỬA HỒ SƠ
    // ==========================================

    private fun editProfile() {

        if (isSaving ||
            editDialog?.isShowing == true ||
            passwordDialog?.isShowing == true
        ) return

        val profile = currentProfile ?: return

        val dialogBinding =
            DialogEditProfileBinding.inflate(
                layoutInflater
            )

        dialogBinding.nameEdt.setText(
            profile.fullName
        )

        dialogBinding.emailTxt.text =
            profile.email

        dialogBinding.phoneEdt.setText(
            profile.phone
        )

        dialogBinding.addressEdt.setText(
            profile.address
        )

        val dialog = AlertDialog.Builder(this)

            .setTitle("Chỉnh sửa thông tin")

            .setView(dialogBinding.root)

            .setPositiveButton("Lưu", null)

            .setNegativeButton("Hủy", null)

            .create()

        editDialog = dialog

        dialog.setOnDismissListener {

            editDialog = null
        }

        dialog.show()

        val saveButton =
            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            )

        val cancelButton =
            dialog.getButton(
                AlertDialog.BUTTON_NEGATIVE
            )

        fun setSaving(saving: Boolean) {

            isSaving = saving

            saveButton.isEnabled =
                !saving

            cancelButton.isEnabled =
                !saving

            saveButton.text =
                if (saving) {
                    "Đang lưu..."
                } else {
                    "Lưu"
                }

            dialog.setCancelable(!saving)

            dialog.setCanceledOnTouchOutside(
                !saving
            )

            dialogBinding.nameEdt.isEnabled =
                !saving

            dialogBinding.phoneEdt.isEnabled =
                !saving

            dialogBinding.addressEdt.isEnabled =
                !saving

            dialogBinding.saveProgressBar.visibility =
                if (saving) View.VISIBLE
                else View.GONE

            setProfileActionsEnabled(!saving && currentProfile != null)
        }

        saveButton.setOnClickListener {

            if (isSaving) {

                return@setOnClickListener
            }

            val name =
                dialogBinding.nameEdt.text
                    .toString().trim()

            val phone =
                dialogBinding.phoneEdt.text
                    .toString().trim()

            val address =
                dialogBinding.addressEdt.text
                    .toString().trim()

            dialogBinding.nameEdt.error = null

            dialogBinding.phoneEdt.error = null

            dialogBinding.addressEdt.error = null

            if (name.length !in 2..100) {

                dialogBinding.nameEdt.error =
                    "Họ tên phải từ 2 đến 100 ký tự"

                dialogBinding.nameEdt.requestFocus()

                return@setOnClickListener
            }

            if (phone.isNotBlank() &&
                !phone.matches(
                    Regex("^0[0-9]{9}$")
                )
            ) {

                dialogBinding.phoneEdt.error =
                    "Số điện thoại không hợp lệ"

                dialogBinding.phoneEdt.requestFocus()

                return@setOnClickListener
            }

            if (address.length > 500) {

                dialogBinding.addressEdt.error =
                    "Địa chỉ quá dài"

                return@setOnClickListener
            }

            if (name == profile.fullName &&
                phone == profile.phone &&
                address == profile.address
            ) {

                showMessage(
                    "Thông tin chưa thay đổi"
                )

                dialog.dismiss()

                return@setOnClickListener
            }

            setSaving(true)

            ProfileRepository.updateProfile(

                fullName = name,

                phone = phone,

                address = address,

                onSuccess = {

                    if (isActivityValid()) {

                        setSaving(false)

                        dialog.dismiss()

                        showMessage(
                            "Cập nhật thông tin thành công"
                        )
                    }
                },

                onError = { error ->

                    if (isActivityValid()) {

                        setSaving(false)

                        showMessage(
                            error.message
                                ?: "Không thể lưu thông tin"
                        )
                    }
                }
            )
        }
    }

    // ==========================================
    // ĐỔI MẬT KHẨU
    // ==========================================

    private fun changePassword() {
        if (isSaving ||
            editDialog?.isShowing == true ||
            passwordDialog?.isShowing == true
        ) return

        val dialogBinding = DialogChangePasswordBinding.inflate(layoutInflater)
        val passwordInputs = listOf(
            dialogBinding.currentPasswordEdt,
            dialogBinding.newPasswordEdt,
            dialogBinding.confirmPasswordEdt
        )

        dialogBinding.showPasswordCb.setOnCheckedChangeListener { _, isChecked ->
            val method = if (isChecked) {
                HideReturnsTransformationMethod.getInstance()
            } else {
                PasswordTransformationMethod.getInstance()
            }
            passwordInputs.forEach { editText ->
                val cursor = editText.selectionEnd.coerceAtLeast(0)
                editText.transformationMethod = method
                editText.setSelection(cursor.coerceAtMost(editText.text?.length ?: 0))
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Đổi mật khẩu")
            .setView(dialogBinding.root)
            .setPositiveButton("Lưu", null)
            .setNegativeButton("Hủy", null)
            .create()

        passwordDialog = dialog
        dialog.setOnDismissListener { passwordDialog = null }
        dialog.show()

        val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        val cancelButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)

        fun setSaving(saving: Boolean) {
            isSaving = saving
            saveButton.isEnabled = !saving
            cancelButton.isEnabled = !saving
            saveButton.text = if (saving) "Đang lưu..." else "Lưu"
            dialog.setCancelable(!saving)
            dialog.setCanceledOnTouchOutside(!saving)
            passwordInputs.forEach { it.isEnabled = !saving }
            dialogBinding.showPasswordCb.isEnabled = !saving
            dialogBinding.saveProgressBar.visibility = if (saving) View.VISIBLE else View.GONE
            setProfileActionsEnabled(!saving && currentProfile != null)
        }

        saveButton.setOnClickListener {
            if (isSaving) return@setOnClickListener

            val currentPassword = dialogBinding.currentPasswordEdt.text.toString()
            val newPassword = dialogBinding.newPasswordEdt.text.toString()
            val confirmPassword = dialogBinding.confirmPasswordEdt.text.toString()

            passwordInputs.forEach { it.error = null }

            val validationError = ProfileRepository.validatePasswordChange(
                currentPassword = currentPassword,
                newPassword = newPassword,
                confirmPassword = confirmPassword
            )
            if (validationError != null) {
                showPasswordValidationError(
                    dialogBinding = dialogBinding,
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    message = validationError
                )
                return@setOnClickListener
            }

            setSaving(true)

            ProfileRepository.changePassword(
                currentPassword = currentPassword,
                newPassword = newPassword,
                onSuccess = {
                    if (isActivityValid()) {
                        setSaving(false)
                        dialog.dismiss()
                        showMessage("Đổi mật khẩu thành công. Vui lòng đăng nhập lại")
                        logout()
                    }
                },
                onError = { error ->
                    if (isActivityValid()) {
                        setSaving(false)
                        showMessage(error.message ?: "Không thể đổi mật khẩu")
                    }
                }
            )
        }
    }

    private fun showPasswordValidationError(
        dialogBinding: DialogChangePasswordBinding,
        currentPassword: String,
        newPassword: String,
        message: String
    ) {
        val target: EditText = when {
            currentPassword.isBlank() -> dialogBinding.currentPasswordEdt
            newPassword.isBlank() ||
                newPassword.length < ProfileRepository.MIN_PASSWORD_LENGTH ||
                newPassword == currentPassword -> dialogBinding.newPasswordEdt
            else -> dialogBinding.confirmPasswordEdt
        }
        target.error = message
        target.requestFocus()
    }

    // ==========================================
    // LỊCH SỬ ĐƠN HÀNG & YÊU THÍCH
    // ==========================================

    private fun openFavorites() {

        if (isSaving || isNavigating) return

        isNavigating = true

        startActivity(
            Intent(
                this,
                FavoritesActivity::class.java
            )
        )
    }

    private fun listenFavoriteCount() {

        favoriteListener?.remove()

        favoriteListener =
            FavoriteRepository.listenFavoriteIds(

                context = this,

                onSuccess = { ids ->

                    if (isActivityValid()) {

                        binding.favoritesCountTxt.text =
                            if (ids.isEmpty()) {
                                "Chưa có sản phẩm nào"
                            } else {
                                "Đã lưu ${ids.size} sản phẩm"
                            }
                    }
                },

                onError = {}
            )
    }

    private fun showOrderHistory() {

        if (isSaving || isNavigating) return

        isNavigating = true

        startActivity(
            Intent(
                this,
                OrderHistoryActivity::class.java
            )
        )
    }

    private fun finishLoadingOrders() {

        isLoadingOrders = false

        binding.orderHistoryBtn.isEnabled =
            true

        binding.orderHistoryBtn.alpha =
            1f
    }

    // ==========================================
    // CÁC NÚT CHỨC NĂNG
    // ==========================================

    private fun setupListeners() {

        binding.editProfileBtn.setOnClickListener {

            editProfile()
        }

        binding.changePasswordBtn.setOnClickListener {

            changePassword()
        }

        binding.favoritesBtn.setOnClickListener {

            openFavorites()
        }

        binding.orderHistoryBtn.setOnClickListener {

            showOrderHistory()
        }

        binding.notificationBtn.setOnClickListener {

            openNotifications()
        }

        binding.retryBtn.setOnClickListener {

            loadProfile()
        }

        binding.logoutBtn.setOnClickListener {

            confirmLogout()
        }
    }

    // ==========================================
    // ĐĂNG XUẤT
    // ==========================================

    private fun confirmLogout() {

        if (isSaving || isNavigating) return

        AlertDialog.Builder(this)

            .setTitle("Đăng xuất")

            .setMessage(
                "Bạn có muốn đăng xuất khỏi TechStore?"
            )

            .setNegativeButton("Hủy", null)

            .setPositiveButton(
                "Đăng xuất"
            ) { _, _ ->

                logout()
            }

            .show()
    }

    private fun logout() {

        profileListener?.remove()

        profileListener = null

        currentProfile = null

        FirebaseManager.logout()

        val intent = Intent(
            this,
            LoginActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    // ==========================================
    // BOTTOM NAVIGATION
    // ==========================================

    private fun setupBottomNavigation() {

        binding.homeNav.setOnClickListener {

            openHome()
        }

        binding.cartNav.setOnClickListener {

            if (!isSaving && !isNavigating) {

                isNavigating = true

                startActivity(
                    Intent(
                        this,
                        CartActivity::class.java
                    )
                )

                finish()
            }
        }

        binding.bellNav.setOnClickListener {

            openNotifications()
        }

        binding.profileNav.setOnClickListener {

            if (!isSaving) {

                loadProfile()
            }
        }
    }

    private fun openHome() {

        if (isSaving || isNavigating) return

        isNavigating = true

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP

        startActivity(intent)

        finish()
    }

    private fun openNotifications() {

        if (isSaving || isNavigating) return

        isNavigating = true

        startActivity(
            Intent(
                this,
                NotificationActivity::class.java
            )
        )

        finish()
    }

    private fun isActivityValid(): Boolean {

        return !isFinishing && !isDestroyed
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
