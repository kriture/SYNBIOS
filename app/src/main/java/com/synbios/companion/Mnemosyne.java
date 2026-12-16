package com.synbios.companion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** The shared dictionary contains public data only. Record vectors live for a single local query. */
public final class Mnemosyne {
    private Mnemosyne(){}
    public static final String[] TYPES={"Related","Supports","Challenges","Follows"};
    private static final Pattern COMMAND=Pattern.compile("(?isu)^/find(?:$|(?=[^\\p{L}\\p{N}_]))(.*)$");
    private static final Pattern TERM=Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> IGNORE=new HashSet<>(Arrays.asList(("a about after again all an and are as at be been before but by can could did do does for from get give had has have he her hers him his how i if in into is it its just let like look me my of on or our please recall remember remind search she should show some something so tell that the their them there they this to us was we were what when where which who why will with would you your find saved note notes experience experiences").split(" ")));
    public static String command(String message){
        Matcher m=COMMAND.matcher(Normalizer.normalize(message.trim(),Normalizer.Form.NFKC));
        return m.matches()?m.group(1).trim():null;
    }
    private static Set<String> words(String source){
        Matcher m=TERM.matcher(Normalizer.normalize(source,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT));
        Set<String> result=new LinkedHashSet<>();
        while(m.find()&&result.size()<80)if(!IGNORE.contains(m.group())&&m.group().length()<=48)result.add(m.group());
        return result;
    }
    public static final class Dictionary {
        private final Map<String,byte[]> vectors=new HashMap<>(70000);
        public Dictionary(InputStream source)throws IOException{
            try(DataInputStream in=new DataInputStream(new BufferedInputStream(source,65536))){
                if(in.readInt()!=0x53595631||in.readInt()!=50000)throw new IOException("Invalid vector file");
                for(int i=0;i<50000;i++){
                    int n=in.readUnsignedByte();if(n<2||n>40)throw new IOException("Invalid word length");
                    byte[] token=new byte[n],v=new byte[50];in.readFully(token);in.readFully(v);
                    if(vectors.put(new String(token,StandardCharsets.US_ASCII),v)!=null)throw new IOException("Duplicate vector");
                }
                if(in.read()!=-1)throw new IOException("Unexpected data");
            }
        }
        byte[] vector(String term){
            byte[] row=vectors.get(term);
            return row==null&&term.endsWith("s")?vectors.get(term.substring(0,term.length()-1)):row;
        }
        static double cosine(byte[] a,byte[] b){
            if(a==null||b==null)return 0;
            int aa=0,ab=0,bb=0;
            for(int i=0;i<50;i++){aa+=a[i]*a[i];bb+=b[i]*b[i];ab+=a[i]*b[i];}
            return aa==0||bb==0?0:ab/Math.sqrt((double)aa*bb);
        }
    }
    public static final class Record {
        public final String id,title,text,tags;
        public final boolean important;
        final Set<String> terms,tagTerms;
        Record(String id,String title,String text,String tags,boolean important) {
            this.id=id;this.title=title;this.text=text;this.tags=tags;this.important=important;
            terms=words(text);tagTerms=words(tags);terms.addAll(tagTerms);
        }
        public String summary(){return title+"  ·  "+Synapse.clip(text.replace('\n',' '),86);}
    }
    public static final class Hit {
        public final Record record;
        public final String reason;
        public final double score;
        Hit(Record r,String why,double value){record=r;reason=why;score=value;}
    }
    public static String noteId(String text){
        try{
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return "note-"+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public static final class Index {
        private final String owner;
        private final Map<String,Record> records=new LinkedHashMap<>();
        private final List<JSONObject> edges=new ArrayList<>();
        public Index(String id,JSONArray notes,JSONArray experiences,JSONArray links)throws JSONException {
            owner=Objects.requireNonNull(id);
            if(links.length()>5000||notes.length()>200||experiences.length()>500)throw new JSONException("Memory bounds exceeded");
            for(int i=0;i<notes.length();i++){
                String s=notes.getString(i);
                if(!Recall.protectedText(s))records.putIfAbsent(noteId(s),new Record(noteId(s),"Note "+(i+1),s,"",false));
            }
            for(int i=0;i<experiences.length();i++){
                JSONObject e=experiences.getJSONObject(i);
                String key=e.getString("id"),s=e.getString("text"),tags=e.optString("tags");
                if(key.startsWith("note-")||key.isEmpty())throw new JSONException("Invalid record key");
                if(!Recall.protectedText(s+" "+tags))records.put(key,new Record(key,"Experience "+(i+1),s,tags,e.optBoolean("important")));
            }
            for(int i=0;i<links.length();i++){
                JSONObject e=links.getJSONObject(i);
                if(records.containsKey(e.getString("from"))&&records.containsKey(e.getString("to")))edges.add(e);
            }
        }
        public List<Record> all(){return new ArrayList<>(records.values());}
        public List<Hit> neighbours(String id){
            List<Hit> out=new ArrayList<>();
            for(JSONObject e:edges){
                String a=e.optString("from"),b=e.optString("to");
                if(!a.equals(id)&&!b.equals(id))continue;
                boolean forward=a.equals(id);
                String relation=e.optString("relation","related");
                out.add(new Hit(records.get(forward?b:a),(forward?"→ ":"← ")+relation,0.0));
            }
            return out;
        }
        public List<Hit> search(Dictionary dict,String selected,String query,int limit){
            if(!owner.equals(selected)||limit<=0||query.length()>500||Recall.protectedText(query))return Collections.emptyList();
            Set<String> q=words(query);
            if(q.isEmpty())return Collections.emptyList();
            Map<String,Hit> found=new LinkedHashMap<>();
            for(Record record:records.values()){
                double score=0,best=0;
                String why="";
                for(String t:q){
                    if(record.terms.contains(t)){
                        score+=record.tagTerms.contains(t)?2.2:1.7;
                        why="Matched “"+t+"”";continue;
                    }
                    if(dict==null)continue;
                    byte[] v=dict.vector(t);
                    if(v==null)continue;
                    double local=0;
                    String nearest="";
                    for(String candidate:record.terms){
                        double sim=Dictionary.cosine(v,dict.vector(candidate));
                        if(sim>local){local=sim;nearest=candidate;}
                    }
                    if(local>=.69){
                        score+=local;
                        if(local>best&&!why.startsWith("Matched")){
                            why="Similar words · "+t+" / "+nearest;best=local;
                        }
                    }
                }
                if(score>0)found.put(record.id,new Hit(record,why,score+(record.important?.10:0)));
            }
            List<Hit> direct=new ArrayList<>(found.values());
            direct.sort((left,right)->Double.compare(right.score,left.score));
            for(int i=0;i<Math.min(3,direct.size());i++){
                Hit root=direct.get(i);
                for(Hit h:neighbours(root.record.id))
                    found.putIfAbsent(h.record.id,new Hit(h.record,"Linked to "+root.record.title+" · "+h.reason,.40));
            }
            List<Hit> output=new ArrayList<>(found.values());
            output.sort((left,right)->Double.compare(right.score,left.score));
            return new ArrayList<>(output.subList(0,Math.min(limit,output.size())));
        }
        public List<String> context(Dictionary dict,String selected,String query,boolean local,boolean enabled){
            List<String> out=new ArrayList<>();
            if(local&&enabled)for(Hit hit:search(dict,selected,query,3))
                out.add(hit.record.title+" ("+hit.reason+") "+Synapse.clip(hit.record.text.replace('\n',' '),290));
            return out;
        }
        public JSONArray connect(JSONArray previous,String from,String to,int type)throws JSONException{
            if(type<0||type>=TYPES.length||from.equals(to)||!records.containsKey(from)||!records.containsKey(to))
                throw new JSONException("Choose two different current records");
            if(previous.length()>=5000)throw new JSONException("Relationship limit reached");
            for(int i=0;i<previous.length();i++){
                JSONObject e=previous.getJSONObject(i);
                String a=e.getString("from"),b=e.getString("to");
                if((a.equals(from)&&b.equals(to)||type==0&&b.equals(from)&&a.equals(to))
                    &&TYPES[type].equalsIgnoreCase(e.getString("relation")))throw new JSONException("Relationship already saved");
            }
            return new JSONArray(previous.toString()).put(new JSONObject().put("from",from).put("to",to)
                .put("relation",TYPES[type].toLowerCase(Locale.ROOT)));
        }
    }
    public static JSONArray unlink(JSONArray previous,String current,Hit hit)throws JSONException{
        boolean forward=hit.reason.startsWith("→ ");
        String from=forward?current:hit.record.id,to=forward?hit.record.id:current;
        JSONArray keep=new JSONArray();
        for(int i=0;i<previous.length();i++){
            JSONObject link=previous.getJSONObject(i);
            if(from.equals(link.getString("from"))&&to.equals(link.getString("to"))
                &&hit.reason.substring(2).equals(link.getString("relation")))continue;
            keep.put(link);
        }
        return keep;
    }
    public static JSONArray without(JSONArray original,String removed)throws JSONException{
        JSONArray out=new JSONArray();
        for(int i=0;i<original.length();i++){
            JSONObject e=original.getJSONObject(i);
            if(!removed.equals(e.getString("from"))&&!removed.equals(e.getString("to")))out.put(e);
        }
        return out;
    }
}
