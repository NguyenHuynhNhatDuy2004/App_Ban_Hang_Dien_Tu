
package com.example.appbanhangdientu.buildquest

import com.example.appbanhangdientu.model.PcBuild
import com.example.appbanhangdientu.model.Product

object BuildRecommendationEngine {

    // ==========================================
    // ĐỌC THÔNG SỐ LINH KIỆN
    // ==========================================

    private fun spec(
        product: Product?,
        key: String
    ): Double {
        return product?.specifications
            ?.get(key)
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0 }
            ?: 0.0
    }

    // ==========================================
    // TÍNH ĐIỂM HIỆU NĂNG
    // ==========================================

    fun calculatePerformance(
        components: List<Product>,
        purpose: String
    ): Double {

        fun component(category: String): Product? {
            return components.firstOrNull {
                it.category.equals(
                    category,
                    ignoreCase = true
                )
            }
        }

        val cpuScore = spec(
            component("CPU"),
            "performance"
        )

        val gpuScore = spec(
            component("GPU"),
            "performance"
        )

        val ramScore = spec(
            component("RAM"),
            "capacity"
        )

        val storageScore = spec(
            component("SSD"),
            "capacity"
        )

        return when (purpose.uppercase()) {

            "GAMING" ->
                cpuScore * 0.30 +
                        gpuScore * 0.55 +
                        ramScore * 0.40 +
                        storageScore * 0.002

            "DESIGN", "GRAPHICS", "EDITING" ->
                cpuScore * 0.40 +
                        gpuScore * 0.40 +
                        ramScore * 0.65 +
                        storageScore * 0.004

            else ->
                cpuScore * 0.65 +
                        gpuScore * 0.10 +
                        ramScore * 0.50 +
                        storageScore * 0.003
        }
    }

    // ==========================================
    // HIỆU NĂNG TRÊN CHI PHÍ
    // ==========================================

    private fun efficiency(build: PcBuild): Double {
        return if (build.totalPrice > 0) {
            build.performance /
                    (build.totalPrice / 1000000.0)
        } else {
            0.0
        }
    }

    // ==========================================
    // NHẬN DIỆN CẤU HÌNH TRÙNG LẶP
    // ==========================================

    private fun signature(build: PcBuild): String {
        return build.components
            .map { it.id }
            .sorted()
            .joinToString("-")
    }

    // ==========================================
    // GIỮ LẠI 3 CẤU HÌNH TỐT NHẤT
    // ==========================================

    private fun keepBest(
        list: MutableList<PcBuild>,
        candidate: PcBuild,
        comparator: Comparator<PcBuild>
    ) {

        if (list.any {
                signature(it) == signature(candidate)
            }) {
            return
        }

        list.add(candidate)
        list.sortWith(comparator)

        if (list.size > 3) {
            list.removeAt(list.lastIndex)
        }
    }

    // ==========================================
    // THUẬT TOÁN ĐỀ XUẤT CẤU HÌNH
    // ==========================================

    fun recommend(
        products: List<Product>,
        budget: Long,
        purpose: String,
        priority: String,
        devices: List<String>
    ): List<PcBuild> {

        if (budget <= 0) {
            return emptyList()
        }

        // Lọc linh kiện theo danh mục

        fun items(category: String): List<Product> {

            val available = products.filter {
                it.category.equals(
                    category,
                    ignoreCase = true
                ) &&
                        it.price.isFinite() &&
                        it.price > 0 &&
                        it.price <= budget
            }

            val cheapest = available
                .sortedBy { it.price }
                .take(6)

            val strongest = available
                .sortedByDescending {
                    when (category) {

                        "CPU", "GPU" ->
                            spec(it, "performance")

                        "RAM", "SSD" ->
                            spec(it, "capacity")

                        "PSU" ->
                            spec(it, "wattage")

                        else -> 0.0
                    }
                }
                .take(4)

            return (cheapest + strongest)
                .distinctBy { it.id }
                .sortedBy { it.price }
        }

        // ======================================
        // DANH SÁCH LINH KIỆN
        // ======================================

        val cpus = items("CPU")
        val boards = items("Mainboard")
        val rams = items("RAM")
        val gpus = items("GPU")
        val ssds = items("SSD")
        val psus = items("PSU")
        val cases = items("Case")

        // Kiểm tra danh mục bắt buộc

        if (
            cpus.isEmpty() ||
            boards.isEmpty() ||
            rams.isEmpty() ||
            ssds.isEmpty() ||
            psus.isEmpty() ||
            cases.isEmpty()
        ) {
            return emptyList()
        }

        // ======================================
        // THIẾT BỊ NGOẠI VI
        // ======================================

        val deviceCategories = mapOf(
            "MONITOR" to "Màn hình",
            "KEYBOARD" to "Bàn phím",
            "MOUSE" to "Chuột"
        )

        val peripherals = mutableListOf<Product>()

        for (device in devices.distinct()) {

            val category =
                deviceCategories[device.uppercase()]
                    ?: continue

            val product = items(category)
                .firstOrNull()
                ?: return emptyList()

            peripherals.add(product)
        }

        val peripheralTotal =
            peripherals.sumOf { it.price }

        if (peripheralTotal >= budget) {
            return emptyList()
        }

        // ======================================
        // DANH SÁCH CẤU HÌNH ĐỀ XUẤT
        // ======================================

        val saving = mutableListOf<PcBuild>()
        val performance = mutableListOf<PcBuild>()
        val balanced = mutableListOf<PcBuild>()

        // Ưu tiên tiết kiệm

        val savingComparator =
            compareBy<PcBuild> { it.totalPrice }
                .thenByDescending { it.performance }

        // Ưu tiên hiệu năng

        val performanceComparator =
            compareByDescending<PcBuild> {
                it.performance
            }.thenBy {
                it.totalPrice
            }

        // Ưu tiên cân bằng

        val balancedComparator =
            compareByDescending<PcBuild> {
                efficiency(it)
            }.thenBy {
                it.totalPrice
            }

        // ======================================
        // DUYỆT CÁC TỔ HỢP LINH KIỆN
        // ======================================

        for (cpu in cpus) {

            val socket =
                cpu.specifications["socket"]
                    ?: continue

            val compatibleBoards = boards.filter {
                it.specifications["socket"]
                    .orEmpty()
                    .equals(
                        socket,
                        ignoreCase = true
                    )
            }

            // Danh sách GPU có thể sử dụng

            val gpuOptions =
                mutableListOf<Product?>()

            gpuOptions.addAll(gpus)

            // Kiểm tra CPU có đồ họa tích hợp

            val hasIntegratedGraphics: Boolean =
                cpu.specifications["integratedGraphics"]
                    .orEmpty()
                    .equals(
                        "true",
                        ignoreCase = true
                    )

            if (hasIntegratedGraphics) {
                gpuOptions.add(null)
            }

            if (gpuOptions.isEmpty()) {
                continue
            }

            // Duyệt Mainboard tương thích

            for (board in compatibleBoards) {

                val ramType =
                    board.specifications["ramType"]
                        ?: continue

                val compatibleRams = rams.filter {
                    it.specifications["ramType"]
                        .orEmpty()
                        .equals(
                            ramType,
                            ignoreCase = true
                        )
                }

                // Duyệt các tổ hợp còn lại

                for (ram in compatibleRams) {

                    for (gpu in gpuOptions) {

                        for (ssd in ssds) {

                            for (psu in psus) {

                                for (case in cases) {

                                    if (
                                        Thread.currentThread()
                                            .isInterrupted
                                    ) {
                                        return emptyList()
                                    }

                                    val components =
                                        listOfNotNull(
                                            cpu,
                                            board,
                                            ram,
                                            gpu,
                                            ssd,
                                            psu,
                                            case
                                        ) + peripherals

                                    val total =
                                        components.sumOf {
                                            it.price
                                        }

                                    // Kiểm tra ngân sách

                                    if (
                                        !total.isFinite() ||
                                        total > budget
                                    ) {
                                        continue
                                    }

                                    // Tính điểm hiệu năng

                                    val score =
                                        calculatePerformance(
                                            components,
                                            purpose
                                        )

                                    val build = PcBuild(
                                        name = "PC đề xuất",
                                        components = components,
                                        performance = score
                                    )

                                    // Kiểm tra tương thích

                                    if (
                                        !CompatibilityChecker
                                            .isCompatible(build)
                                    ) {
                                        continue
                                    }

                                    // Lưu cấu hình tiết kiệm

                                    keepBest(
                                        saving,
                                        build,
                                        savingComparator
                                    )

                                    // Lưu cấu hình hiệu năng

                                    keepBest(
                                        performance,
                                        build,
                                        performanceComparator
                                    )

                                    // Lưu cấu hình cân bằng

                                    keepBest(
                                        balanced,
                                        build,
                                        balancedComparator
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ======================================
        // CHỌN CẤU HÌNH KHÔNG TRÙNG LẶP
        // ======================================

        val selected = mutableListOf<PcBuild>()

        fun select(
            candidates: List<PcBuild>,
            name: String
        ) {

            val candidate =
                candidates.firstOrNull { build ->

                    selected.none {
                        signature(it) == signature(build)
                    }
                }

            if (candidate != null) {
                selected.add(
                    candidate.copy(name = name)
                )
            }
        }

        // ======================================
        // SẮP XẾP THEO ƯU TIÊN KHÁCH HÀNG
        // ======================================

        when (priority.uppercase()) {

            "PERFORMANCE" -> {

                select(
                    performance,
                    "PC Hiệu năng cao"
                )

                select(
                    balanced,
                    "PC Cân bằng"
                )

                select(
                    saving,
                    "PC Tiết kiệm"
                )
            }

            "SAVING" -> {

                select(
                    saving,
                    "PC Tiết kiệm"
                )

                select(
                    balanced,
                    "PC Cân bằng"
                )

                select(
                    performance,
                    "PC Hiệu năng cao"
                )
            }

            else -> {

                select(
                    balanced,
                    "PC Cân bằng"
                )

                select(
                    saving,
                    "PC Tiết kiệm"
                )

                select(
                    performance,
                    "PC Hiệu năng cao"
                )
            }
        }

        return selected
    }
}
