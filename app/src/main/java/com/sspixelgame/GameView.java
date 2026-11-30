package com.sspixelgame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.os.Handler;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Locale;

public class GameView extends View {
    private final Paint p = new Paint();
    private final Handler handler = new Handler();
    private final SharedPreferences saveData;
    private long lastSaveAt = 0;
    private final ArrayList<Npc> crowd = new ArrayList<>();
    private final ArrayList<Car> cars = new ArrayList<>();

    private int screen = 0; // 0 loading, 1 menu, 2 game, 3 settings, 4 more, 5 story intro
    private int location = 0; // 0 Greywick, 1 station, 2 Mirrorwater, 3 cafe
    private int introPage = 0;
    private float scale = 1f, px = 420, py = 1320, moveX, moveY;
    private float worldW = 3500, worldH = 2900;
    private boolean running = true, sound = true, joystickTouch = false;
    private boolean mapOpen = false, showDialog = false, showNotice = false;
    private boolean ciroRevealed = false, ciroMet = false, cafeAccepted = false;
    private boolean trainArrived = false, cafeOrderChosen = false, endingShown = false, pondStationExited = false;
    private boolean noCafeBranch = false, ciroWalking = false, cafeInside = false;
    private boolean cityUnlocked = false, afterCafeCity = false, libraryVisited = false, ciroFollowing = false;
    private int libraryStage = 0;
    private int interviews = 0, dialogIndex = 0, cafeStage = 0, playerDrink = -1;
    private String[] activeLines = new String[0];
    private String dialogName = "", noticeText = "";
    private long startedAt, stationEnteredAt, nextCarAt, noticeUntil, lastNpcMove;
    private float fadeAlpha = 0;
    private int transitionTo = -1;
    private Npc talkingTo;
    private float ciroX = 1650, ciroY = 940;
    private int ciroPath = 0;
    private final float[][] ciroRoute = {{1650,1325},{2180,1325},{2180,1810},{2400,1830}};

    // Every building is placed inside a city block, never on a road.
    private final float[][] buildings = {
        {90,85,330,350},{390,85,610,350},{820,85,1080,350},{1120,85,1320,350},
        {1540,85,1800,350},{1840,85,2050,350},{2250,85,2540,350},{2580,85,2780,350},
        {90,585,340,920},{400,585,610,920},{820,585,1110,920},{1540,585,1800,920},
        {2250,585,2540,920},{2580,585,2780,920},
        {90,1190,340,1510},{400,1190,610,1510},{820,1190,1110,1510},
        {1540,1190,1810,1510},{2250,1190,2540,1510},
        {90,1740,340,2070},{400,1740,610,2070},{1540,1740,1810,2070},
        {2250,1740,2540,2070},{2580,1740,2780,2070}
    };
    private final float[][] pondBuildings = {
        {350,160,650,430},{760,160,1050,430},{350,1450,650,1710},
        {770,1450,1080,1710}
    };
    private final float[][] cityBuildings = {
        {2780,90,2980,550},{3120,90,3740,550},{3920,90,4560,550},
        {2780,750,2980,1240},{3120,750,3740,1240},{3920,750,4560,1240},
        {2780,1450,2980,1950},{3120,1450,3740,1950},{3920,1450,4560,1950},
        {2780,2150,2980,2700},{3120,2150,3740,2700},{3920,2150,4560,2700}
    };

    // Deliberately authored tree positions: parks, gardens and the forest edge only.
    private final float[][] townTrees = {
        {1160,660},{1320,660},{1160,760},{1320,760},
        {1160,860},{1320,860},
        {1880,650},{1980,650},{2080,650},{1880,760},{2080,760},
        {1880,870},{1980,870},{2080,870},
        {1160,1810},{1240,1810},{1320,1810},{1160,1910},{1240,1910},{1320,1910},
        {2960,650},{3060,650},{3120,650},{2960,760},{3060,760},{3120,760},
        {2960,900},{3060,900},{2960,1830},{3060,1830},{2960,1880},{3060,1880},{2960,1980},{3060,1980}
    };
    private final float[][] pondTrees = {
        {850,650},{950,590},{1060,640},{1160,570},{1260,640},{1360,570},
        {1470,640},{1570,570},{1680,650},
        {1600,1570},{1450,1500},{1320,1580},{1180,1500},{1050,1580},
        {650,1050},{760,1160},{850,1260},{980,1180},{1120,1270},{1280,1180},
        {1430,1280},{1560,1170},{1710,1270}
    };

