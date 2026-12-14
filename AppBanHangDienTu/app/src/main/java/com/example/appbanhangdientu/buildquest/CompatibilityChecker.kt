package com.example.appbanhangdientu.buildquest

import com.example.appbanhangdientu.model.PcBuild
import kotlin.math.ceil

object CompatibilityChecker {

    data class CheckResult(
        val title: String,
        val passed: Boolean,
        val message: String
    )

    private fun normalize(value: String?): String {
        return value.orEmpty()
            .trim()
            .uppercase()
            .replace(" ", "")
            .replace("-", "")
    }

    private fun boardSize(value: String?): Int {
        return when (normalize(value)) {
            "MINIITX", "ITX" -> 1
            "MICROATX", "MATX", "UATX" -> 2
            "ATX" -> 3
            "EATX" -> 4
            else -> 0
        }
    }

    private fun positiveNumber(value: String?): Double? {
        return value?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0 }
    }

    fun check(build: PcBuild): List<CheckResult> {

        val cpu = build.getComponent("CPU")
        val board = build.getComponent("Mainboard")
        val ram = build.getComponent("RAM")
        val gpu = build.getComponent("GPU")
        val ssd = build.getComponent("SSD")
        val psu = build.getComponent("PSU")
        val case = build.getComponent("Case")

        val results = mutableListOf<CheckResult>()

        fun add(
            title: String,
            passed: Boolean,
            success: String,
            failure: String
        ) {
            results.add(
                CheckResult(
                    title = title,
                    passed = passed,
                    message = if (passed) success else failure
                )
            )
        }

        // ======================================
        // 1. KIỂM TRA LINH KIỆN BẮT BUỘC
        // ======================================

        val requiredCategories = listOf(
            "CPU",
            "Mainboard",
            "RAM",
            "SSD",
            "PSU",
            "Case"
        )

        val missing = requiredCategories.filter {
            build.getComponent(it) == null
        }

        val duplicate = build.components
            .groupBy { normalize(it.category) }
            .any { it.value.size > 1 }

        val validPrice = build.components.all {
            it.price.isFinite() && it.price > 0
        }

        add(
            "Thành phần cấu hình",
            missing.isEmpty() && !duplicate && validPrice,
            "Đầy đủ linh kiện cơ bản",
            when {
                missing.isNotEmpty() ->
                    "Thiếu: ${missing.joinToString()}"

                duplicate ->
                    "Có danh mục linh kiện bị trùng"

                else ->
                    "Giá linh kiện không hợp lệ"
            }
        )

        // ======================================
        // 2. CPU VÀ MAINBOARD
        // ======================================

        val cpuSocket = normalize(
            cpu?.specifications?.get("socket")
        )

        val boardSocket = normalize(
            board?.specifications?.get("socket")
        )

        val socketOk =
            cpuSocket.isNotBlank() &&
                    cpuSocket == boardSocket

        add(
            "CPU và Mainboard",
            socketOk,
            "Cùng socket $cpuSocket",
            "Socket không phù hợp hoặc thiếu thông số"
        )

        // ======================================
        // 3. RAM VÀ MAINBOARD
        // ======================================

        val ramType = normalize(
            ram?.specifications?.get("ramType")
        )

        val boardRam = normalize(
            board?.specifications?.get("ramType")
        )

        val ramOk =
            ramType.isNotBlank() &&
                    ramType == boardRam

        add(
            "RAM và Mainboard",
            ramOk,
            "Tương thích chuẩn $ramType",
            "Chuẩn RAM không phù hợp"
        )

        // ======================================
        // 4. CÔNG SUẤT NGUỒN
        // ======================================

        val cpuPower = positiveNumber(
            cpu?.specifications?.get("power")
        )

        val gpuPower: Double? = if (gpu == null) {
            0.0
        } else {
            positiveNumber(
                gpu.specifications["power"]
            )
        }

        val recommendedPsu: Double? = if (gpu == null) {
            0.0
        } else {
            positiveNumber(
                gpu.specifications["recommendedPsu"]
            )
        }

        val psuPower = positiveNumber(
            psu?.specifications?.get("wattage")
        )

        val requiredPower: Double? = if (
            cpuPower != null &&
            gpuPower != null &&
            recommendedPsu != null
        ) {
            maxOf(
                ceil((cpuPower + gpuPower + 75) * 1.3),
                recommendedPsu
            )
        } else {
            null
        }

        val powerOk =
            requiredPower != null &&
                    psuPower != null &&
                    psuPower >= requiredPower

        add(
            "Công suất nguồn",
            powerOk,
            "Nguồn ${psuPower?.toInt()}W đáp ứng " +
                    "mức dự kiến ${requiredPower?.toInt()}W",
            "Nguồn không đủ hoặc thiếu thông số"
        )

        // ======================================
        // 5. KÍCH THƯỚC CASE
        // ======================================

        val mainboardSize = boardSize(
            board?.specifications?.get("formFactor")
        )

        val caseSize = boardSize(
            case?.specifications?.get("formFactor")
        )

        val psuSize = normalize(
            psu?.specifications?.get("formFactor")
        )

        val supportedPsu = case?.specifications
            ?.get("supportedPsu")
            .orEmpty()
            .split(",", "/", ";", "|")
            .map { normalize(it) }

        val caseOk =
            mainboardSize > 0 &&
                    caseSize >= mainboardSize &&
                    psuSize.isNotBlank() &&
                    psuSize in supportedPsu

        add(
            "Kích thước Case",
            caseOk,
            "Case đáp ứng kích thước cơ bản của Mainboard và PSU",
            "Case không phù hợp hoặc thiếu thông số"
        )

        // ======================================
        // 6. SSD VÀ MAINBOARD
        // ======================================

        val ssdInterface = normalize(
            ssd?.specifications?.get("interface")
        )

        val boardInterfaces = board?.specifications
            ?.get("storageInterface")
            .orEmpty()
            .split(",", "/", ";", "|")
            .map { normalize(it) }

        val storageOk =
            ssdInterface.isNotBlank() &&
                    ssdInterface in boardInterfaces

        add(
            "SSD và Mainboard",
            storageOk,
            "Hỗ trợ giao tiếp $ssdInterface",
            "Giao tiếp SSD chưa phù hợp"
        )

        // ======================================
        // 7. KHẢ NĂNG XUẤT HÌNH
        // ======================================

        val integratedGraphics: Boolean =
            cpu?.specifications
                ?.get("integratedGraphics")
                .orEmpty()
                .equals("true", ignoreCase = true)

        val graphicsOk: Boolean =
            gpu != null || integratedGraphics

        add(
            "Khả năng xuất hình",
            graphicsOk,
            if (gpu != null) {
                "Sử dụng card đồ họa rời"
            } else {
                "CPU có đồ họa tích hợp"
            },
            "CPU không có iGPU, cần bổ sung GPU"
        )

        return results
    }

    // ======================================
    // KIỂM TRA TƯƠNG THÍCH TOÀN BỘ
    // ======================================

    fun isCompatible(build: PcBuild): Boolean {
        return check(build).all { it.passed }
    }
}