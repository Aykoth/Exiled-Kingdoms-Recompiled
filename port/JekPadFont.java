import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import net.fdgames.assets.GameAssets;

/** The game's font, except that key names become controller buttons. */
final class JekPadFont extends BitmapFont {
    private static final int SIZE=32,SQUARE=0,TRIANGLE=1,UP=2,RIGHT=3,DOWN=4,LEFT=5,CROSS=6;
    private static TextureRegion[] icons;
    private JekPadFont(BitmapFont f){super(f.getData(),f.getRegions(),f.usesIntegerPositions());setOwnsTexture(false);}
    static void install(){
        BitmapFont f=GameAssets.ab;if(f!=null&&!(f instanceof JekPadFont))GameAssets.ab=new JekPadFont(f);
    }
    private static java.lang.reflect.Field skills,items;
    /** The game would write key names over its slots; JekHud names the buttons below them. */
    static void names(){
        try{
            if(skills==null){
                skills=net.fdgames.UI.ck.class.getDeclaredField("q");skills.setAccessible(true);
                items=Class.forName("net.fdgames.UI.a.E").getDeclaredField("a");items.setAccessible(true);
            }
            skills.setBoolean(null,false);items.setBoolean(null,false);
        }catch(ReflectiveOperationException e){OriginalGameBootHost.log("button names "+e);}
    }
    @Override public GlyphLayout draw(Batch b,CharSequence text,float x,float y){
        // The game draws key names, and only those, at half size in its interface colour.
        if(getScaleX()==0.5f&&text instanceof String key&&getCache().getColor().equals(net.fdgames.UI.P.b)&&key.length()>1)if(JekInput.mouse){
            var k=net.fdgames.ek.Settings.b;
            if(key.equals("[]"))return null; // a button that only the controller has
            if(k!=null&&(key.equals("["+k.interact+"]")||key.equals("["+k.invTake+"]")||key.equals("["+k.invDrop+"]")))return hint(b,key,x,y);
        }else switch(key){
            case "[R2]":case "[Square]":case "[Triangle]":return hint(b,key,x,y);
            default:
        }
        return super.draw(b,text,x,y);
    }
    /** The game's left edges (44 from the icon's, 16 left of the middle of Take All) suit "[Tab]"; centre the shorter name. */
    private GlyphLayout hint(Batch b,String text,float x,float y){
        for(int i=0;i<2;i++){
            var k=JekHints.itemButton(i==0);
            if(k!=null&&k.isVisible()&&x==k.getX()+k.getWidth()/2-16&&y==k.getY()+3)return itemHint(b,i==0,k,text);
        }
        if(text.equals("[Triangle]")){var k=JekHints.goldButton();return k==null?null:button(b,"",TRIANGLE,k.getX()+8+HINT,k.getY()+k.getHeight()/2+getCapHeight()/2);}
        var icon=JekHints.interact;
        if(icon==null||x!=icon.getX()+44)return super.draw(b,text,x+16-new GlyphLayout(this,text).width/2,y);
        if(JekPick.several())return null; // JekPick names the chosen one
        getData().setScale(0.7f);
        try{return super.draw(b,text,icon.getX()+(icon.getWidth()-new GlyphLayout(this,text).width)/2,icon.getY()-3);}
        finally{getData().setScale(0.5f);}
    }
    /** Inside the button, at its left end and level with its text. */
    private GlyphLayout itemHint(Batch b,boolean r2,net.fdgames.UI.H k,String key){
        float middle=k.getY()+k.getHeight()/2;
        if(!r2&&!JekInput.mouse)return button(b,"",SQUARE,k.getX()+14+HINT,middle+getCapHeight()/2);
        getData().setScale(0.6f);
        try{return super.draw(b,JekInput.mouse?key.substring(1,key.length()-1):"R2",k.getX()+8,middle+getCapHeight()/2);}
        finally{getData().setScale(0.5f);}
    }
    /** Who or what is chosen, and how to choose another. */
    void pick(Batch b,String name,float middle,float right,float y){
        var c=new Color(getCache().getColor());float sx=getScaleX(),sy=getScaleY();
        getData().setScale(NAME);
        for(String line:new String[]{"[R2]",name,"< R >"}){
            getCache().setColor(line==name?Color.WHITE:net.fdgames.UI.P.b);
            if(line.isEmpty())continue;
            float w=new GlyphLayout(this,line).width;super.draw(b,line,Math.min(middle-w/2,right-w),y);y-=LINE;
        }
        getData().setScale(sx,sy);getCache().setColor(c);
    }
    private static final float LINE=26;
    private static final float HINT=16,NAME=0.7f,ICON=28;
    /** Button names for JekHud, from the given left end and top. */
    void under(Batch b,int which,float x,float y){
        var c=new Color(getCache().getColor());float sx=getScaleX(),sy=getScaleY();
        getData().setScale(NAME);getCache().setColor(net.fdgames.UI.P.b);
        String text=which==0?"L2":which==3?JekDesk.button("Touchpad"):"L2+";
        int icon=which==1?LEFT:which==2?CROSS:-1;
        if(JekInput.mouse){var k=net.fdgames.ek.Settings.b;text=""+(which==0?k.character:which==1?k.companion:which==2?k.recovery:k.map);icon=-1;}
        button(b,text,icon,x+new GlyphLayout(this,text).width+(icon<0?0:ICON)-16,y);
        getData().setScale(sx,sy);getCache().setColor(c);
    }
    /** The button of skill 0 to 7 or quick item 8 to 12, centred on x and below y. */
    void slot(Batch b,int which,float x,float y){
        String text=which>=4&&which<8||which==12?"L2+":"";int icon=-1;
        switch(which){
            case 0,4->icon=SQUARE;case 1,5->icon=TRIANGLE;case 2,6->text+="L1";case 3,7->text+="R1";
            case 8->icon=LEFT;case 9->icon=UP;case 10->icon=RIGHT;default->icon=DOWN;
        }
        if(JekInput.mouse){var k=net.fdgames.ek.Settings.b;icon=-1;text=""+switch(which){
            case 0->k.skill1;case 1->k.skill2;case 2->k.skill3;case 3->k.skill4;case 4->k.skill5;case 5->k.skill6;case 6->k.skill7;case 7->k.skill8;
            case 8->k.quickItem1;case 9->k.quickItem2;case 10->k.quickItem3;case 11->k.quickItem4;default->k.quickItem5;};}
        var c=new Color(getCache().getColor());float sx=getScaleX(),sy=getScaleY();
        getData().setScale(NAME);getCache().setColor(net.fdgames.UI.P.b);
        float width=new GlyphLayout(this,text).width+(icon<0?0:ICON);
        button(b,text,icon,x+width/2-16,y-ICON/2-1+getCapHeight()/2);
        getData().setScale(sx,sy);getCache().setColor(c);
    }
    /** Ends a little right of where the key name began, so that it stays inside the slot. */
    private GlyphLayout button(Batch b,String text,int icon,float x,float y){
        float sx=getScaleX(),sy=getScaleY();
        if(sx==0.5f)getData().setScale(NAME); // the game's half size is hard to read from a sofa
        GlyphLayout g=new GlyphLayout(this,text);float size=icon<0?0:ICON,left=x+16-size-g.width;
        super.draw(b,text,left,y);
        if(icon>=0){
            Color c=b.getColor();float r=c.r,gr=c.g,bl=c.b,a=c.a;b.setColor(1,1,1,a);
            b.draw(icons()[icon],left+g.width,y-size/2-getCapHeight()/2,size,size);b.setColor(r,gr,bl,a);
        }
        getData().setScale(sx,sy);
        return g;
    }
    private static TextureRegion[] icons(){
        if(icons!=null)return icons;
        Pixmap m=new Pixmap(SIZE*7,SIZE,Pixmap$Format.RGBA8888);
        int[] ink=JekDesk.ON?new int[]{0xffffff,0xffffff,0xffffff,0xffffff,0xffffff,0xffffff,0xffffff}:new int[]{0xf2a0d0,0x6fe0b0,0xffffff,0xffffff,0xffffff,0xffffff,0x9cc0ff};
        for(int k=0;k<7;k++)for(int py=0;py<SIZE;py++)for(int px=0;px<SIZE;px++){
            int disc=0,mark=0;
            for(int s=0;s<9;s++){
                float x=(px+(s%3+0.5f)/3)/SIZE*2-1,y=(py+(s/3+0.5f)/3)/SIZE*2-1;
                if(x*x+y*y<0.94f)disc++;
                if(mark(k,x,y))mark++;
            }
            if(disc==0)continue;
            float t=mark/9f;int out=0,dark=0x15171f;
            for(int shift=16;shift>=0;shift-=8)out=out<<8|(int)((ink[k]>>shift&255)*t+(dark>>shift&255)*(1-t));
            m.drawPixel(k*SIZE+px,py,out<<8|235*disc/9);
        }
        Texture t=new Texture(m);m.dispose();
        t.setFilter(Texture$TextureFilter.valueOf("Linear"),Texture$TextureFilter.valueOf("Linear"));
        TextureRegion[] r=new TextureRegion[7];for(int k=0;k<7;k++)r[k]=new TextureRegion(t,k*SIZE,0,SIZE,SIZE);
        return icons=r;
    }
    private static boolean line(float x,float y,float ax,float ay,float bx,float by){
        float dx=bx-ax,dy=by-ay,t=Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/(dx*dx+dy*dy))),ex=x-ax-t*dx,ey=y-ay-t*dy;
        return ex*ex+ey*ey<0.0105f;
    }
    private static boolean mark(int k,float x,float y){
        float ax=Math.abs(x),ay=Math.abs(y);
        if(JekDesk.ON)switch(k){ // the letters X, Y and A in the same places
            case SQUARE:return line(x,y,-0.34f,-0.5f,0.34f,0.5f)||line(x,y,0.34f,-0.5f,-0.34f,0.5f);
            case TRIANGLE:return line(x,y,-0.36f,-0.5f,0,0.02f)||line(x,y,0.36f,-0.5f,0,0.02f)||line(x,y,0,0.02f,0,0.5f);
            case CROSS:return line(x,y,0,-0.52f,-0.38f,0.5f)||line(x,y,0,-0.52f,0.38f,0.5f)||line(x,y,-0.24f,0.18f,0.24f,0.18f);
            default:
        }
        switch(k){
            case SQUARE:{float d=Math.max(ax,ay);return d<0.52f&&d>0.32f;}
            case CROSS:return Math.abs(ax-ay)<0.15f&&ax<0.55f;
            case TRIANGLE:{float d=Math.max(y-0.38f,0.866f*ax-0.5f*y-0.33f);return d<0&&d>-0.19f;} // y points down
            default:{
                float along=k==UP?-y:k==DOWN?y:k==LEFT?-x:x,across=k==UP||k==DOWN?ax:ay;
                return along>-0.35f&&along<0.55f&&across<0.62f*(0.55f-along);
            }
        }
    }
}
