package com.gamepanel.a07;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private final int BG=0xff10111A, CARD=0xff1D1F2D, PURPLE=0xff7C5CFF;
    private final ArrayList<String> chosen=new ArrayList<>();
    private LinearLayout root, chosenList;
    private TextView shizukuStatus;
    private static final int SHIZUKU_REQ=7001;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
        (requestCode, grantResult) -> {
            if (requestCode == SHIZUKU_REQ) {
                updateShizukuStatus();
                toast(grantResult == PackageManager.PERMISSION_GRANTED ?
                    "Accès Shizuku autorisé." : "Autorisation Shizuku refusée.");
            }
        };

    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    TextView txt(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    TextView action(String s,Runnable r){
        TextView t=txt(s,14,Color.WHITE,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(14),dp(14),dp(14),dp(14));
        t.setBackground(shape(PURPLE,14));t.setOnClickListener(v->r.run());return t;
    }
    LinearLayout.LayoutParams lp(int w,int h,int top,int bottom){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.topMargin=dp(top);p.bottomMargin=dp(bottom);return p;
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        Shizuku.addRequestPermissionResultListener(permissionListener);
        ScrollView sc=new ScrollView(this);root=col();root.setPadding(dp(20),dp(22),dp(20),dp(24));root.setBackgroundColor(BG);
        sc.addView(root);setContentView(sc);render();
    }
    @Override protected void onDestroy(){Shizuku.removeRequestPermissionResultListener(permissionListener);super.onDestroy();}

    void heading(String title,String sub){
        TextView h=txt(title,19,Color.WHITE,true);root.addView(h);
        TextView s=txt(sub,12,0xffA7A9B9,false);s.setPadding(0,dp(4),0,dp(10));root.addView(s);
    }
    void gap(int h){View v=new View(this);root.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    void render(){
        root.removeAllViews();
        root.addView(txt("GAME PANEL  /  A07",12,0xffB6A9FF,true));
        TextView title=txt("Ton espace de jeu.",29,Color.WHITE,true);title.setPadding(0,dp(10),0,dp(4));root.addView(title);
        root.addView(txt("Un tableau de bord élégant pour jouer et garder tes outils à portée de main.",14,0xffA7A9B9,false));
        gap(22);
        heading("Panneau flottant","Active le bouton discret à l'écran pendant tes jeux.");
        root.addView(action("ACTIVER LE BOUTON FLOTTANT",()->enableOverlay()),lp(-1,-2,0,8));
        gap(16);
        heading("Mes applications","Choisis les applications que tu veux retrouver dans le panneau.");
        root.addView(action("＋  AJOUTER DES APPLICATIONS",()->pickApps()),lp(-1,-2,0,8));
        chosenList=col();root.addView(chosenList);refreshChosen();
        gap(18);
        heading("Mode performance avec Shizuku","Fonction expérimentale : demande l'accès Shizuku et utilise uniquement le mode de jeu Android si ton appareil le prend en charge.");
        shizukuStatus=txt("",13,0xffC8C5D8,false);root.addView(shizukuStatus);
        root.addView(action("CONNECTER / VÉRIFIER SHIZUKU",()->connectShizuku()),lp(-1,-2,0,8));
        root.addView(action("ESSAYER LE MODE PERFORMANCE",()->applyGameMode("performance")),lp(-1,-2,0,8));
        root.addView(action("REVENIR AU MODE STANDARD",()->applyGameMode("standard")),lp(-1,-2,0,8));
        updateShizukuStatus();
        gap(16);
        heading("Réglages Android","Ouvre les paramètres pour vérifier les options multi-fenêtres disponibles.");
        root.addView(action("OUVRIR LES RÉGLAGES",()->startActivity(new Intent(Settings.ACTION_SETTINGS))));
        TextView foot=txt("À savoir : Shizuku ne garantit pas une hausse des FPS. Le mode performance dépend du firmware et du jeu. Il peut augmenter la consommation et la chaleur. Aucun overclocking ni modification permanente n'est effectué.",12,0xff8F91A2,false);
        foot.setPadding(0,dp(18),0,0);root.addView(foot);
    }
    void enableOverlay(){
        if(!Settings.canDrawOverlays(this)){
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
            toast("Autorise l'affichage par-dessus les autres applications, puis reviens ici.");
        }else toast("L'autorisation est prête. Le service flottant sera ajouté dans la prochaine étape du projet.");
    }
    void pickApps(){
        ArrayList<String> labels=new ArrayList<>(),pkgs=new ArrayList<>();
        Intent q=new Intent(Intent.ACTION_MAIN,null);q.addCategory(Intent.CATEGORY_LAUNCHER);
        for(android.content.pm.ResolveInfo ri:getPackageManager().queryIntentActivities(q,0)){
            String pkg=ri.activityInfo.packageName;if(pkg.equals(getPackageName())||pkgs.contains(pkg))continue;
            pkgs.add(pkg);labels.add(ri.loadLabel(getPackageManager()).toString());
        }
        boolean[] checked=new boolean[pkgs.size()];
        for(int i=0;i<pkgs.size();i++)checked[i]=chosen.contains(pkgs.get(i));
        new AlertDialog.Builder(this).setTitle("Mes applications")
            .setMultiChoiceItems(labels.toArray(new String[0]),checked,(d,w,on)->{
                String p=pkgs.get(w);if(on&&!chosen.contains(p))chosen.add(p);else if(!on)chosen.remove(p);
            }).setPositiveButton("Enregistrer",(d,w)->refreshChosen()).setNegativeButton("Annuler",null).show();
    }
    void refreshChosen(){
        if(chosenList==null)return;chosenList.removeAllViews();
        if(chosen.isEmpty()){chosenList.addView(txt("Aucune application sélectionnée.",12,0xff8F91A2,false));return;}
        for(String pkg:new ArrayList<>(chosen)){
            String label=pkg;try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception ignored){}
            TextView t=txt("•  "+label+"     RETIRER",13,Color.WHITE,true);t.setPadding(dp(12),dp(12),dp(12),dp(12));t.setBackground(shape(CARD,12));
            t.setOnClickListener(v->{chosen.remove(pkg);refreshChosen();});chosenList.addView(t,lp(-1,-2,0,6));
        }
    }
    void connectShizuku(){
        try{
            if(!Shizuku.pingBinder()){toast("Shizuku n'est pas démarré. Lance Shizuku puis réessaie.");return;}
            if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED){toast("Shizuku est déjà autorisé.");}
            else Shizuku.requestPermission(SHIZUKU_REQ);
            updateShizukuStatus();
        }catch(Exception e){toast("Impossible de joindre Shizuku : "+e.getMessage());}
    }
    void updateShizukuStatus(){
        if(shizukuStatus==null)return;
        try{
            if(!Shizuku.pingBinder())shizukuStatus.setText("État : Shizuku non connecté.");
            else if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED)shizukuStatus.setText("État : Shizuku connecté et autorisé.");
            else shizukuStatus.setText("État : Shizuku détecté, autorisation nécessaire.");
        }catch(Exception e){shizukuStatus.setText("État : vérification indisponible.");}
    }
    // Appel par réflexion : fonctionne même si Shizuku.newProcess n'est pas public dans la version utilisée.
    // Si la méthode n'existe pas, l'exception est affichée à l'écran au lieu de faire planter l'application.
    Process newShizukuProcess(String[] cmd) throws Exception {
        java.lang.reflect.Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        return (Process) m.invoke(null, cmd, null, null);
    }
    void applyGameMode(String mode){
        try{
            if(!Shizuku.pingBinder()){toast("Démarre Shizuku avant de continuer.");return;}
            if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){toast("Autorise d'abord Game Panel A07 dans Shizuku.");return;}
            String pkg=getPackageName();
            // The Android GameManager command is attempted only on explicit user action.
            // It is reversible with the Standard button. OEM support varies.
            String command="cmd game mode "+mode+" "+pkg;
            Process p=newShizukuProcess(new String[]{"sh","-c",command});
            BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder out=new StringBuilder();String line;while((line=reader.readLine())!=null)out.append(line).append('\n');
            int code=p.waitFor();
            if(code==0)toast("Commande envoyée. Le résultat dépend du support Game Mode de ton Samsung.");
            else toast("Mode non pris en charge ou commande refusée par le système.");
        }catch(Exception e){toast("Impossible d'appliquer ce mode : "+e.getMessage());}
    }
}
