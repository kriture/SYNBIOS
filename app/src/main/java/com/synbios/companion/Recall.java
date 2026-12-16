package com.synbios.companion;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Exact answers use fields the owner already saved. No generative rewriting. */
public final class Recall {
    private Recall() {}
    public enum Kind { CHAT, EXACT, PROTECTED, CONFLICT, MISS, HELP }
    public enum Source { NOTE, EXPERIENCE }
    // Keep even malformed /recall commands local. Ordinary words like /recalling are unrelated.
    private static final Pattern COMMAND = Pattern.compile("(?is)^/recall(?=$|[^\\p{L}\\p{N}_])(.*)$");
    private static final Pattern QUESTION = Pattern.compile(
        "(?iu)^(?:what is|what's|what’s|who is|who's|who’s|remind me of|tell me|recall)\\s+(.+)$");
    private static final Pattern SUFFIX = Pattern.compile(
        "(?iu)\\?\\s*(?:please\\s+)?(?:reply|respond|answer)\\s+(?:with\\s+)?(?:just|only)\\s+(?:the\\s+)?[\\p{L} -]{1,48}[.!]?$");
    private static final Pattern SPLIT = Pattern.compile("(?iu)\\bis\\b(?=\\s)|[:=]");
    private static final Pattern SPACE = Pattern.compile("[\\s\\p{Z}]+");
    private static final Pattern WORDS = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Pattern PRIVATE = Pattern.compile(
        "(?iu)(?:^|[^\\p{L}\\p{N}])(?:pin|pass[ -]?(?:word|code|phrase)|pwd|secret|otp|code|unlock|token|cvv|cvc|"
        +"(?:api|secret|private|access|recovery|signing)[ _-]?key|seed phrase|one[ -]?time|verification number)"
        +"(?:$|[^\\p{L}\\p{N}])|(?:^|\\D)\\d{4,}(?:$|\\D)");
    private static final Set<String> IGNORE = new HashSet<>(Arrays.asList(
        "a","an","and","are","as","at","be","by","can","could","do","does","did","for","from","had","have","has",
        "he","her","him","his","how","i","if","in","is","it","its","me","my","of","on","or","our","please","s",
        "she","should","so","some","that","the","their","them","these","they","this","to","us","was","we","were",
        "what","when","where","which","who","why","with","would","you","your","tell","remember","know","about",
        "think","will","hello","hi","hey","synbios","reply","only","just","something","anything","all"));
    private static final int KEY_MAX=128;

