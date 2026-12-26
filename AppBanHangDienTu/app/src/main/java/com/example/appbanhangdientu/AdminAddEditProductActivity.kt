package com.example.appbanhangdientu

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import com.example.appbanhangdientu.data.AdminProductRepository
import com.example.appbanhangdientu.data.FirebaseManager
import com.example.appbanhangdientu.data.PcSpecificationTemplate
import com.example.appbanhangdientu.databinding.ActivityAdminAddEditProductBinding

class AdminAddEditProductActivity : AdminBaseActivity() {

    private lateinit var binding:
            ActivityAdminAddEditProductBinding

    private var productId: Int? = null

    private var categories =
        emptyList<String>()

    private var selectedImageName =
        "intro_logo"

    private var isLoading = false

    private var isSaving = false

    private var formReady = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding =
            ActivityAdminAddEditProductBinding.inflate(
                layoutInflater
            )

        setContentView(binding.root)

        productId =
            intent.getIntExtra("PRODUCT_ID", -1)
                .takeIf { it > 0 }

        binding.formTitle.text =
            if (productId == null) {

                "Thêm sản phẩm"

            } else {

                "Chỉnh sửa sản phẩm"
            }

        setupListeners()

        loadForm()
    }

    private fun loadForm() {

        if (isLoading || isSaving) return

        isLoading = true

        formReady = false

        binding.statusTxt.visibility = View.GONE

        binding.retryBtn.visibility = View.GONE

        updateButtons()

        FirebaseManager.categories

            .get()

            .addOnSuccessListener { snapshot ->

                if (!isActivityValid()) {

                    return@addOnSuccessListener
                }

                categories = snapshot.documents

                    .mapNotNull {
                        it.getString("title")
                    }

                    .filter {
                        it.isNotBlank() &&
                                it != "Tất cả"
                    }

                    .distinct()

                    .sorted()

                if (categories.isEmpty()) {

                    showLoadError(
                        "Chưa có danh mục sản phẩm"
                    )

                    return@addOnSuccessListener
                }

                setupCategorySpinner()

                loadProduct()
            }

            .addOnFailureListener {

                if (isActivityValid()) {

                    showLoadError(
                        "Không thể tải danh mục: " +
                                it.message
                    )
                }
            }
    }

    private fun setupCategorySpinner() {

        binding.categorySpinner.adapter =

            ArrayAdapter(

                this,

                android.R.layout.simple_spinner_item,

                listOf("Chọn danh mục") + categories

            ).apply {

                setDropDownViewResource(

                    android.R.layout
                        .simple_spinner_dropdown_item
                )
            }
    }

    private fun loadProduct() {

        val id = productId

        if (id == null) {

            finishLoading()

            return
        }

        AdminProductRepository.getProductById(

            context = this,

            productId = id,

            onSuccess = { product ->

                if (isActivityValid()) {

                    if (product == null) {

                        showLoadError(
                            "Sản phẩm không tồn tại"
                        )

                    } else {

                        binding.titleEdt.setText(
                            product.title
                        )

                        binding.priceEdt.setText(
                            product.price.toBigDecimal()
                                .stripTrailingZeros()
                                .toPlainString()
                        )

                        binding.descEdt.setText(
                            product.description
                        )

                        val position =
                            categories.indexOf(
                                product.category
                            )

                        binding.categorySpinner
                            .setSelection(position + 1)

                        selectedImageName =
                            product.imageName

                        displayImage()

                        binding.specsEdt.setText(

                            product.specifications

                                .entries

                                .joinToString("\n") {

                                    "${it.key}=${it.value}"
                                }
                        )

                        finishLoading()
                    }
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    showLoadError(
                        error.message
                            ?: "Không thể tải sản phẩm"
                    )
                }
            }
        )
    }

    private fun finishLoading() {

        isLoading = false

        formReady = true

        updateButtons()
    }

    private fun showLoadError(message: String) {

        isLoading = false

        formReady = false

        binding.statusTxt.text = message

        binding.statusTxt.visibility = View.VISIBLE

        binding.retryBtn.visibility = View.VISIBLE

        updateButtons()
    }    // ==========================================
    // CHỌN HÌNH ẢNH
    // ==========================================

    private fun chooseImage() {

        if (!formReady || isSaving) return

        FirebaseManager.products

            .get()

            .addOnSuccessListener { snapshot ->

                if (!isActivityValid() || isSaving) {

                    return@addOnSuccessListener
                }

                val images =

                    (
                            listOf(
                                "intro_logo",
                                selectedImageName
                            ) +

                                    snapshot.documents.mapNotNull {

                                        it.getString("imageName")
                                    }

                            ).distinct()

                        .filter { name ->

                            resources.getIdentifier(

                                name,

                                "drawable",

                                packageName

                            ) != 0
                        }

                        .sorted()

                AlertDialog.Builder(this)

                    .setTitle("Chọn hình ảnh sản phẩm")

                    .setItems(
                        images.toTypedArray()
                    ) { _, position ->

                        selectedImageName =
                            images[position]

                        displayImage()
                    }

                    .setNegativeButton("Hủy", null)

                    .show()
            }

            .addOnFailureListener {

                if (isActivityValid()) {

                    showMessage(
                        "Không thể tải danh sách ảnh"
                    )
                }
            }
    }

    private fun displayImage() {

        val imageId =
            resources.getIdentifier(

                selectedImageName,

                "drawable",

                packageName

            ).takeIf { it != 0 }

                ?: R.drawable.intro_logo

        binding.productImg.setImageResource(imageId)

        binding.imageNameTxt.text =
            selectedImageName
    }

    // ==========================================
    // TẠO MẪU THÔNG SỐ
    // ==========================================

    private fun getSelectedCategory(): String? {

        return categories.getOrNull(

            binding.categorySpinner
                .selectedItemPosition - 1
        )
    }

    private fun createSpecTemplate() {

        val category =
            getSelectedCategory()

        if (category == null) {

            showMessage(
                "Vui lòng chọn danh mục"
            )

            return
        }

        val template =
            PcSpecificationTemplate
                .createTemplate(category)

        if (template.isBlank()) {

            showMessage(
                "Danh mục này không có mẫu bắt buộc"
            )

            return
        }

        if (binding.specsEdt.text.isNullOrBlank()) {

            binding.specsEdt.setText(template)

        } else {

            AlertDialog.Builder(this)

                .setTitle("Thay thế thông số")

                .setMessage(
                    "Bạn muốn thay nội dung hiện tại " +
                            "bằng mẫu của danh mục $category?"
                )

                .setNegativeButton("Hủy", null)

                .setPositiveButton("Thay thế") { _, _ ->

                    binding.specsEdt.setText(template)
                }

                .show()
        }
    }

    // ==========================================
    // KIỂM TRA VÀ LƯU SẢN PHẨM
    // ==========================================

    private fun saveProduct() {

        if (!formReady || isSaving || isLoading) return

        val title =
            binding.titleEdt.text.toString().trim()

        val category =
            getSelectedCategory()

        val price =
            binding.priceEdt.text.toString()
                .trim().toDoubleOrNull()

        val description =
            binding.descEdt.text.toString().trim()

        if (title.isBlank() || title.length > 200) {

            binding.titleEdt.error =
                "Tên sản phẩm không hợp lệ"

            return
        }

        if (category == null) {

            showMessage(
                "Vui lòng chọn danh mục"
            )

            return
        }

        if (price == null ||
            !price.isFinite() ||
            price <= 0
        ) {

            binding.priceEdt.error =
                "Giá bán phải lớn hơn 0"

            return
        }

        if (description.isBlank()) {

            binding.descEdt.error =
                "Vui lòng nhập mô tả"

            return
        }

        val specifications = try {

            PcSpecificationTemplate
                .parseSpecifications(

                    binding.specsEdt.text.toString()
                )

        } catch (error: IllegalArgumentException) {

            binding.specsEdt.error =
                error.message

            return
        }

        val specError =
            PcSpecificationTemplate.validate(

                category,

                specifications
            )

        if (specError != null) {

            binding.specsEdt.error = specError

            binding.specsEdt.requestFocus()

            return
        }

        isSaving = true

        updateButtons()

        AdminProductRepository.saveProduct(

            productId = productId,

            title = title,

            category = category,

            price = price,

            description = description,

            imageName = selectedImageName,

            specifications = specifications,

            onSuccess = {

                if (isActivityValid()) {

                    isSaving = false

                    showMessage(
                        "Lưu sản phẩm thành công"
                    )

                    finish()
                }
            },

            onError = { error ->

                if (isActivityValid()) {

                    isSaving = false

                    updateButtons()

                    showMessage(
                        "Lỗi: ${error.message}"
                    )
                }
            }
        )
    }    private fun updateButtons() {

        val enabled =
            formReady && !isLoading && !isSaving

        binding.saveBtn.isEnabled = enabled

        binding.chooseImageBtn.isEnabled = enabled

        binding.specTemplateBtn.isEnabled = enabled

        binding.titleEdt.isEnabled = enabled

        binding.priceEdt.isEnabled = enabled

        binding.categorySpinner.isEnabled = enabled

        binding.descEdt.isEnabled = enabled

        binding.specsEdt.isEnabled = enabled

        binding.progressBar.visibility =

            if (isLoading || isSaving) View.VISIBLE

            else View.GONE

        binding.saveBtn.text =

            if (isSaving) {

                "Đang lưu..."

            } else {

                "Lưu sản phẩm"
            }
    }

    private fun setupListeners() {

        binding.backBtn.setOnClickListener {

            handleBack()
        }

        binding.chooseImageBtn.setOnClickListener {

            chooseImage()
        }

        binding.specTemplateBtn.setOnClickListener {

            createSpecTemplate()
        }

        binding.saveBtn.setOnClickListener {

            saveProduct()
        }

        binding.retryBtn.setOnClickListener {

            loadForm()
        }

        onBackPressedDispatcher.addCallback(

            this,

            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    handleBack()
                }
            }
        )
    }

    private fun handleBack() {

        if (isSaving) {

            showMessage(
                "Đang lưu sản phẩm, vui lòng chờ"
            )

        } else {

            finish()
        }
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