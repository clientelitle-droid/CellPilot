package com.callguard
import android.telecom.Call
import android.telecom.CallScreeningService
class SpamScreeningService:CallScreeningService(){
 override fun onScreenCall(details:Call.Details){
  val n=details.handle?.schemeSpecificPart.orEmpty().filter{it.isDigit()||it=='+'}
  val p=getSharedPreferences("callguard",0);val block=p.getStringSet("blocked",emptySet()).orEmpty();val allow=p.getStringSet("allowed",emptySet()).orEmpty()
  val private=n.isBlank();val permitted=allow.any{n.endsWith(it)||it.endsWith(n)}
  val listed=block.any{n.endsWith(it)||it.endsWith(n)}
  val unknown=p.getBoolean("block_unknown",false)&&n.isNotBlank()&&!contact(n)
  val reject=!permitted&&(listed||(private&&p.getBoolean("block_private",true))||unknown)
  respondToCall(details,CallResponse.Builder().setDisallowCall(reject).setRejectCall(reject).setSkipCallLog(false).setSkipNotification(false).build())
 }
 private fun contact(n:String):Boolean{
  if(checkSelfPermission(android.Manifest.permission.READ_CONTACTS)!=0)return true
  val u=android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon().appendPath(android.net.Uri.encode(n)).build()
  contentResolver.query(u,arrayOf("_id"),null,null,null)?.use{return it.moveToFirst()};return false
 }
}
