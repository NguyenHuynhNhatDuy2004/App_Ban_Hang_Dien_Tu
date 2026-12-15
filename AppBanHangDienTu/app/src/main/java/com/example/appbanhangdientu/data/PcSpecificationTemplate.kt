package com.example.appbanhangdientu.data

object PcSpecificationTemplate {

    fun getKeys(category: String): List<String> {

        return when (category) {

            "CPU" -> listOf(
                "socket",
                "cores",
                "threads",
                "power",
                "integratedGraphics",
                "performance"
            )

            "Mainboard" -> listOf(
                "socket",
                "chipset",
                "ramType",
                "formFactor",
                "storageInterface"
            )

            "RAM" -> listOf(
                "ramType",
                "capacity",
                "speed"
            )

            "GPU" -> listOf(
                "vram",
                "power",
                "recommendedPsu",
                "performance"
            )

            "SSD" -> listOf(
                "interface",
                "capacity"
            )

            "PSU" -> listOf(
                "wattage",
                "formFactor"
            )

            "Case" -> listOf(
                "formFactor",
                "supportedPsu"
            )

            else -> emptyList()
        }
    }

    fun createTemplate(category: String): String {

        return getKeys(category)

            .joinToString("\n") {

                "$it="
            }
    }

    fun parseSpecifications(
        input: String
    ): Map<String, String> {

        val result =
            linkedMapOf<String, String>()

        input.lineSequence()

            .filter { it.isNotBlank() }

            .forEach { line ->

                val parts = line.split(
                    "=",
                    limit = 2
                )

                require(parts.size == 2) {

                    "Sai định dạng: $line"
                }

                val key = parts[0].trim()

                val value = parts[1].trim()

                require(key.isNotBlank()) {

                    "Tên thông số không được để trống"
                }

                require(value.isNotBlank()) {

                    "Chưa nhập giá trị cho $key"
                }

                require(!result.containsKey(key)) {

                    "Thông số $key bị trùng"
                }

                result[key] = value
            }

        return result
    }

    fun validate(

        category: String,

        specifications: Map<String, String>

    ): String? {

        val missingKeys =
            getKeys(category).filter {

                specifications[it].isNullOrBlank()
            }

        if (missingKeys.isNotEmpty()) {

            return "Thiếu thông số: " +
                    missingKeys.joinToString()
        }

        val numericKeys = listOf(

            "cores",

            "threads",

            "power",

            "performance",

            "recommendedPsu",

            "wattage"
        )

        numericKeys.forEach { key ->

            val value = specifications[key]

            if (value != null) {

                val number = value.toDoubleOrNull()

                if (number == null ||
                    !number.isFinite() ||
                    number <= 0
                ) {

                    return "$key phải là số dương"
                }
            }
        }

        val integratedGraphics =
            specifications["integratedGraphics"]

        if (integratedGraphics != null &&

            integratedGraphics !in
            listOf("true", "false")

        ) {

            return "integratedGraphics phải là true hoặc false"
        }

        return null
    }
}