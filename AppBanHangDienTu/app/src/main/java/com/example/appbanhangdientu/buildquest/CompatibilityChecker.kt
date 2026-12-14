package com.example.appbanhangdientu.buildquest
import com.example.appbanhangdientu.model.PcBuild

object CompatibilityChecker {

    data class CheckResult(
        val title: String,
        val passed: Boolean,
        val message: String
    )

    fun check(build: PcBuild): List<CheckResult> {

        val cpu = build.getComponent("CPU")
        val mainboard = build.getComponent("Mainboard")
        val ram = build.getComponent("RAM")
        val gpu = build.getComponent("GPU")
        val ssd = build.getComponent("SSD")
        val psu = build.getComponent("PSU")
        val case = build.getComponent("Case")

        val results = mutableListOf<CheckResult>()

        val cpuSocket = cpu?.specifications?.get("socket")
        val mainSocket =
            mainboard?.specifications?.get("socket")

        val socketOk =
            !cpuSocket.isNullOrBlank() &&
                    cpuSocket == mainSocket

        results.add(
            CheckResult(
                "CPU và Mainboard",
                socketOk,
                if (socketOk) {
                    "Cùng socket $cpuSocket"
                } else {
                    "Socket không phù hợp hoặc thiếu thông số"
                }
            )
        )

        val ramType = ram?.specifications?.get("ramType")

        val mainRam =
            mainboard?.specifications?.get("ramType")

        val ramOk =
            !ramType.isNullOrBlank() &&
                    ramType == mainRam

        results.add(
            CheckResult(
                "RAM và Mainboard",
                ramOk,
                if (ramOk) {
                    "Tương thích chuẩn $ramType"
                } else {
                    "Chuẩn RAM không phù hợp"
                }
            )
        )

        val cpuPower =
            cpu?.specifications?.get("power")?.toIntOrNull()

        val gpuPower = if (gpu == null) {
            0
        } else {
            gpu.specifications["power"]?.toIntOrNull()
        }

        val psuPower =
            psu?.specifications?.get("wattage")?.toIntOrNull()

        val recommended = if (gpu == null) {
            0
        } else {
            gpu.specifications["recommendedPsu"]
                ?.toIntOrNull()
        }

        val requiredPower =
            if (cpuPower != null &&
                gpuPower != null &&
                recommended != null
            ) {

                maxOf(
                    ((cpuPower + gpuPower + 75) * 1.3)
                        .toInt(),
                    recommended
                )

            } else {
                null
            }

        val powerOk =
            requiredPower != null &&
                    psuPower != null &&
                    psuPower >= requiredPower

        results.add(
            CheckResult(
                "Công suất nguồn",
                powerOk,
                if (powerOk) {
                    "Nguồn ${psuPower}W đáp ứng mức dự kiến ${requiredPower}W"
                } else {
                    "Nguồn không đủ hoặc thiếu thông số"
                }
            )
        )

        val boardSize =
            mainboard?.specifications?.get("formFactor")

        val caseSize =
            case?.specifications?.get("formFactor")

        val psuSize =
            psu?.specifications?.get("formFactor")

        val casePsu =
            case?.specifications?.get("supportedPsu")

        val caseOk =
            !boardSize.isNullOrBlank() &&
                    boardSize == caseSize &&
                    !psuSize.isNullOrBlank() &&
                    psuSize == casePsu

        results.add(
            CheckResult(
                "Kích thước Case",
                caseOk,
                if (caseOk) {
                    "Case hỗ trợ Mainboard và PSU"
                } else {
                    "Kích thước linh kiện chưa phù hợp"
                }
            )
        )

        val ssdInterface =
            ssd?.specifications?.get("interface")

        val mainInterface =
            mainboard?.specifications
                ?.get("storageInterface")

        val storageOk =
            !ssdInterface.isNullOrBlank() &&
                    ssdInterface == mainInterface

        results.add(
            CheckResult(
                "SSD và Mainboard",
                storageOk,
                if (storageOk) {
                    "Hỗ trợ giao tiếp $ssdInterface"
                } else {
                    "Giao tiếp SSD chưa phù hợp"
                }
            )
        )

        val graphicsOk =
            gpu != null ||
                    cpu?.specifications
                        ?.get("integratedGraphics") == "true"

        results.add(
            CheckResult(
                "Khả năng xuất hình",
                graphicsOk,
                if (gpu != null) {
                    "Sử dụng card đồ họa rời"
                } else if (graphicsOk) {
                    "Sử dụng đồ họa tích hợp trong CPU"
                } else {
                    "Cần bổ sung card đồ họa"
                }
            )
        )

        return results
    }

    fun isCompatible(build: PcBuild): Boolean {

        return check(build).all { it.passed }
    }
}
