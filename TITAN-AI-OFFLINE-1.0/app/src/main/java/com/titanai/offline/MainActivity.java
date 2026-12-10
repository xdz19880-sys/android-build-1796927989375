package com.titanai.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int PICK_MODEL=41, PICK_FILE=42;
    private final int bg=Color.rgb(9,11,18), panel=Color.rgb(21,24,35), accent=Color.rgb(139,92,246), muted=Color.rgb(157,163,180);
    private LinearLayout messages; private EditText input; private TextView status,modelName; private ScrollView scroll;
    private final ExecutorService aiExecutor=Executors.newSingleThreadExecutor();
    private android.content.SharedPreferences prefs; private File modelsDir; private String activeModel=""; private boolean engineLoaded=false;

    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);prefs=getSharedPreferences("titan",MODE_PRIVATE);File base=getExternalFilesDir(null);if(base==null)base=getFilesDir();modelsDir=new File(base,"models");if(!modelsDir.exists())modelsDir.mkdirs();activeModel=prefs.getString("active_model","");buildUi();restoreChat();refreshStatus();}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.RIGHT);return t;}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    private void buildUi(){
        LinearLayout root=column();root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setBackgroundColor(bg);root.setPadding(18,12,18,12);setContentView(root);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);TextView logo=text("TITAN",22,Color.WHITE,true);logo.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);header.addView(logo,new LinearLayout.LayoutParams(0,56,1));TextView chip=text("AI  •  OFFLINE",11,0xFFBFA7FF,true);chip.setGravity(Gravity.CENTER);chip.setPadding(12,8,12,8);chip.setBackground(shape(panel,30));header.addView(chip);root.addView(header);
        TextView sub=text("مساعدك الذكي المحلي",14,muted,true);sub.setPadding(0,0,0,12);root.addView(sub);
        LinearLayout card=column();card.setPadding(14,12,14,12);card.setBackground(shape(panel,20));status=text("جارٍ فحص محرك الذكاء الاصطناعي…",13,Color.WHITE,true);card.addView(status);modelName=text("لا يوجد نموذج نشط",12,muted,false);modelName.setPadding(0,5,0,0);card.addView(modelName);root.addView(card);
        LinearLayout actions=new LinearLayout(this);actions.setPadding(0,10,0,10);Button manage=button("إدارة النماذج");manage.setOnClickListener(v->showModelManager());actions.addView(manage,new LinearLayout.LayoutParams(0,46,1));Button add=button("إضافة نموذج");add.setOnClickListener(v->pick(PICK_MODEL,"*/*"));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,46,1);ap.setMargins(8,0,0,0);actions.addView(add,ap);Button file=button("إرفاق ملف");file.setOnClickListener(v->pick(PICK_FILE,"*/*"));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(0,46,1);fp.setMargins(8,0,0,0);actions.addView(file,fp);root.addView(actions);
        scroll=new ScrollView(this);scroll.setFillViewport(true);messages=column();messages.setPadding(2,4,2,12);scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout composer=new LinearLayout(this);composer.setGravity(Gravity.CENTER_VERTICAL);composer.setPadding(10,7,7,7);composer.setBackground(shape(panel,24));input=new EditText(this);input.setTextColor(Color.WHITE);input.setHintTextColor(muted);input.setHint("اكتب رسالتك إلى TITAN…");input.setTextSize(14);input.setMaxLines(4);input.setBackgroundColor(Color.TRANSPARENT);input.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));Button send=button("إرسال");send.setOnClickListener(v->send());composer.addView(send);root.addView(composer,lp(-1,-2));TextView footer=text("النماذج محفوظة محلياً. يتم تحميل نموذج واحد في الذاكرة عند الاستخدام.",10,muted,false);footer.setGravity(Gravity.CENTER);footer.setPadding(0,9,0,0);root.addView(footer);
    }
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackground(shape(accent,18));return b;}
    private void pick(int request,String type){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(type);i.putExtra(Intent.EXTRA_TITLE,request==PICK_MODEL?"اختر ملف نموذج GGUF":"اختر ملفاً");if(request==PICK_MODEL)i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/octet-stream","application/x-gguf","*/*"});startActivityForResult(i,request);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;Uri uri=data.getData();if(req==PICK_MODEL){String original=queryName(uri);if(!original.toLowerCase(Locale.ROOT).endsWith(".gguf")){toast("اختر ملفاً بامتداد GGUF.");return;}File copied=copyModel(uri,original);if(copied==null){toast("تعذر حفظ النموذج. تحقق من مساحة التخزين.");return;}activeModel=copied.getAbsolutePath();prefs.edit().putString("active_model",activeModel).apply();unloadEngine();refreshStatus();toast("تمت إضافة النموذج وحفظه محلياً");showModelManager();}else if(req==PICK_FILE){addMessage("📎 الملف المرفق: "+queryName(uri),false);toast("تم إرفاق اسم الملف. قراءة محتوى الملفات ستضاف في تحديث لاحق.");}}
    private String queryName(Uri u){try(android.database.Cursor c=getContentResolver().query(u,null,null,null,null)){if(c!=null&&c.moveToFirst()){int x=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(x>=0)return c.getString(x);}}catch(Exception ignored){}return "model.gguf";}
    private File copyModel(Uri uri,String original){String safe=original.replaceAll("[^A-Za-z0-9._-]","_");if(!safe.toLowerCase(Locale.ROOT).endsWith(".gguf"))safe+=".gguf";File dest=new File(modelsDir,System.currentTimeMillis()+"_"+safe);try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new BufferedOutputStream(new FileOutputStream(dest))){if(in==null)return null;byte[] buf=new byte[1024*1024];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);return dest;}catch(Exception e){if(dest.exists())dest.delete();return null;}}
    private List<File> modelFiles(){File[] fs=modelsDir.listFiles((d,n)->n.toLowerCase(Locale.ROOT).endsWith(".gguf"));List<File> out=new ArrayList<>();if(fs!=null){Arrays.sort(fs,(a,b)->Long.compare(b.lastModified(),a.lastModified()));out.addAll(Arrays.asList(fs));}return out;}
    private void showModelManager(){List<File> files=modelFiles();if(files.isEmpty()){new AlertDialog.Builder(this).setTitle("مكتبة النماذج").setMessage("لم تضف أي نموذج بعد. اضغط إضافة نموذج لاختيار ملف GGUF من ذاكرة الهاتف.").setPositiveButton("إضافة نموذج",(d,w)->pick(PICK_MODEL,"*/*")).setNegativeButton("إغلاق",null).show();return;}String[] labels=new String[files.size()];for(int i=0;i<files.size();i++){File f=files.get(i);labels[i]=(f.getAbsolutePath().equals(activeModel)?"✓ نشط  ":"")+f.getName()+"  •  "+formatSize(f.length());}new AlertDialog.Builder(this).setTitle("مكتبة النماذج ("+files.size()+")").setItems(labels,(d,which)->showModelActions(files.get(which))).setNeutralButton("إضافة نموذج",(d,w)->pick(PICK_MODEL,"*/*")).setNegativeButton("إغلاق",null).show();}
    private void showModelActions(File f){String[] actions={"تفعيل هذا النموذج","حذف النموذج من الهاتف","إلغاء"};new AlertDialog.Builder(this).setTitle(f.getName()).setItems(actions,(d,w)->{if(w==0){if(!f.getAbsolutePath().equals(activeModel)){unloadEngine();activeModel=f.getAbsolutePath();prefs.edit().putString("active_model",activeModel).apply();refreshStatus();toast("تم اختيار النموذج. سيُحمّل عند أول رسالة.");}}else if(w==1){new AlertDialog.Builder(this).setMessage("هل تريد حذف هذا النموذج نهائياً من مساحة التطبيق؟").setPositiveButton("حذف",(x,y)->{if(f.getAbsolutePath().equals(activeModel)){unloadEngine();activeModel="";prefs.edit().remove("active_model").apply();}boolean ok=f.delete();refreshStatus();toast(ok?"تم حذف النموذج":"تعذر حذف النموذج");showModelManager();}).setNegativeButton("إلغاء",null).show();}}).show();}
    private String formatSize(long bytes){return String.format(Locale.US,"%.2f GB",bytes/(1024d*1024d*1024d));}
    private void refreshStatus(){status.setText(LocalEngine.isAvailable()?"محرك الاستدلال المحلي متاح":"الواجهة جاهزة — يلزم دمج مكتبة llama.cpp الأصلية");File f=activeModel.isEmpty()?null:new File(activeModel);modelName.setText(f==null||!f.exists()?"اختر نموذجاً من مكتبة الهاتف": "النموذج المحدد: "+f.getName()+"  ("+formatSize(f.length())+")");}
    private void unloadEngine(){if(engineLoaded&&LocalEngine.isAvailable()){try{LocalEngine.unload();}catch(Throwable ignored){}}engineLoaded=false;}
    private void send(){String q=input.getText().toString().trim();if(q.isEmpty())return;input.setText("");((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);addMessage(q,true);File selected=activeModel.isEmpty()?null:new File(activeModel);status.setText("جارٍ تجهيز النموذج وتوليد الإجابة…");aiExecutor.execute(()->{String answer;try{if(selected==null||!selected.exists())answer="لم يتم تحديد نموذج محلي. افتح إدارة النماذج وأضف ملف GGUF من ذاكرة الهاتف.";else if(!LocalEngine.isAvailable())answer="مكتبة TITAN الأصلية غير موجودة في APK. أعد بناء المشروع بعد تنفيذ scripts\\setup-llama.ps1.";else{if(!engineLoaded){engineLoaded=LocalEngine.loadModel(selected.getAbsolutePath(),1536,3);if(!engineLoaded)throw new IllegalStateException("load failed");}answer=LocalEngine.generate(q,256,0.7f);}}catch(Throwable e){unloadEngine();answer="تعذر تشغيل النموذج: "+(e.getMessage()==null?"قد يكون الملف غير متوافق أو الذاكرة غير كافية.":e.getMessage());}final String result=answer;runOnUiThread(()->{addMessage(result,false);saveChat();status.setText(LocalEngine.isAvailable()?"محرك TITAN المحلي جاهز":"يلزم بناء المكتبة الأصلية");});});}
    private void addMessage(String s,boolean user){TextView t=text(s,14,Color.WHITE,false);t.setTextIsSelectable(true);t.setPadding(14,12,14,12);t.setBackground(shape(user?0xFF392B59:panel,18));LinearLayout.LayoutParams p=lp(-1,-2);p.setMargins(user?42:0,6,user?0:42,6);messages.addView(t,p);if(scroll!=null)scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
    private void saveChat(){StringBuilder b=new StringBuilder();for(int i=0;i<messages.getChildCount();i++){View v=messages.getChildAt(i);if(v instanceof TextView){if(b.length()>0)b.append("\n---\n");b.append(((TextView)v).getText());}}prefs.edit().putString("chat",b.toString()).apply();}
    private void restoreChat(){String s=prefs.getString("chat","");if(!s.isEmpty())for(String part:s.split("\\n---\\n"))addMessage(part,false);if(messages.getChildCount()==0)addMessage("مرحباً! أنا TITAN AI المحلي. أضف عدة نماذج GGUF وبدّل بينها من إدارة النماذج.",false);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){aiExecutor.shutdownNow();unloadEngine();super.onDestroy();}
}
