import com.synbios.companion.PortableVault;
public class PortableVaultTest{
 public static void main(String[] args)throws Exception{
  char[] p="long-password-123".toCharArray();
  String a=PortableVault.seal("secret",p),b=PortableVault.seal("secret",p);
  if(a.equals(b)||!PortableVault.open(a,p).equals("secret"))throw new AssertionError();
  try{PortableVault.open(a,"wrong-password-123".toCharArray());throw new AssertionError();}catch(javax.crypto.AEADBadTagException expected){}
  String[] parts=a.split(":");byte[] c=java.util.Base64.getDecoder().decode(parts[3]);c[0]^=1;parts[3]=java.util.Base64.getEncoder().encodeToString(c);
  try{PortableVault.open(String.join(":",parts),p);throw new AssertionError();}catch(javax.crypto.AEADBadTagException expected){}
  String id=java.util.UUID.randomUUID().toString();if(!id.equals(PortableVault.owner("engine:profile:36:"+id))||PortableVault.owner("engine:identity-registry")!=null)throw new AssertionError();
  System.out.println("6 portable vault assertions passed");
 }
}
