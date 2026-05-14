package com.vbus.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.vbus.app.data.model.Bus
import com.vbus.app.data.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance()

    suspend fun getCurrentUser(): User? {
        val uid = auth.currentUser?.uid ?: return null
        return try {
            val snapshot = db.collection("users").document(uid).get().await()
            snapshot.toObject(User::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getRoutes(): List<com.vbus.app.data.model.Route> {
        return try {
            val snapshot = db.collection("routes").get().await()
            val list = mutableListOf<com.vbus.app.data.model.Route>()
            for (doc in snapshot.documents) {
                val route = doc.toObject(com.vbus.app.data.model.Route::class.java)
                if (route != null) {
                    // Always use the Firestore Document ID to ensure absolute uniqueness
                    route.id = doc.id
                    list.add(route)
                }
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun updateBusLocation(busId: String, lat: Double, lng: Double) {
        try {
            db.collection("buses").document(busId).update(
                mapOf(
                    "latitude" to lat,
                    "longitude" to lng,
                    "lastUpdated" to com.google.firebase.Timestamp.now()
                )
            ).await()
        } catch (e: Exception) {
            // Handle error
        }
    }

    // --- Realtime Database Methods ---

    data class CrowdData(val status: String? = null, val lastUpdated: Long? = null)

    fun getCrowdStatusFlow(routeId: String): Flow<CrowdData> = callbackFlow {
        val ref = rtdb.getReference("routes/$routeId")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = snapshot.child("crowdStatus").getValue(String::class.java)
                val lastUpdated = snapshot.child("lastUpdated").getValue(Long::class.java)
                trySend(CrowdData(status, lastUpdated))
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun updateCrowdStatus(routeId: String, status: String) {
        val updates = mapOf(
            "crowdStatus" to status,
            "lastUpdated" to System.currentTimeMillis()
        )
        rtdb.getReference("routes/$routeId").updateChildren(updates).await()
    }
}
