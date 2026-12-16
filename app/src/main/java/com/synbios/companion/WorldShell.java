package com.synbios.companion;


import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.function.Consumer;
import org.json.*;

/** Native, scrollable world pages. The activity owns all state and permission checks. */
final class WorldShell extends LinearLayout {
    enum Action {IDENTITY,FEEDBACK,STARTER,MAP,IMPORT,SAVE,LOAD,DEVICE,HEALTH,CORTEX,VERIFICATION,NEXUS,CONTINUUM,
        PROFILE,PERMISSIONS,MODULES,VAULT,TASKS,QUEUE,NOTES,EXPERIENCE,RESEARCH,EVIDENCE,
        LEARN,REVIEW,REVISIONS,CONTEXT,HYPOTHESES,REASONING,SHARING,CONVERGENCE,ANIMA,
        FAMILIAR,DICTATE,VOICE,SPEAK,SEND,CANCEL,ENGINES,RESIDENTS,CIVITAS,SCENE,TEND,PLAY,EXPLORE,LOG,RECALL}
    static final int INK=0xff080c18, PANEL=0xff13192c, LINE=0xff2a3048, WHITE=0xfff4f3ff,
        LILAC=0xffc0a7ff, MUTED=0xffabb5d1, MINT=0xff67eed3;
    static final String[] WORLDS={"VITA","NEXUS","GENESIS","NOESIS","EDEN"};
    private static final int[] TINT={LILAC,0xff80d9ff,0xffffbda1,0xffbdaaff,MINT};
    private final Consumer<Action> callback;
    private final LinearLayout[] pages=new LinearLayout[5];
    private final ScrollView[] scrolls=new ScrollView[5];
    private final TextView[] labels=new TextView[5];
    private final Glyph[] glyphs=new Glyph[5];
    private final LinearLayout nav,composer,header,quick;
    private final TextView welcome,habitat,route,identityHint,pending;
    private final LinearLayout messages;
    private final Button more;
    private final CompanionView garden;
    final CompanionView avatar;
    final ScrollView chat;
    final TextView status,preview;
    final Button identity,importModel,send,cancel,speak;
    final EditText endpoint,model,input;
    final Spinner mode;
    int current;
    private int first;
    private JSONArray chatData=new JSONArray();
    private String who="";
    int reviewIndex=-1;
    private boolean waiting;
    private String speech="";
    private final float density;
    int dp(int d){return Math.round(d*density);}
    private LayoutParams box(int width,int height){return new LayoutParams(width,height);}
    private LayoutParams stretch(){return new LayoutParams(0,-2,1);}
    private LinearLayout group(boolean vertical){
        LinearLayout l=new LinearLayout(getContext());l.setOrientation(vertical?VERTICAL:HORIZONTAL);
        l.setGravity(vertical?Gravity.START:Gravity.CENTER_VERTICAL);return l;
    }
    private GradientDrawable tile(int fill,int stroke,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));
        if(stroke!=0)g.setStroke(dp(1),stroke);return g;
    }
    private void pressable(View v,int fill,int stroke,int radius){
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x408f87ff),
                tile(fill,stroke,radius),null));v.setFocusable(true);
    }
    private TextView text(String value,int sp,int colour,boolean bold){
        TextView t=new TextView(getContext());t.setText(value);t.setTextSize(sp);
        t.setTextColor(colour);t.setIncludeFontPadding(false);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;
    }
    private void go(Action a){if(!waiting||a==Action.CANCEL)callback.accept(a);}
    private Button button(String label,Action a,boolean primary){
        Button b=new Button(getContext());b.setAllCaps(false);b.setText(label);b.setTextSize(14);
        b.setTextColor(primary?INK:WHITE);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setPadding(dp(8),dp(8),dp(8),dp(8));b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setStateListAnimator(null);pressable(b,primary?LILAC:PANEL,primary?0:LINE,15);
        if(a!=null)b.setOnClickListener(v->go(a));return b;
    }
    private void row(LinearLayout page,String title,String hint,Action a){
        LinearLayout line=group(false),content=group(true);
        content.addView(text(title,16,WHITE,true));
        TextView t=text(hint,13,MUTED,false);t.setPadding(0,dp(4),0,0);content.addView(t);
        line.addView(content,stretch());line.addView(text("›",24,LILAC,false));
        line.setPadding(dp(16),dp(13),dp(16),dp(13));pressable(line,PANEL,LINE,16);
        line.setOnClickListener(v->go(a));line.setContentDescription(title+". "+hint);
        LayoutParams lp=box(-1,-2);lp.bottomMargin=dp(8);page.addView(line,lp);
    }
    private void headline(int index,String title,String detail){
        TextView t=text(title,27,WHITE,true);t.setPadding(0,dp(10),0,dp(5));pages[index].addView(t);
        TextView sub=text(detail,14,MUTED,false);sub.setPadding(0,0,0,dp(17));pages[index].addView(sub);
    }
    private EditText field(String hint,boolean single){
        EditText e=new EditText(getContext());e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setHint(hint);
        e.setTextSize(15);e.setBackground(tile(PANEL,LINE,16));e.setMinHeight(dp(48));
        e.setPadding(dp(14),dp(10),dp(14),dp(10));e.setSingleLine(single);e.setMaxLines(single?1:4);
        e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);return e;
    }
    private void block(LinearLayout l,View view){
        LayoutParams p=box(-1,-2);p.bottomMargin=dp(9);l.addView(view,p);
    }
    public WorldShell(Context context){
        this(context,((MainActivity)context)::action);
    }
    private WorldShell(Context context,Consumer<Action> action){
        super(context);callback=action;density=getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);setBackgroundColor(INK);
        setPadding(dp(16),0,dp(16),0);
        if(android.os.Build.VERSION.SDK_INT>=35)setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets space=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
            view.setPadding(dp(16)+space.left,space.top,dp(16)+space.right,space.bottom);return insets;
        });
        header=group(false);header.setPadding(0,dp(7),0,dp(7));addView(header,box(-1,-2));
        Glyph logo=new Glyph(context,5);logo.colour=LILAC;header.addView(logo,box(dp(28),dp(34)));
        TextView title=text("SYNBIOS",17,WHITE,true);title.setLetterSpacing(.095f);title.setPadding(dp(6),0,0,0);
        header.addView(title,new LayoutParams(0,-2,1.05f));
        identity=button("Identity",Action.IDENTITY,false);identity.setSingleLine();identity.setEllipsize(TextUtils.TruncateAt.END);
        identity.setContentDescription("Choose or create an identity");header.addView(identity,stretch());
        route=text("AUTO",12,MINT,true);route.setGravity(Gravity.CENTER);route.setPadding(dp(10),0,dp(4),0);
        route.setContentDescription("Open model settings");route.setOnClickListener(v->world(1));header.addView(route,box(-2,dp(48)));
        FrameLayout stage=new FrameLayout(context);addView(stage,new LayoutParams(-1,0,1));
        for(int i=0;i<5;i++){
            pages[i]=group(true);pages[i].setPadding(0,0,0,dp(10));
            scrolls[i]=new ScrollView(context);scrolls[i].setVerticalScrollBarEnabled(false);
            scrolls[i].addView(pages[i]);stage.addView(scrolls[i],new FrameLayout.LayoutParams(-1,-1));
        }
        chat=scrolls[0];LinearLayout vita=pages[0];avatar=new CompanionView(context);
        avatar.setOnClickListener(v->go(Action.PLAY));vita.addView(avatar,box(-1,dp(205)));
        quick=group(false);quick.setPadding(0,dp(10),0,dp(10));vita.addView(quick,box(-1,-2));
        quick.addView(button("Dictate",Action.DICTATE,false),stretch());
        speak=button("Speak history",Action.SPEAK,false);LayoutParams mid=new LayoutParams(0,-2,1.28f);
        mid.leftMargin=mid.rightMargin=dp(6);quick.addView(speak,mid);quick.addView(button("Engines",Action.ENGINES,false),stretch());
        welcome=text("What’s on your mind?",22,WHITE,true);welcome.setPadding(dp(2),dp(10),0,dp(12));vita.addView(welcome);
        LinearLayout starter=group(true);vita.addView(starter);
        row(starter,"Teach a fact","Save a note, then try /recall with its label.",Action.NOTES);
        row(starter,"Model settings","Built-in offline chat, GGUF import and Ollama.",Action.SAVE);
        welcome.setTag(starter);
        more=button("Earlier messages",null,false);more.setOnClickListener(v->{int count=chatData.length()-first+30;drawMessages(count);});
        vita.addView(more,box(-1,-2));messages=group(true);vita.addView(messages,box(-1,-2));
        pending=text("",16,WHITE,false);pending.setVisibility(GONE);
        pending.setBackground(tile(0xff282445,0,17));pending.setPadding(dp(14),dp(13),dp(14),dp(13));
        vita.addView(pending,box(-1,-2));
        preview=text("",16,LILAC,false);preview.setVisibility(GONE);preview.setPadding(dp(6),dp(8),dp(6),dp(12));vita.addView(preview);

        LinearLayout nx=pages[1];headline(1,"Connections","AUTO starts offline. LINK sends messages to your server.");
        row(nx,"Built-in model","SmolLM2 · 135M  /  Offline • about 101 MiB",Action.STARTER);
        importModel=button("Import local GGUF",Action.IMPORT,true);block(nx,importModel);
        mode=new Spinner(context);mode.setAdapter(new ArrayAdapter<String>(context,android.R.layout.simple_spinner_dropdown_item,new String[]{"AUTO","LOCAL","LINK"}));
        mode.setContentDescription("Choose inference route");nx.addView(mode,box(-1,dp(52)));
        mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> parent){}
            public void onItemSelected(AdapterView<?> parent,View v,int position,long id){route.setText(mode.getSelectedItem().toString());}
        });
        endpoint=field("Ollama URL  ·  http://host:11434",true);endpoint.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);block(nx,endpoint);
        model=field("Installed Ollama model",true);block(nx,model);
        block(nx,text("HTTP is unencrypted. LINK includes the profile, matching notes and recent LINK turns.",13,MUTED,false));
        block(nx,button("Save model settings",Action.SAVE,false));
        row(nx,"Device checks","Offline, restart and acceptance tests",Action.DEVICE);
        row(nx,"CORTEX","Manage the local worker",Action.CORTEX);
        row(nx,"Runtime health","Inspect timings or recover a draft",Action.HEALTH);
        row(nx,"CONTINUUM","Test storage, inference and optional LINK",Action.CONTINUUM);
        row(nx,"Device controls","Authorised actions, floating companion and log",Action.NEXUS);
        row(nx,"Task lifecycle","Record proposals and decisions",Action.TASKS);
        row(nx,"DOMINION","Run approved local diagnostics or stop the queue",Action.QUEUE);

        LinearLayout gen=pages[2];headline(2,"Identity","Create independent companions and manage what each can do.");
        identityHint=text("",14,LILAC,true);block(gen,identityHint);
        row(gen,"Choose or create identity","Switch, create a child or transfer a profile",Action.IDENTITY);
        row(gen,"Personality","Edit this identity’s conversation style",Action.PROFILE);
        row(gen,"Permissions","Approve, revoke and roll back capabilities",Action.PERMISSIONS);
        row(gen,"Avatar and familiar","Familiar name, custom meshes and 3D mode",Action.FAMILIAR);
        row(gen,"ANIMA","Tune warmth, detail and interactions",Action.ANIMA);
        row(gen,"RESONANCE","Dictation and spoken replies",Action.VOICE);
        row(gen,"AUTOGENESIS","Stage, test and approve prompt modules",Action.MODULES);
        row(gen,"Encrypted backup","Export, restore or verify identity records",Action.VAULT);
        row(gen,"Reload conversation","Read saved messages for this identity",Action.LOAD);

        LinearLayout know=pages[3];headline(3,"Knowledge","Look up saved facts and review competing explanations.");
        row(know,"Memory map","Search by meaning, connect records or use /find",Action.MAP);
        row(know,"Context notes","Add or edit exact facts for /recall",Action.NOTES);
        row(know,"Recall a fact","Look up a label on this device",Action.RECALL);
        row(know,"Experiences","Record, tag, search and link memories",Action.EXPERIENCE);
        row(know,"Hypotheses","Add claims by topic or open the journal",Action.HYPOTHESES);
        row(know,"HERETIC evidence","Review, retract or add a source",Action.EVIDENCE);
        row(know,"Review beliefs","Compare evidence and save a revision",Action.REVIEW);
        row(know,"Revision history","See what changed and why",Action.REVISIONS);
        row(know,"Local learning","Choose whether LOCAL can use saved reviews",Action.CONTEXT);
        row(know,"EXPLORER","Investigate a question and catalogue sources",Action.RESEARCH);
        row(know,"Cognitive evolution","Evidence, permissions and staged abilities",Action.LEARN);
        row(know,"CONVERGENCE","Memory, recovery and shared reasoning",Action.CONVERGENCE);

        LinearLayout eden=pages[4];headline(4,"Habitat","A private garden for this identity. Each interaction grows the habitat.");
        garden=new CompanionView(context);garden.setOnClickListener(v->go(Action.PLAY));eden.addView(garden,box(-1,dp(200)));
        habitat=text("",15,MINT,true);habitat.setPadding(0,dp(14),0,dp(14));eden.addView(habitat);
        LinearLayout choices=group(false);block(eden,choices);
        choices.addView(button("Tend",Action.TEND,false),stretch());
        LayoutParams c=stretch();c.leftMargin=c.rightMargin=dp(6);choices.addView(button("Play",Action.PLAY,false),c);
        choices.addView(button("Explore",Action.EXPLORE,false),stretch());
        row(eden,"Garden residents","Meet Iris, Sol and Echo or advance a round",Action.RESIDENTS);
        row(eden,"CIVITAS exchange","Share public habitat statistics using a private invitation",Action.CIVITAS);
        row(eden,"Choose habitat","Change the landscape and its colours",Action.SCENE);
        row(eden,"Garden journal","View recent activities",Action.LOG);
        row(eden,"SYMBIOSIS","Offer, accept and revoke shared messages",Action.SHARING);
        row(eden,"Shared reasoning","Review an accepted offer as a chat draft",Action.REASONING);

        status=text("",13,MUTED,false);status.setPadding(dp(3),dp(4),dp(3),dp(7));status.setMaxLines(2);
        status.setEllipsize(TextUtils.TruncateAt.END);status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);addView(status,box(-1,-2));
        composer=group(false);composer.setPadding(0,0,0,dp(6));addView(composer,box(-1,-2));
        input=field("Message or /recall label",false);composer.addView(input,stretch());
        send=button("Send",Action.SEND,true);cancel=button("Cancel",Action.CANCEL,false);cancel.setVisibility(GONE);
        LayoutParams sp=box(dp(75),-2);sp.leftMargin=dp(8);composer.addView(send,sp);
        LayoutParams cp=box(-2,-2);cp.leftMargin=dp(8);composer.addView(cancel,cp);
        nav=group(false);nav.setPadding(0,dp(3),0,dp(5));addView(nav,box(-1,-2));
        for(int i=0;i<WORLDS.length;i++){
            final int index=i;LinearLayout tab=group(true);tab.setGravity(Gravity.CENTER);
            tab.setOnClickListener(v->{if(index==current)scrolls[index].smoothScrollTo(0,0);else world(index);});tab.setContentDescription(WORLDS[i]);tab.setFocusable(true);
            glyphs[i]=new Glyph(context,i);tab.addView(glyphs[i],box(dp(26),dp(27)));
            labels[i]=text(WORLDS[i],11,MUTED,true);labels[i].setSingleLine();
            labels[i].setAutoSizeTextTypeUniformWithConfiguration(8,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            labels[i].setGravity(Gravity.CENTER);tab.addView(labels[i],box(-1,dp(18)));
            nav.addView(tab,new LayoutParams(0,dp(57),1));
        }
        world(0);
    }
    void world(int index){
        if(waiting)return;
        if(index!=0){input.clearFocus();((InputMethodManager)getContext().getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getWindowToken(),0);}
        current=index;
        for(int i=0;i<WORLDS.length;i++){
            boolean active=i==index;scrolls[i].setVisibility(active?VISIBLE:GONE);
            int tint=active?TINT[i]:MUTED;labels[i].setTextColor(tint);glyphs[i].colour=tint;glyphs[i].invalidate();
            View tab=nav.getChildAt(i);tab.setSelected(active);tab.setBackground(active?tile(0xff1d213a,0,16):null);
        }
        syncComposer();
        if(index==4)((MainActivity)getContext()).refreshResidents();
    }
    /** Tab changes and worker completion must always restore the same controls. */
    private void syncComposer(){
        boolean onVita=current==0;
        composer.setVisibility(onVita||waiting?VISIBLE:GONE);
        input.setVisibility(onVita?VISIBLE:GONE);
        cancel.setVisibility(waiting?VISIBLE:GONE);
        send.setVisibility(onVita&&!waiting?VISIBLE:GONE);
    }
    void startReply(String message){
        welcome.setVisibility(GONE);((View)welcome.getTag()).setVisibility(GONE);
        pending.setText(message);pending.setVisibility(VISIBLE);
        chat.post(()->chat.fullScroll(FOCUS_DOWN));
    }
    void busy(boolean value){
        if(!value){
            pending.setText("");pending.setVisibility(GONE);
            int state=chatData.length()==0?VISIBLE:GONE;
            welcome.setVisibility(state);((View)welcome.getTag()).setVisibility(state);
        }
        waiting=value;identity.setEnabled(!value);mode.setEnabled(!value);endpoint.setEnabled(!value);model.setEnabled(!value);
        syncComposer();
        if(value)for(int i=0;i<5;i++)nav.getChildAt(i).setAlpha(.55f);
        else for(int i=0;i<5;i++)nav.getChildAt(i).setAlpha(1);
    }
    void configure(String name,String familiar,int accent,int scene,int growth,boolean visible,boolean depth,String hint,String summary){
        identityHint.setText(hint);habitat.setText(summary);
        avatar.configure(name,familiar,accent,scene,growth,visible,depth);garden.configure(name,familiar,accent,scene,growth,visible,depth);
    }
    void render(String name,JSONArray data)throws JSONException{
        who=name;chatData=data;StringBuilder b=new StringBuilder();
        for(int i=0;i<data.length();i++){JSONObject m=data.getJSONObject(i);b.append(m.getString("role")).append(": ").append(m.getString("content")).append("\n\n");}
        speech=b.toString();drawMessages(30);chat.post(()->chat.fullScroll(FOCUS_DOWN));
    }
    void assets(AvatarAssets.Pair pair){avatar.assets(pair);garden.assets(pair);}
    void residents(boolean active){garden.residents(active);}
    void celebrate(){avatar.celebrate();garden.celebrate();}
    String speech(){return speech;}
    private void drawMessages(int count){
        messages.removeAllViews();first=Math.max(0,chatData.length()-count);more.setVisibility(first>0?VISIBLE:GONE);
        boolean empty=chatData.length()==0;welcome.setVisibility(empty?VISIBLE:GONE);((View)welcome.getTag()).setVisibility(empty?VISIBLE:GONE);
        for(int i=first;i<chatData.length();i++){
            JSONObject row=chatData.optJSONObject(i);if(row==null)continue;
            boolean human="user".equals(row.optString("role"));LinearLayout body=group(true);
            body.setBackground(tile(human?0xff282445:PANEL,0,17));body.setPadding(dp(14),dp(11),dp(14),dp(13));
            TextView tag=text(human?"You":who,12,human?LILAC:MINT,true);tag.setPadding(0,0,0,dp(5));body.addView(tag);
            TextView t=text(row.optString("content"),16,WHITE,false);t.setLineSpacing(dp(2),1);t.setTextIsSelectable(true);body.addView(t);
            if(!human){
                final int position=i;
                String badge=row.optString("rating");
                String caption="excluded".equals(badge)?"Excluded · Review":"helpful".equals(badge)?"Helpful · Review":"Review reply";
                Button review=button(caption,null,false);review.setTextColor(MINT);
                review.setOnClickListener(v->{reviewIndex=position;go(Action.FEEDBACK);});
                LayoutParams rp=box(-2,-2);rp.topMargin=dp(8);body.addView(review,rp);
            }
            LayoutParams lp=box(-1,-2);lp.bottomMargin=dp(10);if(human)lp.leftMargin=dp(34);else lp.rightMargin=dp(18);
            messages.addView(body,lp);
        }
    }
    private static final class Glyph extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        int colour=MUTED;
        final int index;
        Glyph(Context c,int i){super(c);index=i;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float scale=Math.min(getWidth(),getHeight())/28f;
            c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);p.setColor(colour);path.reset();
            switch(index){
                case 0:path.moveTo(-9,6);path.lineTo(-7,2);path.cubicTo(-14,-10,8,-13,9,-2);path.cubicTo(10,6,2,8,-4,5);path.close();c.drawLine(-3,-1,3,-1,p);break;
                case 1:c.drawCircle(0,0,3,p);for(int i=0;i<3;i++){c.rotate(120);c.drawLine(0,3,0,6,p);c.drawCircle(0,8,2,p);}break;
                case 2:for(int i=0;i<2;i++){path.moveTo(-6,-9);path.cubicTo(-6,0,6,0,6,9);c.drawPath(path,p);path.reset();c.scale(-1,1);}c.drawLine(-4,-6,4,-6,p);c.drawLine(-4,6,4,6,p);break;
                case 3:for(int i=0;i<2;i++){path.moveTo(0,-5);path.quadTo(4,-8,9,-7);path.lineTo(9,6);path.quadTo(4,5,0,8);path.close();c.drawPath(path,p);path.reset();c.scale(-1,1);}break;
                case 4:path.moveTo(-5,7);path.quadTo(-12,-4,8,-9);path.quadTo(10,10,-5,7);c.drawLine(-8,10,3,-3,p);break;
                default:for(int i=0;i<2;i++){float r=i==0?11:5;path.moveTo(0,-r);path.lineTo(r,0);path.lineTo(0,r);path.lineTo(-r,0);path.close();}
            }
            c.drawPath(path,p);c.restore();
        }
    }
}
