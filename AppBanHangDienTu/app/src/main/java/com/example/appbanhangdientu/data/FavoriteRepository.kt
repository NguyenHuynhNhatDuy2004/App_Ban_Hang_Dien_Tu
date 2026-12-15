package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.model.Product
import com.google.firebase.firestore.ListenerRegistration
import java.util.concurrent.CopyOnWriteArraySet

data class FavoriteEntry(
    val productId: Int,
    val createdAtMillis: Long
)

object FavoriteRepository {

    private const val PREF_NAME = "techstore_favorites"

    private val entryObservers =
        CopyOnWriteArraySet<() -> Unit>()

    private fun getPreferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

    private fun getUserKey(uid: String): String =
        "favorites_$uid"

    fun parseEntries(raw: String?): List<FavoriteEntry> {
        if (raw.isNullOrBlank()) return emptyList()

        return raw.split(",")
            .mapNotNull { token ->
                val parts = token.trim().split(":")
                if (parts.size != 2) return@mapNotNull null

                val productId = parts[0].toIntOrNull() ?: return@mapNotNull null
                val createdAtMillis = parts[1].toLongOrNull() ?: return@mapNotNull null

                if (productId <= 0 || createdAtMillis < 0L) return@mapNotNull null

                FavoriteEntry(
                    productId = productId,
                    createdAtMillis = createdAtMillis
                )
            }
            .distinctBy { it.productId }
    }

    fun serializeEntries(entries: List<FavoriteEntry>): String {
        return entries
            .filter { it.productId > 0 }
            .distinctBy { it.productId }
            .joinToString(",") { "${it.productId}:${it.createdAtMillis}" }
    }

    fun toggleEntry(
        entries: List<FavoriteEntry>,
        productId: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<FavoriteEntry>, Boolean> {
        val exists = entries.any { it.productId == productId }
        return if (exists) {
            entries.filterNot { it.productId == productId } to false
        } else {
            val updated = listOf(FavoriteEntry(productId, nowMillis)) +
                entries.filterNot { it.productId == productId }
            updated to true
        }
    }

    fun mergeFavoritesWithProducts(
        entries: List<FavoriteEntry>,
        products: List<Product>
    ): List<Product> {
        if (entries.isEmpty() || products.isEmpty()) return emptyList()

        val productsById = products.associateBy { it.id }

        return entries
            .sortedWith(
                compareByDescending<FavoriteEntry> { it.createdAtMillis }
                    .thenBy { it.productId }
            )
            .mapNotNull { entry -> productsById[entry.productId] }
            .distinctBy { it.id }
    }

    @Synchronized
    private fun readEntriesForCurrentUser(context: Context): List<FavoriteEntry> {
        val uid = FirebaseManager.currentUserId ?: return emptyList()
        val raw = getPreferences(context).getString(getUserKey(uid), null)
        return parseEntries(raw)
    }

    @Synchronized
    private fun writeEntriesForUid(
        context: Context,
        uid: String,
        entries: List<FavoriteEntry>
    ) {
        getPreferences(context)
            .edit()
            .putString(getUserKey(uid), serializeEntries(entries))
            .apply()
    }

    private fun notifyObservers() {
        entryObservers.forEach { it.invoke() }
    }

    fun listenFavoriteEntries(
        context: Context,
        onSuccess: (List<FavoriteEntry>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): ListenerRegistration? {
        val appContext = context.applicationContext
        val uid = FirebaseManager.currentUserId

        if (uid == null) {
            onSuccess(emptyList())
            return null
        }

        val emitCurrent = {
            if (FirebaseManager.currentUserId == uid) {
                onSuccess(readEntriesForCurrentUser(appContext))
            } else {
                onSuccess(emptyList())
            }
        }

        emitCurrent()
        entryObservers.add(emitCurrent)

        return ListenerRegistration {
            entryObservers.remove(emitCurrent)
        }
    }

    fun listenFavoriteIds(
        context: Context,
        onSuccess: (Set<Int>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): ListenerRegistration? {
        return listenFavoriteEntries(
            context = context,
            onSuccess = { entries ->
                onSuccess(entries.map { it.productId }.toSet())
            },
            onError = onError
        )
    }

    fun listenFavoriteProducts(
        context: Context,
        onSuccess: (List<Product>) -> Unit,
        onError: (Exception) -> Unit
    ): List<ListenerRegistration> {
        var latestEntries: List<FavoriteEntry> = emptyList()
        var latestProducts: List<Product> = emptyList()
        var entriesLoaded = false
        var productsLoaded = false
        var hasError = false

        fun publishIfReady() {
            if (entriesLoaded && productsLoaded && !hasError) {
                onSuccess(mergeFavoritesWithProducts(latestEntries, latestProducts))
            }
        }

        val favoritesListener = listenFavoriteEntries(
            context = context,
            onSuccess = { entries ->
                latestEntries = entries
                entriesLoaded = true
                publishIfReady()
            },
            onError = { error ->
                if (!hasError) {
                    hasError = true
                    onError(error)
                }
            }
        )

        val productsListener = ProductRepository.listenProducts(
            context = context,
            onSuccess = { products ->
                latestProducts = products
                productsLoaded = true
                publishIfReady()
            },
            onError = { error ->
                if (!hasError) {
                    hasError = true
                    onError(error)
                }
            }
        )

        return listOfNotNull(favoritesListener, productsListener)
    }

    fun toggleFavorite(
        context: Context,
        productId: Int,
        onSuccess: (isFavorite: Boolean) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseManager.currentUserId

        if (uid == null) {
            onError(IllegalStateException("Vui lòng đăng nhập để lưu sản phẩm yêu thích"))
            return
        }

        if (productId <= 0) {
            onError(IllegalArgumentException("Sản phẩm không hợp lệ"))
            return
        }

        val isFavorite: Boolean
        synchronized(this) {
            val current = parseEntries(
                getPreferences(context).getString(getUserKey(uid), null)
            )
            val (updated, added) = toggleEntry(current, productId)
            writeEntriesForUid(context, uid, updated)
            isFavorite = added
        }

        notifyObservers()
        onSuccess(isFavorite)
    }

    fun removeFavorite(
        context: Context,
        productId: Int,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val uid = FirebaseManager.currentUserId

        if (uid == null) {
            onError(IllegalStateException("Vui lòng đăng nhập"))
            return
        }

        synchronized(this) {
            val current = parseEntries(
                getPreferences(context).getString(getUserKey(uid), null)
            )
            val updated = current.filterNot { it.productId == productId }
            writeEntriesForUid(context, uid, updated)
        }

        notifyObservers()
        onSuccess()
    }
}
