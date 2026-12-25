package com.akenory.personalka.data.assistant

/** Synthetic proof carrier only. Future actual issuance requires platform secure store, not prefs or backup. */
class AssistantMobileCredential(val installation:String,val secret:String){
    override fun toString()="AssistantMobileCredential(redacted)"
}
