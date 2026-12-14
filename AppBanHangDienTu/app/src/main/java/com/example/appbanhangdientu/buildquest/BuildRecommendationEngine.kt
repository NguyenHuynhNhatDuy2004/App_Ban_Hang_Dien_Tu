
package com.example.appbanhangdientu.buildquest

import com.example.appbanhangdientu.model.PcBuild
import com.example.appbanhangdientu.model.Product

object BuildRecommendationEngine {

    fun recommend(
        products: List<Product>,
        budget: Long,
        purpose: String,
        priority: String,
        devices: List<String>
    ): List<PcBuild> {

        fun items(category: String): List<Product> {
            return products
                .filter { it.category == category }
                .sortedBy { it.price }
                .take(8)
        }

        val cpus = items("CPU")
        val mainboards = items("Mainboard")
        val rams = items("RAM")
        val gpus = items("GPU")
        val ssds = items("SSD")
        val psus = items("PSU")
        val cases = items("Case")

        val peripherals = mutableListOf<Product>()

        val deviceCategories = mapOf(
            "MONITOR" to "Màn hình",
            "KEYBOARD" to "Bàn phím",
            "MOUSE" to "Chuột"
        )

        devices.distinct().forEach { device ->

            val category = deviceCategories[device]

            if (category != null) {

                val product = items(category).firstOrNull()
                    ?: return emptyList()

                peripherals.add(product)
            }
        }

        val candidates = mutableListOf<PcBuild>()

        for (cpu in cpus) {

            val socket = cpu.specifications["socket"]
                ?: continue

            val compatibleBoards = mainboards.filter {
                it.specifications["socket"] == socket
            }

            val gpuOptions = mutableListOf<Product?>()

            gpuOptions.addAll(gpus)

            if (cpu.specifications["integratedGraphics"]
                == "true"
            ) {
                gpuOptions.add(null)
            }

            for (board in compatibleBoards) {

                val compatibleRams = rams.filter {
                    it.specifications["ramType"] ==
                            board.specifications["ramType"]
                }

                for (ram in compatibleRams)
                    for (gpu in gpuOptions)
                        for (ssd in ssds)
                            for (psu in psus)
                                for (case in cases) {

                                    val components = listOfNotNull(
                                        cpu,
                                        board,
                                        ram,
                                        gpu,
                                        ssd,
                                        psu,
                                        case
                                    ) + peripherals

                                    val total = components.sumOf {
                                        it.price
                                    }

                                    if (total > budget) {
                                        continue
                                    }

                                    val cpuScore =
                                        cpu.specifications["performance"]
                                            ?.toDoubleOrNull() ?: 0.0

                                    val gpuScore =
                                        gpu?.specifications?.get("performance")
                                            ?.toDoubleOrNull() ?: 0.0

                                    val ramScore =
                                        ram.specifications["capacity"]
                                            ?.toDoubleOrNull() ?: 0.0

                                    val storageScore =
                                        ssd.specifications["capacity"]
                                            ?.toDoubleOrNull() ?: 0.0

                                    val score = when (purpose.uppercase()) {

                                        "GAMING" -> {

                                            cpuScore * 0.30 +
                                                    gpuScore * 0.55 +
                                                    ramScore * 0.40 +
                                                    storageScore * 0.002
                                        }

                                        "DESIGN", "GRAPHICS", "EDITING" -> {

                                            cpuScore * 0.40 +
                                                    gpuScore * 0.40 +
                                                    ramScore * 0.65 +
                                                    storageScore * 0.004
                                        }

                                        else -> {

                                            cpuScore * 0.65 +
                                                    gpuScore * 0.10 +
                                                    ramScore * 0.50 +
                                                    storageScore * 0.003
                                        }
                                    }

                                    val build = PcBuild(
                                        name = "PC đề xuất",
                                        components = components,
                                        performance = score
                                    )

                                    if (CompatibilityChecker
                                            .isCompatible(build)
                                    ) {
                                        candidates.add(build)
                                    }
                                }
            }
        }

        if (candidates.isEmpty()) {
            return emptyList()
        }

        val selected = mutableListOf<PcBuild>()

        fun remaining(): List<PcBuild> {

            return candidates.filter { candidate ->

                selected.none { existing ->

                    existing.components.map { it.id }.sorted() ==
                            candidate.components.map { it.id }.sorted()
                }
            }
        }

        val saving = candidates.minByOrNull {
            it.totalPrice
        }

        saving?.let {

            selected.add(
                it.copy(name = "PC Tiết kiệm")
            )
        }

        val performance = remaining().maxByOrNull {
            it.performance
        }

        performance?.let {

            selected.add(
                it.copy(name = "PC Hiệu năng cao")
            )
        }

        val balanced = remaining().maxByOrNull {

            it.performance /
                    (it.totalPrice / 1000000.0)
        }

        balanced?.let {

            selected.add(
                it.copy(name = "PC Cân bằng")
            )
        }

        return when (priority) {

            "PERFORMANCE" -> selected.sortedByDescending {
                it.performance
            }

            "SAVING" -> selected.sortedBy {
                it.totalPrice
            }

            else -> selected.sortedByDescending {

                it.performance /
                        (it.totalPrice / 1000000.0)
            }
        }
    }
}
