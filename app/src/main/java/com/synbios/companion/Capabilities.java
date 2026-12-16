package com.synbios.companion;
import java.util.*;
public final class Capabilities {
 public static final List<String> ALL=Collections.unmodifiableList(Arrays.asList("chat","evidence","tasks","voice","avatar","device.settings"));
 private Capabilities(){}
 public static void validate(String cap){if(!ALL.contains(cap))throw new IllegalArgumentException("Unknown capability");}
 public static boolean allowed(Set<String> current,String cap){validate(cap);return current.contains(cap);}
 public static Set<String> change(Set<String> current,String cap,boolean enable){validate(cap);Set<String> next=new LinkedHashSet<>(current);if(enable)next.add(cap);else next.remove(cap);return next;}
 public static Set<String> inherit(Set<String> parent,Set<String> requested){Set<String> out=new LinkedHashSet<>();for(String cap:requested){validate(cap);if(!parent.contains(cap))throw new IllegalArgumentException("Capability not granted to parent");out.add(cap);}return out;}
}
