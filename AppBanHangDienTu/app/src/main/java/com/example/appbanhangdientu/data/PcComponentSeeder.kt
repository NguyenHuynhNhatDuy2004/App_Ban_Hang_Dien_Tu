package com.example.appbanhangdientu.data

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue

object PcComponentSeeder {

    private data class Component(
        val id: Int,
        val title: String,
        val category: String,
        val price: Long,
        val imageName: String,
        val description: String,
        val specifications: Map<String, String>
    )

    private val categories = listOf(
        "CPU",
        "Mainboard",
        "RAM",
        "GPU",
        "SSD",
        "PSU",
        "Case",
        "Màn hình",
        "Bàn phím",
        "Chuột"
    )

    private val components = listOf(

        // =========================
        // CPU
        // =========================

        Component(
            101,
            "Intel Core i3-12100F",
            "CPU",
            1900000,
            "cpu_i3_12100f",
            "CPU Intel 4 nhân 8 luồng, phù hợp PC phổ thông.",
            mapOf(
                "socket" to "LGA1700",
                "cores" to "4",
                "threads" to "8",
                "power" to "89",
                "integratedGraphics" to "false",
                "performance" to "40"
            )
        ),

        Component(
            102,
            "Intel Core i5-12400F",
            "CPU",
            2900000,
            "cpu_i5_12400f",
            "CPU Intel 6 nhân 12 luồng dành cho Gaming.",
            mapOf(
                "socket" to "LGA1700",
                "cores" to "6",
                "threads" to "12",
                "power" to "117",
                "integratedGraphics" to "false",
                "performance" to "65"
            )
        ),

        Component(
            103,
            "AMD Ryzen 7 7700",
            "CPU",
            6500000,
            "cpu_ryzen7_7700",
            "CPU AMD 8 nhân 16 luồng dành cho Gaming và đồ họa.",
            mapOf(
                "socket" to "AM5",
                "cores" to "8",
                "threads" to "16",
                "power" to "88",
                "integratedGraphics" to "true",
                "performance" to "90"
            )
        ),

        Component(
            104,
            "Intel Core i3-12100",
            "CPU",
            2400000,
            "cpu_i3_12100",
            "CPU văn phòng tích hợp Intel UHD Graphics 730.",
            mapOf(
                "socket" to "LGA1700",
                "cores" to "4",
                "threads" to "8",
                "power" to "89",
                "integratedGraphics" to "true",
                "performance" to "40"
            )
        ),

        // =========================
        // MAINBOARD
        // =========================

        Component(
            201,
            "ASUS PRIME H610M-K D4",
            "Mainboard",
            1800000,
            "mainboard_h610m",
            "Mainboard Intel LGA1700 hỗ trợ RAM DDR4.",
            mapOf(
                "socket" to "LGA1700",
                "chipset" to "H610",
                "ramType" to "DDR4",
                "formFactor" to "mATX",
                "storageInterface" to "NVMe"
            )
        ),

        Component(
            202,
            "ASUS PRIME B660M-A D4",
            "Mainboard",
            2900000,
            "mainboard_b660m",
            "Mainboard Intel B660 dành cho PC Gaming.",
            mapOf(
                "socket" to "LGA1700",
                "chipset" to "B660",
                "ramType" to "DDR4",
                "formFactor" to "mATX",
                "storageInterface" to "NVMe"
            )
        ),

        Component(
            203,
            "ASUS TUF GAMING B650M-PLUS",
            "Mainboard",
            4500000,
            "mainboard_b650m",
            "Mainboard AMD AM5 hỗ trợ RAM DDR5.",
            mapOf(
                "socket" to "AM5",
                "chipset" to "B650",
                "ramType" to "DDR5",
                "formFactor" to "mATX",
                "storageInterface" to "NVMe"
            )
        ),

        // =========================
        // RAM
        // =========================

        Component(
            301,
            "Kingston Fury 16GB DDR4",
            "RAM",
            850000,
            "ram_ddr4_16gb",
            "RAM DDR4 dung lượng 16GB.",
            mapOf(
                "ramType" to "DDR4",
                "capacity" to "16",
                "speed" to "3200"
            )
        ),

        Component(
            302,
            "Kingston Fury 32GB DDR4",
            "RAM",
            1600000,
            "ram_ddr4_32gb",
            "RAM DDR4 dung lượng 32GB.",
            mapOf(
                "ramType" to "DDR4",
                "capacity" to "32",
                "speed" to "3200"
            )
        ),

        Component(
            303,
            "Kingston Fury 32GB DDR5",
            "RAM",
            2600000,
            "ram_ddr5_32gb",
            "RAM DDR5 dành cho hệ thống hiệu năng cao.",
            mapOf(
                "ramType" to "DDR5",
                "capacity" to "32",
                "speed" to "5600"
            )
        ),

        // =========================
        // GPU
        // =========================

        Component(
            401,
            "NVIDIA GTX 1650 4GB",
            "GPU",
            3500000,
            "gpu_gtx1650",
            "Card đồ họa dành cho Gaming phổ thông.",
            mapOf(
                "vram" to "4",
                "power" to "75",
                "recommendedPsu" to "300",
                "performance" to "35"
            )
        ),

        Component(
            402,
            "NVIDIA RTX 4060 8GB",
            "GPU",
            8500000,
            "gpu_rtx4060",
            "Card đồ họa hỗ trợ Ray Tracing và DLSS.",
            mapOf(
                "vram" to "8",
                "power" to "115",
                "recommendedPsu" to "550",
                "performance" to "70"
            )
        ),

        Component(
            403,
            "NVIDIA RTX 4070 12GB",
            "GPU",
            15000000,
            "gpu_rtx4070",
            "Card đồ họa dành cho Gaming và thiết kế.",
            mapOf(
                "vram" to "12",
                "power" to "200",
                "recommendedPsu" to "650",
                "performance" to "95"
            )
        ),

        // =========================
        // SSD
        // =========================

        Component(
            501,
            "Kingston NVMe SSD 500GB",
            "SSD",
            850000,
            "ssd_kingston_500gb",
            "Ổ cứng SSD NVMe dung lượng 500GB.",
            mapOf(
                "interface" to "NVMe",
                "capacity" to "500"
            )
        ),

        Component(
            502,
            "Kingston NVMe SSD 1TB",
            "SSD",
            1500000,
            "ssd_kingston_1tb",
            "Ổ cứng SSD NVMe dung lượng 1TB.",
            mapOf(
                "interface" to "NVMe",
                "capacity" to "1000"
            )
        ),

        Component(
            503,
            "Samsung NVMe SSD 2TB",
            "SSD",
            3200000,
            "ssd_samsung_2tb",
            "Ổ cứng SSD NVMe dung lượng 2TB.",
            mapOf(
                "interface" to "NVMe",
                "capacity" to "2000"
            )
        ),

        // =========================
        // PSU
        // =========================

        Component(
            601,
            "Cooler Master PSU 500W",
            "PSU",
            950000,
            "psu_500w",
            "Bộ nguồn máy tính công suất 500W.",
            mapOf(
                "wattage" to "500",
                "formFactor" to "ATX"
            )
        ),

        Component(
            602,
            "Cooler Master PSU 650W",
            "PSU",
            1500000,
            "psu_650w",
            "Bộ nguồn máy tính công suất 650W.",
            mapOf(
                "wattage" to "650",
                "formFactor" to "ATX"
            )
        ),

        Component(
            603,
            "Cooler Master PSU 750W",
            "PSU",
            2200000,
            "psu_750w",
            "Bộ nguồn máy tính công suất 750W.",
            mapOf(
                "wattage" to "750",
                "formFactor" to "ATX"
            )
        ),

        // =========================
        // CASE
        // =========================

        Component(
            701,
            "Case PC mATX Basic",
            "Case",
            650000,
            "case_basic",
            "Vỏ máy tính dành cho PC văn phòng.",
            mapOf(
                "formFactor" to "mATX",
                "supportedPsu" to "ATX"
            )
        ),

        Component(
            702,
            "Case PC Gaming mATX",
            "Case",
            1200000,
            "case_gaming",
            "Vỏ máy tính Gaming hỗ trợ mainboard mATX.",
            mapOf(
                "formFactor" to "mATX",
                "supportedPsu" to "ATX"
            )
        ),

        // =========================
        // MÀN HÌNH
        // =========================

        Component(
            801,
            "Màn hình IPS 24 inch",
            "Màn hình",
            2500000,
            "monitor_24",
            "Màn hình Full HD dành cho học tập và văn phòng.",
            mapOf(
                "size" to "24",
                "resolution" to "1920x1080",
                "refreshRate" to "75"
            )
        ),

        Component(
            802,
            "Màn hình Gaming 27 inch",
            "Màn hình",
            4500000,
            "monitor_27",
            "Màn hình Gaming tần số quét cao.",
            mapOf(
                "size" to "27",
                "resolution" to "2560x1440",
                "refreshRate" to "144"
            )
        ),

        // =========================
        // BÀN PHÍM
        // =========================

        Component(
            901,
            "Bàn phím văn phòng",
            "Bàn phím",
            250000,
            "keyboard_office",
            "Bàn phím có dây dành cho văn phòng.",
            mapOf("connection" to "USB")
        ),

        Component(
            902,
            "Bàn phím cơ Gaming",
            "Bàn phím",
            850000,
            "keyboard_gaming",
            "Bàn phím cơ dành cho Gaming.",
            mapOf(
                "connection" to "USB",
                "type" to "Mechanical"
            )
        ),

        // =========================
        // CHUỘT
        // =========================

        Component(
            1001,
            "Chuột văn phòng",
            "Chuột",
            150000,
            "mouse_office",
            "Chuột quang có dây dành cho văn phòng.",
            mapOf("connection" to "USB")
        ),

        Component(
            1002,
            "Chuột Gaming",
            "Chuột",
            650000,
            "mouse_gaming",
            "Chuột dành cho Gaming.",
            mapOf(
                "connection" to "USB",
                "dpi" to "12000"
            )
        )
    )