    public static final class Entry {
        public final String owner,text,tags;
        public final Source source;
        public final int index;
        public Entry(String owner,Source source,int index,String text,String tags){
            if(owner==null || owner.isEmpty() || source==null || index<0 || text==null)
                throw new IllegalArgumentException("Invalid memory entry");
            this.owner=owner; this.source=source; this.index=index; this.text=text;
            this.tags=tags==null?"":tags;
        }
        public String label(){return (source==Source.NOTE?"Context note ":"Experience ")+(index+1);}
        String contextual(){return tags.isEmpty()?text:text+" ["+tags+"]";}
    }
    public static final class Result {
        public final Kind kind;
        public final String value, source;
        public final int alternatives;
        private Result(Kind k,String v,String s,int n){kind=k;value=v;source=s;alternatives=n;}
        public boolean handles(){return kind!=Kind.CHAT;}
    }
    private static Result simple(Kind k){return new Result(k,"","",0);}
    private static String clean(String s){
        return SPACE.matcher(Normalizer.normalize(s,Normalizer.Form.NFKC).replace('’','\'')).replaceAll(" ").trim();
    }
    private static String label(String s){
        String k=clean(s).toLowerCase(Locale.ROOT);
        if(k.startsWith("my "))k=k.substring(3);
        else if(k.startsWith("the "))k=k.substring(4);
        return k.length()>KEY_MAX || !WORDS.matcher(k).find()?"":k;
    }
    public static boolean protectedText(String s){return PRIVATE.matcher(clean(s)).find();}
    private static Set<String> content(String text){
        Set<String> out=new HashSet<>();
        Matcher m=WORDS.matcher(clean(text).toLowerCase(Locale.ROOT));
        while(m.find())if(!IGNORE.contains(m.group()))out.add(m.group());
        return out;
    }
    private static String keyForQuestion(String raw){
        if(raw.length()>360 || raw.indexOf('\n')>=0 || raw.indexOf('\r')>=0)return "";
        String q=SUFFIX.matcher(clean(raw)).replaceFirst("");
        Matcher question=QUESTION.matcher(q);
        if(!question.matches())return "";
        String key=label(question.group(1).replaceFirst("[?.!]$",""));
        if(key.contains("?")||key.contains(":")||key.contains("=")||content(key).isEmpty())return "";
        return key;
    }
    public static boolean candidate(String msg) {
        String q=msg.trim();
        return COMMAND.matcher(clean(q)).matches() || !keyForQuestion(q).isEmpty();
    }
    public static Result find(String owner,String request,List<Entry> entries){
        String raw=request.trim();
        Matcher command=COMMAND.matcher(clean(raw));
        boolean explicit=command.matches();
        String key=explicit?label(command.group(1).replaceFirst("^\\s*[:=]?\\s*","")):keyForQuestion(raw);
        if(key.isEmpty())return simple(explicit?Kind.HELP:Kind.CHAT);
        Map<String,String> matches=new LinkedHashMap<>();
        boolean sensitive=protectedText(key);
        for(Entry e:entries){
            if(!e.owner.equals(owner) || e.text.length()>2000)continue;
            String line=e.text.trim();
            // A multi-line record isn't a single field. Preserve labels in the original note.
            if(line.indexOf('\n')>=0 || line.indexOf('\r')>=0)continue;
            Matcher split=SPLIT.matcher(line);
            if(!split.find() || split.start()==0 || !key.equals(label(line.substring(0,split.start()))))continue;
            if(split.group().equalsIgnoreCase("is") && !Character.isWhitespace(line.charAt(split.start()-1)))continue;
            String value=line.substring(split.end()).trim();
            // Only the terminal full stop of a sentence is interpreted as prose punctuation.
            if(split.group().trim().equalsIgnoreCase("is") && value.endsWith(".") && !value.endsWith(".."))
                value=value.substring(0,value.length()-1).trim();
            if(value.isEmpty())continue;
            if(protectedText(e.contextual()))sensitive=true;
            if(!matches.containsKey(value))matches.put(value,e.label());
        }
        if(matches.isEmpty()){
            if(explicit)return simple(Kind.MISS);
            return simple(sensitive&&clean(raw).toLowerCase(Locale.ROOT).contains(" my ")?Kind.PROTECTED:Kind.CHAT);
        }
        if(matches.size()>1)return new Result(Kind.CONFLICT,"","",matches.size());
        Map.Entry<String,String> answer=matches.entrySet().iterator().next();
        return new Result(sensitive?Kind.PROTECTED:Kind.EXACT,answer.getKey(),answer.getValue(),1);
    }

    /** Returns at most three topical snippets for ordinary model chat.
        Direct lookup and auto-context follow different disclosure paths. */
    public static List<String> related(String owner,String query,List<Entry> entries){
        Set<String> tokens=content(query);
        if(tokens.isEmpty())return Collections.emptyList();
        List<String> ranked=new ArrayList<>();
        List<Integer> scores=new ArrayList<>();
        for(Entry e:entries){
            if(!e.owner.equals(owner))continue;
            String v=e.contextual();
            if(protectedText(v))continue;
            Set<String> overlap=content(v);
            overlap.retainAll(tokens);
            if(overlap.isEmpty())continue;
            int score=overlap.size()*4;
            Set<String> tagMatches=content(e.tags);tagMatches.retainAll(tokens);score+=tagMatches.size()*2;
            Matcher split=SPLIT.matcher(e.text);
            if(split.find()){
                Set<String> subject=content(e.text.substring(0,split.start()));
                if(!subject.isEmpty() && tokens.containsAll(subject))score+=3;
            }
            int at=0;
            while(at<scores.size() && scores.get(at)>score)at++;
            if(at>=3)continue;
            String snippet=Synapse.clip(SPACE.matcher(v).replaceAll(" ").trim(),360);
            if(snippet.isEmpty() || ranked.contains(snippet))continue;
            ranked.add(at,snippet);scores.add(at,score);
            if(ranked.size()>3){ranked.remove(3);scores.remove(3);}
        }
        return ranked;
    }
    public static String offlineEvidence(boolean owner,boolean success,String start,String end){
        if(!success)return "UNVERIFIED • no completed LOCAL result";
        if(!owner)return "UNVERIFIED • radios not confirmed by owner";
        if(!"on".equals(start)||!"on".equals(end))
            return "PARTIAL • airplane setting not confirmed at both endpoints";
        return "OWNER-REPORTED • radios off during successful LOCAL generation";
    }
}
