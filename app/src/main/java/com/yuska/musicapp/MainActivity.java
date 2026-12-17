package com.yuska.musicapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private final int bg=Color.rgb(7,21,34), panel=Color.rgb(16,38,56), panel2=Color.rgb(22,54,74), aqua=Color.rgb(117,221,242), muted=Color.rgb(140,169,184);
    private final ArrayList<Uri> tracks=new ArrayList<>();
    private final ArrayList<String> names=new ArrayList<>(), albums=new ArrayList<>();
    private LinearLayout root,content;
    private TextView playButton;
    private MediaPlayer player;
    private int current=-1;
    private String tab="Home";

    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);build();}
    private GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);return d;}
    private TextView label(String s,int z,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private void build(){
        root=vertical();root.setPadding(20,22,20,0);root.setBackgroundColor(bg);setContentView(root);
        root.addView(label("A U R A     /     MUSIC",12,aqua,true));
        TextView heading=label("Feel the sound.",29,Color.WHITE,true);heading.setPadding(0,8,0,18);root.addView(heading);
        content=vertical();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));render();
        LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);nav.setPadding(0,8,0,10);
        for(String item:new String[]{"Home","Search","Library","Artists"}){TextView b=label(item,12,item.equals(tab)?aqua:muted,true);b.setGravity(Gravity.CENTER);b.setPadding(7,13,7,13);nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->{tab=item;render();});}
        root.addView(nav);
    }
    private void render(){
        content.removeAllViews();
        if(tab.equals("Home")){
            LinearLayout hero=vertical();hero.setPadding(20,22,20,22);hero.setBackground(shape(panel2,28));
            hero.addView(label("YOUR SOUND, YOUR WORLD",10,aqua,true));
            TextView title=label("A personal music space.",28,Color.WHITE,true);title.setPadding(0,14,0,8);hero.addView(title);
            hero.addView(label("Your music. Your albums. Your atmosphere.",14,muted,false));
            Button add=new Button(this);add.setText("＋  Import music");add.setTextColor(bg);add.setBackgroundTintList(android.content.res.ColorStateList.valueOf(aqua));
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=18;hero.addView(add,bp);add.setOnClickListener(v->importMusic());content.addView(hero);
            section("RECENTLY ADDED");if(tracks.isEmpty())empty("Your library is waiting","Import audio files from your device to begin.");else for(int i=tracks.size()-1;i>=0;i--)trackRow(i);
        }else if(tab.equals("Search")){
            EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search your music");search.setHintTextColor(muted);search.setTextColor(Color.WHITE);search.setBackground(shape(panel,18));search.setPadding(16,8,16,8);content.addView(search);
            LinearLayout results=vertical();content.addView(results);
            search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){results.removeAllViews();for(int i=0;i<tracks.size();i++)if(names.get(i).toLowerCase().contains(s.toString().toLowerCase()))addTrackRow(results,i);}public void afterTextChanged(android.text.Editable e){}});
            for(int i=0;i<tracks.size();i++)trackRow(i);
        }else if(tab.equals("Library")){
            Button create=new Button(this);create.setText("+  Create album");create.setTextColor(aqua);create.setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel2));content.addView(create);create.setOnClickListener(v->createAlbum());
            section("YOUR MUSIC");for(int i=0;i<tracks.size();i++)trackRow(i);
            section("YOUR ALBUMS");for(String a:albums){TextView row=label("▣   "+a,15,Color.WHITE,true);row.setPadding(14,16,14,16);row.setBackground(shape(panel,18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;content.addView(row,p);}
        }else{
            section("ARTISTS");if(tracks.isEmpty())empty("No artists yet","Artists appear when you import music.");else{TextView row=label("◉   Unknown artist",16,Color.WHITE,true);row.setPadding(16,18,16,18);row.setBackground(shape(panel,18));content.addView(row);}
        }
        if(current>=0&&current<tracks.size()){
            LinearLayout mini=new LinearLayout(this);mini.setGravity(Gravity.CENTER_VERTICAL);mini.setPadding(14,10,14,10);mini.setBackground(shape(panel2,18));
            LinearLayout info=vertical();info.addView(label(names.get(current),14,Color.WHITE,true));info.addView(label("Local audio",11,muted,false));mini.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            playButton=label(player!=null&&player.isPlaying()?"Ⅱ":"▶",23,aqua,true);mini.addView(playButton);playButton.setOnClickListener(v->togglePlayback());
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;content.addView(mini,0,p);
        }
    }
    private void section(String s){TextView t=label(s,11,muted,true);t.setPadding(2,20,0,9);content.addView(t);}
    private void empty(String a,String b){TextView t=label(a,18,Color.WHITE,true);t.setGravity(Gravity.CENTER);t.setPadding(0,35,0,6);content.addView(t);TextView sub=label(b,13,muted,false);sub.setGravity(Gravity.CENTER);content.addView(sub);}
    private void trackRow(int i){addTrackRow(content,i);}
    private void addTrackRow(LinearLayout target,int i){TextView row=label("♫     "+names.get(i)+"\n        LOCAL AUDIO",14,Color.WHITE,true);row.setPadding(15,15,12,15);row.setBackground(shape(panel,16));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=7;target.addView(row,p);row.setOnClickListener(v->play(i));}
    private void importMusic(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,101);}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=101||res!=RESULT_OK||data==null)return;if(data.getClipData()!=null){for(int n=0;n<data.getClipData().getItemCount();n++)addUri(data.getClipData().getItemAt(n).getUri(),data);}else if(data.getData()!=null)addUri(data.getData(),data);render();}
    private void addUri(Uri u,Intent data){try{getContentResolver().takePersistableUriPermission(u,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}if(tracks.contains(u))return;tracks.add(u);String n=u.getLastPathSegment();if(n==null)n="Audio track";n=n.substring(n.lastIndexOf('/')+1);int dot=n.lastIndexOf('.');if(dot>0)n=n.substring(0,dot);names.add(n);}
    private void play(int i){try{if(player!=null)player.release();current=i;player=new MediaPlayer();player.setDataSource(this,tracks.get(i));player.setOnCompletionListener(mp->{if(playButton!=null)playButton.setText("▶");});player.prepare();player.start();render();}catch(Exception e){Toast.makeText(this,"This audio file could not be played",Toast.LENGTH_SHORT).show();}}
    private void togglePlayback(){if(player==null){if(current>=0)play(current);return;}if(player.isPlaying())player.pause();else player.start();playButton.setText(player.isPlaying()?"Ⅱ":"▶");}
    private void createAlbum(){EditText input=new EditText(this);input.setHint("Album name");new AlertDialog.Builder(this).setTitle("Create album").setView(input).setPositiveButton("Create",(d,w)->{String s=input.getText().toString().trim();if(!s.isEmpty())albums.add(s);render();}).setNegativeButton("Cancel",null).show();}
    @Override protected void onDestroy(){if(player!=null){player.release();player=null;}super.onDestroy();}
}
