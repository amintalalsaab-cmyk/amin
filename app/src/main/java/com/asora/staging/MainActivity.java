package com.asora.staging;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
 private static final String APP_URL="https://asora-beta-03-staging.vercel.app/";
 private static final String HOST="asora-beta-03-staging.vercel.app";
 private static final int REQ=101;
 private WebView web;
 private ValueCallback<Uri[]> pending;
 private Uri cameraUri;
 private DownloadBridge downloads;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().setStatusBarColor(Color.rgb(41,46,52));
  getWindow().setNavigationBarColor(Color.rgb(41,46,52));
  web=new WebView(this);web.setBackgroundColor(Color.rgb(243,244,245));setContentView(web);
  WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);
  w.setLoadsImagesAutomatically(true);w.setLoadWithOverviewMode(true);w.setUseWideViewPort(true);
  w.setAllowFileAccess(false);w.setAllowContentAccess(true);
  w.setJavaScriptCanOpenWindowsAutomatically(false);
  w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  w.setUserAgentString(w.getUserAgentString()+" ASORA-Android-STAGING/0.1");
  CookieManager.getInstance().setAcceptCookie(true);
  CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  downloads=new DownloadBridge(getApplicationContext());
  web.addJavascriptInterface(downloads,"ASORA_ANDROID");
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){
    Uri u=request.getUrl();if("https".equalsIgnoreCase(u.getScheme())&&HOST.equalsIgnoreCase(u.getHost()))return false;
    if("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme())){
     try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(ActivityNotFoundException e){toast("No app can open this link");}
    }return true;
   }
   @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){
    if(request.isForMainFrame())toast("ASORA cannot connect. Check your internet connection.");
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){return chooseFile(cb,p);}
  });
  web.setDownloadListener(new DownloadListener(){
   @Override public void onDownloadStart(String url,String agent,String disposition,String mime,long length){
    if(url==null||!url.startsWith("https://")){toast("Unsupported download");return;}
    try{
     DownloadManager.Request r=new DownloadManager.Request(Uri.parse(url));
     String name=android.webkit.URLUtil.guessFileName(url,disposition,mime);
     r.setTitle(name);r.setMimeType(mime);r.addRequestHeader("User-Agent",agent);
     String cookie=CookieManager.getInstance().getCookie(url);
     if(cookie!=null)r.addRequestHeader("Cookie",cookie);
     r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
     r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name);
     DownloadManager manager=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
     if(manager==null)throw new IllegalStateException("Download manager unavailable");
     manager.enqueue(r);toast("Download started");
    }catch(Exception e){toast("Download failed: "+e.getMessage());}
   }
  });
  web.loadUrl(APP_URL);
 }
 private boolean chooseFile(ValueCallback<Uri[]> callback,WebChromeClient.FileChooserParams params){
  if(pending!=null)pending.onReceiveValue(null);
  pending=callback;cameraUri=null;
  try{
   Intent file=params.createIntent();file.addCategory(Intent.CATEGORY_OPENABLE);
   if(params.getMode()==WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE)file.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
   Intent chooser=Intent.createChooser(file,"Select photos or project files");
   if(cameraAllowed(params.getAcceptTypes())){
    Intent capture=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
    if(capture.resolveActivity(getPackageManager())!=null){
     ContentValues values=new ContentValues();
     values.put(MediaStore.Images.Media.DISPLAY_NAME,"ASORA_"+System.currentTimeMillis()+".jpg");
     values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
     values.put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/ASORA");
     cameraUri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
     if(cameraUri!=null){
      capture.putExtra(MediaStore.EXTRA_OUTPUT,cameraUri);
      capture.setClipData(ClipData.newRawUri("photo",cameraUri));
      capture.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
      chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS,new Intent[]{capture});
     }
    }
   }
   startActivityForResult(chooser,REQ);return true;
  }catch(Exception e){pending=null;removeUnusedCamera();callback.onReceiveValue(null);toast("File picker unavailable");return true;}
 }
 private boolean cameraAllowed(String[] types){
  if(types==null||types.length==0)return true;
  for(String s:types){if(s==null||s.isEmpty()||s.equals("*/*")||s.toLowerCase(Locale.ROOT).startsWith("image/"))return true;}return false;
 }
 @Override @Deprecated protected void onActivityResult(int request,int resultCode,Intent data){
  super.onActivityResult(request,resultCode,data);
  if(request!=REQ||pending==null)return;
  boolean usedCamera=false;Uri[] selection=null;
  if(resultCode==RESULT_OK){
   List<Uri> selected=new ArrayList<>();
   if(data!=null&&data.getClipData()!=null){
    ClipData c=data.getClipData();
    for(int i=0;i<c.getItemCount();i++){Uri u=c.getItemAt(i).getUri();if(u!=null&&"content".equals(u.getScheme()))selected.add(u);}
   }else if(data!=null&&data.getData()!=null){
    Uri u=data.getData();if("content".equals(u.getScheme()))selected.add(u);
   }else if(cameraUri!=null){selected.add(cameraUri);usedCamera=true;}
   if(!selected.isEmpty())selection=selected.toArray(new Uri[0]);
  }
  pending.onReceiveValue(selection);pending=null;if(!usedCamera)removeUnusedCamera();cameraUri=null;
 }
 private void removeUnusedCamera(){if(cameraUri!=null)try{getContentResolver().delete(cameraUri,null,null);}catch(Exception ignored){}cameraUri=null;}
 private void toast(String s){runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show());}
 @Override public void onBackPressed(){
  if(web!=null&&web.canGoBack())web.goBack();
  else new AlertDialog.Builder(this).setTitle("Exit ASORA STAGING?")
   .setNegativeButton("Stay",(d,n)->{}).setPositiveButton("Exit",(d,n)->finish()).show();
 }
 @Override protected void onDestroy(){
  if(pending!=null)pending.onReceiveValue(null);
  removeUnusedCamera();if(downloads!=null)downloads.cancelAll();
  if(web!=null){web.removeJavascriptInterface("ASORA_ANDROID");web.destroy();}
  super.onDestroy();
 }
}
