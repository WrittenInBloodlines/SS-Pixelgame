package com.sspixelgame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.os.Handler;
import java.util.ArrayList;
import java.util.Random;

public class GameView extends View {
    private final Paint p = new Paint();
    private final Handler handler = new Handler();
    private final Random random = new Random(12);
    private final ArrayList<Npc> npcs = new ArrayList<>();
    private final float worldW = 1500, worldH = 1900;
    private float px = 750, py = 940, joyX, joyY;
    private float scale = 1, moveX, moveY;
    private int screen = 0; // 0 loading, 1 menu, 2 game, 3 settings, 4 more
    private boolean running = true, showDialog = false, sound = true, foundBell = false, joystickTouch = false;
    private int dialogIndex = 0, clueCount = 0;
    private String dialogName = "", dialogText = "";
    private long startedAt;
    private Npc talkingTo;
    private final String[] clueNames = {"MARA", "ELI", "THE STATION KEEPER"};
    private final String[][] conversations = {
        {"You are new, right?","People arrive here, but nobody remembers the road in.","If the town bell rings twice, go to the old station."},
        {"The clock has been stopped for years.","Still, every night at 9:17, it ticks once.","Don't tell Mara I said that."},
        {"There is no train timetable anymore.","Look behind the clock when the bell rings.","You didn't hear that from me."}
    };

