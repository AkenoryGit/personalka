package com.akenory.personalka.ui.components

import com.akenory.personalka.data.sync.ProtectedLinkedEditConflict

/** A guarded ordinary operation failed before any write. Do not navigate or show success. */
internal suspend fun <T> MessageState.protectedEdit(block:suspend ()->T):T?=try{
    block()
}catch(_:ProtectedLinkedEditConflict){
    show(ProtectedLinkedEditConflict.MESSAGE)
    null
}
