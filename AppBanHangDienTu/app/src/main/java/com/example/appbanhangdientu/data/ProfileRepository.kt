
package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.model.UserProfile
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.firestore.ListenerRegistration

object ProfileRepository {

    fun listenProfile(

        onSuccess: (UserProfile) -> Unit,

        onError: (Exception) -> Unit

    ): ListenerRegistration? {

        val user = FirebaseManager.currentUser

        if (user == null) {

            onError(
                IllegalStateException(
                    "Vui lòng đăng nhập"
                )
            )

            return null
        }

        return FirebaseManager.users
            .document(user.uid)
            .addSnapshotListener { document, error ->

                if (error != null) {

                    onError(error)

                    return@addSnapshotListener
                }

                if (document == null ||
                    !document.exists()
                ) {

                    onError(
                        IllegalStateException(
                            "Không tìm thấy hồ sơ"
                        )
                    )

                    return@addSnapshotListener
                }

                val profile = UserProfile(

                    uid = user.uid,

                    fullName =
                        document.getString("fullName")
                            ?: "",

                    email =
                        user.email
                            ?: document.getString("email")
                            ?: "",

                    phone =
                        document.getString("phone")
                            ?: "",

                    address =
                        document.getString("address")
                            ?: "",

                    role =
                        document.getString("role")
                            ?: "customer",

                    isLocked =
                        document.getBoolean("isLocked")
                            ?: false
                )

                onSuccess(profile)
            }
    }

    fun updateProfile(

        fullName: String,

        phone: String,

        address: String,

        onSuccess: () -> Unit,

        onError: (Exception) -> Unit

    ) {

        val uid =
            FirebaseManager.currentUserId

        if (uid == null) {

            onError(
                IllegalStateException(
                    "Vui lòng đăng nhập"
                )
            )

            return
        }

        val nameValue = fullName.trim()

        val phoneValue = phone.trim()

        val addressValue = address.trim()

        if (nameValue.length !in 2..100) {

            onError(
                IllegalArgumentException(
                    "Họ tên phải từ 2 đến 100 ký tự"
                )
            )

            return
        }

        if (phoneValue.isNotBlank() &&
            !phoneValue.matches(
                Regex("^0[0-9]{9}$")
            )
        ) {

            onError(
                IllegalArgumentException(
                    "Số điện thoại không hợp lệ"
                )
            )

            return
        }

        if (addressValue.length > 500) {

            onError(
                IllegalArgumentException(
                    "Địa chỉ không được vượt quá 500 ký tự"
                )
            )

            return
        }

        val updates = mapOf(

            "fullName" to nameValue,

            "phone" to phoneValue,

            "address" to addressValue
        )

        FirebaseManager.users
            .document(uid)
            .update(updates)
            .addOnSuccessListener {

                onSuccess()
            }
            .addOnFailureListener { error ->

                onError(error)
            }
    }

    const val MIN_PASSWORD_LENGTH = 8

    fun validatePasswordChange(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): String? {
        if (currentPassword.isBlank()) return "Vui lòng nhập mật khẩu hiện tại"
        if (newPassword.isBlank()) return "Vui lòng nhập mật khẩu mới"
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return "Mật khẩu mới phải có ít nhất $MIN_PASSWORD_LENGTH ký tự"
        }
        if (newPassword == currentPassword) {
            return "Mật khẩu mới phải khác mật khẩu hiện tại"
        }
        if (confirmPassword != newPassword) {
            return "Mật khẩu xác nhận không khớp"
        }
        return null
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val user = FirebaseManager.currentUser
        if (user == null) {
            onError(IllegalStateException("Vui lòng đăng nhập"))
            return
        }

        validatePasswordChange(currentPassword, newPassword, newPassword)?.let { message ->
            onError(IllegalArgumentException(message))
            return
        }

        val email = user.email?.takeIf { it.isNotBlank() }
        if (email == null) {
            onError(IllegalStateException("Tài khoản không có email để xác thực mật khẩu"))
            return
        }

        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        user.reauthenticate(credential)
            .addOnSuccessListener {
                user.updatePassword(newPassword)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { error -> onError(error) }
            }
            .addOnFailureListener { error ->
                onError(error)
            }
    }
}