    fun seed(
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {

        val db = FirebaseManager.db

        val documents = mutableListOf<
                Pair<DocumentReference, Map<String, Any>>
                >()

        // Khởi tạo danh mục

        categories.forEachIndexed { index, title ->

            val id = index + 10

            val data = mapOf<String, Any>(
                "id" to id,
                "title" to title
            )

            documents.add(
                FirebaseManager.categories
                    .document(id.toString()) to data
            )
        }

        // Khởi tạo sản phẩm linh kiện

        components.forEach { component ->

            val data = mapOf<String, Any>(
                "id" to component.id,
                "title" to component.title,
                "description" to component.description,
                "price" to component.price,
                "category" to component.category,
                "imageName" to component.imageName,
                "rating" to 0.0,
                "reviewCount" to 0,
                "active" to true,
                "specifications" to component.specifications,
                "createdAt" to FieldValue.serverTimestamp()
            )

            documents.add(
                FirebaseManager.products
                    .document(component.id.toString()) to data
            )
        }

        // Chỉ thêm dữ liệu chưa tồn tại

        db.runTransaction { transaction ->

            val missing = documents.filter {
                !transaction.get(it.first).exists()
            }

            missing.forEach {
                transaction.set(it.first, it.second)
            }

            Unit

        }.addOnSuccessListener {

            onSuccess()

        }.addOnFailureListener {

            onError(it)
        }
    }
}
