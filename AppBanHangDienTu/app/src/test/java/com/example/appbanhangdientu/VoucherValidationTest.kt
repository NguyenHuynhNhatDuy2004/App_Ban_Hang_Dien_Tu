package com.example.appbanhangdientu

import com.example.appbanhangdientu.data.AdminVoucherRepository
import com.example.appbanhangdientu.data.VoucherRepository
import com.example.appbanhangdientu.model.Voucher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VoucherValidationTest {

    @Test
    fun validateVoucher_rejectsPercentOver100AndNegativeValues() {
        val over100 = Voucher(
            code = "TEST500",
            description = "Giảm quá 100%",
            discountPercent = 500.0
        )
        assertNotNull(AdminVoucherRepository.validateVoucher(over100))

        val negativeMinOrder = Voucher(
            code = "NEG10",
            description = "Đơn tối thiểu âm",
            discountPercent = 10.0,
            minOrderValue = -100_000.0
        )
        assertNotNull(AdminVoucherRepository.validateVoucher(negativeMinOrder))
    }

    @Test
    fun validateVoucher_rejectsSlashInCodeAndBothDiscountTypes() {
        val slashCode = Voucher(
            code = "SALE/50",
            description = "Có dấu gạch chéo",
            discountPercent = 10.0
        )
        assertNotNull(AdminVoucherRepository.validateVoucher(slashCode))

        val bothTypes = Voucher(
            code = "BOTH10",
            description = "Nhập cả 2",
            discountPercent = 10.0,
            discountAmount = 50_000.0
        )
        assertNotNull(AdminVoucherRepository.validateVoucher(bothTypes))
    }

    @Test
    fun validateVoucher_acceptsValidPercentOrFixedVoucher() {
        val validPercent = Voucher(
            code = "TECH2026",
            description = "Giảm 10% tối đa 500k",
            discountPercent = 10.0,
            maxDiscount = 500_000.0,
            minOrderValue = 1_000_000.0
        )
        assertNull(AdminVoucherRepository.validateVoucher(validPercent))

        val validFixed = Voucher(
            code = "GIAM_50K",
            description = "Giảm 50k",
            discountAmount = 50_000.0,
            minOrderValue = 500_000.0
        )
        assertNull(AdminVoucherRepository.validateVoucher(validFixed))
    }

    @Test
    fun calculateDiscount_capsAtMaxDiscountAndIgnoresInvalidPercent() {
        val voucher = Voucher(
            code = "TECH2026",
            description = "Giảm 10% tối đa 500k",
            discountPercent = 10.0,
            maxDiscount = 500_000.0,
            minOrderValue = 1_000_000.0,
            active = true
        )
        assertEquals(200_000.0, VoucherRepository.calculateDiscount(voucher, 2_000_000.0), 0.01)
        assertEquals(500_000.0, VoucherRepository.calculateDiscount(voucher, 10_000_000.0), 0.01)
        assertEquals(0.0, VoucherRepository.calculateDiscount(voucher, 500_000.0), 0.01)

        val brokenPercent = voucher.copy(discountPercent = 500.0)
        assertEquals(0.0, VoucherRepository.calculateDiscount(brokenPercent, 2_000_000.0), 0.01)
    }
}

