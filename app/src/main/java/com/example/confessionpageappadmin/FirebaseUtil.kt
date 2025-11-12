package com.example.confessionpageappadmin

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import android.util.Log

object FirebaseUtil {

    private val database = FirebaseDatabase.getInstance()
    private val confessionsRef = database.getReference("confessions")

    init {
        // Enable disk persistence for offline support
        try {
            database.setPersistenceEnabled(true)
        } catch (e: Exception) {
            Log.e("FirebaseUtil", "Persistence already enabled", e)
        }
    }

    fun getConfessionsRef(): DatabaseReference = confessionsRef

    // Approve confession - Update the isApprovedByAdmin field
    fun approveConfession(confessionId: String, onComplete: ((Boolean) -> Unit)? = null) {
        Log.d("FirebaseUtil", "Attempting to approve confession: $confessionId")

        confessionsRef.child(confessionId)
            .child("isApprovedByAdmin")
            .setValue(true)
            .addOnSuccessListener {
                Log.d("FirebaseUtil", "Successfully approved confession: $confessionId")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseUtil", "Failed to approve confession: $confessionId", e)
                onComplete?.invoke(false)
            }
    }

    // Reject confession - Delete it from database
    fun rejectConfession(confessionId: String, onComplete: ((Boolean) -> Unit)? = null) {
        Log.d("FirebaseUtil", "Attempting to reject confession: $confessionId")

        confessionsRef.child(confessionId)
            .removeValue()
            .addOnSuccessListener {
                Log.d("FirebaseUtil", "Successfully rejected confession: $confessionId")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseUtil", "Failed to reject confession: $confessionId", e)
                onComplete?.invoke(false)
            }
    }
}