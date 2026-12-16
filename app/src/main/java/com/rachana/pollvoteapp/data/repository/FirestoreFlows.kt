package com.rachana.pollvoteapp.data.repository

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Wraps a Firestore snapshot listener in a cold Flow. The listener is registered when the
 * flow is collected and removed when the collector is cancelled (e.g. when the ViewModel is
 * cleared), so screens never leak listeners. Errors are surfaced as [AppException]s.
 */
internal fun Query.observe(): Flow<QuerySnapshot> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        when {
            error != null -> close(AppException(ErrorMapper.toMessage(error), error))
            snapshot != null -> trySend(snapshot)
        }
    }
    awaitClose { registration.remove() }
}

internal fun DocumentReference.observe(): Flow<DocumentSnapshot> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        when {
            error != null -> close(AppException(ErrorMapper.toMessage(error), error))
            snapshot != null -> trySend(snapshot)
        }
    }
    awaitClose { registration.remove() }
}
