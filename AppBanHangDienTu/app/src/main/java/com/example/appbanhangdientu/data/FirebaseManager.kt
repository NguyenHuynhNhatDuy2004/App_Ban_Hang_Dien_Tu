package com.example.appbanhangdientu.data

import com.example.appbanhangdientu.chatbot.ChatSessionStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseManager {

    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    val users get() = db.collection("users")
    val categories get() = db.collection("categories")
    val products get() = db.collection("products")
    val carts get() = db.collection("carts")
    val orders get() = db.collection("orders")
    val addresses get() = db.collection("addresses")
    val notifications get() = db.collection("notifications")
    val pcBuilds get() = db.collection("pc_builds")
    val componentSpecs get() = db.collection("component_specs")

    val currentUser
        get() = auth.currentUser

    val currentUserId
        get() = auth.currentUser?.uid

    fun isLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    fun logout() {
        ChatSessionStore.reset()
        auth.signOut()
    }
}