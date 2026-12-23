
package com.example.appbanhangdientu

import android.content.Intent
import android.view.View
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

open class AdminBaseActivity : BaseActivity() {

    override fun shouldShowChatBubble(): Boolean = false

    override fun onStart() {
        super.onStart()

        val root = findViewById<View>(android.R.id.content)

        root.visibility = View.INVISIBLE

        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            denyAccess()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (
                    document.getString("role") == "admin" &&
                    document.getBoolean("isLocked") != true
                ) {
                    root.visibility = View.VISIBLE
                } else {
                    denyAccess()
                }
            }
            .addOnFailureListener {
                denyAccess()
            }
    }

    private fun denyAccess() {

        FirebaseAuth.getInstance().signOut()

        Toast.makeText(
            this,
            "Bạn không có quyền quản trị",
            Toast.LENGTH_SHORT
        ).show()

        val intent = Intent(this, LoginActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
