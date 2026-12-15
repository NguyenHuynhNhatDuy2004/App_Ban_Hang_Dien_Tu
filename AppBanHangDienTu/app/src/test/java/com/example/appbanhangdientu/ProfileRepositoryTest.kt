package com.example.appbanhangdientu

import com.example.appbanhangdientu.data.ProfileRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileRepositoryTest {

    @Test
    fun validatePasswordChange_rejectsBlankCurrentPassword() {
        val error = ProfileRepository.validatePasswordChange(
            currentPassword = "   ",
            newPassword = "newPassword1",
            confirmPassword = "newPassword1"
        )
        assertEquals("Vui lòng nhập mật khẩu hiện tại", error)
    }

    @Test
    fun validatePasswordChange_rejectsShortNewPassword() {
        val error = ProfileRepository.validatePasswordChange(
            currentPassword = "oldPassword1",
            newPassword = "1234567",
            confirmPassword = "1234567"
        )
        assertEquals("Mật khẩu mới phải có ít nhất 8 ký tự", error)
    }

    @Test
    fun validatePasswordChange_rejectsBlankNewPasswordOfEightSpaces() {
        val error = ProfileRepository.validatePasswordChange(
            currentPassword = "oldPassword1",
            newPassword = "        ",
            confirmPassword = "        "
        )
        assertEquals("Vui lòng nhập mật khẩu mới", error)
    }

    @Test
    fun validatePasswordChange_rejectsSameAsCurrentPassword() {
        val error = ProfileRepository.validatePasswordChange(
            currentPassword = "samePassword1",
            newPassword = "samePassword1",
            confirmPassword = "samePassword1"
        )
        assertEquals("Mật khẩu mới phải khác mật khẩu hiện tại", error)
    }

    @Test
    fun validatePasswordChange_rejectsMismatchedConfirmation() {
        val error = ProfileRepository.validatePasswordChange(
            currentPassword = "oldPassword1",
            newPassword = "newPassword1",
            confirmPassword = "newPassword2"
        )
        assertEquals("Mật khẩu xác nhận không khớp", error)
    }

    @Test
    fun validatePasswordChange_acceptsValidPasswords() {
        val error = ProfileRepository.validatePasswordChange(
            currentPassword = "oldPassword1",
            newPassword = "newPassword1",
            confirmPassword = "newPassword1"
        )
        assertNull(error)
    }
}

