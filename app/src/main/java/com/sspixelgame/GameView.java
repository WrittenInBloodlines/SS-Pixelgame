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
    private final Random random = new Random();
    private final ArrayList<Npc> npcs = new ArrayList<>();
    private final ArrayList<Car> cars = new ArrayList<>();

    private float worldW = 4400, worldH = 3400;
    private float px = 1900, py = 1500, scale = 1, moveX, moveY;
    private int screen = 0; // loading, menu, game, settings, more
    private int area = 0;  // 0 town, 1 station platform, 2 far-side town
    private boolean running = true, sound = true, joystickTouch = false;
    private boolean showDialog = false, showNotice = false, endingShown = false;
    private boolean[] clueFound = new boolean[6];
    private int clueCount = 0, dialogPage = 0, dialogChoice = -1;
    private String dialogName = "", dialogText = "", noticeText = "";
    private long startedAt, areaStartedAt, nextCarAt, noticeUntil;
    private Npc talkingTo;
    private float fadeAlpha = 0;
    private int transitionTo = -1;
    private boolean trainArrived = false;

    private final float[][] buildings = {
        {520,430,850,700},{1030,350,1370,660},{1580,390,1900,680},
        {2280,420,2610,720},{300,1050,650,1320},{920,1020,1240,1310},
        {1500,1040,1820,1340},{2250,1080,2590,1380},{2900,900,3220,1190},
        {430,1770,780,2050},{1120,1800,1450,2080},{1810,1760,2140,2050},
        {2480,1760,2800,2050},{650,2350,980,2610},{1500,2350,1830,2620}
    };
    private final float[][] farBuildings = {
        {420,420,760,700},{1050,350,1390,650},{1740,430,2070,730},
        {2450,380,2790,680},{600,1150,940,1430},{1350,1120,1700,1430},
        {2160,1160,2510,1450},{2850,1080,3200,1390}
    };

    public GameView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        addTownNpcs();
        handler.postDelayed(() -> { if (screen == 0) screen = 1; invalidate(); }, 1450);
    }

    private void addTownNpcs() {
        addNpc("MARA",1500,1460,0xffd5a35b,24,"watchful",0);
        addNpc("ELI",1790,1320,0xff75a9c8,28,"restless",0);
        addNpc("JUNE",1150,1510,0xffa4bd83,19,"kind",0);
        addNpc("NOAH",2080,1510,0xffc47d7d,21,"distracted",0);
        addNpc("STATION KEEPER",3900,1530,0xffb7a3c8,12,"quiet",0);
        addNpc("IRIS",760,850,0xffd49bba,17,"curious",0);
        addNpc("BEN",1390,850,0xffc5b27a,23,"sleepy",0);
        addNpc("MILO",2200,880,0xff9dbaa9,20,"cheerful",0);
        addNpc("RUTH",2760,1450,0xffc28f65,14,"nervous",0);
        addNpc("THEO",850,2180,0xff8da4cb,26,"quiet",0);
        addNpc("AVA",1680,2180,0xffc78b8b,18,"thoughtful",0);
        addNpc("LEON",2530,2260,0xffc7b5a0,24,"impatient",0);
        addNpc("GAS ATTENDANT",3490,1550,0xffd6c28a,10,"tired",0);
    }

    private void addFarNpcs() {
        npcs.clear();
        addNpc("LENA",650,900,0xffd5a35b,18,"guarded",2);
        addNpc("OSCAR",1150,900,0xff75a9c8,22,"curious",2);
        addNpc("MRS. VALE",1850,900,0xffa4bd83,14,"formal",2);
        addNpc("FINN",2500,900,0xffc47d7d,25,"restless",2);
        addNpc("NICO",900,1750,0xffb7a3c8,20,"quiet",2);
        addNpc("THE GIRL IN BLUE",2250,1900,0xff8da4cb,12,"mysterious",2);
        addNpc("POSTMAN",2950,2050,0xffc7b5a0,19,"distracted",2);
    }

    private void addNpc(String name,float x,float y,int color,float speed,String type,int homeArea) {
        npcs.add(new Npc(name,x,y,color,speed,type,homeArea));
    }

    public void pauseGame() { running=false; }
    public void resumeGame() { running=true; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx=getWidth()/360f, sy=getHeight()/800f;
        scale=Math.min(sx,sy);
        canvas.save();
        canvas.scale(scale,scale);
        canvas.drawColor(0xff171b1c);
        if(screen==0) drawLoading(canvas);
        else if(screen==1) drawMenu(canvas);
        else if(screen==3) drawSettings(canvas);
        else if(screen==4) drawMore(canvas);
        else drawGame(canvas);
        if(fadeAlpha>0) rect(canvas,0,0,360,800,((int)fadeAlpha<<24));
        canvas.restore();
        if(screen==2 && running) {
            updateWorld();
            postInvalidateDelayed(16);
        }
    }

    private void drawLoading(Canvas c) {
        text(c,"THE QUIET PLACE",180,340,22,Color.WHITE,true);
        text(c,"A TOWN BEYOND THE TRACKS",180,375,9,0xffaab2b0,false);
        rect(c,55,425,305,431,0xff41494a);
        rect(c,55,425,55+(float)((System.currentTimeMillis()%1100)/1100.0*250),431,0xffd6d6d0);
        text(c,"LOADING GREYWICK...",180,455,9,0xffaab2b0,false);
    }

    private void drawMenu(Canvas c) {
        text(c,"THE QUIET",180,220,30,Color.WHITE,true);
        text(c,"PLACE",180,255,30,Color.WHITE,true);
        text(c,"A TOWN THAT DOESN'T REMEMBER YOU",180,296,8,0xffaab2b0,false);
        button(c,"PLAY",92,390,268,450,true);
        button(c,"SETTINGS",92,470,268,522,false);
        button(c,"MORE",92,542,268,594,false);
        text(c,"A 10-MINUTE MYSTERY JOURNEY",180,690,9,0xff788181,false);
        text(c,"EXPLORE  /  TALK  /  FOLLOW THE CLUES",180,713,7,0xff788181,false);
    }

    private void drawSettings(Canvas c) {
        title(c,"SETTINGS");
        text(c,"SOUND",95,330,13,Color.WHITE,true);
        button(c,sound?"ON":"OFF",220,300,300,345,false);
        text(c,"Ambient audio is not enabled yet.",180,390,9,0xffaab2b0,false);
        button(c,"BACK",92,650,268,705,false);
    }

    private void drawMore(Canvas c) {
        title(c,"MORE");
        text(c,"GREYWICK AND THE OTHER SIDE",180,300,11,Color.WHITE,true);
        wrap(c,"A seaside town, a long road through the trees, a lonely fuel stop, and a station where no train should ever arrive.",38,345,284,14,0xffc4ccca);
        wrap(c,"Meet the residents, ask them questions, find the clues, and see what waits beyond the tracks. There is no combat or leveling.",38,445,284,14,0xffc4ccca);
        button(c,"BACK",92,650,268,705,false);
    }

    private void title(Canvas c,String s) {
        text(c,s,180,185,22,Color.WHITE,true);
        rect(c,70,205,290,207,0xff626c6c);
    }

    private void drawGame(Canvas c) {
        float camX=px-180, camY=py-390;
        c.save();
        c.translate(-camX,-camY);
        if(area==0) drawTown(c);
        else if(area==1) drawStation(c);
        else drawFarTown(c);
        for(Car car:cars) if(area==0) drawCar(c,car);
        for(Npc n:npcs) drawNpc(c,n);
        drawPlayer(c);
        c.restore();

        rect(c,10,12,350,57,0xdd101516);
        textLeft(c,area==0?"GREYWICK  /  COAST ROAD":area==1?"GREYWICK STATION  /  PLATFORM":"NORTH CROSSING  /  ?",
                20,32,9,Color.WHITE,true);
        String clueLabel=area==2?"CLUES: "+clueCount+"/6":"CLUES: "+clueCount+"/3";
        textLeft(c,clueLabel,20,48,8,0xffc4ccca,false);
        long elapsed=Math.max(0,System.currentTimeMillis()-startedAt);
        textRight(c,formatTime(elapsed),340,48,8,0xffc4ccca,false);
        drawJoystick(c);
        button(c,actionLabel(),242,663,350,724,false);
        text(c,"EXPLORE THE STREETS",180,645,7,0xffaab2b0,false);
        if(showDialog) drawDialog(c);
        if(showNotice && System.currentTimeMillis()<noticeUntil) {
            rect(c,25,90,335,132,0xee101516);
            text(c,noticeText,180,116,8,Color.WHITE,true);
        }
        if(area==1 && !trainArrived) {
            text(c,"THE PLATFORM CLOCK IS STILL MOVING.",180,90,7,0xffd7d8ce,false);
        }
        if(endingShown) {
            rect(c,20,245,340,535,0xf20a0c0d);
            text(c,"THE OTHER SIDE",180,290,17,Color.WHITE,true);
            wrap(c,"You made it here, but the people already know your name. The last clue is not about the town. It is about you.",45,335,270,16,Color.WHITE);
            text(c,"THE JOURNEY CONTINUES...",180,480,8,0xffaab2b0,false);
        }
    }

    private void drawTown(Canvas c) {
        rect(c,0,0,worldW,worldH,0xff777e7a);
        // Coastal water and sand along the south edge.
        rect(c,0,2780,worldW,worldH,0xff386d80);
        rect(c,0,2600,worldW,2780,0xffc7b58b);
        for(int x=0;x<worldW;x+=110) {
            rect(c,x,2680,x+55,2684,0xffd9c99d);
            rect(c,x+35,2735,x+90,2738,0xffe0cba0);
        }
        // Streets form a connected town grid.
        rect(c,0,1430,worldW,1610,0xff4c5554);
        rect(c,0,820,worldW,950,0xff555d5b);
        rect(c,0,2110,worldW,2240,0xff555d5b);
        rect(c,850,0,1010,2600,0xff4c5554);
        rect(c,1450,0,1610,2600,0xff4c5554);
        rect(c,2200,0,2360,2600,0xff4c5554);
        rect(c,2860,0,3020,2600,0xff4c5554);
        // Road markings.
        for(int x=20;x<worldW;x+=100) {
            rect(c,x,1517,x+48,1521,0xffc4b987);
            rect(c,x,887,x+48,891,0xffc4b987);
            rect(c,x,2172,x+48,2176,0xffc4b987);
        }
        for(int y=20;y<2600;y+=100) {
            rect(c,927,y,931,y+48,0xffc4b987);
            rect(c,1527,y,1531,y+48,0xffc4b987);
            rect(c,2277,y,2281,y+48,0xffc4b987);
            rect(c,2937,y,2941,y+48,0xffc4b987);
        }
        // River and bridge on the eastern edge.
        rect(c,3270,0,3440,2600,0xff397488);
        rect(c,3235,1160,3480,1370,0xff9b9b8b);
        for(int x=3240;x<3480;x+=38) rect(c,x,1170,x+9,1360,0xff6d7069);
        // Plaza and park.
        rect(c,1640,1010,2140,1370,0xff788b69);
        rect(c,1670,1040,2110,1340,0xff829474);
        // Buildings are drawn before trees, and tree positions avoid every footprint.
        for(float[] b:buildings) building(c,b[0],b[1],b[2],b[3]);
        drawParkTrees(c);
        // Beach promenade and piers.
        rect(c,400,2520,4000,2550,0xff8a8775);
        rect(c,650,2550,690,2720,0xff8b7659);
        rect(c,3400,2550,3440,2700,0xff8b7659);
        // Forest belt between town and the fuel stop.
        for(int x=3150;x<3800;x+=75) for(int y=250;y<2480;y+=100) {
            if(y>1100&&y<1800) continue;
            if(!nearBuilding(x,y,buildings) && !nearRoad(x,y)) tree(c,x,y);
        }
        // Fuel station at the edge of town.
        rect(c,3500,1420,3790,1690,0xffb7b1a0);
        rect(c,3530,1450,3760,1660,0xff777f7b);
        rect(c,3570,1480,3650,1550,0xffc6c2a9);
        rect(c,3690,1480,3745,1550,0xffc6c2a9);
        rect(c,3600,1580,3680,1640,0xffd5c49a);
        text(c,"FUEL",3640,1410,12,0xfff1e8c9,true);
        // Station beyond the trees, with a visible entrance.
        drawStationExterior(c);
        worldBorder(c,worldW,worldH);
    }

    private void drawParkTrees(Canvas c) {
        for(int x=1680;x<2110;x+=95) for(int y=1060;y<1330;y+=95) tree(c,x,y);
        for(int x=250;x<3150;x+=180) {
            if(!nearRoad(x,740) && !nearBuilding(x,740,buildings)) tree(c,x,740);
            if(!nearRoad(x,2320) && !nearBuilding(x,2320,buildings)) tree(c,x,2320);
        }
    }

    private void drawStationExterior(Canvas c) {
        building(c,3830,1260,4250,1770);
        rect(c,3970,1718,4110,1770,0xff303c3d);
        rect(c,3990,1730,4090,1768,0xffc4b98e);
        text(c,"GREYWICK STATION",4040,1235,12,0xffe4e0d4,true);
        rect(c,3860,1800,4270,1830,0xff555e5d);
        for(int x=3880;x<4260;x+=45) rect(c,x,1810,x+24,1814,0xffd0c28e);
    }

    private void drawStation(Canvas c) {
        rect(c,0,0,1200,1000,0xff4a5050);
        rect(c,0,0,1200,300,0xff333d40);
        rect(c,0,300,1200,720,0xff626b69);
        rect(c,0,720,1200,1000,0xff30383a);
        // Platform edge and rails.
        rect(c,0,610,1200,630,0xffd3c59a);
        rect(c,0,760,1200,772,0xff242a2b);
        rect(c,0,810,1200,822,0xff242a2b);
        for(int x=20;x<1200;x+=70) rect(c,x,755,x+12,825,0xff8b8170);
        // Station building, lamps, benches and signs.
        rect(c,70,90,470,300,0xff747c78);
        rect(c,95,115,445,145,0xffaeb2a7);
        text(c,"PLATFORM 2",270,135,13,0xff283131,true);
        rect(c,120,190,205,280,0xff414c4c);
        rect(c,300,190,385,280,0xff414c4c);
        rect(c,560,400,760,440,0xff776c59);
        rect(c,590,365,610,405,0xff776c59);
        rect(c,710,365,730,405,0xff776c59);
        rect(c,950,230,975,400,0xffd0c08e);
        rect(c,945,220,980,235,0xffe0d6b7);
        text(c,"NO DEPARTURES",600,95,11,0xffd4d7cd,true);
        if(trainArrived) drawTrain(c);
        else text(c,"THE TRACKS ARE EMPTY",600,540,10,0xffc4ccc6,false);
        worldBorder(c,1200,1000);
    }

    private void drawTrain(Canvas c) {
        rect(c,660,500,1120,690,0xff283c46);
        rect(c,690,520,1090,585,0xff6c8587);
        for(int x=710;x<1080;x+=75) {
            rect(c,x,530,x+48,575,0xffb7c5bd);
            rect(c,x+17,530,x+20,575,0xff45575b);
        }
        rect(c,1090,545,1120,680,0xffc4b58b);
        rect(c,680,690,1125,705,0xff202526);
        for(int x=710;x<1100;x+=80) c.drawCircle(x,705,12,p);
        text(c,"BOARD",890,490,10,Color.WHITE,true);
    }

    private void drawFarTown(Canvas c) {
        rect(c,0,0,3600,3000,0xff747c75);
        rect(c,0,2450,3600,3000,0xff426d78);
        rect(c,0,2290,3600,2450,0xffc4b48b);
        rect(c,0,800,3600,930,0xff4c5554);
        rect(c,0,1500,3600,1640,0xff4c5554);
        rect(c,0,2100,3600,2220,0xff4c5554);
        rect(c,900,0,1040,2300,0xff4c5554);
        rect(c,1950,0,2090,2300,0xff4c5554);
        rect(c,2700,0,2840,2300,0xff4c5554);
        for(float[] b:farBuildings) building(c,b[0],b[1],b[2],b[3]);
        for(int x=100;x<3400;x+=120) {
            if(!nearRoad(x,300) && !nearBuilding(x,300,farBuildings)) tree(c,x,300);
            if(!nearRoad(x,1850) && !nearBuilding(x,1850,farBuildings)) tree(c,x,1850);
        }
        // A small woodland path leads away from the second town.
        for(int x=2950;x<3500;x+=70) for(int y=350;y<2200;y+=100) {
            if(!nearRoad(x,y)) tree(c,x,y);
        }
        rect(c,3000,1450,3260,1710,0xff8d826c);
        text(c,"OLD POST OFFICE",3130,1430,9,0xffe5ddc8,true);
        worldBorder(c,3600,3000);
    }

    private void building(Canvas c,float x,float y,float r,float b) {
        rect(c,x,y,r,b,0xff555d5e);
        rect(c,x+12,y+12,r-12,b-12,0xff929795);
        rect(c,x+25,y+25,r-25,y+42,0xffaeb3ae);
        rect(c,(x+r)/2-18,b-48,(x+r)/2+18,b-12,0xff454b4b);
        for(float wx=x+45;wx<r-20;wx+=70) {
            rect(c,wx,y+70,wx+25,y+102,0xff596c70);
            rect(c,wx,y+145,wx+25,y+177,0xff596c70);
        }
        // Roof edge gives the buildings a readable pixel-art silhouette.
        rect(c,x-8,y-8,r+8,y+12,0xff454d4e);
    }

    private void tree(Canvas c,float x,float y) {
        rect(c,x-6,y+12,x+6,y+31,0xff594a39);
        rect(c,x-20,y-12,x+20,y+18,0xff315f43);
        rect(c,x-15,y-25,x+15,y+9,0xff477b4e);
        rect(c,x-8,y-32,x+8,y-12,0xff5b8b56);
    }

    private void drawCar(Canvas c,Car car) {
        if(car.horizontal) {
            rect(c,car.x-27,car.y-10,car.x+27,car.y+10,car.color);
            rect(c,car.x-12,car.y-8,car.x+12,car.y+8,0xffa9bdba);
            rect(c,car.x-20,car.y+8,car.x-10,car.y+13,0xff202526);
            rect(c,car.x+10,car.y+8,car.x+20,car.y+13,0xff202526);
        } else {
            rect(c,car.x-10,car.y-27,car.x+10,car.y+27,car.color);
            rect(c,car.x-8,car.y-12,car.x+8,car.y+12,0xffa9bdba);
            rect(c,car.x+8,car.y-20,car.x+13,car.y-10,0xff202526);
            rect(c,car.x+8,car.y+10,car.x+13,car.y+20,0xff202526);
        }
    }

    private void drawNpc(Canvas c,Npc n) {
        rect(c,n.x-8,n.y-9,n.x+8,n.y+7,n.color);
        rect(c,n.x-5,n.y-15,n.x+5,n.y-8,0xffd6b69b);
        rect(c,n.x-6,n.y+7,n.x-2,n.y+12,0xff252b2b);
        rect(c,n.x+2,n.y+7,n.x+6,n.y+12,0xff252b2b);
        if(distance(px,py,n.x,n.y)<125) {
            rect(c,n.x-34,n.y-38,n.x+34,n.y-23,0xdd111515);
            text(c,n.name,n.x,n.y-27,6,Color.WHITE,true);
        }
    }

    private void drawPlayer(Canvas c) {
        rect(c,px-9,py-13,px+9,py+5,0xffd94b43);
        rect(c,px-5,py-18,px+5,py-12,0xfff0b7a0);
        rect(c,px-7,py+5,px-2,py+10,0xff242424);
        rect(c,px+2,py+5,px+7,py+10,0xff242424);
    }

    private void drawJoystick(Canvas c) {
        p.setColor(0x66565f60);p.setStyle(Paint.Style.FILL);c.drawCircle(80,700,48,p);
        p.setColor(0xffaeb7b4);c.drawCircle(80+moveX*22,700+moveY*22,17,p);
        p.setColor(0xffd9dedb);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(80,700,48,p);p.setStyle(Paint.Style.FILL);
    }

    private void drawDialog(Canvas c) {
        rect(c,12,505,348,780,0xf20a0c0d);
        rect(c,12,505,348,508,0xffd8ddd8);
        textLeft(c,dialogName,28,531,10,0xffe2e7e2,true);
        wrap(c,dialogText,28,557,300,15,Color.WHITE);
        button(c,"ASK ABOUT THE TOWN",25,635,335,670,false);
        button(c,"ASK ABOUT THE STATION",25,678,335,713,false);
        button(c,"LEAVE",25,721,335,760,true);
    }

    private String actionLabel() {
        if(area==0 && distance(px,py,4040,1730)<150) return "ENTER";
        if(area==1 && trainArrived && distance(px,py,890,620)<230) return "BOARD";
        return "TALK";
    }

    private void updateWorld() {
        long now=System.currentTimeMillis();
        if(fadeAlpha>0) {
            fadeAlpha=Math.min(255,fadeAlpha+22);
            if(fadeAlpha>=255 && transitionTo>=0) {
                switchArea(transitionTo);
                transitionTo=-1;
            } else if(transitionTo<0) fadeAlpha=Math.max(0,fadeAlpha-18);
        }
        if(showNotice && now>noticeUntil) showNotice=false;
        if(screen!=2) return;

        if(area==1 && !trainArrived && now-areaStartedAt>45000) {
            trainArrived=true;
            notice("A TRAIN HAS ARRIVED. IT WAS NOT ON THE CLOCK.");
        }
        if(area==0 && now>=nextCarAt) spawnCar();
        updateCars();
        // NPCs keep moving even while a conversation is open.
        for(Npc n:npcs) n.update(npcs,worldW,worldH);
        if(showDialog || endingShown || fadeAlpha>0) return;

        float len=(float)Math.sqrt(moveX*moveX+moveY*moveY);
        if(len>0.08f) {
            float nx=px+moveX/Math.max(1,len)*3.0f;
            float ny=py+moveY/Math.max(1,len)*3.0f;
            if(!blocked(nx,py)) px=nx;
            if(!blocked(px,ny)) py=ny;
        }
        if(area==2 && clueCount>=6 && now-startedAt>=600000 && !endingShown) {
            endingShown=true;
            notice("YOU HAVE BEEN HERE FOR TEN MINUTES.");
        }
    }

    private void spawnCar() {
        boolean horizontal=random.nextBoolean();
        int lane=random.nextInt(3);
        float[] roads=horizontal?new float[]{885,1490,2170}:new float[]{925,1525,2275,2935};
        float laneY=roads[random.nextInt(roads.length)];
        float x=horizontal?(random.nextBoolean()?-40:worldW+40):laneY;
        float y=horizontal?laneY:(random.nextBoolean()?-40:worldH+40);
        float direction=(horizontal?(x<0?1:-1):(y<0?1:-1));
        int[] colors={0xff9b554b,0xff54798a,0xffc4b88e,0xff65725f,0xff6b626e};
        cars.add(new Car(x,y,horizontal,direction*(1.1f+random.nextFloat()*0.8f),colors[random.nextInt(colors.length)]));
        nextCarAt=System.currentTimeMillis()+6500+random.nextInt(6500);
    }

    private void updateCars() {
        for(int i=cars.size()-1;i>=0;i--) {
            Car car=cars.get(i);
            if(car.horizontal) car.x+=car.speed; else car.y+=car.speed;
            if(car.x<-100||car.x>worldW+100||car.y<-100||car.y>worldH+100) cars.remove(i);
        }
    }

    private boolean blocked(float x,float y) {
        if(area==1) return x<25||y<25||x>1175||y>950;
        float maxW=area==2?3600:worldW, maxH=area==2?3000:worldH;
        if(x<35||y<35||x>maxW-35||y>maxH-35) return true;
        float[][] list=area==2?farBuildings:buildings;
        if(insideAny(x,y,list,0)) return true;
        // Station building and fuel canopy.
        if(area==0 && ((inside(x,y,3830,1260,4250,1770)&&!(x>3960&&x<4120&&y>1690&&y<1795))||inside(x,y,3500,1420,3790,1690))) return true;
        // Tree trunks/canopies are solid; paths and streets remain clear.
        if(area==0 && (inTownTree(x,y)||inForestTree(x,y))) return true;
        if(area==2 && inFarTree(x,y)) return true;
        // River can only be crossed on the bridge.
        if(area==0 && x>3270&&x<3440 && !(y>1160&&y<1370)) return true;
        return false;
    }

    private boolean insideAny(float x,float y,float[][] list,float pad) {
        for(float[] b:list) if(inside(x,y,b[0]-pad,b[1]-pad,b[2]+pad,b[3]+pad)) return true;
        return false;
    }

    private boolean inTownTree(float x,float y) {
        if(x>1650&&x<2140&&y>1030&&y<1370) return gridTree(x,y,1680,1060,95,95);
        for(int tx=250;tx<3150;tx+=180) {
            if(Math.abs(x-tx)<25 && (Math.abs(y-740)<34||Math.abs(y-2320)<34)) return true;
        }
        return false;
    }

    private boolean inForestTree(float x,float y) {
        for(int tx=3150;tx<3800;tx+=75) for(int ty=250;ty<2480;ty+=100) {
            if(ty>1100&&ty<1800) continue;
            if(Math.abs(x-tx)<25&&Math.abs(y-ty)<35&&!nearRoad(tx,ty)&&!nearBuilding(tx,ty,buildings)) return true;
        }
        return false;
    }

    private boolean inFarTree(float x,float y) {
        for(int tx=100;tx<3400;tx+=120) {
            if(Math.abs(x-tx)<25&&(Math.abs(y-300)<35||Math.abs(y-1850)<35)) return true;
        }
        for(int tx=2950;tx<3500;tx+=70) for(int ty=350;ty<2200;ty+=100) {
            if(Math.abs(x-tx)<25&&Math.abs(y-ty)<35&&!nearRoad(tx,ty)&&!nearBuilding(tx,ty,farBuildings)) return true;
        }
        return false;
    }

    private boolean gridTree(float x,float y,int sx,int sy,int dx,int dy) {
        int tx=sx+Math.round((x-sx)/dx)*dx, ty=sy+Math.round((y-sy)/dy)*dy;
        return Math.abs(x-tx)<25&&Math.abs(y-ty)<35;
    }

    private boolean nearBuilding(float x,float y,float[][] list) {
        return insideAny(x,y,list,45);
    }

    private boolean nearRoad(float x,float y) {
        return (y>800&&y<950)||(y>1410&&y<1630)||(y>2090&&y<2250)||
               (x>830&&x<1030)||(x>1430&&x<1630)||(x>2180&&x<2380)||(x>2840&&x<3040);
    }

    private boolean inside(float x,float y,float l,float t,float r,float b) {
        return x>l&&x<r&&y>t&&y<b;
    }

    private void startTalk() {
        if(showDialog) return;
        if(area==0 && distance(px,py,4040,1730)<150) {
            if(clueCount<3) { notice("THE STATION DOOR IS LOCKED. FIND THE THREE TOWN CLUES."); return; }
            beginTransition(1);return;
        }
        if(area==1 && trainArrived && distance(px,py,890,620)<230) {
            beginTransition(2);return;
        }
        Npc nearest=null;float best=105;
        for(Npc n:npcs) {
            float d=distance(px,py,n.x,n.y);
            if(d<best){best=d;nearest=n;}
        }
        if(nearest==null) { notice("NO ONE IS CLOSE ENOUGH TO TALK.");return; }
        talkingTo=nearest;dialogName=nearest.name;dialogPage=0;dialogChoice=-1;
        dialogText=dialogue(nearest,0);
        showDialog=true;
    }

    private String dialogue(Npc n,int topic) {
        if(area==0) {
            if(n.name.equals("MARA")) return topic==0?"The sea has been pulling away from the shore every night. Nobody else seems worried.":topic==1?"The station clock stopped at 9:17, but I heard a train there yesterday.":"I found a brass ticket near the old pier. It had tomorrow's date.";
            if(n.name.equals("ELI")) return topic==0?"The street signs change when it rains. I wrote the old names down, but the paper went blank.":topic==1?"There is a path through the trees, past the fuel stop. Don't follow the lights.":"Sometimes I hear a train under the pavement.";
            if(n.name.equals("STATION KEEPER")) return topic==0?"The station used to be the busiest place in Greywick. Now nobody remembers the passengers.":topic==1?"Three things open the way, a bell, a ticket, and a name.":"The train will come when it is ready. It never follows the timetable.";
            if(n.name.equals("JUNE")) return topic==0?"The beach is beautiful in the morning. The tide leaves strange little objects behind.":topic==1?"I saw footprints leading from the water to the station. No footprints came back.":"If you find a silver button, keep it safe.";
            if(n.name.equals("NOAH")) return topic==0?"I keep a map of the town, but every time I draw the station it moves.":topic==1?"There is a road behind the woods that isn't on any map.":"Someone keeps leaving notes in my mailbox.";
            if(n.name.equals("GAS ATTENDANT")) return topic==0?"Not many people drive this far out. The cars that pass never have drivers.":topic==1?"The station is beyond the tree line. I wouldn't go there after dark.":"I found a ticket under pump number two.";
            if(topic==0) return "Greywick looks ordinary until you stay long enough. Then the little things stop making sense.";
            if(topic==1) return "People talk about the station as if it were a person. Maybe it is.";
            return "I don't think the town likes being watched.";
        }
        if(area==2) {
            if(n.name.equals("THE GIRL IN BLUE")) return topic==0?"You took the train. That means the first town has already forgotten you.":topic==1?"There is another platform, farther north. It has no tracks.":"Your name was written on the ticket before you arrived.";
            if(topic==0) return "This place is called North Crossing. We don't ask where visitors come from.";
            if(topic==1) return "The old station is not the only station. There are doors where there should be walls.";
            return "I think someone has been expecting you.";
        }
        return "The train is early. It is always early when someone is missing.";
    }

    private void chooseTopic(int topic) {
        if(talkingTo==null) { showDialog=false;return; }
        dialogChoice=topic;
        dialogText=dialogue(talkingTo,topic);
        if(!talkingTo.met) {
            talkingTo.met=true;
            if(area==0 && isClueNpc(talkingTo.name)) addClue(clueIndex(talkingTo.name));
            if(area==2) {
                if(talkingTo.name.equals("LENA")) addClue(3);
                else if(talkingTo.name.equals("OSCAR")) addClue(4);
                else if(talkingTo.name.equals("THE GIRL IN BLUE")) addClue(5);
            }
        }
    }

    private boolean isClueNpc(String name) {
        return name.equals("MARA")||name.equals("ELI")||name.equals("STATION KEEPER");
    }

    private int clueIndex(String name) {
        if(name.equals("MARA")) return 0;
        if(name.equals("ELI")) return 1;
        return 2;
    }

    private void addClue(int index) {
        if(index<0||index>=clueFound.length||clueFound[index]) return;
        clueFound[index]=true;
        clueCount=0;
        for(boolean found:clueFound) if(found) clueCount++;
        notice(area==2?"A NEW CLUE HAS BEEN FOUND.":"A CLUE HAS BEEN ADDED TO YOUR NOTES.");
    }

    private void closeDialog() {
        showDialog=false;talkingTo=null;dialogChoice=-1;
    }

    private void beginTransition(int target) {
        transitionTo=target;
        fadeAlpha=1;
        moveX=moveY=0;
        closeDialog();
    }

    private void switchArea(int target) {
        area=target;
        areaStartedAt=System.currentTimeMillis();
        cars.clear();
        if(area==1) {
            worldW=1200;worldH=1000;px=180;py=500;
            npcs.clear();
            addNpc("STATION KEEPER",360,245,0xffb7a3c8,0,"quiet",1);
            trainArrived=false;
            notice("YOU HEAR A TRAIN SOMEWHERE UNDER THE PLATFORM.");
        } else if(area==2) {
            worldW=3600;worldH=3000;px=350;py=1650;
            addFarNpcs();
            notice("NORTH CROSSING. A DIFFERENT TOWN, DIFFERENT STORIES.");
        }
        fadeAlpha=255;
    }

    private void notice(String message) {
        noticeText=message;showNotice=true;noticeUntil=System.currentTimeMillis()+3600;
    }

    private String formatTime(long ms) {
        long sec=ms/1000;
        return String.format(java.util.Locale.US,"%02d:%02d",sec/60,sec%60);
    }

    private String actionLabelFallback() { return "TALK"; }

    private void updateJoystick(float x,float y) {
        float dx=x-80,dy=y-700,d=(float)Math.sqrt(dx*dx+dy*dy);
        float divisor=Math.max(1,Math.min(48,d));
        moveX=dx/divisor;moveY=dy/divisor;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x=e.getX()/scale,y=e.getY()/scale;
        int action=e.getActionMasked();
        if(screen==0) return true;
        if(screen==1 && action==MotionEvent.ACTION_UP) {
            if(y>385&&y<455) {
                screen=2;area=0;worldW=4400;worldH=3400;px=1900;py=1500;
                startedAt=System.currentTimeMillis();areaStartedAt=startedAt;
                nextCarAt=startedAt+5000;clueCount=0;clueFound=new boolean[6];
            } else if(y>465&&y<530) screen=3;
            else if(y>535&&y<605) screen=4;
            invalidate();return true;
        }
        if((screen==3||screen==4)&&action==MotionEvent.ACTION_UP) {
            if(y>630) screen=1;
            else if(screen==3&&x>205&&y>290&&y<360) sound=!sound;
            invalidate();return true;
        }
        if(screen!=2) return true;
        if(showDialog) {
            if(action==MotionEvent.ACTION_UP) {
                if(y>=630&&y<675) chooseTopic(0);
                else if(y>=675&&y<718) chooseTopic(1);
                else if(y>=718) closeDialog();
                invalidate();
            }
            return true;
        }
        if(endingShown) return true;
        if(action==MotionEvent.ACTION_DOWN) {
            if(x<155&&y>625) {joystickTouch=true;updateJoystick(x,y);}
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE) {
            if(joystickTouch) updateJoystick(x,y);
            return true;
        }
        if(action==MotionEvent.ACTION_UP) {
            if(joystickTouch) {joystickTouch=false;moveX=0;moveY=0;}
            else if(x>225&&y>650) startTalk();
            invalidate();return true;
        }
        return true;
    }

    private void worldBorder(Canvas c,float w,float h) {
        rect(c,0,0,w,18,0xff414949);rect(c,0,h-18,w,h,0xff414949);
        rect(c,0,0,18,h,0xff414949);rect(c,w-18,0,w,h,0xff414949);
    }

    private void button(Canvas c,String s,float l,float t,float r,float b,boolean primary) {
        rect(c,l,t,r,b,primary?0xffd6ddd8:0xff343c3d);
        rect(c,l,t,r,t+3,primary?0xfff1f3ee:0xff697271);
        text(c,s,(l+r)/2,(t+b)/2+4,10,primary?0xff1a2020:Color.WHITE,true);
    }

    private void rect(Canvas c,float l,float t,float r,float b,int color) {
        p.setColor(color);p.setStyle(Paint.Style.FILL);p.setAntiAlias(false);c.drawRect(l,t,r,b,p);
    }

    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
        p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("monospace",bold?Typeface.BOLD:Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);p.setAntiAlias(false);c.drawText(s,x,y,p);
    }

    private void textLeft(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
        p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("monospace",bold?Typeface.BOLD:Typeface.NORMAL));
        p.setTextAlign(Paint.Align.LEFT);p.setAntiAlias(false);c.drawText(s,x,y,p);
    }

    private void textRight(Canvas c,String s,float x,float y,float size,int color,boolean bold) {
        p.setColor(color);p.setTextSize(size);p.setTypeface(Typeface.create("monospace",bold?Typeface.BOLD:Typeface.NORMAL));
        p.setTextAlign(Paint.Align.RIGHT);p.setAntiAlias(false);c.drawText(s,x,y,p);
    }

    private void wrap(Canvas c,String s,float x,float y,float max,float line,int color) {
        p.setTextSize(10);p.setTypeface(Typeface.create("monospace",Typeface.NORMAL));p.setAntiAlias(false);
        String[] words=s.split(" ");String row="";float yy=y;
        for(String w:words) {
            String test=row.isEmpty()?w:row+" "+w;
            if(p.measureText(test)>max) {textLeft(c,row,x,yy,10,color,false);row=w;yy+=line;}
            else row=test;
        }
        if(!row.isEmpty()) textLeft(c,row,x,yy,10,color,false);
    }

    private float distance(float ax,float ay,float bx,float by) {
        float dx=ax-bx,dy=ay-by;return (float)Math.sqrt(dx*dx+dy*dy);
    }

    private class Car {
        float x,y,speed;boolean horizontal;int color;
        Car(float xx,float yy,boolean h,float v,int co){x=xx;y=yy;horizontal=h;speed=v;color=co;}
    }

    private class Npc {
        String name,type;float x,y,speed,targetX,targetY,homeX,homeY;int color,homeArea;
        boolean met=false;int pause=0;
        Npc(String n,float xx,float yy,int co,float sp,String ty,int a) {
            name=n;x=xx;y=yy;homeX=xx;homeY=yy;color=co;speed=sp;type=ty;homeArea=a;newTarget();
        }
        void newTarget() {
            float radius=type.equals("restless")?125:85;
            for(int attempt=0;attempt<24;attempt++) {
                float tx=homeX+random.nextInt((int)(radius*2+1))-radius;
                float ty=homeY+random.nextInt((int)(radius*2+1))-radius;
                if(!blocked(tx,ty)&&distance(tx,ty,homeX,homeY)<radius+15) {
                    targetX=tx;targetY=ty;pause=90+random.nextInt(240);return;
                }
            }
            targetX=homeX;targetY=homeY;pause=120;
        }
        void update(ArrayList<Npc> all,float w,float h) {
            if(speed<=0) return;
            if(pause>0) {pause--;return;}
            float dx=targetX-x,dy=targetY-y,d=(float)Math.sqrt(dx*dx+dy*dy);
            if(d<7) {newTarget();return;}
            float vx=dx/Math.max(1,d),vy=dy/Math.max(1,d);
            for(Npc other:all) if(other!=this) {
                float ox=x-other.x,oy=y-other.y,od=(float)Math.sqrt(ox*ox+oy*oy);
                if(od<48&&od>0) {vx+=ox/od*0.65f;vy+=oy/od*0.65f;}
            }
            float vl=(float)Math.sqrt(vx*vx+vy*vy);vx/=Math.max(1,vl);vy/=Math.max(1,vl);
            float pace=speed/45f;
            float nx=x+vx*pace,ny=y+vy*pace;
            if(distance(nx,ny,homeX,homeY)>150||blocked(nx,ny)||nx<40||ny<40||nx>w-40||ny>h-40) {
                newTarget();return;
            }
            x=nx;y=ny;
            if(random.nextInt(1600)==0) newTarget();
        }
    }
}
