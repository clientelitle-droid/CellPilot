package com.callguard
import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService
class CallUiService:InCallService(){
 override fun onCallAdded(call:Call){super.onCallAdded(call);CallRepository.call=call;startActivity(Intent(this,CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))}
 override fun onCallRemoved(call:Call){super.onCallRemoved(call);if(CallRepository.call===call)CallRepository.call=null}
}
object CallRepository{var call:Call?=null}
