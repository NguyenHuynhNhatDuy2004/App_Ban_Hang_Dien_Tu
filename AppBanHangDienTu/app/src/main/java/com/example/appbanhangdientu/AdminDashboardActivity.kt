
package com.example.appbanhangdientu

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import com.example.appbanhangdientu.databinding.ActivityAdminDashboardBinding
import com.google.firebase.auth.FirebaseAuth

class AdminDashboardActivity : AdminBaseActivity() {

    private lateinit var binding:
            ActivityAdminDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        binding = ActivityAdminDashboardBinding
            .inflate(layoutInflater)

        setContentView(binding.root)

        binding.productMgmtBtn.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    AdminProductListActivity::class.java
                )
            )
        }

        binding.orderMgmtBtn.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    AdminOrderListActivity::class.java
                )
            )
        }

        binding.revenueBtn.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    AdminRevenueActivity::class.java
                )
            )
        }

        binding.userMgmtBtn.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    AdminUserListActivity::class.java
                )
            )
        }

        binding.root.setOnLongClickListener {

            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Đăng xuất quản trị")
                .setMessage("Bạn có muốn đăng xuất?")
                .setPositiveButton("Đăng xuất") { _, _ ->

                    logout()
                }
                .setNegativeButton("Hủy", null)
                .show()

            true
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {

        menu.add(0, 100, 0, "Đăng xuất")

        return true
    }

    override fun onOptionsItemSelected(
        item: MenuItem
    ): Boolean {

        if (item.itemId == 100) {

            logout()

            return true
        }

        return super.onOptionsItemSelected(item)
    }

    private fun logout() {

        FirebaseAuth.getInstance().signOut()

        val intent = Intent(
            this,
            LoginActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }
}