    public GameView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        joyX = 0; joyY = 0;
        addNpc("MARA", 620, 820, 0xffd5a35b, 30, "watchful");
        addNpc("ELI", 890, 1030, 0xff75a9c8, 52, "restless");
        addNpc("STATION KEEPER", 1305, 1420, 0xffb7a3c8, 20, "quiet");
        addNpc("JUNE", 440, 1320, 0xffa4bd83, 38, "kind");
        addNpc("NOAH", 1020, 600, 0xffc47d7d, 44, "distracted");
        handler.postDelayed(() -> { if (screen == 0) screen = 1; invalidate(); }, 1450);
    }
    private void addNpc(String name, float x, float y, int color, float speed, String type) {
        npcs.add(new Npc(name,x,y,color,speed,type));
    }
    public void pauseGame() { running = false; }
    public void resumeGame() { running = true; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx = getWidth()/360f, sy = getHeight()/800f;
        scale = Math.min(sx, sy);
        canvas.save();
        canvas.scale(scale, scale);
        canvas.drawColor(0xff171b1c);
        if (screen == 0) drawLoading(canvas);
        else if (screen == 1) drawMenu(canvas);
        else if (screen == 3) drawSettings(canvas);
        else if (screen == 4) drawMore(canvas);
        else drawGame(canvas);
        canvas.restore();
        if (screen == 2 && running) {
            updateWorld();
            postInvalidateDelayed(16);
        }
    }

    private void drawLoading(Canvas c) {
        text(c,"THE QUIET PLACE",180,340,22,Color.WHITE,true);
        text(c,"A SMALL MYSTERY",180,375,10,0xffaab2b0,false);
        rect(c,55,425,305,431,0xff41494a);
        rect(c,55,425,55+(float)((System.currentTimeMillis()%1100)/1100.0*250),431,0xffd6d6d0);
        text(c,"LOADING THE TOWN...",180,455,9,0xffaab2b0,false);
    }
    private void drawMenu(Canvas c) {
        text(c,"THE QUIET",180,220,30,Color.WHITE,true);
        text(c,"PLACE",180,255,30,Color.WHITE,true);
        text(c,"SOMEWHERE, AT THE EDGE OF MEMORY",180,296,8,0xffaab2b0,false);
        button(c,"PLAY",92,390,268,450,true);
        button(c,"SETTINGS",92,470,268,522,false);
        button(c,"MORE",92,542,268,594,false);
        text(c,"A 10-MINUTE MYSTERY DEMO",180,690,9,0xff788181,false);
        text(c,"MOVE WITH THE JOYSTICK  /  TALK TO PEOPLE",180,713,7,0xff788181,false);
    }
    private void drawSettings(Canvas c) {
        title(c,"SETTINGS");
        text(c,"SOUND",95,330,13,Color.WHITE,true);
        button(c,sound?"ON":"OFF",220,300,300,345,false);
        text(c,"The demo uses no external audio.",180,390,9,0xffaab2b0,false);
        button(c,"BACK",92,650,268,705,false);
    }
    private void drawMore(Canvas c) {
        title(c,"MORE");
        text(c,"A TOWN THAT FORGOT ITSELF",180,300,12,Color.WHITE,true);
        wrap(c,"Nobody remembers arriving in Greywick. The roads seem to loop, the clocks disagree, and the locals avoid talking about the station.",38,345,284,12,0xffc4ccca);
        wrap(c,"This is a short mystery exploration demo. There is no combat, no leveling, and no rush. Walk around, meet the residents, and listen carefully.",38,455,284,12,0xffc4ccca);
        button(c,"BACK",92,650,268,705,false);
    }
    private void title(Canvas c,String s) {
        text(c,s,180,185,22,Color.WHITE,true);
        rect(c,70,205,290,207,0xff626c6c);
    }
    private void drawGame(Canvas c) {
        float camX = px-180, camY = py-390;
        c.save();
        c.translate(-camX,-camY);
        drawWorld(c);
        for (Npc n:npcs) drawNpc(c,n);
        // player remains at the centre of the viewport because the world is translated
        rect(c,px-9,py-13,px+9,py+5,0xffd94b43);
        rect(c,px-5,py-18,px+5,py-12,0xfff0b7a0);
        rect(c,px-7,py+5,px-2,py+10,0xff242424);
        rect(c,px+2,py+5,px+7,py+10,0xff242424);
        c.restore();
        rect(c,10,12,350,55,0xdd101516);
        textLeft(c,"GREYWICK  /  DAY ?",20,32,10,Color.WHITE,true);
        textLeft(c,"CLUES: "+clueCount+"/3",20,47,8,0xffc4ccca,false);
        drawJoystick(c);
        button(c,"TALK",250,663,340,724,false);
        text(c,"WALK AROUND. SOMETHING IS OFF.",180,645,7,0xffaab2b0,false);
        if (showDialog) drawDialog(c);
        else if (clueCount==3 && !foundBell) {
            rect(c,34,90,326,135,0xee101516);
            text(c,"THE OLD STATION IS WAITING.",180,117,9,Color.WHITE,true);
        }
    }
    private void drawWorld(Canvas c) {
        rect(c,0,0,worldW,worldH,0xff777d7d);
        // subtle paving grid
        for(int x=0;x<worldW;x+=64) for(int y=0;y<worldH;y+=64) {
            if(((x/64)+(y/64))%2==0) rect(c,x,y,x+62,y+62,0xff7c8281);
        }
        // paths and plaza
        rect(c,650,0,850,worldH,0xff666d6d);
        rect(c,0,850,worldW,1030,0xff666d6d);
        rect(c,680,875,820,1005,0xff858b87);
        // buildings
        building(c,250,250,540,470);
        building(c,920,250,1250,500);
        building(c,170,1510,520,1780);
        building(c,920,1510,1280,1790);
        building(c,940,850,1180,1110);
        // trees as chunky green squares
        for(int x=70;x<worldW-70;x+=115) for(int y=80;y<worldH-80;y+=145) {
            if ((x>590&&x<900)||(y>790&&y<1080)) continue;
            tree(c,x,y);
        }
        // station and clock
        rect(c,1060,1290,1230,1470,0xff555d5d);
        rect(c,1080,1310,1210,1450,0xff858d89);
        rect(c,1125,1330,1165,1370,0xffd4d0b8);
        rect(c,1143,1348,1147,1365,0xff303637);
        text(c,"STATION",1145,1490,9,0xffe0e0d8,true);
        // world border, visible as a darker fence but impassable
        rect(c,0,0,worldW,18,0xff414949); rect(c,0,worldH-18,worldW,worldH,0xff414949);
        rect(c,0,0,18,worldH,0xff414949); rect(c,worldW-18,0,worldW,worldH,0xff414949);
    }
    private void building(Canvas c,float x,float y,float r,float b) {
        rect(c,x,y,r,b,0xff555d5e);
        rect(c,x+12,y+12,r-12,b-12,0xff929795);
        rect(c,x+25,y+25,r-25,y+42,0xffaeb3ae);
        rect(c,(x+r)/2-18,b-48,(x+r)/2+18,b-12,0xff454b4b);
        for(float wx=x+45;wx<r-20;wx+=70) {
            rect(c,wx,y+70,wx+25,y+102,0xff596c70);
        }
    }
    private void tree(Canvas c,float x,float y) {
        rect(c,x-17,y-13,x+17,y+18,0xff416e49);
        rect(c,x-12,y-20,x+12,y+10,0xff538552);
        rect(c,x-4,y+15,x+4,y+25,0xff554a3b);
    }
    private void drawNpc(Canvas c,Npc n) {
        rect(c,n.x-8,n.y-9,n.x+8,n.y+7,n.color);
        rect(c,n.x-5,n.y-15,n.x+5,n.y-8,0xffd6b69b);
        rect(c,n.x-6,n.y+7,n.x-2,n.y+12,0xff252b2b);
        rect(c,n.x+2,n.y+7,n.x+6,n.y+12,0xff252b2b);
        if (distance(px,py,n.x,n.y)<105) {
            rect(c,n.x-30,n.y-37,n.x+30,n.y-23,0xdd111515);
            text(c,n.name, n.x,n.y-27,6,Color.WHITE,true);
        }
    }
    private void drawJoystick(Canvas c) {
        p.setColor(0x66565f60); p.setStyle(Paint.Style.FILL); c.drawCircle(80,700,48,p);
        p.setColor(0xffaeb7b4); c.drawCircle(80+moveX*22,700+moveY*22,17,p);
        p.setColor(0xffd9dedb); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); c.drawCircle(80,700,48,p); p.setStyle(Paint.Style.FILL);
    }
    private void drawDialog(Canvas c) {
        rect(c,12,535,348,780,0xf20a0c0d);
        rect(c,12,535,348,538,0xffd8ddd8);
        textLeft(c,dialogName,28,563,10,0xffe2e7e2,true);
        wrap(c,dialogText,28,590,300,15,Color.WHITE);
        text(c,"TAP TO CONTINUE",180,752,8,0xffaab2b0,false);
    }
    private void updateWorld() {
        if (showDialog) return;
        float len=(float)Math.sqrt(moveX*moveX+moveY*moveY);
        if(len>0.08f) {
            float nx=px+moveX/Math.max(1,len)*3.1f, ny=py+moveY/Math.max(1,len)*3.1f;
            if(!blocked(nx,py)) px=nx;
            if(!blocked(px,ny)) py=ny;
        }
        for(Npc n:npcs) n.update(npcs,worldW,worldH);
    }
    private boolean blocked(float x,float y) {
        if(x<35||y<35||x>worldW-35||y>worldH-35) return true;
        // building footprints
        return inside(x,y,250,250,540,470)||inside(x,y,920,250,1250,500)||
               inside(x,y,170,1510,520,1780)||inside(x,y,920,1510,1280,1790)||
               inside(x,y,940,850,1180,1110);
    }
    private boolean inside(float x,float y,float l,float t,float r,float b){return x>l&&x<r&&y>t&&y<b;}
    private void startTalk() {
        if(showDialog) { advanceDialog(); return; }
        Npc nearest=null; float best=92;
        for(Npc n:npcs){float d=distance(px,py,n.x,n.y);if(d<best){best=d;nearest=n;}}
        if(nearest==null) return;
        talkingTo=nearest; dialogName=nearest.name;
        int idx=nearest.name.equals("MARA")?0:nearest.name.equals("ELI")?1:nearest.name.equals("STATION KEEPER")?2:3;
        if(idx==3) {
            dialogText=nearest.name.equals("JUNE")?"You look lost. Everyone does, at first. The town gets quieter after sunset.":"I keep hearing footsteps near the station, even when nobody is there.";
            showDialog=true; dialogIndex=0; return;
        }
        if(!nearest.met) { clueCount++; nearest.met=true; }
        dialogIndex=0; dialogText=conversations[idx][0]; showDialog=true;
    }
    private void advanceDialog() {
        if(talkingTo==null){showDialog=false;return;}
        int idx=talkingTo.name.equals("MARA")?0:talkingTo.name.equals("ELI")?1:talkingTo.name.equals("STATION KEEPER")?2:3;
        if(idx<3 && dialogIndex+1<conversations[idx].length) {
            dialogIndex++; dialogText=conversations[idx][dialogIndex];
        } else {
            showDialog=false;
            if(clueCount>=3) foundBell=true;
        }
    }
    private void updateJoystick(float x,float y) {
        float dx=x-80, dy=y-700;
        float d=(float)Math.sqrt(dx*dx+dy*dy);
        float divisor=Math.max(1,Math.min(48,d));
        moveX=dx/divisor;
        moveY=dy/divisor;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x=e.getX()/scale, y=e.getY()/scale;
        int action=e.getActionMasked();
        if(screen==0) return true;
        if(screen==1 && action==MotionEvent.ACTION_UP) {
            if(y>385&&y<455){screen=2;startedAt=System.currentTimeMillis();}
            else if(y>465&&y<530)screen=3; else if(y>535&&y<605)screen=4;
            invalidate();return true;
        }
        if((screen==3||screen==4)&&action==MotionEvent.ACTION_UP) {
            if(y>630){screen=1;} else if(screen==3&&x>205&&y>290&&y<360){sound=!sound;}
            invalidate();return true;
        }
        if(screen!=2)return true;
        if(showDialog) {
            if(action==MotionEvent.ACTION_UP){advanceDialog();invalidate();}
            return true;
        }
        if(action==MotionEvent.ACTION_DOWN) {
            if(x<155&&y>625){joystickTouch=true;updateJoystick(x,y);}
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE) {
            if(joystickTouch) updateJoystick(x,y);
            return true;
        }
        if(action==MotionEvent.ACTION_UP) {
            if(joystickTouch){joystickTouch=false;moveX=0;moveY=0;}
            else if(x>235&&y>650){startTalk();}
            invalidate();return true;
        }
        return true;
    }
    private void button(Canvas c,String s,float l,float t,float r,float b,boolean primary) {
        rect(c,l,t,r,b,primary?0xffd6ddd8:0xff343c3d);
        rect(c,l,t,r,t+3,primary?0xfff1f3ee:0xff697271);
        text(c,s,(l+r)/2,(t+b)/2+4,13,primary?0xff1a2020:Color.WHITE,true);
    }
    private void rect(Canvas c,float l,float t,float r,float b,int color) {
        p.setColor(color);p.setStyle(Paint.Style.FILL);p.setAntiAlias(false);c.drawRect(l,t,r,b,p);
    }
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
        p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("monospace",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setAntiAlias(false);c.drawText(s,x,y,p);
    }
    private void textLeft(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
        p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("monospace",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.LEFT);p.setAntiAlias(false);c.drawText(s,x,y,p);
    }
    private void wrap(Canvas c,String s,float x,float y,float max,float line,int color) {
        p.setTextSize(10);p.setTypeface(Typeface.create("monospace",Typeface.NORMAL));p.setAntiAlias(false);
        String[] words=s.split(" ");String row="";float yy=y;
        for(String w:words){String test=row.isEmpty()?w:row+" "+w;if(p.measureText(test)>max){textLeft(c,row,x,yy,10,color,false);row=w;yy+=line;}else row=test;}
        if(!row.isEmpty())textLeft(c,row,x,yy,10,color,false);
    }
    private float distance(float ax,float ay,float bx,float by){float dx=ax-bx,dy=ay-by;return (float)Math.sqrt(dx*dx+dy*dy);}

    private class Npc {
        String name,type;float x,y,speed,targetX,targetY;int color;boolean met=false;
        int pause=0;
        Npc(String n,float xx,float yy,int co,float sp,String ty){name=n;x=xx;y=yy;color=co;speed=sp;type=ty;newTarget();}
        void newTarget(){
            for(int attempt=0;attempt<12;attempt++){
                float tx=x+random.nextInt(241)-120;
                float ty=y+random.nextInt(241)-120;
                tx=Math.max(50,Math.min(worldW-50,tx));
                ty=Math.max(50,Math.min(worldH-50,ty));
                if(!blocked(tx,ty)){targetX=tx;targetY=ty;break;}
            }
            pause=30+random.nextInt(100);
        }
        void update(ArrayList<Npc> all,float w,float h){
            if(pause>0){pause--;return;}
            float dx=targetX-x,dy=targetY-y,d=(float)Math.sqrt(dx*dx+dy*dy);
            if(d<8){newTarget();return;}
            float vx=dx/Math.max(1,d),vy=dy/Math.max(1,d);
            // Keep a little distance from other residents.
            for(Npc other:all) if(other!=this){
                float ox=x-other.x,oy=y-other.y,od=(float)Math.sqrt(ox*ox+oy*oy);
                if(od<48&&od>0){vx+=ox/od*1.7f;vy+=oy/od*1.7f;}
            }
            float vl=(float)Math.sqrt(vx*vx+vy*vy);
            vx/=Math.max(1,vl);vy/=Math.max(1,vl);
            float pace=speed/40f;
            float nx=x+vx*pace,ny=y+vy*pace;
            if(nx<40||ny<40||nx>w-40||ny>h-40||blocked(nx,ny)){newTarget();return;}
            x=nx;y=ny;
            if(random.nextInt(500)==0)newTarget();
        }
    }
}
