package com.asora.staging;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DownloadBridge {
 private static final String MIME="application/vnd.openxmlformats-officedocument.presentationml.presentation";
 private static final long MAX=200L*1024*1024;
 private final Context context;
 private final Activity activity;
 private final ContentResolver resolver;
 private final Map<String,Transfer> active=new ConcurrentHashMap<>();
 private final Handler ui=new Handler(Looper.getMainLooper());
 private static final class Transfer {
  final Uri uri; final OutputStream stream; final long length; long written=0;
  Transfer(Uri u,OutputStream s,long l){uri=u;stream=s;length=l;}
 }
 DownloadBridge(Activity host){activity=host;context=host.getApplicationContext();resolver=context.getContentResolver();}
 @JavascriptInterface public synchronized String beginDownload(String filename,String mime,long length) {
  if(filename==null||!filename.startsWith("ASORA_")||!filename.toLowerCase().endsWith(".pptx")
   ||!MIME.equals(mime)||length<1||length>MAX||active.size()>1)return "";
  Uri uri=null;
  try{
   String safe=filename.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_");
   if(safe.length()>110)safe=safe.substring(0,105)+".pptx";
   ContentValues cv=new ContentValues();
   cv.put(MediaStore.Downloads.DISPLAY_NAME,safe);
   cv.put(MediaStore.Downloads.MIME_TYPE,MIME);
   cv.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/ASORA");
   cv.put(MediaStore.Downloads.IS_PENDING,1);
   uri=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
   if(uri==null)return "";
   OutputStream stream=resolver.openOutputStream(uri,"w");
   if(stream==null){resolver.delete(uri,null,null);return "";}
   String id=UUID.randomUUID().toString();active.put(id,new Transfer(uri,stream,length));return id;
  }catch(Exception e){if(uri!=null)try{resolver.delete(uri,null,null);}catch(Exception ignored){}return "";}
 }
 @JavascriptInterface public synchronized boolean appendDownloadChunk(String id,String b64){
  Transfer t=active.get(id);if(t==null||b64==null||b64.length()>450000)return false;
  try{byte[] b=Base64.decode(b64,Base64.DEFAULT);if(b.length>262144||t.written+b.length>t.length)return false;
   t.stream.write(b);t.written+=b.length;return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public synchronized boolean finishDownload(String id){
  Transfer t=active.remove(id);if(t==null)return false;
  try{
   t.stream.flush();t.stream.close();
   if(t.written!=t.length){resolver.delete(t.uri,null,null);return false;}
   ContentValues cv=new ContentValues();cv.put(MediaStore.Downloads.IS_PENDING,0);
   resolver.update(t.uri,cv,null,null);
   // Saved first, then open the native Android share chooser.
   // The MediaStore content URI grants WhatsApp, email, Bluetooth etc. temporary read access.
   ui.post(()->{
    Toast.makeText(context,"PowerPoint saved in Downloads/ASORA",Toast.LENGTH_SHORT).show();
    if(activity.isFinishing()||activity.isDestroyed())return;
    try{
     Intent send=new Intent(Intent.ACTION_SEND);
     send.setType(MIME);
     send.putExtra(Intent.EXTRA_STREAM,t.uri);
     send.setClipData(ClipData.newUri(resolver,"ASORA PowerPoint",t.uri));
     send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     Intent chooser=Intent.createChooser(send,"Share ASORA PowerPoint");
     chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     activity.startActivity(chooser);
    }catch(Exception e){
     Toast.makeText(context,"Report saved. Open Downloads/ASORA to share it manually.",Toast.LENGTH_LONG).show();
    }
   });
   return true;
  }catch(Exception e){try{resolver.delete(t.uri,null,null);}catch(Exception ignored){}return false;}
 }
 @JavascriptInterface public synchronized void cancelDownload(String id){
  Transfer t=active.remove(id);if(t==null)return;
  try{t.stream.close();}catch(Exception ignored){}
  try{resolver.delete(t.uri,null,null);}catch(Exception ignored){}
 }
 void cancelAll(){for(String id:active.keySet().toArray(new String[0]))cancelDownload(id);}
}
