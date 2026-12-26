
package com.example.appbanhangdientu

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.LinearLayoutManager
import android.view.ViewGroup
import android.widget.TextView
import com.example.appbanhangdientu.databinding.ActivityAdminUserListBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration

class AdminUserListActivity : AdminBaseActivity() {

    private lateinit var binding: ActivityAdminUserListBinding

    private val db = FirebaseFirestore.getInstance()

    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAdminUserListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backBtn.setOnClickListener { finish() }

        binding.userRecyclerView.layoutManager =
            LinearLayoutManager(this)
    }

    override fun onStart() {
        super.onStart()

        listener = db.collection("users")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    showMessage("Lỗi: ${error.message}")
                    return@addSnapshotListener
                }

                val users = snapshot?.documents
                    ?.filter {
                        it.getString("role") == "customer"
                    } ?: emptyList()

                binding.userRecyclerView.adapter =
                    UserAdapter(users)
            }
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    inner class UserAdapter(
        private val users: List<DocumentSnapshot>
    ) : RecyclerView.Adapter<UserAdapter.Holder>() {

        inner class Holder(
            val text: TextView
        ) : RecyclerView.ViewHolder(text)

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
        ): Holder {

            val text = TextView(parent.context)

            text.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            text.setPadding(32, 28, 32, 28)
            text.textSize = 16f

            return Holder(text)
        }

        override fun onBindViewHolder(
            holder: Holder,
            position: Int
        ) {

            val user = users[position]

            val name = user.getString("fullName") ?: ""
            val email = user.getString("email") ?: ""
            val locked = user.getBoolean("isLocked") == true

            holder.text.text =
                "$name\n$email\n" +
                        if (locked) "Đã khóa" else "Đang hoạt động"

            holder.text.setOnClickListener {
                manageUser(user)
            }
        }

        override fun getItemCount(): Int = users.size
    }

    private fun manageUser(user: DocumentSnapshot) {

        val locked = user.getBoolean("isLocked") == true

        val action = if (locked) {
            "Mở khóa"
        } else {
            "Khóa tài khoản"
        }

        AlertDialog.Builder(this)
            .setTitle(user.getString("fullName") ?: "Khách hàng")
            .setMessage(user.getString("email") ?: "")
            .setPositiveButton(action) { _, _ ->

                db.collection("users")
                    .document(user.id)
                    .update("isLocked", !locked)
                    .addOnSuccessListener {
                        showMessage("Cập nhật thành công")
                    }
                    .addOnFailureListener {
                        showMessage("Lỗi: ${it.message}")
                    }
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
