package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appbanhangdientu.adapter.AdminVoucherAdapter
import com.example.appbanhangdientu.data.AdminVoucherRepository
import com.example.appbanhangdientu.databinding.ActivityAdminVoucherListBinding
import com.example.appbanhangdientu.model.Voucher
import com.google.firebase.firestore.ListenerRegistration

class AdminVoucherListActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminVoucherListBinding
    private lateinit var voucherAdapter: AdminVoucherAdapter
    private var listener: ListenerRegistration? = null
    private var allVouchers: List<Voucher> = emptyList()

    private var isLoading = false
    private var hasError = false
    private var isUpdating = false
    private var isNavigating = false
    private var isActiveScreen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminVoucherListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
    }

    override fun onStart() {
        super.onStart()
        isActiveScreen = true
        if (!isFinishing) {
            loadVouchers()
        }
    }

    override fun onResume() {
        super.onResume()
        isNavigating = false
    }

    override fun onStop() {
        isActiveScreen = false
        listener?.remove()
        listener = null
        super.onStop()
    }

    private fun setupRecyclerView() {
        voucherAdapter = AdminVoucherAdapter(
            onEditClick = { voucher ->
                openVoucherForm(voucher.code)
            },
            onToggleStatusClick = { voucher ->
                confirmStatusChange(voucher)
            }
        )

        binding.voucherRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.voucherRecyclerView.adapter = voucherAdapter
    }

    private fun filterVouchers() {
        if (isLoading || hasError) return

        val query = binding.searchEdt.text.toString().trim().lowercase()
        val filtered = allVouchers.filter { voucher ->
            voucher.code.lowercase().contains(query) ||
                    voucher.description.lowercase().contains(query)
        }

        voucherAdapter.submitList(filtered)
        binding.voucherCountTxt.text = "${filtered.size}/${allVouchers.size} mã giảm giá"
        binding.emptyTxt.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.emptyTxt.text = "Không tìm thấy mã giảm giá phù hợp"
    }

    private fun loadVouchers() {
        listener?.remove()
        isLoading = true
        hasError = false

        binding.progressBar.visibility = View.VISIBLE
        binding.emptyTxt.visibility = View.GONE
        binding.retryBtn.visibility = View.GONE
        binding.voucherCountTxt.text = "Đang tải mã giảm giá..."
        voucherAdapter.submitList(emptyList())

        listener = AdminVoucherRepository.listenVouchers(
            onSuccess = { vouchers ->
                if (isActivityValid()) {
                    allVouchers = vouchers
                    isLoading = false
                    hasError = false
                    binding.progressBar.visibility = View.GONE
                    filterVouchers()
                }
            },
            onError = { error ->
                if (isActivityValid()) {
                    isLoading = false
                    hasError = true
                    binding.progressBar.visibility = View.GONE
                    binding.emptyTxt.visibility = View.VISIBLE
                    binding.emptyTxt.text = "Không thể tải mã giảm giá.\n${error.message ?: ""}"
                    binding.retryBtn.visibility = View.VISIBLE
                    binding.voucherCountTxt.text = "Không thể tải dữ liệu"
                    voucherAdapter.submitList(emptyList())
                }
            }
        )
    }

    private fun confirmStatusChange(voucher: Voucher) {
        if (isUpdating || isNavigating) return

        val newStatus = !voucher.active
        val action = if (newStatus) "Kích hoạt" else "Tạm dừng"

        AlertDialog.Builder(this)
            .setTitle("$action mã giảm giá")
            .setMessage("Bạn có muốn $action mã ${voucher.code}?")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xác nhận") { _, _ ->
                if (!isUpdating) {
                    updateVoucherStatus(voucher.code, newStatus)
                }
            }
            .show()
    }

    private fun updateVoucherStatus(code: String, active: Boolean) {
        isUpdating = true
        AdminVoucherRepository.updateVoucherStatus(
            code = code,
            active = active,
            onSuccess = {
                isUpdating = false
                if (isActivityValid()) {
                    showMessage("Cập nhật trạng thái thành công")
                }
            },
            onError = { error ->
                isUpdating = false
                if (isActivityValid()) {
                    showMessage("Lỗi: ${error.message}")
                }
            }
        )
    }

    private fun openVoucherForm(code: String? = null) {
        if (isNavigating || isUpdating) return
        isNavigating = true

        val intent = Intent(this, AdminAddEditVoucherActivity::class.java)
        code?.let {
            intent.putExtra("VOUCHER_CODE", it)
        }
        startActivity(intent)
    }

    private fun setupListeners() {
        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.addVoucherBtn.setOnClickListener {
            openVoucherForm()
        }

        binding.retryBtn.setOnClickListener {
            if (!isLoading) {
                loadVouchers()
            }
        }

        binding.searchEdt.doAfterTextChanged {
            filterVouchers()
        }
    }

    private fun isActivityValid(): Boolean {
        return isActiveScreen && !isFinishing && !isDestroyed
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