    public GameView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        saveData = context.getSharedPreferences("white_light_save", Context.MODE_PRIVATE);
        buildCrowd();
        restoreProgress();
        handler.postDelayed(() -> { if (screen == 0) screen = 1; invalidate(); }, 1200);
    }

    private void buildCrowd() {
        crowd.clear();
        // Residents are on sidewalks, plaza paths and the promenade, not in traffic lanes.
        addCrowd(260,390,0xffd58b64,"The vampire story is nonsense. Greywick loves inventing monsters.");
        addCrowd(500,390,0xff7398b4,"My aunt swears she saw something pale near the old station.");
        addCrowd(900,390,0xffb7a16d,"A vampire? Please. People see one strange light and make up a legend.");
        addCrowd(1240,390,0xffa77d9d,"I heard it was something that didn't look human.");
        addCrowd(1710,390,0xff759b77,"The light came from beyond the tracks, near a pond.");
        addCrowd(1980,390,0xffc28a70,"If you ask me, it was a car headlight. Nothing more.");
        addCrowd(2430,390,0xff8a91bb,"Someone said the station has a train to Westridge.");
        addCrowd(2700,390,0xffc4a56e,"Westridge? That's not even on the current railway map.");
        addCrowd(260,970,0xff8aab8a,"My brother heard a bell after midnight. There was no bell.");
        addCrowd(500,970,0xffb58b79,"The old stories say vampires avoid mirrors. That's silly.");
        addCrowd(900,970,0xff779db0,"I saw a white flash reflected in the water. Just once.");
        addCrowd(1260,970,0xffc3a16f,"Don't waste your day chasing rumours.");
        addCrowd(1710,970,0xffa88bb4,"The station keeper knows more than he says.");
        addCrowd(1990,970,0xff7c9b8c,"There is a path on the other side. Follow the tracks.");
        addCrowd(2430,970,0xffbf826f,"A person? A creature? Nobody can agree what they saw.");
        addCrowd(2700,970,0xff8e9fbd,"They say the light was so bright the whole pond turned white.");
        addCrowd(260,1515,0xffc69c6c,"I don't believe in vampires, but I do believe in locked doors.");
        addCrowd(500,1515,0xff819eaa,"The train schedule changes every time I look at it.");
        addCrowd(900,1515,0xffb27f7b,"My cousin went to Westridge and came back with no memory.");
        addCrowd(1260,1515,0xff8d9f72,"Ask the people by the flower square. They gossip all day.");
        addCrowd(1900,1515,0xffc3a77c,"I heard a name, Mirrorwater. A pond beyond the station.");
        addCrowd(2430,1515,0xff8b8fb0,"Some say a vampire lives there. Others say it was a lantern.");
        addCrowd(2700,1515,0xffb28a9a,"If you find out what happened, tell me. I hate not knowing.");
        addCrowd(260,2110,0xff829d8b,"The beach is quiet today. Too quiet.");
        addCrowd(500,2110,0xffb98d6f,"A strange light? Maybe the lighthouse. Maybe not.");
        addCrowd(900,2110,0xff8a9ebc,"The station is older than the town records.");
        addCrowd(1260,2110,0xffc1a06b,"I heard someone call it the White Stranger.");
        addCrowd(1900,2110,0xff9a8bb0,"There is a café in Westridge. Warm place, apparently.");
        addCrowd(2430,2110,0xff8da28a,"You should go see for yourself instead of listening to us.");
        addCrowd(2700,2110,0xffc58a72,"I don't know anything. I just like standing here.");
        addCrowd(430,2460,0xffd48c70,"We got here early to claim the sunny spot.");
        addCrowd(900,2460,0xff6e91a6,"The water is warmer near the shore.");
        addCrowd(1430,2460,0xffb77e91,"I could spend the whole afternoon here.");
        addCrowd(1980,2460,0xffc3a36c,"Those little striped umbrellas are lovely.");
        addCrowd(2550,2460,0xff789b7b,"I'm just watching the boats drift by.");
        addCrowd(3090,2460,0xff9b83a8,"Best place in Greywick when the weather behaves.");
    }

    private void addCrowd(float x,float y,int color,String line) {
        crowd.add(new Npc(x,y,color,line));
    }

    public void pauseGame() { running = false; saveProgress(); }
    public void resumeGame() { running = true; invalidate(); }

    private void saveProgress() {
        if (saveData == null) return;
        SharedPreferences.Editor e = saveData.edit();
        e.putBoolean("has_save", screen == 2 || screen == 5);
        e.putInt("screen", screen);
        e.putInt("location", location);
        e.putInt("introPage", introPage);
        e.putFloat("px", px); e.putFloat("py", py);
        e.putInt("interviews", interviews);
        e.putBoolean("trainArrived", trainArrived);
        e.putBoolean("ciroRevealed", ciroRevealed); e.putBoolean("ciroMet", ciroMet);
        e.putBoolean("cafeAccepted", cafeAccepted); e.putBoolean("noCafeBranch", noCafeBranch);
        e.putBoolean("ciroWalking", ciroWalking); e.putBoolean("pondStationExited", pondStationExited);
        e.putBoolean("cafeInside", cafeInside); e.putBoolean("cafeOrderChosen", cafeOrderChosen);
        e.putBoolean("endingShown", endingShown); e.putInt("ciroPath", ciroPath);
        e.putBoolean("cityUnlocked",cityUnlocked); e.putBoolean("afterCafeCity",afterCafeCity);
        e.putBoolean("libraryVisited",libraryVisited); e.putInt("libraryStage",libraryStage);
        e.putBoolean("ciroFollowing",ciroFollowing);
        e.putFloat("ciroX", ciroX); e.putFloat("ciroY", ciroY);
        e.putInt("cafeStage", cafeStage); e.putInt("playerDrink", playerDrink);
        e.putBoolean("showDialog", showDialog); e.putBoolean("choicePanel", choicePanel);
        e.putInt("dialogIndex", dialogIndex); e.putString("dialogName", dialogName);
        e.putString("noticeText", noticeText);
        e.putBoolean("mapOpen", mapOpen);
        e.putInt("talkingToIndex", talkingTo == null ? -1 : crowd.indexOf(talkingTo));
        StringBuilder lines = new StringBuilder();
        for (int i=0;i<activeLines.length;i++) { if(i>0) lines.append("<<<LINE>>>"); lines.append(activeLines[i]); }
        e.putString("activeLines", lines.toString());
        for (int i=0;i<crowd.size();i++) e.putBoolean("npc_met_"+i,crowd.get(i).met);
        e.apply();
        lastSaveAt = System.currentTimeMillis();
    }

    private void restoreProgress() {
        if (!saveData.getBoolean("has_save", false)) return;
        screen = saveData.getInt("screen", 2);
        location = saveData.getInt("location", 0);
        introPage = saveData.getInt("introPage", 0);
        px = saveData.getFloat("px", 1200); py = saveData.getFloat("py", 950);
        interviews = saveData.getInt("interviews", 0);
        trainArrived = saveData.getBoolean("trainArrived", false);
        ciroRevealed = saveData.getBoolean("ciroRevealed", false); ciroMet = saveData.getBoolean("ciroMet", false);
        cafeAccepted = saveData.getBoolean("cafeAccepted", false); noCafeBranch = saveData.getBoolean("noCafeBranch", false);
        ciroWalking = saveData.getBoolean("ciroWalking", false); pondStationExited = saveData.getBoolean("pondStationExited", false);
        cafeInside = saveData.getBoolean("cafeInside", false); cafeOrderChosen = saveData.getBoolean("cafeOrderChosen", false);
        endingShown = saveData.getBoolean("endingShown", false); ciroPath = saveData.getInt("ciroPath", 0);
        cityUnlocked=saveData.getBoolean("cityUnlocked",false); afterCafeCity=saveData.getBoolean("afterCafeCity",false);
        libraryVisited=saveData.getBoolean("libraryVisited",false); libraryStage=saveData.getInt("libraryStage",0);
        ciroFollowing=saveData.getBoolean("ciroFollowing",false);
        ciroX = saveData.getFloat("ciroX", 1650); ciroY = saveData.getFloat("ciroY", 940);
        cafeStage = saveData.getInt("cafeStage", 0); playerDrink = saveData.getInt("playerDrink", -1);
        showDialog = saveData.getBoolean("showDialog", false); choicePanel = saveData.getBoolean("choicePanel", false);
        dialogIndex = saveData.getInt("dialogIndex", 0); dialogName = saveData.getString("dialogName", "");
        noticeText = saveData.getString("noticeText", ""); mapOpen = saveData.getBoolean("mapOpen", false);
        String savedLines = saveData.getString("activeLines", "");
        activeLines = savedLines.isEmpty() ? new String[0] : savedLines.split("<<<LINE>>>", -1);
        for (int i=0;i<crowd.size();i++) crowd.get(i).met = saveData.getBoolean("npc_met_"+i, false);
        int npcIndex = saveData.getInt("talkingToIndex", -1);
        talkingTo = npcIndex>=0 && npcIndex<crowd.size() ? crowd.get(npcIndex) : null;
        worldW = location==1 ? 1100 : location==2 ? 4800 : 3500;
        worldH = location==1 ? 1000 : location==2 ? 3000 : 2900;
        startedAt = System.currentTimeMillis(); nextCarAt = startedAt + 4200;
        stationEnteredAt = System.currentTimeMillis();
        moveX = moveY = 0; transitionTo = -1; fadeAlpha = 0;
        lastSaveAt = System.currentTimeMillis();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx = getWidth() / 360f, sy = getHeight() / 800f;
        scale = Math.min(sx, sy);
        canvas.save();
        canvas.scale(scale, scale);
        canvas.drawColor(0xff172027);
        if (screen == 0) drawLoading(canvas);
        else if (screen == 1) drawMenu(canvas);
        else if (screen == 3) drawSettings(canvas);
        else if (screen == 4) drawMore(canvas);
        else if (screen == 5) drawIntro(canvas);
        else drawGame(canvas);
        if (fadeAlpha > 0) rect(canvas,0,0,360,800,((int)fadeAlpha << 24) | 0xff000000);
        canvas.restore();
        if (screen == 2 && running) {
            updateWorld();
            postInvalidateDelayed(16);
        }
    }

    private void drawLoading(Canvas c) {
        text(c,"THE WHITE LIGHT",180,340,25,0xfff0eee7,true);
        text(c,"THE WHITE LIGHT",180,375,10,0xffc9b6d5,false);
        rect(c,55,425,305,431,0xff39494a);
        rect(c,55,425,55+(float)((System.currentTimeMillis()%1100)/1100.0*250),431,0xffe6c66e);
        text(c,"LOADING GREYWICK...",180,455,9,0xffb8c8c0,false);
    }

    private void drawMenu(Canvas c) {
        rect(c,0,0,360,800,0xff243c3b);
        rect(c,0,480,360,800,0xff31535a);
        rect(c,0,520,360,800,0xff386c78);
        // distant town silhouette
        for(int x=0;x<360;x+=48) {
            rect(c,x,385-(x%4)*8,x+36,520,0xff586b5c);
            rect(c,x+8,410-(x%4)*8,x+16,430-(x%4)*8,0xffe8c77d);
        }
        text(c,"THE WHITE LIGHT",180,205,29,0xfffff1dc,true);
        text(c,"THE WHITE LIGHT",180,239,10,0xffe6d3ac,false);
        text(c,"A MYSTERY IN GREYWICK",180,272,8,0xffd3dfd1,false);
        button(c,"PLAY",92,390,268,450,true);
        button(c,"SETTINGS",92,470,268,522,false);
        button(c,"MORE",92,542,268,594,false);
        text(c,"A STORY ABOUT RUMOURS, STRANGERS AND A VERY STRANGE LIGHT",180,690,6,0xffe0e1ce,false);
    }

    private void drawSettings(Canvas c) {
        title(c,"SETTINGS");
        text(c,"SOUND",95,330,13,Color.WHITE,true);
        button(c,sound ? "ON" : "OFF",220,300,300,345,false);
        text(c,"Sound effects are not included yet.",180,390,8,0xffd4ded7,false);
        button(c,"BACK",92,650,268,705,false);
    }

    private void drawMore(Canvas c) {
        title(c,"ABOUT THIS STORY");
        wrap(c,"Greywick is full of rumours about a strange, not-quite-human figure. Some people whisper the word vampire. Others laugh at the idea.",38,285,284,15,0xffe7e6d9);
        wrap(c,"Ask the residents what they know, find the old station, and follow the story beyond the tracks. Someone is waiting near Mirrorwater, beyond the railway.",38,395,284,15,0xffe7e6d9);
        button(c,"BACK",92,650,268,705,false);
    }

    private void drawIntro(Canvas c) {
        rect(c,0,0,360,800,0xff10191d);
        rect(c,0,0,360,270,0xff20383a);
        rect(c,0,270,360,800,0xff172329);
        text(c,"GREYWICK, 7:42 PM",180,75,9,0xffd9c99c,true);
        text(c,"THE RUMOUR",180,132,22,0xfff1e8d8,true);
        if(introPage==0) {
            wrap(c,"For weeks, people in Greywick have been talking about something strange, something that appears after sunset and disappears before anyone can get close.",38,205,284,17,0xfff1eee4);
            wrap(c,"Nobody agrees on what they saw. Some say it was a person. Others insist it was something that was never human at all.",38,335,284,17,0xffc6d6d0);
        } else if(introPage==1) {
            wrap(c,"“A vampire,” one resident whispers. “It has to be. Pale as moonlight, gone before the sun comes up.”",38,205,284,18,0xffe8d8bf);
            wrap(c,"“Oh, come on,” another laughs. “There are no vampires. It was probably a reflection, or a broken streetlamp.”",38,335,284,18,0xffc6d6d0);
            wrap(c,"But then someone mentions a white flash over a pond beyond the railway, bright enough to turn the whole shore silver.",38,470,284,17,0xffe8d8bf);
        } else {
            wrap(c,"The rumour has a direction now, and a name: Mirrorwater, somewhere beyond the old station, on the line to Westridge.",38,205,284,18,0xfff1eee4);
            wrap(c,"You are a curious visitor with no connection to the rumour, at least not yet. You decide to find out what really happened, even if the residents know more than they admit.",38,350,284,18,0xffc6d6d0);
            text(c,"YOUR STORY BEGINS IN GREYWICK.",180,555,9,0xffe6c66e,true);
        }
        button(c,introPage<2 ? "CONTINUE  >" : "ENTER GREYWICK",68,680,292,738,true);
        text(c,"TAP TO READ THE NEXT PART",180,765,7,0xff8fa39e,false);
    }

    private void startStory() {
        screen = 5;
        introPage = 0;
        mapOpen = false;
        showDialog = false;
        invalidate();
    }

    private void beginGame() {
        screen = 2;
        location = 0;
        worldW = 3500; worldH = 2900;
        px = 1200; py = 950;
        interviews = 0;
        startedAt = System.currentTimeMillis();
        nextCarAt = startedAt + 900;
        trainArrived = false;
        ciroRevealed = false;
        ciroMet = false;
        cafeAccepted = false;
        ciroWalking = false;
        endingShown = false;
        mapOpen = false;
        buildCrowd();
    }

    private void drawGame(Canvas c) {
        if (location == 0) drawTownScene(c);
        else if (location == 1) drawStationScene(c);
        else if (location == 2) drawPondScene(c);
        else if (location == 3) drawCafeScene(c);
        else drawLibraryScene(c);

        if (location != 3 && location != 4) drawWorldHud(c);
        if (mapOpen) drawFullMap(c);
        if (showDialog) drawDialog(c);
        if (choicePanel) drawCafeChoice(c);
        if (showNotice && System.currentTimeMillis() < noticeUntil && !mapOpen) {
            rect(c,25,104,335,146,0xee101719);
            wrap(c,noticeText,38,122,284,12,0xfff6f0df);
        }
        if (endingShown) {
            rect(c,20,245,340,550,0xf20b1215);
            text(c,"A NEW FRIEND",180,290,18,0xffffe8c7,true);
            wrap(c,"You came to Mirrorwater chasing a rumour, and left with a new friend. The town still has plenty of unanswered questions, and perhaps your next visit will bring a few answers. The mystery is far from over.",43,340,274,17,Color.WHITE);
            text(c,"TO BE CONTINUED...",180,495,9,0xffe6c66e,true);
        }
    }

    private void drawTownScene(Canvas c) {
        float camX = px - 180, camY = py - 390;
        c.save(); c.translate(-camX,-camY);
        drawTownMap(c);
        for (Car car : cars) drawCar(c,car);
        for (Npc n : crowd) drawTownNpc(c,n);
        drawPlayer(c,px,py);
        drawWorldArrow(c,stationDoorX(),stationDoorY());
        c.restore();
    }

    private void drawTownMap(Canvas c) {
        rect(c,0,0,worldW,worldH,0xff71966d);
        // Grass texture patches and gardens.
        for(int x=0;x<worldW;x+=160) for(int y=0;y<2400;y+=150) {
            rect(c,x+18,y+22,x+24,y+28,0xff7fa477);
            rect(c,x+92,y+82,x+99,y+89,0xff638b65);
        }
        // Sidewalk beds under the roads, then the actual road grid.
        rect(c,0,420,worldW,590,0xffc5bca3);
        rect(c,0,990,worldW,1130,0xffc5bca3);
        rect(c,0,1560,worldW,1680,0xffc5bca3);
        rect(c,0,2130,worldW,2250,0xffc5bca3);
        rect(c,630,0,770,2450,0xffc5bca3);
        rect(c,1350,0,1490,2450,0xffc5bca3);
        rect(c,2070,0,2210,2450,0xffc5bca3);
        rect(c,2800,0,2940,2450,0xffc5bca3);
        rect(c,0,450,worldW,560,0xff515b5c);
        rect(c,0,1020,worldW,1100,0xff515b5c);
        rect(c,0,1590,worldW,1670,0xff515b5c);
        rect(c,0,2160,worldW,2240,0xff515b5c);
        rect(c,660,0,740,2450,0xff515b5c);
        rect(c,1380,0,1460,2450,0xff515b5c);
        rect(c,2100,0,2180,2450,0xff515b5c);
        rect(c,2830,0,2910,2450,0xff515b5c);
        // Crosswalks and dashed centre lines.
        for(int x=30;x<worldW;x+=140) {
            rect(c,x,503,x+54,508,0xffe8d8a4);
            rect(c,x,1060,x+54,1065,0xffe8d8a4);
            rect(c,x,1630,x+54,1635,0xffe8d8a4);
            rect(c,x,2200,x+54,2205,0xffe8d8a4);
        }
        for(int y=30;y<2450;y+=130) {
            rect(c,697,y,702,y+52,0xffe8d8a4);
            rect(c,1417,y,1422,y+52,0xffe8d8a4);
            rect(c,2137,y,2142,y+52,0xffe8d8a4);
            rect(c,2867,y,2872,y+52,0xffe8d8a4);
        }
        // Central flower square and pocket parks.
        rect(c,1120,620,1340,940,0xff9bb47a);
        rect(c,1140,640,1320,920,0xffb6c88d);
        rect(c,1155,760,1305,780,0xffd7c18e);
        rect(c,1220,690,1240,870,0xffd7c18e);
        rect(c,1840,600,2110,940,0xff8daa70);
        rect(c,1860,620,2090,920,0xff9bb77d);
        // Building footprints are in the blocks, away from carriageways.
        for(float[] b:buildings) drawHouse(c,b[0],b[1],b[2],b[3]);
        // Trees only inside the planned park/garden clearings.
        for(float[] t:townTrees) if(!nearBuilding(t[0],t[1],buildings) && !onRoad(t[0],t[1])) drawTree(c,t[0],t[1]);
        drawStreetFurniture(c);
        // Promenade, beach and sea.
        rect(c,0,2380,3500,2520,0xffd1c09a);
        rect(c,0,2520,3500,2900,0xff3d8793);
        for(int x=0;x<3500;x+=130) {
            rect(c,x,2580,x+62,2584,0xff78b5b4);
            rect(c,x+45,2710,x+102,2714,0xff78b5b4);
        }
        rect(c,180,2360,3260,2390,0xffb5a58b);
        drawBeachLife(c);
        // A road continues east through a controlled forest corridor to the station.
        rect(c,2880,1260,3160,1440,0xffc5bca3);
        rect(c,2910,1290,3160,1410,0xff515b5c);
        for(int y=1300;y<1400;y+=45) rect(c,2980,y,3020,y+5,0xffe8d8a4);
                drawStationExterior(c);
        worldBorder(c,worldW,worldH);
    }

    private void drawBeachLife(Canvas c) {
        // A lived-in sandy shore: towels, umbrellas, baskets and a little beach kiosk feel.
        drawBeachTowel(c,280,2420,0xffc96f68,0xfff0d7b4);
        drawBeachTowel(c,760,2480,0xff668fa0,0xffe6d5b6);
        drawBeachTowel(c,1240,2418,0xffd7b46b,0xfff4e4c7);
        drawBeachTowel(c,1810,2480,0xff8c6e99,0xffeadcc4);
        drawBeachTowel(c,2380,2420,0xff6f9b82,0xffead8b6);
        drawBeachTowel(c,2920,2480,0xffc98270,0xfff0dfc2);
        drawBeachUmbrella(c,390,2390,0xffd96f65,0xfff3e4c7);
        drawBeachUmbrella(c,870,2450,0xff5d8799,0xfff2e3c4);
        drawBeachUmbrella(c,1350,2390,0xffd6b45e,0xfff5e9d1);
        drawBeachUmbrella(c,1920,2450,0xff8b719a,0xfff2e3c4);
        drawBeachUmbrella(c,2490,2390,0xff6d967b,0xfff3e5c8);
        drawBeachUmbrella(c,3020,2450,0xffc47a69,0xfff3e5c8);
        // Small shore details, beach bags and a wooden changing hut.
        for(int i=0;i<24;i++) {
            float x=150+(i*137)%3200, y=2400+(i*29)%105;
            c.drawCircle(x,y,2,palette(i%2==0?0xffd9c69e:0xffa99879));
        }
        rect(c,1650,2350,1760,2420,0xff9a7957);
        rect(c,1660,2360,1750,2410,0xffc5a77c);
        rect(c,1685,2380,1725,2420,0xff654b3a);
        text(c,"BEACH",1705,2375,7,0xff574638,true);
    }

    private void drawBeachTowel(Canvas c,float x,float y,int a,int b) {
        rect(c,x-48,y-15,x+48,y+15,0xff765c46);
        rect(c,x-45,y-12,x+45,y+12,a);
        for(int k=-36;k<=36;k+=18) rect(c,x+k,y-12,x+k+7,y+12,b);
        rect(c,x-45,y-12,x+45,y-10,0xfff3e7d2);
    }

    private void drawBeachUmbrella(Canvas c,float x,float y,int a,int b) {
        rect(c,x-2,y,x+2,y+42,0xff79583d);
        android.graphics.Path canopy=new android.graphics.Path();
        canopy.moveTo(x-34,y+4);canopy.quadTo(x,y-29,x+34,y+4);canopy.close();
        p.setColor(a);p.setStyle(Paint.Style.FILL);c.drawPath(canopy,p);
        rect(c,x-34,y+2,x+34,y+7,b);
        for(int k=-22;k<=22;k+=22) rect(c,x+k,y-8,x+k+9,y+3,b);
        c.drawCircle(x,y+3,4,palette(0xffe9d7b7));
    }

    private void drawHouse(Canvas c,float l,float t,float r,float b) {
        int[] walls={0xffd8b98f,0xffc5c9a8,0xffd9a994,0xffb8c9bb,0xffe0cda9,0xffc9b3a5};
        int[] roofs={0xff8a4f45,0xff66504b,0xff7c5940,0xff596c68,0xff9a5d4d,0xff665b78};
        int seed=Math.abs(((int)l*31+(int)t*17)/10);
        int wall=walls[seed%walls.length], roof=roofs[(seed/3)%roofs.length];
        float mid=(l+r)/2f, bodyTop=t+54;
        rect(c,l-12,t+38,r+12,b+7,0xff647451);
        rect(c,l-3,bodyTop+5,r+3,b+2,0xff665b4d);
        rect(c,l,bodyTop,r,b-5,wall);
        rect(c,l+8,bodyTop+8,r-8,bodyTop+17,0xfff0dfc0);
        android.graphics.Path roofShape=new android.graphics.Path();
        roofShape.moveTo(l-16,bodyTop+8);roofShape.lineTo(mid,t-5);
        roofShape.lineTo(r+16,bodyTop+8);roofShape.close();
        p.setColor(roof);p.setStyle(Paint.Style.FILL);c.drawPath(roofShape,p);
        rect(c,l-15,bodyTop+5,r+15,bodyTop+14,0xff493d38);
        rect(c,mid-10,t+20,mid+10,t+43,0xff594c43);
        rect(c,mid-7,t+23,mid+7,t+40,0xffa9c7bd);
        rect(c,mid-1,t+23,mid+1,t+40,0xffe5dfc8);
        int windows=(r-l)>275?3:2;
        for(int i=0;i<windows;i++) {
            float wx=l+((i+1f)/(windows+1f))*(r-l);
            rect(c,wx-17,bodyTop+48,wx+17,bodyTop+100,0xff574c43);
            rect(c,wx-13,bodyTop+52,wx+13,bodyTop+95,0xff9fc3c0);
            rect(c,wx-1,bodyTop+52,wx+1,bodyTop+95,0xffe5dfc8);
            rect(c,wx-14,bodyTop+72,wx+14,bodyTop+74,0xffe5dfc8);
            rect(c,wx-19,bodyTop+100,wx+19,bodyTop+105,0xffeee0c4);
        }
        rect(c,mid-21,b-91,mid+21,b-4,0xff584338);
        rect(c,mid-16,b-86,mid+16,b-8,0xff9a7253);
        rect(c,mid+8,b-49,mid+12,b-45,0xffffd78b);
        rect(c,mid-27,b-4,mid+27,b+3,0xffd0bea0);
        rect(c,mid-5,b+3,mid+5,b+27,0xffc8b997);
        if(seed%3==0) {
            rect(c,r-48,t+3,r-28,t+49,0xff765448);
            rect(c,r-52,t,r-24,t+7,0xff51443d);
        }
    }

    private void drawStreetFurniture(Canvas c) {
        int[][] lamps={{360,575},{790,575},{1200,575},{1900,575},{2600,575},
                       {360,1150},{790,1150},{1200,1150},{1900,1150},{2600,1150},
                       {360,1710},{790,1710},{1200,1710},{1900,1710},{2600,1710}};
        for(int[] lamp:lamps) drawStreetLamp(c,lamp[0],lamp[1]);
        drawBench(c,1240,760);
        drawBench(c,1980,760);
        drawBench(c,780,2420);
        for(int x=160;x<600;x+=85) {
            c.drawCircle(x,385,5,palette(0xffe8a4a0));
            c.drawCircle(x+13,388,4,palette(0xffffd477));
            c.drawCircle(x+26,384,4,palette(0xffd7a9df));
        }
    }

    private void drawStreetLamp(Canvas c,float x,float y) {
        rect(c,x-2,y-25,x+2,y,0xff4b4d45);
        rect(c,x-8,y-28,x+8,y-23,0xff343b38);
        rect(c,x-7,y-38,x+7,y-28,0xffe5c779);
        rect(c,x-10,y-40,x+10,y-37,0xff4c4a40);
        rect(c,x-3,y-3,x+3,y+2,0xff343b38);
    }

    private void drawStationExterior(Canvas c) {
        // A balanced, grander railway façade, centred on the main double entrance.
        rect(c,3088,1135,3488,1590,0xff665348);
        rect(c,3100,1148,3476,1578,0xffe1d0ae);
        // Deep, symmetrical roof with layered eaves and a central gable.
        android.graphics.Path roof=new android.graphics.Path();
        roof.moveTo(3072,1162); roof.lineTo(3288,1008); roof.lineTo(3504,1162); roof.close();
        p.setColor(0xff59443d); p.setStyle(Paint.Style.FILL); c.drawPath(roof,p);
        rect(c,3082,1150,3494,1173,0xff3d3532);
        rect(c,3094,1167,3482,1177,0xff8a6048);
        // Roof seams and the centred round clock in the gable.
        for(int x=3120;x<3470;x+=42) rect(c,x,1145,x+3,1164,0xff806052);
        c.drawCircle(3288,1100,32,palette(0xff51433b));
        c.drawCircle(3288,1100,26,palette(0xffeee3cb));
        c.drawCircle(3288,1100,2,palette(0xff57483e));
        rect(c,3286,1078,3290,1100,0xff55483e);
        rect(c,3288,1098,3307,1101,0xff55483e);
        // Tall entrance columns and matching pilasters frame the whole façade.
        rect(c,3110,1180,3127,1578,0xffb49a77);
        rect(c,3130,1180,3140,1578,0xfff0e2c6);
        rect(c,3448,1180,3465,1578,0xffb49a77);
        rect(c,3435,1180,3445,1578,0xfff0e2c6);
        rect(c,3104,1174,3146,1190,0xff695043);
        rect(c,3429,1174,3471,1190,0xff695043);
        // Station name plaque, precisely centred above the doors.
        rect(c,3185,1200,3391,1275,0xff5d4439);
        rect(c,3193,1208,3383,1267,0xffd5bd91);
        rect(c,3200,1215,3376,1260,0xfff0e2c4);
        text(c,"GREYWICK STATION",3288,1244,12,0xff554137,true);
        // Matching tall windows, each with a stone sill and divided glass panes.
        int[] windowX={3150,3358};
        for(int x:windowX) {
            rect(c,x-5,1300,x+75,1438,0xff51443d);
            rect(c,x,1305,x+70,1432,0xff83a8a2);
            rect(c,x+5,1310,x+65,1364,0xffb8cbb9);
            rect(c,x+5,1369,x+65,1427,0xff8ba9a1);
            rect(c,x+34,1305,x+38,1432,0xffe8ddc6);
            rect(c,x,1365,x+70,1369,0xffe8ddc6);
            rect(c,x-9,1438,x+79,1448,0xffb99b76);
            rect(c,x-13,1448,x+83,1454,0xff70513f);
        }
        // Central double doors, glass panels, brass handles and a broad canopy.
        rect(c,3236,1290,3340,1565,0xff4b3b34);
        rect(c,3244,1298,3285,1555,0xff789a95);
        rect(c,3291,1298,3332,1555,0xff789a95);
        rect(c,3286,1298,3290,1555,0xffe3d3b3);
        rect(c,3250,1305,3279,1430,0xffb8cec1);
        rect(c,3297,1305,3326,1430,0xffb8cec1);
        rect(c,3250,1440,3279,1548,0xff8ca9a1);
        rect(c,3297,1440,3326,1548,0xff8ca9a1);
        rect(c,3278,1478,3283,1485,0xffffd77e);
        rect(c,3293,1478,3298,1485,0xffffd77e);
        rect(c,3215,1275,3361,1290,0xff6a4c40);
        rect(c,3205,1265,3371,1278,0xffb18a5d);
        rect(c,3220,1565,3356,1577,0xffc7b28d);
        rect(c,3232,1577,3344,1588,0xff9f8c70);
        // Matching wall lamps and flower boxes complete the front.
        drawStreetLamp(c,3140,1548); drawStreetLamp(c,3436,1548);
        rect(c,3150,1458,3224,1472,0xff795941);
        rect(c,3352,1458,3426,1472,0xff795941);
        for(int x=3158;x<3220;x+=15) c.drawCircle(x,1455,5,palette(0xffd68e87));
        for(int x=3360;x<3422;x+=15) c.drawCircle(x,1455,5,palette(0xffd68e87));
        // Wide, centred stone approach and a readable platform entrance marker.
        rect(c,3078,1610,3498,1700,0xffb8a78b);
        rect(c,3090,1618,3486,1692,0xffdfd0ad);
        rect(c,3100,1658,3476,1665,0xffc3b28f);
        text(c,"PLATFORM ENTRANCE",3288,1603,7,0xff6a5949,true);
    }

    private void drawTownNpc(Canvas c,Npc n) {
        drawPerson(c,n.x,n.y,n.color,false);
        if(distance(px,py,n.x,n.y)<190) {
            rect(c,n.x-21,n.y-39,n.x+21,n.y-25,0xe9121a1b);
            text(c,"???",n.x,n.y-29,7,0xffffffff,true);
        }
        if(n.talkingBubble && distance(px,py,n.x,n.y)<150) {
            speechBubble(c,n.x+15,n.y-54,"...");
        }
    }

    private void drawStationScene(Canvas c) {
        float camX=px-180, camY=py-390;
        c.save(); c.translate(-camX,-camY);
        // Symmetrical Victorian waiting hall, with clear wall lines and balanced furniture.
        rect(c,0,0,1100,1000,0xff766252);
        rect(c,24,24,1076,548,0xffe6d9bf);
        rect(c,24,24,1076,185,0xff675247);
        rect(c,24,180,1076,198,0xff4b3b32);
        rect(c,24,198,1076,548,0xffe8ddc8);
        // Evenly spaced wall panels and matching pilasters.
        for(int x=45;x<1060;x+=85) {
            rect(c,x,205,x+3,540,0xffc6b28f);
            rect(c,x+4,205,x+7,540,0xfff4ead7);
        }
        for(int x=48;x<1060;x+=170) {
            rect(c,x,198,x+12,535,0xffd0bd9b);
            rect(c,x+3,205,x+8,530,0xffeee2ca);
        }
        // Matching tall windows on both sides of the central station plaque.
        int[] wx={70,250,780,960};
        for(int x:wx) {
            rect(c,x,45,x+112,160,0xff493d35);
            rect(c,x+7,52,x+105,153,0xff78999a);
            rect(c,x+10,58,x+102,94,0xffb9cbb9);
            rect(c,x+10,99,x+102,148,0xff8ca9a2);
            rect(c,x+54,52,x+58,153,0xffeee1c8);
            rect(c,x+7,97,x+105,101,0xffeee1c8);
            rect(c,x-4,160,x+116,168,0xff745741);
        }
        // Centered station crest, clock and departures board.
        rect(c,410,40,690,172,0xff51443a);
        rect(c,418,48,682,164,0xffe5d7b8);
        text(c,"GREYWICK",550,88,15,0xff55463a,true);
        text(c,"RAILWAY STATION",550,112,8,0xff79664f,false);
        text(c,"ESTABLISHED 1891",550,143,7,0xff79664f,false);
        c.drawCircle(550,245,34,palette(0xff51443a));
        c.drawCircle(550,245,28,palette(0xffeee4ce));
        rect(c,548,220,552,245,0xff55473b); rect(c,550,243,570,246,0xff55473b);
        rect(c,800,230,1030,390,0xff5b4b40);
        rect(c,808,238,1022,382,0xffeadfc5);
        text(c,"DEPARTURES",915,262,9,0xff55483d,true);
        text(c,"WESTRIDGE     8:10",915,295,7,0xff55483d,false);
        text(c,"NORTH LINE    8:45",915,327,7,0xff55483d,false);
        text(c,"COAST LINE    9:20",915,359,7,0xff55483d,false);
        // Ticket office occupies the centre of the back wall, aligned with the plaque.
        rect(c,390,290,710,440,0xff684a3d);
        rect(c,402,302,698,398,0xffd9c7a6);
        rect(c,420,316,680,375,0xff7d9d99);
        rect(c,430,324,670,367,0xffb9cbb9);
        rect(c,500,380,600,392,0xff76543e);
        text(c,"TICKETS",550,352,10,0xff514238,true);
        drawPerson(c,550,278,0xffc48f6f,false);
        // Waiting benches sit against the side walls, paired and evenly spaced.
        drawStationBench(c,150,520); drawStationBench(c,330,520);
        drawStationBench(c,770,520); drawStationBench(c,950,520);
        // Luggage and matching planters anchor both corners.
        rect(c,45,470,90,520,0xff76583f); rect(c,51,455,84,480,0xff66815e);
        rect(c,1010,470,1055,520,0xff76583f); rect(c,1016,455,1049,480,0xff66815e);
        rect(c,72,405,235,445,0xff6a5747); rect(c,80,413,227,437,0xffe8ddc4);
        text(c,"WAITING ROOM",153,429,7,0xff5c4d40,true);
        for(int x=265;x<850;x+=195) {
            rect(c,x,190,x+4,218,0xff51463c);
            c.drawCircle(x+2,232,13,palette(0xffffd28a));
        }
        // Platform edge and rails are clearly separated from the passenger area.
        rect(c,0,555,1100,680,0xffb5a78d);
        for(int x=0;x<1100;x+=55) rect(c,x,560,x+2,678,0xffa4977f);
        rect(c,0,555,1100,562,0xffffdc8b);
        rect(c,0,568,1100,572,0xffe6d6b7);
        rect(c,0,680,1100,1000,0xff565f5d);
        rect(c,0,714,1100,723,0xff343b3a); rect(c,0,786,1100,795,0xff343b3a);
        for(int x=0;x<1100;x+=55) { rect(c,x,702,x+12,807,0xff776a57); rect(c,x,702,x+12,708,0xffa38d6a); }
        rect(c,785,255,955,295,0xff57483e);
        text(c,"PLATFORM 2",870,281,8,0xffffe8c8,true);
        if(trainArrived) drawTrain(c,850,650); else text(c,"THE PLATFORM IS QUIET",550,530,9,0xff756b5a,false);
        drawPerson(c,345,625,0xff8f817e,false); drawPerson(c,465,625,0xff78939a,false); drawPerson(c,555,625,0xffb68d72,false);
        speechBubble(c,350,586,"Westridge?");
        drawWorldArrow(c,trainX(),trainY()); drawPlayer(c,px,py);
        worldBorder(c,1100,1000);
        c.restore();
    }

    private void drawPondScene(Canvas c) {
        float camX=px-180, camY=py-390;
        c.save();c.translate(-camX,-camY);
        rect(c,0,0,4800,3000,0xff78986f);
        // Uneven meadow patches, small flowers and soft changes in the grass.
        for(int x=25;x<2680;x+=170) for(int y=35;y<2050;y+=185) {
            rect(c,x+18,y+28,x+76,y+39,0xff82a477);
            rect(c,x+92,y+100,x+137,y+108,0xff6d9069);
            c.drawCircle(x+42,y+70,4,palette(0xffe6b49b));
            c.drawCircle(x+51,y+73,3,palette(0xfff0d17d));
            c.drawCircle(x+61,y+68,3,palette(0xffd5afd2));
        }
        // Curving gravel paths connect the station, the pond shore and the café.
        drawPondPath(c);
        // A broad, irregular shoreline instead of a rectangular pool.
        android.graphics.Path bank=new android.graphics.Path();
        bank.moveTo(1790,610);bank.cubicTo(1805,485,1945,405,2085,440);
        bank.cubicTo(2240,410,2425,505,2470,665);
        bank.cubicTo(2515,815,2445,1045,2345,1160);
        bank.cubicTo(2245,1275,2085,1290,1960,1240);
        bank.cubicTo(1830,1190,1740,1085,1750,930);
        bank.cubicTo(1735,805,1745,690,1790,610);bank.close();
        drawFilledPath(c,bank,0xffb7ad88);
        android.graphics.Path shore=new android.graphics.Path();
        shore.moveTo(1810,615);shore.cubicTo(1830,510,1950,445,2085,470);
        shore.cubicTo(2225,445,2395,525,2440,680);
        shore.cubicTo(2480,825,2415,1020,2325,1130);
        shore.cubicTo(2225,1240,2090,1250,1975,1205);
        shore.cubicTo(1850,1160,1775,1050,1785,930);
        shore.cubicTo(1770,810,1775,700,1810,615);shore.close();
        drawFilledPath(c,shore,0xffd4c49b);
        android.graphics.Path water=new android.graphics.Path();
        water.moveTo(1850,620);water.cubicTo(1880,535,1980,485,2090,500);
        water.cubicTo(2220,480,2370,560,2400,700);
        water.cubicTo(2435,835,2380,995,2300,1095);
        water.cubicTo(2210,1195,2095,1205,1995,1165);
        water.cubicTo(1885,1120,1815,1025,1825,920);
        water.cubicTo(1810,805,1815,700,1850,620);water.close();
        drawFilledPath(c,water,0xff438b91);
        // Shallow turquoise edge and broad, curved reflections.
        android.graphics.Path shallows=new android.graphics.Path();
        shallows.moveTo(1855,650);shallows.cubicTo(1910,565,2010,530,2100,535);
        shallows.cubicTo(2250,515,2355,600,2380,710);
        shallows.cubicTo(2400,830,2350,975,2285,1050);
        shallows.cubicTo(2200,1155,2105,1160,2010,1125);
        shallows.cubicTo(1910,1090,1850,1000,1855,900);
        shallows.cubicTo(1840,800,1835,720,1855,650);shallows.close();
        drawFilledPath(c,shallows,0xff4d9b9b);
        drawPondReflections(c);
        // Reed beds, stones, a small jetty and a wooden footbridge.
        for(int x=1760;x<2440;x+=48) {
            if(x%3==0) {
                rect(c,x,500,x+4,530,0xff617c4d);
                rect(c,x+8,508,x+12,536,0xff71894f);
            }
        }
        for(int i=0;i<18;i++) {
            float rx=1795+(i*37)%650, ry=520+(i*83)%700;
            if(inside(rx,ry,1760,500,2480,1250) && (i%3==0))
                c.drawCircle(rx,ry,5,palette(0xffb6a987));
        }
        rect(c,2250,1240,2405,1415,0xff72533d);
        rect(c,2257,1248,2398,1405,0xffb68d5e);
        for(int x=2265;x<2395;x+=22) rect(c,x,1255,x+5,1398,0xffd0ad7d);
        rect(c,2245,1237,2410,1247,0xff4e4036);
        rect(c,2245,1405,2410,1416,0xff4e4036);
        // Trees and cottage gardens frame the open water without blocking the paths.
        for(float[] t:pondTrees) if(!nearBuilding(t[0],t[1],pondBuildings) && !pondPath(t[0],t[1])) drawTree(c,t[0],t[1]);
        for(float[] b:pondBuildings) drawHouse(c,b[0],b[1],b[2],b[3]);
            drawCafeExterior(c);
        drawWestridgeStation(c);
        if(cityUnlocked) drawCityDistrict(c);
        for(Car car:cars) if(cityUnlocked) drawCar(c,car);
        // The stranger remains unnamed until the conversation reaches the introduction.
        if(!noCafeBranch || afterCafeCity) drawCiro(c,ciroX,ciroY);
        if((!noCafeBranch || afterCafeCity) && distance(px,py,ciroX,ciroY)<210) {
            rect(c,ciroX-23,ciroY-43,ciroX+23,ciroY-28,0xe9121a1b);
            text(c,ciroRevealed?"CIRO":"???",ciroX,ciroY-32,7,Color.WHITE,true);
        }
        if(!cityUnlocked && (cafeAccepted || noCafeBranch || !ciroMet))
            drawWorldArrow(c,pondStationExited?ciroX:390,pondStationExited?ciroY:870);
        if(cityUnlocked) drawWorldArrow(c,afterCafeCity?4250:4165,afterCafeCity?2400:1280);
        drawPlayer(c,px,py);
        drawBench(c,1450,1510);
        worldBorder(c,4800,3000);
        c.restore();
    }

    private void drawCityDistrict(Canvas c) {
        // A broad urban approach joins the quiet pond path to the dense city grid.
        rect(c,2380,1785,3050,1885,0xffc7b99b);
        rect(c,2380,1800,3050,1870,0xffe1d3b4);
        rect(c,2700,0,4800,3000,0xffaaa69a);
        // Sidewalks and four busy avenues, with narrow building blocks between them.
        rect(c,2700,560,4800,740,0xffc7c0ad);
        rect(c,2700,1260,4800,1440,0xffc7c0ad);
        rect(c,2700,1960,4800,2140,0xffc7c0ad);
        rect(c,2980,0,3120,3000,0xffc7c0ad);
        rect(c,3780,0,3920,3000,0xffc7c0ad);
        rect(c,4580,0,4720,3000,0xffc7c0ad);
        rect(c,2700,590,4800,710,0xff42494b);
        rect(c,2700,1290,4800,1410,0xff42494b);
        rect(c,2700,1990,4800,2110,0xff42494b);
        rect(c,3010,0,3090,3000,0xff42494b);
        rect(c,3810,0,3890,3000,0xff42494b);
        rect(c,4610,0,4690,3000,0xff42494b);
        for(int x=2720;x<4800;x+=130) {
            rect(c,x,648,x+55,653,0xffe9d8a8);rect(c,x,1348,x+55,1353,0xffe9d8a8);
            rect(c,x,2048,x+55,2053,0xffe9d8a8);
        }
        for(int y=30;y<3000;y+=135) {
            rect(c,3047,y,3052,y+55,0xffe9d8a8);rect(c,3847,y,3852,y+55,0xffe9d8a8);
            rect(c,4647,y,4652,y+55,0xffe9d8a8);
        }
        // Dense high-rise blocks, lit windows, rooftop details and street-level shops.
        for(float[] b:cityBuildings) {
            if(b[1]==750 && b[0]==3920) continue;
            drawHighRise(c,b[0],b[1],b[2],b[3]);
        }
        drawLibraryExterior(c);
        // Planters, bus shelters, benches, lamp posts and corner crossings.
        for(int y=520;y<2800;y+=350) {
            drawStreetLamp(c,2745,y);drawStreetLamp(c,3750,y);drawStreetLamp(c,4550,y);
            rect(c,3180,y+35,3235,y+48,0xff76583f);rect(c,3185,y+18,3230,y+36,0xff547a58);
        }
        for(int x=3200;x<4550;x+=430) {
            drawBench(c,x,760);drawBench(c,x+65,1460);drawBench(c,x,2160);
        }
        // Bus stop with shelter, timetable and a waiting passenger.
        rect(c,3300,1438,3440,1450,0xff4b4c48);rect(c,3310,1370,3430,1440,0xff607e7d);
        rect(c,3317,1378,3423,1434,0xffa8c0b8);rect(c,3310,1365,3430,1373,0xff4a4b46);
        text(c,"BUS 04",3370,1398,7,0xfff1e4c9,true);drawPerson(c,3370,1460,0xffbd8e70,false);
        // Pavement details: newspaper box, bins, bicycle racks, flower tubs and signs.
        for(int x=2860;x<4600;x+=520) {
            rect(c,x,1460,x+28,1510,0xff5b5147);rect(c,x+4,1465,x+24,1484,0xffd5bd85);
            rect(c,x+40,1468,x+62,1512,0xff3f5554);rect(c,x+42,1464,x+60,1470,0xffc6b58f);
            for(int j=0;j<3;j++) {rect(c,x+80+j*18,1505,x+84+j*18,1525,0xff50463b);rect(c,x+75+j*18,1492,x+91+j*18,1497,0xff777b75);}
        }
        // Pedestrians fill the sidewalks and plazas; their positions are authored, not scattered over roads.
        int[] people={0xffc58d72,0xff7897a9,0xffb5a16f,0xff9a82a6,0xff7e9b78,0xffd1b8a0,0xffaa7777,0xff6d7f91};
        for(int i=0;i<42;i++) {
            float x=2740+(i*173)%2050, y=160+(i*137)%2700;
            if((y>575&&y<740)||(y>1275&&y<1440)||(y>1975&&y<2140)||(x>2980&&x<3120)||(x>3780&&x<3920)||(x>4580&&x<4720)) continue;
            if(insideAny(x,y,cityBuildings,0)) continue;
            float drift=((System.currentTimeMillis()/220+i*17)%13)-6;
            drawPerson(c,x+drift,y,people[i%people.length],false);
            if(i%7==0) speechBubble(c,x+12,y-35,i%2==0?"Hi!":"...");
        }
        // A small plaza gives the dense blocks a breathing space.
        rect(c,3920,2200,4560,2680,0xff8c9c77);rect(c,3950,2230,4530,2650,0xffa9b58a);
        rect(c,4190,2250,4210,2620,0xffd4c39d);rect(c,3970,2420,4500,2440,0xffd4c39d);
        drawTree(c,4010,2310);drawTree(c,4490,2310);drawTree(c,4010,2550);drawTree(c,4490,2550);
        drawBench(c,4140,2360);drawBench(c,4340,2530);
        text(c,"WESTRIDGE SQUARE",4250,2220,16,0xfff4e5c7,true);
    }

    private void drawHighRise(Canvas c,float l,float t,float r,float b) {
        int[] facades={0xff777f83,0xff8a8176,0xff657b80,0xff927d70,0xff6d737d,0xff8c8f82};
        int seed=(int)(l/10+t/20);int wall=facades[Math.abs(seed)%facades.length];
        rect(c,l-12,t+20,r+12,b+10,0xff56544d);
        rect(c,l,t,r,b,wall);rect(c,l+8,t+8,r-8,b-8,shadeCar(wall,0.82f));
        rect(c,l+12,t+18,r-12,t+34,0xffb4a58c);
        for(float y=t+55;y<b-65;y+=48) {
            for(float x=l+18;x<r-14;x+=34) {
                int glass=((int)(x+y+seed)%5==0)?0xffffd58b:0xff9db9b6;
                rect(c,x,y,x+21,y+30,0xff39494d);rect(c,x+3,y+3,x+18,y+26,glass);
                rect(c,x+10,y+3,x+12,y+26,0xffc7c5b2);
            }
        }
        // Ground floors contain individual shop fronts with awnings and signs.
        rect(c,l+8,b-115,r-8,b-8,0xff55443c);
        int count=Math.max(1,(int)((r-l)/150));
        for(int i=0;i<count;i++) {
            float sx=l+16+i*((r-l-32f)/count);
            float sw=(r-l-44f)/count;
            rect(c,sx,b-100,sx+sw,b-18,0xff9bb8b4);
            rect(c,sx+4,b-94,sx+sw-4,b-53,0xffffd99b);
            rect(c,sx,b-112,sx+sw,b-101,(i%2==0?0xff9a5548:0xff547b79));
            rect(c,sx+3,b-48,sx+sw-3,b-20,0xff6e5948);
        }
        rect(c,l+10,t+2,r-10,t+10,0xffd0c3a5);
        if(((int)l)%2==0) {rect(c,(l+r)/2-12,t-28,(l+r)/2+12,t,0xff4e5554);rect(c,(l+r)/2-4,t-42,(l+r)/2+4,t-28,0xffd1b77c);}
    }

    private void drawLibraryExterior(Canvas c) {
        rect(c,3920,750,4560,1240,0xff665348);rect(c,3935,765,4545,1228,0xffd8c9aa);
        rect(c,3950,785,4530,820,0xff59483e);text(c,"WESTRIDGE PUBLIC LIBRARY",4240,808,15,0xffffe7bd,true);
        rect(c,3970,850,4115,1160,0xff4c443e);rect(c,3980,860,4105,1148,0xff8eaaa5);
        rect(c,4130,850,4310,1235,0xff493b34);rect(c,4140,860,4218,1225,0xff8eaaa5);rect(c,4223,860,4300,1225,0xff789994);
        rect(c,4218,860,4223,1225,0xffe1d2b4);rect(c,4180,1030,4185,1040,0xffffd47d);rect(c,4230,1030,4235,1040,0xffffd47d);
        rect(c,4330,850,4505,1160,0xff4c443e);rect(c,4340,860,4495,1148,0xffa6c0b6);
        for(int x=4350;x<4490;x+=34) rect(c,x,900,x+3,1110,0xffe6d9bf);
        rect(c,4110,1230,4330,1245,0xffb89b72);rect(c,4095,1245,4345,1260,0xffdfd0ad);
        for(int x=3970;x<4100;x+=22) c.drawCircle(x,1170,7,palette(0xffd88f91));
        text(c,"BOOKS • ARCHIVES • NEWSPAPERS",4240,1198,8,0xff5d4c40,true);
    }

    private void drawLibraryScene(Canvas c) {
        rect(c,0,0,360,800,0xff665044);rect(c,12,12,348,788,0xffd9c9a8);
        rect(c,12,12,348,112,0xff59443a);text(c,"WESTRIDGE PUBLIC LIBRARY",180,58,14,0xffffe7bd,true);
        rect(c,25,130,335,220,0xff8d9f91);rect(c,32,137,328,213,0xffc7d2bd);
        text(c,"READING ROOM",180,166,10,0xff51463b,true);text(c,"PLEASE KEEP YOUR VOICE LOW",180,190,7,0xff51463b,false);
        for(int x=25;x<340;x+=78) {
            rect(c,x,250,x+62,560,0xff654b3b);rect(c,x+5,257,x+57,550,0xff8a6549);
            for(int y=270;y<535;y+=38) {
                rect(c,x+8,y,x+54,y+4,0xffd5bd91);
                for(int j=0;j<5;j++) rect(c,x+10+j*9,y-22,x+16+j*9,y,((j+y/38)%3==0)?0xff8c9eaa:0xffb77d67);
            }
        }
        rect(c,92,580,268,625,0xff684b38);rect(c,100,572,260,590,0xffc49a6c);
        rect(c,110,545,250,575,0xffeee0c2);text(c,"ARCHIVE DESK",180,565,7,0xff55473b,true);
        drawPerson(c,180,520,0xff9b7b68,false);
        rect(c,20,640,340,780,0xf20c1518);textLeft(c,"RESEARCH NOTES",34,662,9,0xffffe5c4,true);
        String[] notes={
            "The librarian points you toward the local history shelves. Old newspapers are arranged by year, and the archive catalogue is surprisingly detailed.",
            "A newspaper from several years ago mentions a brief white glow above Mirrorwater Pond. The report calls it a reflection, but gives no explanation.",
            "The archive also contains several older accounts of unusual lights near the railway. The descriptions disagree, and none identifies a source.",
            "You copy the dates and references into your notebook. It is not an answer, but you now have concrete leads to investigate."
        };
        wrap(c,notes[Math.min(libraryStage,3)],34,690,292,13,0xfff1eadb);
        button(c,libraryStage<3?"CONTINUE":"RETURN TO CITY",215,744,330,778,true);
    }

    private void drawPondPath(Canvas c) {
        android.graphics.Path route=new android.graphics.Path();
        route.moveTo(390,870);
        route.cubicTo(610,815,675,900,790,1030);
        route.cubicTo(900,1190,1170,1260,1370,1200);
        route.cubicTo(1510,1160,1570,1020,1650,940);
        route.moveTo(1650,940);
        route.cubicTo(1620,1110,1600,1240,1650,1325);
        route.cubicTo(1780,1370,1980,1300,2180,1325);
        route.cubicTo(2250,1450,2180,1640,2180,1810);
        route.cubicTo(2240,1830,2320,1830,2400,1830);
        p.setAntiAlias(true);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(106);p.setColor(0xffb6a47e);c.drawPath(route,p);
        p.setStrokeWidth(92);p.setColor(0xffe0d0a8);c.drawPath(route,p);
        p.setStrokeWidth(2);p.setColor(0xffc7b58d);c.drawPath(route,p);
        p.setStyle(Paint.Style.FILL);p.setAntiAlias(false);
        // Fine gravel flecks along the footpath.
        for(int i=0;i<70;i++) {
            float x=430+(i*71)%1780, y=870+(i*43)%940;
            if(i%2==0) c.drawCircle(x,y,2,palette(0xffc8b994));
        }
    }

    private void drawPondReflections(Canvas c) {
        p.setAntiAlias(true);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<13;i++) {
            float y=590+i*43;
            p.setStrokeWidth(i%3==0?5:3);
            p.setColor(i%2==0?0xff78b8b0:0xff68aaa5);
            android.graphics.Path ripple=new android.graphics.Path();
            ripple.moveTo(1880+(i%4)*19,y);
            ripple.cubicTo(1950+(i%3)*15,y-7,2025+(i%4)*21,y+6,2090+(i%3)*18,y);
            c.drawPath(ripple,p);
            ripple.reset();ripple.moveTo(2180+(i%3)*15,y+22);
            ripple.cubicTo(2240+(i%4)*10,y+13,2300+(i%3)*12,y+29,2350,y+21);
            c.drawPath(ripple,p);
        }
        p.setStyle(Paint.Style.FILL);p.setAntiAlias(false);
    }

    private void drawFilledPath(Canvas c,android.graphics.Path path,int color) {
        p.setColor(color);p.setStyle(Paint.Style.FILL);p.setAntiAlias(true);c.drawPath(path,p);p.setAntiAlias(false);
    }

    private void drawWestridgeStation(Canvas c) {
        // Cutaway waiting room: tiled floor, ticket desk, windows and a clear exit in the east wall.
        rect(c,68,705,394,1035,0xff5d4c40);
        rect(c,82,720,380,1020,0xffd8c8a8);
        rect(c,82,720,380,748,0xff74513d);
        rect(c,82,995,380,1020,0xff74513d);
        rect(c,82,720,108,1020,0xff74513d);
        rect(c,356,720,380,832,0xff74513d);
        rect(c,356,920,380,1020,0xff74513d);
        text(c,"WESTRIDGE STATION",230,741,8,0xffffe6c2,true);
        for(int x=125;x<345;x+=44) for(int y=765;y<980;y+=42)
            rect(c,x,y,x+2,y+2,0xffb9aa8e);
        // Ticket window and timetable.
        rect(c,120,775,220,852,0xff51443b);
        rect(c,127,782,213,838,0xff8aa9a2);
        rect(c,134,790,207,832,0xffc1d0bd);
        text(c,"TICKETS",170,808,7,0xff4f4438,true);
        rect(c,245,775,340,865,0xff695444);
        rect(c,253,783,332,855,0xffe9ddc4);
        text(c,"DEPARTURES",292,803,6,0xff51463b,true);
        text(c,"NORTH  8:45",292,824,6,0xff51463b,false);
        text(c,"COAST  9:20",292,842,6,0xff51463b,false);
        // Waiting seats and potted plants.
        drawBench(c,205,930);
        drawBench(c,300,930);
        rect(c,112,900,135,935,0xff75563f);
        rect(c,105,884,142,912,0xff63805d);
        rect(c,330,900,350,935,0xff75563f);
        rect(c,324,884,356,912,0xff63805d);
        // Exit opening in the east wall.
        rect(c,356,832,380,920,0xff584638);
        rect(c,365,842,380,910,0xffe2c98f);
        rect(c,360,832,390,838,0xff9b7958);
        rect(c,360,914,390,920,0xff9b7958);
    }

    private void drawCafeExterior(Canvas c) {
        drawHouse(c,2250,1460,2550,1790);
        // A more elegant café façade, with a sign, striped awning and large display windows.
        rect(c,2280,1515,2520,1570,0xff4c3b38);
        rect(c,2288,1522,2512,1563,0xffd6b77c);
        rect(c,2295,1528,2505,1557,0xff63483c);
        text(c,"THE BLUE LANTERN",2400,1548,9,0xffffe8bb,true);
        // Canvas awning with alternating panels.
        rect(c,2275,1580,2525,1600,0xff6e4a43);
        for(int x=2280;x<2520;x+=30) {
            rect(c,x,1582,x+15,1599,0xffe9d5b1);
            rect(c,x+15,1582,x+30,1599,0xff8b5148);
        }
        // Display windows with warm interior glow and framing.
        rect(c,2280,1605,2370,1710,0xff51443c);
        rect(c,2290,1614,2360,1700,0xff9bb9ae);
        rect(c,2295,1620,2355,1655,0xffffdca0);
        rect(c,2290,1660,2360,1700,0xffb8cdbb);
        rect(c,2430,1605,2520,1710,0xff51443c);
        rect(c,2440,1614,2510,1700,0xff9bb9ae);
        rect(c,2445,1620,2505,1655,0xffffdca0);
        rect(c,2440,1660,2510,1700,0xffb8cdbb);
        // Double entrance, brass handles and stone steps.
        rect(c,2375,1605,2425,1765,0xff4b3932);
        rect(c,2381,1612,2398,1755,0xff8eaaa0);
        rect(c,2402,1612,2419,1755,0xff8eaaa0);
        rect(c,2398,1612,2402,1755,0xffd7c49b);
        rect(c,2393,1680,2397,1686,0xffffd47d);
        rect(c,2404,1680,2408,1686,0xffffd47d);
        rect(c,2355,1760,2445,1772,0xffbca27b);
        rect(c,2345,1772,2455,1784,0xffd5c5a5);
        // Flower boxes and a small outdoor seating terrace.
        rect(c,2275,1708,2370,1722,0xff74513b);
        rect(c,2430,1708,2525,1722,0xff74513b);
        for(int x=2285;x<2365;x+=18) c.drawCircle(x,1706,6,palette(0xffd88f91));
        for(int x=2440;x<2520;x+=18) c.drawCircle(x,1706,6,palette(0xffe4c477));
        drawCafePatioSet(c,2300,1840);
        drawCafePatioSet(c,2500,1840);
        rect(c,2250,1870,2550,1880,0xffc5b28e);
    }

    private void drawCafePatioSet(Canvas c,float x,float y) {
        rect(c,x-38,y-15,x+38,y-7,0xff684c3b);
        rect(c,x-34,y-7,x+34,y-3,0xffc69b6b);
        rect(c,x-31,y-3,x-26,y+25,0xff574337);
        rect(c,x+26,y-3,x+31,y+25,0xff574337);
        rect(c,x-52,y-5,x-42,y+17,0xff6e5847);
        rect(c,x+42,y-5,x+52,y+17,0xff6e5847);
        rect(c,x-55,y-10,x-39,y-4,0xffa77e58);
        rect(c,x+39,y-10,x+55,y-4,0xffa77e58);
    }

    private void finishCafeVisit() {
        cityUnlocked=true;afterCafeCity=true;ciroWalking=false;ciroFollowing=true;
        location=2;worldW=4800;worldH=3000;px=2650;py=1830;
        ciroX=2585;ciroY=1795;cars.clear();cafeStage=4;
        notice("AFTER THE CAFÉ, CIRO SUGGESTS A WALK THROUGH WESTRIDGE.");
        saveProgress();invalidate();
    }

    private void drawCafeScene(Canvas c) {
        // Warm, detailed interior with timber floor, wall panelling and soft evening light.
        rect(c,0,0,360,800,0xffd6c09c);
        rect(c,0,0,360,92,0xff594139);
        rect(c,0,92,360,285,0xffd8c3a0);
        rect(c,0,280,360,800,0xff876b51);
        rect(c,0,275,360,289,0xff60473a);
        for(int y=300;y<800;y+=52) {
            rect(c,0,y,360,y+2,0xff725840);
            for(int x=15+(y%3)*9;x<360;x+=78) rect(c,x,y+3,x+2,y+48,0xff9b7a59);
        }
        // Ceiling beams, framed wall art and the café name plaque.
        for(int x=0;x<360;x+=90) rect(c,x,0,x+7,92,0xff49352f);
        rect(c,85,18,275,75,0xff3f302b);
        rect(c,91,24,269,69,0xffd4b77f);
        text(c,"THE BLUE LANTERN",180,52,13,0xff564035,true);
        rect(c,18,112,85,192,0xff765342);
        rect(c,24,118,79,186,0xffe9d8b7);
        rect(c,30,125,73,179,0xff9caa85);
        rect(c,275,112,342,192,0xff765342);
        rect(c,281,118,336,186,0xffe9d8b7);
        rect(c,287,125,330,179,0xff9caa85);
        // Large front windows, curtains, mullions and window ledges.
        rect(c,15,205,112,292,0xff55443a);
        rect(c,21,211,106,282,0xff789b9a);
        rect(c,26,216,101,250,0xffb9cbb8);
        rect(c,21,252,106,282,0xff9ab3a4);
        rect(c,60,211,64,282,0xffeee0c7);
        rect(c,15,292,112,298,0xff5e4438);
        rect(c,248,205,345,292,0xff55443a);
        rect(c,254,211,339,282,0xff789b9a);
        rect(c,259,216,334,250,0xffb9cbb8);
        rect(c,254,252,339,282,0xff9ab3a4);
        rect(c,296,211,300,282,0xffeee0c7);
        rect(c,248,292,345,298,0xff5e4438);
        rect(c,0,195,14,300,0xffb38c68);
        rect(c,346,195,360,300,0xffb38c68);
        // Back counter, espresso machine, cups and pastry display.
        rect(c,112,132,248,258,0xff654536);
        rect(c,120,140,240,225,0xff9a7350);
        rect(c,128,150,232,185,0xff5b5147);
        rect(c,134,156,226,180,0xffc4b99e);
        rect(c,128,190,232,216,0xffe8d8b6);
        rect(c,119,226,241,240,0xffd3b17e);
        rect(c,126,240,234,254,0xff4e3931);
        // Shelves and coffee jars.
        rect(c,125,102,235,109,0xff674a39);
        for(int x=132;x<230;x+=23) {
            rect(c,x,83,x+13,103,0xffd7c49f);
            rect(c,x+2,87,x+11,98,0xff927455);
        }
        // Hanging brass lamps.
        for(int x=90;x<=270;x+=90) {
            rect(c,x,92,x+3,122,0xff59453a);
            rect(c,x-10,120,x+13,126,0xff6b4c37);
            c.drawCircle(x+1,137,13,palette(0xffffd18b));
            c.drawCircle(x+1,137,7,palette(0xffffe6b0));
        }
        // Plants soften the corners.
        rect(c,8,430,38,472,0xff70513d);rect(c,3,408,43,445,0xff63805a);
        rect(c,322,430,352,472,0xff70513d);rect(c,317,408,357,445,0xff63805a);
        // Two occupied tables with chairs, seated customers and speech bubbles.
        drawCafeDiningSet(c,82,380,0xffc68f77,0xff7998ad);
        drawCafeDiningSet(c,278,380,0xff8ca47b,0xffc1a16d);
        speechBubble(c,80,305,"Did you hear?");
        speechBubble(c,280,305,"No way...");
        // A little menu board near the service counter.
        rect(c,18,320,58,385,0xff4c3b32);
        rect(c,22,324,54,380,0xffe4d4b3);
        text(c,"MENU",38,340,6,0xff514238,true);
        text(c,"TEA",38,354,5,0xff514238,false);
        text(c,"CAKE",38,365,5,0xff514238,false);
        // The player and the man they met are seated at their own table from the start.
        drawCafeSeat(c,145,470);drawCafeSeat(c,220,470);
        drawCafeSeatedFigure(c,145,449,0xff344a55,0xff5a4438,0xffd2a27e,false);
        drawCafeSeatedFigure(c,220,449,0xff24252a,0xff17181d,0xffbd8f70,true);
        drawCafeTable(c,182,477,152,0xff815b40);
        // Drinks and a small vase on the tabletop.
        rect(c,142,464,151,473,0xffeee2c9);
        rect(c,215,463,224,473,0xffe6e1d2);
        rect(c,180,461,184,472,0xff63835d);
        c.drawCircle(182,458,5,palette(0xffd88d9a));
        // Barista behind the counter.
        drawPerson(c,180,210,0xffd6a06d,false);
        if(cafeStage<2) {
            rect(c,12,575,348,780,0xf20c1516);
            textLeft(c,"CIRO",28,600,9,0xffffe4c4,true);
            if(cafeStage==0) {
                wrap(c,"This place is usually quiet around this time. I think I'll have an espresso macchiato.",28,625,300,14,Color.WHITE);
                button(c,"NEXT",245,735,333,770,true);
            } else {
                wrap(c,"“What about you? Get whatever you like, my treat,” he says, gesturing toward the menu.",28,625,300,14,Color.WHITE);
                button(c,"LATTE",22,700,122,738,false);
                button(c,"TEA",130,700,230,738,false);
                button(c,"HOT CHOCOLATE",238,700,338,738,false);
            }
        } else if(cafeStage==2) {
            rect(c,12,565,348,780,0xf20c1516);
            textLeft(c,"CIRO",28,590,9,0xffffe4c4,true);
            wrap(c,"“So, what brought you all the way to Greywick?” he asks, lifting his espresso macchiato. “Was it really only the rumour?”",28,615,300,14,Color.WHITE);
            button(c,"TELL HIM ABOUT THE RUMOUR",25,720,335,760,true);
        } else {
            rect(c,12,565,348,780,0xf20c1516);
            textLeft(c,"CIRO",28,590,9,0xffffe4c4,true);
            wrap(c,"You talk about music, old stories, and the little differences between Greywick and Westridge. When the café grows quieter, Ciro suggests taking a walk through the busy city before the evening gets any later.",28,615,300,14,Color.WHITE);
            button(c,"CONTINUE",245,735,333,770,true);
        }
    }

    private void drawCafeDiningSet(Canvas c,float cx,float y,int firstColor,int secondColor) {
        drawCafeSeat(c,cx-24,y-12);drawCafeSeat(c,cx+24,y-12);
        drawCafeSeatedFigure(c,cx-24,y-30,firstColor,0xff46362f,0xffc99c7e,false);
        drawCafeSeatedFigure(c,cx+24,y-30,secondColor,0xff28262a,0xffbd8f70,true);
        drawCafeTable(c,cx,y,92,0xff79563e);
        rect(c,cx-8,y-10,cx-3,y-3,0xffeee2c9);
        rect(c,cx+9,y-10,cx+14,y-3,0xffe9e1d2);
    }

    private void drawCafeSeat(Canvas c,float x,float y) {
        rect(c,x-11,y-15,x+11,y+10,0xff594338);
        rect(c,x-8,y-12,x+8,y+7,0xffa87955);
        rect(c,x-12,y+7,x+12,y+12,0xff4c3931);
        rect(c,x-9,y+12,x-6,y+24,0xff4b3931);
        rect(c,x+6,y+12,x+9,y+24,0xff4b3931);
    }

    private void drawCafeSeatedFigure(Canvas c,float x,float y,int shirt,int hair,int skin,boolean moustache) {
        rect(c,x-8,y+1,x+8,y+25,shirt);
        rect(c,x-12,y+8,x-8,y+20,shirt);
        rect(c,x+8,y+8,x+12,y+20,shirt);
        rect(c,x-6,y+20,x-2,y+35,0xff303238);
        rect(c,x+2,y+20,x+6,y+35,0xff303238);
        rect(c,x-6,y-15,x+6,y-2,skin);
        rect(c,x-8,y-18,x+8,y-10,hair);
        rect(c,x-8,y-13,x-6,y+4,hair);
        rect(c,x+6,y-13,x+8,y+4,hair);
        rect(c,x-3,y-8,x-1,y-7,0xff29231f);
        rect(c,x+2,y-8,x+4,y-7,0xff29231f);
        if(moustache) rect(c,x-3,y-3,x+4,y-1,0xff171313);
        rect(c,x-10,y+6,x-5,y+10,skin);
        rect(c,x+5,y+6,x+10,y+10,skin);
    }

    private void drawCafeTable(Canvas c,float x,float y,float width,int wood) {
        rect(c,x-width/2,y-4,x+width/2,y+5,0xff4c382e);
        rect(c,x-width/2+3,y-7,x+width/2-3,y+1,wood);
        rect(c,x-width/2+7,y-5,x+width/2-7,y-3,0xffc29a6d);
        rect(c,x-width/2+9,y+5,x-width/2+14,y+35,0xff513d32);
        rect(c,x+width/2-14,y+5,x+width/2-9,y+35,0xff513d32);
    }

    private void drawWorldHud(Canvas c) {
        rect(c,8,10,352,58,0xd91a2424);
        String place = location==0 ? "GREYWICK  /  TOWN" : location==1 ? "GREYWICK  /  STATION" : cityUnlocked ? "WESTRIDGE  /  CITY" : "WESTRIDGE  /  MIRRORWATER";
        textLeft(c,place,18,29,8,0xffffedcf,true);
        textLeft(c,location==0 ? "ASK THE RESIDENTS" : location==1 ? "FIND THE PLATFORM" : cityUnlocked ? "EXPLORE THE CITY" : "FOLLOW THE STORY",18,46,7,0xffc6d7c9,false);
        // Yellow map toggle: > opens, < closes.
        rect(c,8,68,47,108,0xffe6c45f);
        text(c,mapOpen ? "<" : ">",27,96,23,0xff283431,true);
        if(location==0) {
            textRight(c,"RUMOURS "+interviews+"/12",350,94,8,0xffffedcf,true);
        } else if(location==1) {
            textRight(c,trainArrived?"TRAIN ARRIVED":"WAITING FOR TRAIN",350,94,7,0xffffedcf,true);
        } else if(location==2) {
            textRight(c,cityUnlocked?(afterCafeCity?"WESTRIDGE CITY":"CITY LIBRARY"):(pondStationExited?"MIRRORWATER POND":"EXIT THE STATION"),350,94,7,0xffffedcf,true);
        }
        if(location!=3 && location!=4) {
            drawJoystick(c);
            if(location==0) button(c,nearStationDoor()?"ENTER":"TALK",242,663,350,724,false);
            else if(location==1) button(c,trainArrived && distance(px,py,trainX(),trainY())<240?"BOARD":"LOOK",242,663,350,724,false);
            else button(c,cityUnlocked?(distance(px,py,4165,1280)<145?"ENTER":"LOOK"):(!pondStationExited && nearPondExit()?"EXIT":nearCiro()?"TALK":"LOOK"),242,663,350,724,false);
            text(c,"MOVE",80,638,7,0xffe0e0d0,false);
            // The world arrow is the only direction indicator.
        }
        if(location==0 && interviews<12) {
            text(c,"SPEAK TO TWELVE RESIDENTS",180,626,7,0xfff5e5c4,false);
        }
    }

    private void drawFullMap(Canvas c) {
        rect(c,0,0,360,800,0xf20b1418);
        rect(c,15,90,345,760,0xffe2d4b6);
        text(c,"MAP",180,72,14,0xffffedcf,true);
        if(location==0) {
            rect(c,28,125,332,720,0xff8baa77);
            rect(c,28,620,332,720,0xffd5c49e); rect(c,28,670,332,720,0xff4b9298);
            for(int y=185;y<620;y+=120) rect(c,28,y,332,y+12,0xff606a69);
            for(int x=90;x<332;x+=80) rect(c,x,125,x+12,620,0xff606a69);
            for(float[] b:buildings) {
                float x=28+b[0]/3500f*304, y=125+b[1]/2900f*595;
                float r=28+b[2]/3500f*304, bot=125+b[3]/2900f*595;
                rect(c,x,y,r,bot,0xffc18c70);
            }
            // Beach umbrellas and towels are visible in the map's southern strip.
            for(int x=60;x<320;x+=43) { rect(c,x,637,x+19,644,0xffd6b875); c.drawCircle(x+9,655,5,palette(0xffd36f66)); }
            rect(c,302,360,327,485,0xff8e684c); text(c,"STATION",300,350,6,0xff493d34,true);
            text(c,"BEACH",180,680,7,0xfff5e8c8,true);
            float mx=28+px/4800f*304, my=125+py/3000f*595;
            c.drawCircle(mx,my,6,palette(0xffd83d3d)); text(c,"YOU",mx,my-10,6,0xff3b3030,true);
        } else if(location==1) {
            rect(c,28,125,332,720,0xffbca98b); rect(c,28,500,332,560,0xff444d4d); rect(c,28,560,332,590,0xff353d3d);
            rect(c,55,175,305,470,0xffe5d7bb);
            for(int x=80;x<305;x+=70) { rect(c,x,205,x+30,285,0xff78999a); rect(c,x+32,205,x+34,285,0xff55483d); }
            for(int x=70;x<300;x+=58) { rect(c,x,385,x+36,396,0xff9b704d); rect(c,x+3,375,x+33,384,0xffc18d5c); }
            c.drawCircle(175,565,6,palette(0xffd83d3d)); text(c,"YOU",185,562,6,0xff3b3030,true);
            text(c,trainArrived?"TRAIN":"PLATFORM",260,535,7,0xfff4e4c3,true);
        } else {
            // Same coordinate system and landmarks as the actual Westridge world.
            c.save(); c.translate(28,125); c.scale(304f/4800f,595f/3000f);
            rect(c,0,0,4800,3000,0xff91ad7d);
            for(int y=80;y<2050;y+=210) for(int x=80;x<2650;x+=230) {
                if(!inside(x,y,1760,480,2480,1250)) c.drawCircle(x,y,8,palette(0xff6c9764));
            }
            drawPondPath(c);
            android.graphics.Path miniWater=new android.graphics.Path();
            miniWater.moveTo(1850,620); miniWater.cubicTo(1880,535,1980,485,2090,500);
            miniWater.cubicTo(2220,480,2370,560,2400,700); miniWater.cubicTo(2435,835,2380,995,2300,1095);
            miniWater.cubicTo(2210,1195,2095,1205,1995,1165); miniWater.cubicTo(1885,1120,1815,1025,1825,920);
            miniWater.cubicTo(1810,805,1815,700,1850,620); miniWater.close();
            drawFilledPath(c,miniWater,0xff438b91);
            for(float[] t:pondTrees) drawTree(c,t[0],t[1]);
            for(float[] b:pondBuildings) drawHouse(c,b[0],b[1],b[2],b[3]);
            if(cityUnlocked) drawCityDistrict(c);
            rect(c,68,705,394,1035,0xff705b48); rect(c,82,720,380,1020,0xffd8c8a8);
            rect(c,2250,1515,2550,1784,0xff71533f); rect(c,2280,1515,2520,1765,0xffd5b98d);
            rect(c,2275,1580,2525,1600,0xff8b5148);
            rect(c,1770,480,2470,1260,0x224b7770);
            if(cityUnlocked) drawCityDistrict(c);
            c.drawCircle(px,py,26,palette(0xffd83d3d));
            if(!noCafeBranch || afterCafeCity) {if(ciroRevealed) text(c,"CIRO",ciroX,ciroY-34,34,0xff292f30,true); else c.drawCircle(ciroX,ciroY,24,palette(0xff272d30));}
            text(c,"MIRRORWATER",2100,465,42,0xfff4e4c3,true);
            c.restore();
        }
        rect(c,8,68,47,108,0xffe6c45f); text(c,"<",27,96,23,0xff283431,true);
        text(c,"TAP < TO CLOSE",180,744,7,0xff4a5046,false);
    }

    private void drawDialog(Canvas c) {
        rect(c,10,500,350,786,0xf20c1518);
        rect(c,10,500,350,504,0xffe4c56f);
        textLeft(c,dialogName,27,528,10,0xffffe5c4,true);
        if(location==0 && talkingTo!=null) {
            wrap(c,talkingTo.line,27,557,306,15,0xfff3f0e5);
            wrap(c,"The resident glances toward the old railway, then looks away.",27,640,306,14,0xffc2d0c8);
            button(c,"THANKS",245,735,333,770,true);
        } else if(location==2 && talkingTo==null) {
            if(dialogIndex<activeLines.length) wrap(c,activeLines[dialogIndex],27,558,306,16,0xfff3f0e5);
            if(dialogIndex<activeLines.length-1) button(c,"CONTINUE",235,735,333,770,true);
            else if(!ciroRevealed) button(c,"CONTINUE",235,735,333,770,true);
            else button(c,"CONTINUE",235,735,333,770,true);
        }
        if(location==2 && dialogIndex>=activeLines.length && ciroRevealed && !showNotice) {
            // café choice is rendered by the dedicated choice panel below.
        }
    }

    private void drawWorldArrow(Canvas c,float targetX,float targetY) {
        float sx=targetX, sy=targetY;
        float dx=sx-px, dy=sy-py;
        float angle=(float)Math.atan2(dy,dx);
        float ax=px+(float)Math.cos(angle)*58, ay=py+(float)Math.sin(angle)*58;
        p.setColor(0xffffffff); p.setStyle(Paint.Style.FILL);
        float[] xs={ax+(float)Math.cos(angle)*14,ax+(float)Math.cos(angle+2.55f)*12,ax+(float)Math.cos(angle-2.55f)*12};
        float[] ys={ay+(float)Math.sin(angle)*14,ay+(float)Math.sin(angle+2.55f)*12,ay+(float)Math.sin(angle-2.55f)*12};
        android.graphics.Path path=new android.graphics.Path();
        path.moveTo(xs[0],ys[0]);path.lineTo(xs[1],ys[1]);path.lineTo(xs[2],ys[2]);path.close();
        c.drawPath(path,p);
    }

    private void drawTrain(Canvas c,float x,float y) {
        // A long passenger train in side view, with a locomotive cab, carriage doors and undercarriage.
        rect(c,x-238,y-77,x+222,y+58,0xff263c48);
        rect(c,x-228,y-85,x+210,y-75,0xff182b35);
        rect(c,x-230,y-69,x+210,y-61,0xff718c8a);
        rect(c,x-230,y+34,x+220,y+48,0xffb89b69);
        rect(c,x-232,y+48,x+218,y+60,0xff1d292e);
        // Coach windows with individual frames and reflections.
        for(int wx=(int)x-205;wx<x+120;wx+=58) {
            rect(c,wx,y-54,wx+43,y-8,0xff172c34);
            rect(c,wx+4,y-50,wx+39,y-12,0xffa8c6bf);
            rect(c,wx+7,y-47,wx+17,y-15,0xffd8e2d0);
            rect(c,wx+21,y-50,wx+23,y-12,0xff637c7c);
            rect(c,wx+4,y-10,wx+39,y-7,0xffd9c8a5);
        }
        // Passenger door with a lit vestibule and steps.
        rect(c,x+100,y-60,x+157,y+35,0xff172c34);
        rect(c,x+106,y-54,x+151,y+28,0xff9cb7ae);
        rect(c,x+126,y-54,x+130,y+28,0xff4e686b);
        rect(c,x+108,y-5,x+149,y+27,0xffe0c58c);
        rect(c,x+104,y+35,x+154,y+44,0xffb9a17c);
        rect(c,x+112,y+44,x+148,y+50,0xff5b4d40);
        // Driver cab and sloped front.
        android.graphics.Path nose=new android.graphics.Path();
        nose.moveTo(x+160,y-69);nose.lineTo(x+218,y-50);nose.lineTo(x+230,y+26);
        nose.lineTo(x+212,y+44);nose.lineTo(x+160,y+44);nose.close();
        p.setColor(0xff344f5b);p.setStyle(Paint.Style.FILL);c.drawPath(nose,p);
        rect(c,x+170,y-55,x+211,y-14,0xff1c3038);
        rect(c,x+176,y-50,x+205,y-20,0xffb8d0c8);
        rect(c,x+181,y-48,x+186,y-22,0xffe0e5d8);
        rect(c,x+217,y+8,x+230,y+22,0xffffe5a0);
        rect(c,x+219,y+27,x+231,y+34,0xff9b4e43);
        text(c,"WESTRIDGE",x-40,y+22,7,0xffe8dfc9,true);
        // Bogies, wheels, axles and dark coupler.
        rect(c,x-205,y+55,x+210,y+70,0xff182329);
        for(int wx=(int)x-185;wx<x+190;wx+=75) {
            c.drawCircle(wx,y+66,13,palette(0xff20272a));
            c.drawCircle(wx,y+66,6,palette(0xff89908a));
            c.drawCircle(wx,y+66,2,palette(0xffc2b89e));
        }
        rect(c,x-247,y+13,x-232,y+25,0xff202a2d);
        rect(c,x+228,y+43,x+252,y+50,0xff202a2d);
        text(c,"BOARD",x+5,y-99,9,0xfffff0d0,true);
    }

    private void drawPerson(Canvas c,float x,float y,int color,boolean facingLeft) {
        rect(c,x-8,y-7,x+8,y+9,color);
        rect(c,x-5,y-15,x+5,y-7,0xffd7b29b);
        rect(c,x-7,y+9,x-2,y+15,0xff39312d);
        rect(c,x+2,y+9,x+7,y+15,0xff39312d);
        rect(c,x-7,y-17,x+6,y-13,0xff443a35);
    }

    private void drawPlayer(Canvas c,float x,float y) {
        // An ordinary, unnamed visitor is the playable character, not .
        rect(c,x-9,y-12,x+9,y+10,0xff344a55);
        rect(c,x-6,y-18,x+6,y-7,0xffd2a27e);
        rect(c,x-8,y-22,x+8,y-14,0xff5a4438);
        rect(c,x-10,y-17,x-6,y+8,0xff4a382f);
        rect(c,x+6,y-17,x+10,y+8,0xff4a382f);
        rect(c,x-4,y-11,x-2,y-10,0xff29231f);
        rect(c,x+2,y-11,x+4,y-10,0xff29231f);
        rect(c,x-7,y+10,x-2,y+16,0xff292c30);
        rect(c,x+2,y+10,x+7,y+16,0xff292c30);
        rect(c,x-13,y-8,x-9,y+5,0xffd2a27e);
        rect(c,x+9,y-8,x+13,y+5,0xffd2a27e);
    }

    private void drawCiro(Canvas c,float x,float y) {
        // Ciro: black shoulder-length hair, warm skin, moustache, dark elegant clothing.
        rect(c,x-9,y-11,x+9,y+11,0xff25252a);
        rect(c,x-6,y-18,x+6,y-7,0xffbd8f70);
        rect(c,x-9,y-22,x+9,y-13,0xff16171b);
        rect(c,x-10,y-17,x-6,y+7,0xff17181d);
        rect(c,x+6,y-17,x+10,y+7,0xff17181d);
        rect(c,x-4,y-11,x-1,y-10,0xff46312a);
        rect(c,x+2,y-11,x+5,y-10,0xff46312a);
        rect(c,x-3,y-7,x+4,y-5,0xff171313);
        rect(c,x-7,y+10,x-2,y+16,0xff17181d);
        rect(c,x+2,y+10,x+7,y+16,0xff17181d);
    }

    private void drawCafeCustomer(Canvas c,float x,float y,int color) {
        drawPerson(c,x,y,color,false);
        rect(c,x-20,y+14,x+20,y+18,0xff684a37);
        rect(c,x-18,y+18,x-14,y+35,0xff684a37);
        rect(c,x+14,y+18,x+18,y+35,0xff684a37);
    }

    private void speechBubble(Canvas c,float x,float y,String s) {
        rect(c,x-33,y-16,x+33,y+4,0xfff5f0df);
        rect(c,x-5,y+4,x+2,y+10,0xfff5f0df);
        text(c,s,x,y-3,5,0xff454039,false);
    }

    private void drawBench(Canvas c,float x,float y) {
        rect(c,x-30,y-4,x+30,y+4,0xff9c6f4a);
        rect(c,x-28,y-12,x+28,y-5,0xffbc8b5c);
        rect(c,x-24,y+4,x-20,y+15,0xff554b3d);
        rect(c,x+20,y+4,x+24,y+15,0xff554b3d);
    }

    private void drawStationBench(Canvas c,float x,float y) {
        // The backrest faces the wall, with a solid seat and two sturdy supports.
        rect(c,x-34,y+5,x+34,y+18,0xff493b32);
        rect(c,x-31,y+7,x+31,y+15,0xff986b48);
        rect(c,x-33,y-5,x+33,y+5,0xff5b4435);
        rect(c,x-30,y-4,x+30,y+2,0xffc08d5c);
        rect(c,x-27,y+2,x-23,y+24,0xff514237);
        rect(c,x+23,y+2,x+27,y+24,0xff514237);
        rect(c,x-36,y+17,x+36,y+20,0xffd0b38a);
    }

    private void drawTree(Canvas c,float x,float y) {
        rect(c,x-5,y+10,x+5,y+30,0xff76523c);
        rect(c,x-20,y-12,x+20,y+18,0xff326d4a);
        rect(c,x-16,y-25,x+16,y+10,0xff438456);
        rect(c,x-9,y-32,x+9,y-14,0xff69a05e);
        rect(c,x-9,y-7,x-3,y-1,0xff8eb76a);
    }

    private void drawCar(Canvas c,Car car) {
        c.save();
        c.translate(car.x,car.y);
        c.rotate(car.direction*90f);
        float half=car.style==3?36:car.style==2?33:car.style==1?29:31;
        float width=car.style==3?17:15;
        // Dark silhouette, bumpers and four visible tyres.
        rect(c,-half-3,-width/2-3,half+3,width/2+3,0xff22282a);
        rect(c,-half+4,-width/2-5,-half+13,width/2+5,0xff202528);
        rect(c,half-13,-width/2-5,half-4,width/2+5,0xff202528);
        rect(c,-half,-width/2,half,width/2,car.color);
        // Bonnet and boot have separate shades to give each car a clear front.
        rect(c,half-17,-width/2+2,half-3,width/2-2,shadeCar(car.color,1.12f));
        rect(c,-half+3,-width/2+2,-half+15,width/2-2,shadeCar(car.color,0.78f));
        // Panoramic roof glass, windscreen, rear glass and central roof seam.
        rect(c,-half+14,-width/2+3,half-15,width/2-3,0xff263a43);
        rect(c,half-24,-width/2+4,half-9,width/2-4,0xffa9c7c7);
        rect(c,-half+9,-width/2+4,-half+20,width/2-4,0xff8faeb1);
        rect(c,-3,-width/2+3,1,width/2-3,0xff52676b);
        rect(c,half-22,-width/2+5,half-18,width/2-5,0xffd9e3d6);
        // Side windows, mirrors and chrome trim.
        rect(c,-half+11,-width/2-2,half-10,-width/2+2,0xffd6d5c4);
        rect(c,-half+11,width/2-2,half-10,width/2+2,0xffd6d5c4);
        rect(c,half-13,-width/2-7,half-7,-width/2-3,0xff343d3d);
        rect(c,half-13,width/2+3,half-7,width/2+7,0xff343d3d);
        // Headlamps at the front and red tail lamps at the back.
        rect(c,half-5,-width/2+2,half-1,-width/2+7,0xffffedb4);
        rect(c,half-5,width/2-7,half-1,width/2-2,0xffffedb4);
        rect(c,-half+1,-width/2+2,-half+5,-width/2+7,0xffd85b50);
        rect(c,-half+1,width/2-7,-half+5,width/2-2,0xffd85b50);
        // A small roof highlight and bonnet accent.
        rect(c,-half+18,-1,half-19,1,0x557fffff);
        rect(c,half-12,-2,half-7,2,0xffd8d6c9);
        c.restore();
    }

    private int shadeCar(int color,float factor) {
        int r=Math.min(255,Math.max(0,(int)(((color>>16)&255)*factor)));
        int g=Math.min(255,Math.max(0,(int)(((color>>8)&255)*factor)));
        int b=Math.min(255,Math.max(0,(int)((color&255)*factor)));
        return 0xff000000|(r<<16)|(g<<8)|b;
    }

    private void drawJoystick(Canvas c) {
        p.setColor(0x66505e5c);p.setStyle(Paint.Style.FILL);c.drawCircle(80,700,48,p);
        p.setColor(0xffd4dfd1);c.drawCircle(80+moveX*22,700+moveY*22,17,p);
        p.setColor(0xfff3e7c7);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(80,700,48,p);p.setStyle(Paint.Style.FILL);
    }

    private void updateWorld() {
        long now=System.currentTimeMillis();
        // Change scenes directly; a full-screen fade could remain black if Android pauses the view.
        if(transitionTo>=0) {
            int target=transitionTo;
            transitionTo=-1;
            fadeAlpha=0;
            switchLocation(target);
        }
        if(showNotice && now>noticeUntil) showNotice=false;
        if(screen==2 && now-lastSaveAt>1000) saveProgress();
        if(screen!=2 || mapOpen) return;

        if(location==0 || (location==2 && cityUnlocked)) {
            if(now>=nextCarAt) spawnCar();
            updateCars();
            if(location==0) for(Npc n:crowd) n.update();
        } else if(location==1 && !trainArrived && now-stationEnteredAt>28000) {
            trainArrived=true;
            notice("A TRAIN HAS ARRIVED. THE DESTINATION BOARD SAYS WESTRIDGE.");
        }
        if(location==2 && afterCafeCity && ciroFollowing) moveCiroBesidePlayer();
        if(location==2 && cafeAccepted && ciroWalking) {
            moveCiro();
            if(distance(px,py,ciroX,ciroY)>480) {
                // Compass keeps pointing to Ciro even when he is off screen.
            }
            if(ciroPath>=ciroRoute.length && distance(px,py,ciroX,ciroY)<145) beginTransition(3);
        }
        if(showDialog || endingShown || fadeAlpha>0 || location==3 || location==4) return;
        float len=(float)Math.sqrt(moveX*moveX+moveY*moveY);
        if(len>0.08f) {
            float speed=location==2?2.8f:3.0f;
            float nx=px+moveX/Math.max(1,len)*speed;
            float ny=py+moveY/Math.max(1,len)*speed;
            if(!blocked(nx,py)) px=nx;
            if(!blocked(px,ny)) py=ny;
        }
    }

    private void moveCiroBesidePlayer() {
        float tx=px-58,ty=py-24;
        float dx=tx-ciroX,dy=ty-ciroY,d=(float)Math.sqrt(dx*dx+dy*dy);
        if(d>72) {ciroX+=dx/Math.max(1,d)*1.55f;ciroY+=dy/Math.max(1,d)*1.55f;}
    }

    private void moveCiro() {
        if(ciroPath>=ciroRoute.length) return;
        float tx=ciroRoute[ciroPath][0],ty=ciroRoute[ciroPath][1];
        float dx=tx-ciroX,dy=ty-ciroY,d=(float)Math.sqrt(dx*dx+dy*dy);
        if(d<9) {ciroPath++;return;}
        ciroX+=dx/Math.max(1,d)*1.4f;
        ciroY+=dy/Math.max(1,d)*1.4f;
    }

    private void spawnCar() {
        if(cars.size()<(location==2?22:28)) {
            boolean horizontal=Math.random()<0.68;
            int[] colors={0xffb94f45,0xff3f718c,0xffd2a64e,0xff557b5b,0xff75618b,0xffd7d2c4,0xff343b45,0xffa66d49,0xff6d9a9b,0xffb77d91,0xffe0e0d8,0xff8a8b8d};
            int color=colors[(int)(Math.random()*colors.length)];
            int style=(int)(Math.random()*4);
            int direction;
            float x,y;
            if(location==2) {
                int[] rows={650,1350,2050};int[] cols={3050,3850,4650};
                if(horizontal) {int row=rows[(int)(Math.random()*rows.length)];direction=Math.random()<0.5?0:2;y=direction==0?row-20:row+30;x=direction==0?2680:4840;}
                else {int col=cols[(int)(Math.random()*cols.length)];direction=Math.random()<0.5?1:3;x=direction==1?col-20:col+20;y=direction==1?-75:3075;}
            } else if(horizontal) {
                int[] rows={505,1060,1630,2200};
                int row=rows[(int)(Math.random()*rows.length)];
                direction=Math.random()<0.5?0:2;
                y=direction==0?row-20:row+30;
                x=direction==0?-75:worldW+75;
            } else {
                int[] cols={700,1420,2140,2870};
                int col=cols[(int)(Math.random()*cols.length)];
                direction=Math.random()<0.5?1:3;
                x=direction==1?col-20:col+20;
                y=direction==1?-75:2525;
            }
            // Avoid popping a second vehicle directly on top of one already entering.
            boolean clear=true;
            for(Car other:cars) {
                if(distance(x,y,other.x,other.y)<115) {clear=false;break;}
            }
            if(clear) cars.add(new Car(x,y,direction,color,style));
        }
        nextCarAt=System.currentTimeMillis()+950+(long)(Math.random()*850);
    }

    private void updateCars() {
        final float trafficSpeed=2.15f;
        final int[] crossX=location==2?new int[]{3050,3850,4650}:new int[]{700,1420,2140,2870};
        final int[] crossY=location==2?new int[]{650,1350,2050}:new int[]{505,1060,1630,2200};
        for(int i=cars.size()-1;i>=0;i--) {
            Car car=cars.get(i);
            if(car.direction==0) car.x+=trafficSpeed;
            else if(car.direction==1) car.y+=trafficSpeed;
            else if(car.direction==2) car.x-=trafficSpeed;
            else car.y-=trafficSpeed;

            // At each four-way junction, some drivers continue and others turn.
            if(Math.random()<0.24) {
                if(car.direction==0 || car.direction==2) {
                    for(int ix:crossX) if(Math.abs(car.x-ix)<trafficSpeed+0.2f) {
                        if(Math.random()<0.28) {
                            boolean right=Math.random()<0.5;
                            car.direction=car.direction==0?(right?1:3):(right?3:1);
                            setCarLaneAtIntersection(car,ix,nearest(crossY,car.y));
                        }
                        break;
                    }
                } else {
                    for(int iy:crossY) if(Math.abs(car.y-iy)<trafficSpeed+0.2f) {
                        if(Math.random()<0.28) {
                            boolean right=Math.random()<0.5;
                            car.direction=car.direction==1?(right?2:0):(right?0:2);
                            setCarLaneAtIntersection(car,nearest(crossX,car.x),iy);
                        }
                        break;
                    }
                }
            }
            if(car.x<-110||car.x>worldW+110||car.y<-110||car.y>(location==2?3100:2600)) cars.remove(i);
        }
    }

    private int nearest(int[] values,float target) {
        int best=values[0];
        for(int v:values) if(Math.abs(v-target)<Math.abs(best-target)) best=v;
        return best;
    }

    private void setCarLaneAtIntersection(Car car,int ix,int iy) {
        // Each direction uses its own lane, so turning vehicles join the correct side.
        if(car.direction==0) {car.x=ix;car.y=iy-20;}
        else if(car.direction==1) {car.x=ix-20;car.y=iy;}
        else if(car.direction==2) {car.x=ix;car.y=iy+30;}
        else {car.x=ix+20;car.y=iy;}
    }

    private boolean blocked(float x,float y) {
        if(location==1) return x<25||y<25||x>1075||y>975||y>685;
        float maxW=location==2?4800:worldW,maxH=location==2?3000:worldH;
        if(x<25||y<25||x>maxW-25||y>maxH-25) return true;
        if(location==0) {
            if(y>2520) return true;
            if(insideAny(x,y,buildings,0)) return true;
            if(inside(x,y,3160,1110,3420,1560)) return true;
            for(float[] t:townTrees) if(!onRoad(t[0],t[1]) && !nearBuilding(t[0],t[1],buildings) && distance(x,y,t[0],t[1])<26) return true;
            if(onRoad(x,y)) return false;
            return false;
        }
        if(location==2) {
            if(cityUnlocked && x>2750 && insideAny(x,y,cityBuildings,12)) {
                boolean libraryDoor=x>4130&&x<4200&&y>1230&&y<1310;
                if(!libraryDoor) return true;
            }
            if(inside(x,y,80,720,380,1020)) {
                boolean exitGap=x>345&&x<425&&y>830&&y<920;
                if(!exitGap && (x<105||x>355||y<745||y>995)) return true;
            }
            if(insideAny(x,y,pondBuildings,0)) return true;
            for(float[] t:pondTrees) if(!pondPath(t[0],t[1]) && !nearBuilding(t[0],t[1],pondBuildings) && distance(x,y,t[0],t[1])<25) return true;
            if(inside(x,y,1770,480,2470,1260)) return true;
            if(inside(x,y,2250,1460,2550,1790) && !(x>2360&&x<2445&&y>1760&&y<1860)) return true;
            return false;
        }
        return false;
    }

    private boolean insideAny(float x,float y,float[][] list,float pad) {
        for(float[] b:list) if(inside(x,y,b[0]-pad,b[1]-pad,b[2]+pad,b[3]+pad)) return true;
        return false;
    }

    private boolean nearBuilding(float x,float y,float[][] list) {
        return insideAny(x,y,list,45);
    }

    private boolean onRoad(float x,float y) {
        return (y>450&&y<560)||(y>1020&&y<1100)||(y>1590&&y<1670)||(y>2160&&y<2240)||
               (x>660&&x<740)||(x>1380&&x<1460)||(x>2100&&x<2180)||(x>2830&&x<2910)||
               (x>2910&&x<3160&&y>1290&&y<1410);
    }

    private boolean pondPath(float x,float y) {
        return (x>120&&x<1900&&y>840&&y<1050)||(x>550&&x<720&&y>1000&&y<1260)||
               (x>680&&x<1700&&y>1180&&y<1320)||(x>1500&&x<2240&&y>1320&&y<1450)||
               (x>2140&&x<2240&&y>1400&&y<1840)||(x>2160&&x<2440&&y>1780&&y<1860);
    }

    private boolean inside(float x,float y,float l,float t,float r,float b) {
        return x>l&&x<r&&y>t&&y<b;
    }

    private boolean nearStationDoor() { return location==0&&distance(px,py,3285,1670)<150; }
    private float stationDoorX() { return 3285; }
    private float stationDoorY() { return 1580; }
    private float trainX() { return 850; }
    private float trainY() { return 650; }
    private boolean nearCiro() { return location==2&&pondStationExited&&distance(px,py,ciroX,ciroY)<125; }
    private boolean nearPondExit() { return location==2&&!pondStationExited&&distance(px,py,390,870)<115; }

    private void startAction() {
        if(location==0) {
            if(nearStationDoor()) {
                if(interviews<12) { notice("ASK TWELVE RESIDENTS ABOUT THE STRANGE LIGHT FIRST.");return; }
                beginTransition(1);return;
            }
            Npc nearest=null;float best=125;
            for(Npc n:crowd) {
                float d=distance(px,py,n.x,n.y);
                if(d<best){best=d;nearest=n;}
            }
            if(nearest==null) {notice("NO ONE IS CLOSE ENOUGH. TRY THE SIDEWALKS OR THE SQUARE.");return;}
            talkingTo=nearest;dialogName="???";showDialog=true;
            if(!nearest.met) {nearest.met=true;interviews++;notice("A RUMOUR ADDED  /  "+interviews+" OF 12 RESIDENTS");}
        } else if(location==1) {
            if(trainArrived && distance(px,py,trainX(),trainY())<250) beginTransition(2);
            else notice(trainArrived?"THE TRAIN DOORS ARE OPEN.":"THE PLATFORM IS EMPTY. WAIT FOR THE TRAIN.");
        } else if(location==2) {
            if(cityUnlocked && !libraryVisited && distance(px,py,4165,1280)<145) { beginTransition(4); return; }
            if(cityUnlocked) { notice(afterCafeCity?"TAKE A LOOK AROUND WESTRIDGE SQUARE.":"THE PUBLIC LIBRARY IS JUST AHEAD."); return; }
            if(!pondStationExited) {
                if(nearPondExit()) { pondStationExited=true; notice("YOU STEP OUT OF WESTRIDGE STATION. FOLLOW THE WHITE ARROW TO MIRRORWATER."); }
                else notice("FOLLOW THE WHITE ARROW TO THE STATION EXIT.");
                return;
            }
            if(nearCiro() && !ciroMet) startCiroConversation();
            else if(nearCiro() && ciroMet && !cafeAccepted && !noCafeBranch) startCiroConversation();
            else if(cafeAccepted && distance(px,py,ciroX,ciroY)<170) notice("HE IS WAITING FOR YOU TO CATCH UP.");
            else notice("FOLLOW THE WHITE ARROW TOWARD THE POND.");
        }
    }

    private void startCiroConversation() {
        ciroMet=true;
        talkingTo=null;
        dialogName="???";
        activeLines=new String[] {
            "The man by the water turns when he notices you and gives you a polite nod.",
            "“You came all this way for the light?” he asks. “Greywick certainly has a talent for turning a strange evening into a story.”",
            "You tell him what you have heard, the rumours, the strange sightings, and the stories about something that might not be human.",
            "He listens, then gives a small laugh. “People have always been good at making mysteries out of things they cannot explain.”",
            "You ask whether he has seen anything unusual himself. “Nothing I could be certain about,” he replies. “The pond looks different at night, though. The reflections can be quite something.”",
            "A comfortable pause settles between you as the water ripples along the shore.",
            "“Well, we should probably introduce ourselves,” he says. “I'm Ciro.”"
        };
        dialogIndex=0;
        showDialog=true;
    }

    private void advanceCiroDialog() {
        if(dialogIndex<activeLines.length-1) {
            dialogIndex++;
        } else {
            ciroRevealed=true;
            showDialog=false;
            talkingTo=null;
            dialogName="CIRO";
            showChoicePanel();
        }
    }

    private boolean choicePanel=false;
    private void showChoicePanel() { choicePanel=true; }

    private void chooseCafe(boolean yes) {
        choicePanel=false;
        if(yes) {
            cafeAccepted=true;
            ciroWalking=true;
            ciroPath=0;
            notice("CIRO STARTS WALKING. FOLLOW HIM TO THE BLUE LANTERN.");
        } else {
            noCafeBranch=true;
            activeLines=new String[] {
                "“Of course,” Ciro says easily. “No need to force yourself into a café.”",
                "He glances toward the distant buildings. “Westridge has a rather good library, if you are still interested in finding answers. It is a much better place to start than asking the same rumours to repeat themselves.”",
                "You thank him for the suggestion. Ciro gives you a brief nod, then turns back toward the lakeside path, leaving you to explore at your own pace.",
                "The path ahead grows wider, and beyond the trees the quiet outskirts give way to a crowded city centre. Tall buildings stand close together, shop signs glow above busy pavements, and traffic rolls through the intersections.",
                "You enter Westridge proper. Somewhere among the shops and office towers is the public library, a promising place to research the strange light."
            };
            dialogName="CIRO";dialogIndex=0;showDialog=true;
        }
    }

    private void advanceNoCafe() {
        if(dialogIndex<activeLines.length-1) dialogIndex++;
        else {
            showDialog=false;
            cityUnlocked=true;afterCafeCity=false;ciroWalking=false;ciroFollowing=false;
            px=2650;py=1830;ciroX=2585;ciroY=1795;
            notice("WESTRIDGE CITY. THE LIBRARY IS MARKED ON YOUR MAP.");
            saveProgress();
        }
    }

    private void switchLocation(int target) {
        location=target;
        cars.clear();
        moveX=moveY=0;
        mapOpen=false;
        showDialog=false;
        choicePanel=false;
        if(location==1) {
            worldW=1100;worldH=1000;px=180;py=620;
            stationEnteredAt=System.currentTimeMillis();
            trainArrived=false;
            notice("YOU ARE ON THE PLATFORM. THE WHITE ARROW POINTS TOWARD THE TRAIN.");
        } else if(location==2) {
            worldW=4800;worldH=3000;px=200;py=870;
            pondStationExited=false;
            ciroX=1650;ciroY=940;ciroPath=0;
            ciroRevealed=false;ciroMet=false;cafeAccepted=false;ciroWalking=false;
            notice("WESTRIDGE. FOLLOW THE PATH TOWARD MIRRORWATER POND.");
        } else if(location==3) {
            cafeInside=true;
            cafeStage=0;
            playerDrink=-1;
            notice("THE BLUE LANTERN. WARM LIGHT, QUIET MUSIC, AND PEOPLE TALKING.");
        } else if(location==4) {
            worldW=360;worldH=800;libraryStage=0;
            notice("WESTRIDGE PUBLIC LIBRARY. THE RESEARCH DESK IS OPEN.");
        }
        fadeAlpha=0;
        saveProgress();
    }

    private void beginTransition(int target) {
        transitionTo=target;
        fadeAlpha=0;
        moveX=moveY=0;
        showDialog=false;
        choicePanel=false;
    }

    private void notice(String message) {
        noticeText=message;showNotice=true;noticeUntil=System.currentTimeMillis()+3300;
    }

    private void updateNpc(Npc n) { n.update(); }

    private String drinkName() {
        if(playerDrink==0) return "latte";
        if(playerDrink==1) return "tea";
        if(playerDrink==2) return "hot chocolate";
        return "drink";
    }

    private void drawCafeChoice(Canvas c) {
        rect(c,12,560,348,785,0xf20c1516);
        textLeft(c,"CIRO",28,588,9,0xffffe4c4,true);
        wrap(c,"“Would you like to get to know each other a little better? We could go to the café nearby.”",28,615,300,15,Color.WHITE);
        button(c,"YES, LET'S GO",25,700,170,750,true);
        button(c,"NO, MAYBE LATER",185,700,335,750,false);
    }

    private void drawCafeOrder() {
        // Intentionally empty: the café's ordering choices are drawn in drawCafeScene.
    }

    private void drawWorldBorder(Canvas c,float w,float h) {
        rect(c,0,0,w,10,0xff4a5548);rect(c,0,h-10,w,h,0xff4a5548);
        rect(c,0,0,10,h,0xff4a5548);rect(c,w-10,0,w,h,0xff4a5548);
    }

    private void worldBorder(Canvas c,float w,float h) { drawWorldBorder(c,w,h); }

    private void button(Canvas c,String s,float l,float t,float r,float b,boolean primary) {
        rect(c,l,t,r,b,primary?0xffe6c45f:0xff354746);
        rect(c,l,t,r,t+3,primary?0xffffe6a3:0xff68827a);
        text(c,s,(l+r)/2,(t+b)/2+4,9,primary?0xff283431:0xfffff1d8,true);
    }

    private void title(Canvas c,String s) {
        text(c,s,180,185,22,0xffffedcf,true);
        rect(c,70,205,290,208,0xffd5b66d);
    }

    private void rect(Canvas c,float l,float t,float r,float b,int color) {
        p.setColor(color);p.setStyle(Paint.Style.FILL);p.setAntiAlias(false);c.drawRect(l,t,r,b,p);
    }

    private Paint palette(int color) { p.setColor(color);p.setStyle(Paint.Style.FILL);return p; }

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
        for(String word:words) {
            String test=row.isEmpty()?word:row+" "+word;
            if(p.measureText(test)>max) {textLeft(c,row,x,yy,10,color,false);row=word;yy+=line;}
            else row=test;
        }
        if(!row.isEmpty()) textLeft(c,row,x,yy,10,color,false);
    }

    private void drawWorldHudUnused(Canvas c) {}

    private void drawTownHudUnused(Canvas c) {}

    private void drawCafeSceneUnused(Canvas c) {}

    private void updateJoystick(float x,float y) {
        float dx=x-80,dy=y-700,d=(float)Math.sqrt(dx*dx+dy*dy);
        float divisor=Math.max(1,Math.min(48,d));
        moveX=dx/divisor;moveY=dy/divisor;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x=e.getX()/scale,y=e.getY()/scale;
        int action=e.getActionMasked();
        if(screen==0) return true;
        if(action==MotionEvent.ACTION_UP && screen==1) {
            if(y>385&&y<455) startStory();
            else if(y>465&&y<530) screen=3;
            else if(y>535&&y<605) screen=4;
            invalidate();return true;
        }
        if(screen==5 && action==MotionEvent.ACTION_UP) {
            if(y>650) {
                if(introPage<2) introPage++;
                else beginGame();
            }
            invalidate();return true;
        }
        if((screen==3||screen==4)&&action==MotionEvent.ACTION_UP) {
            if(y>630) screen=1;
            else if(screen==3&&x>205&&y>290&&y<360) sound=!sound;
            invalidate();return true;
        }
        if(screen!=2) return true;
        if(mapOpen) {
            if(action==MotionEvent.ACTION_UP && x<65 && y<125) mapOpen=false;
            invalidate();return true;
        }
        if(action==MotionEvent.ACTION_UP && x<60 && y>60 && y<120) {
            mapOpen=true;moveX=moveY=0;invalidate();return true;
        }
        if(choicePanel) {
            if(action==MotionEvent.ACTION_UP && y>680) {
                chooseCafe(x<180);
                invalidate();
            }
            return true;
        }
        if(showDialog) {
            if(action==MotionEvent.ACTION_UP) {
                if(location==0 && talkingTo!=null) {showDialog=false;talkingTo=null;}
                else if(location==2 && talkingTo==null) {
                    if(noCafeBranch) advanceNoCafe();
                    else advanceCiroDialog();
                }
                invalidate();
            }
            return true;
        }
        if(endingShown) return true;
        if(location==4) {
            if(action==MotionEvent.ACTION_UP) {
                if(y>700) { if(libraryStage<3) libraryStage++; else {libraryVisited=true;location=2;worldW=4800;worldH=3000;px=4165;py=1385;notice("YOU LEAVE THE LIBRARY WITH YOUR NOTES. WESTRIDGE IS STILL BUSY OUTSIDE.");saveProgress();} }
                invalidate();
            }
            return true;
        }
        if(location==4) {
            if(action==MotionEvent.ACTION_UP && y>700) {
                if(libraryStage<3) libraryStage++;
                else {libraryVisited=true;location=2;worldW=4800;worldH=3000;px=4165;py=1385;notice("YOU LEAVE THE LIBRARY WITH YOUR NOTES. WESTRIDGE IS STILL BUSY OUTSIDE.");saveProgress();}
                invalidate();
            }
            return true;
        }
        if(location==3) {
            if(action==MotionEvent.ACTION_UP) {
                if(cafeStage==0 && y>700) cafeStage=1;
                else if(cafeStage==1 && y>690) {
                    if(x<125) playerDrink=0;
                    else if(x<235) playerDrink=1;
                    else playerDrink=2;
                    cafeOrderChosen=true;cafeStage=2;
                } else if(cafeStage==2 && y>700) cafeStage=3;
                else if(cafeStage>=3 && y>700) finishCafeVisit();
                invalidate();
            }
            return true;
        }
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
            else if(x>225&&y>650) startAction();
            invalidate();return true;
        }
        return true;
    }

    private float distance(float ax,float ay,float bx,float by) {
        float dx=ax-bx,dy=ay-by;return (float)Math.sqrt(dx*dx+dy*dy);
    }

    private class Car {
        float x,y; int direction,color,style;
        Car(float xx,float yy,int dir,int co,int vehicleStyle) {
            x=xx;y=yy;direction=dir;color=co;style=vehicleStyle;
        }
    }

    private class Npc {
        float x,y;int color;String line;boolean met=false,talkingBubble=false;
        float homeX,homeY;int idle=0;
        Npc(float xx,float yy,int co,String l){x=xx;y=yy;homeX=xx;homeY=yy;color=co;line=l;idle=(int)(Math.random()*180);}
        void update() {
            idle++;
            talkingBubble=(idle%260)<95;
            // Small, slow idle shifts remain within the reserved sidewalk spot.
            if(idle%480==0) {
                float nx=homeX+(float)(Math.random()*24-12);
                float ny=homeY+(float)(Math.random()*16-8);
                if(!blocked(nx,ny)) {x=nx;y=ny;}
            }
        }
    }
}
