package com.example.confessionpageappadmin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdminViewModel : ViewModel() {

    private val _confessions = MutableStateFlow<List<Confession>>(emptyList())
    val confessions: StateFlow<List<Confession>> = _confessions

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage

    private var valueEventListener: ValueEventListener? = null

    init {
        fetchAllConfessions()
    }

    private fun fetchAllConfessions() {
        Log.d("AdminViewModel", "Starting to fetch all confessions")

        valueEventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                Log.d("AdminViewModel", "Data changed - Total confessions: ${snapshot.childrenCount}")

                viewModelScope.launch {
                    val list = mutableListOf<Confession>()

                    for (child in snapshot.children) {
                        try {
                            // Manually parse each field to ensure proper data reading
                            val id = child.child("id").getValue(String::class.java) ?: ""
                            val confession = child.child("confession").getValue(String::class.java) ?: ""
                            val postedAt = child.child("postedAt").getValue(Long::class.java) ?: 0L
                            val isApproved = child.child("isApprovedByAdmin").getValue(Boolean::class.java) ?: false

                            if (id.isNotEmpty()) {
                                val confessionObj = Confession(id, confession, postedAt, isApproved)
                                list.add(confessionObj)
                                Log.d("AdminViewModel", "Added confession: $id, Approved: $isApproved")
                            }
                        } catch (e: Exception) {
                            Log.e("AdminViewModel", "Error parsing confession", e)
                        }
                    }

                    // Sort: pending first, then by date
                    _confessions.update {
                        list.sortedWith(
                            compareBy<Confession> { it.isApprovedByAdmin }
                                .thenByDescending { it.postedAt }
                        )
                    }
                    _isLoading.emit(false)

                    Log.d("AdminViewModel", "Total confessions loaded: ${list.size}")
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("AdminViewModel", "Database error: ${error.message}")
                viewModelScope.launch {
                    _isLoading.emit(false)
                }
            }
        }

        FirebaseUtil.getConfessionsRef().addValueEventListener(valueEventListener!!)
    }

    fun approveConfession(confessionId: String) {
        Log.d("AdminViewModel", "Approving confession: $confessionId")

        viewModelScope.launch {
            FirebaseUtil.approveConfession(confessionId) { success ->
                viewModelScope.launch {
                    if (success) {
                        _actionMessage.emit("✓ Confession approved successfully!")
                        Log.d("AdminViewModel", "Confession approved: $confessionId")
                    } else {
                        _actionMessage.emit("✗ Failed to approve confession")
                        Log.e("AdminViewModel", "Failed to approve: $confessionId")
                    }
                    // Clear message after 2 seconds
                    kotlinx.coroutines.delay(2000)
                    _actionMessage.emit(null)
                }
            }
        }
    }

    fun rejectConfession(confessionId: String) {
        Log.d("AdminViewModel", "Rejecting confession: $confessionId")

        viewModelScope.launch {
            FirebaseUtil.rejectConfession(confessionId) { success ->
                viewModelScope.launch {
                    if (success) {
                        _actionMessage.emit("✓ Confession rejected and deleted")
                        Log.d("AdminViewModel", "Confession rejected: $confessionId")
                    } else {
                        _actionMessage.emit("✗ Failed to reject confession")
                        Log.e("AdminViewModel", "Failed to reject: $confessionId")
                    }
                    // Clear message after 2 seconds
                    kotlinx.coroutines.delay(2000)
                    _actionMessage.emit(null)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        valueEventListener?.let {
            FirebaseUtil.getConfessionsRef().removeEventListener(it)
        }
    }
}