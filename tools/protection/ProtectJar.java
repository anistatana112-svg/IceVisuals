import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public final class ProtectJar {
 private static final String P="dev/icevisuals/";
 private static boolean eligible(String n){return n.startsWith(P)&&!n.startsWith(P+"mixin/")&&!n.equals(P+"IceVisualsClient")&&!n.startsWith(P+"IceVisualsClient$")&&!n.equals(P+"IceSettings")&&!n.startsWith(P+"IceSettings$");}
 private static boolean privateMethod(int a,String n){return (a&Opcodes.ACC_PRIVATE)!=0&&!n.startsWith("<")&&!Set.of("readObject","writeObject","readResolve","writeReplace","readObjectNoData").contains(n);}
 public static void main(String[] args)throws Exception{
  Path in=Path.of(args[0]),out=Path.of(args[1]);Files.createDirectories(out.getParent());
  Map<String,byte[]> files=new TreeMap<>();
  try(JarFile j=new JarFile(in.toFile())){var entries=j.entries();while(entries.hasMoreElements()){var e=entries.nextElement();if(!e.isDirectory())try(var stream=j.getInputStream(e)){files.put(e.getName(),stream.readAllBytes());}}}
  Map<String,String> names=new TreeMap<>(),methods=new HashMap<>(),fields=new HashMap<>();
  int classId=0;
  for(String f:files.keySet())if(f.endsWith(".class")){String n=f.substring(0,f.length()-6);if(eligible(n)){
    if(n.contains("$")){String outer=n.substring(0,n.indexOf('$'));String mapped=names.get(outer);if(mapped!=null)names.put(n,mapped+"$"+n.substring(n.indexOf('$')+1));else names.put(n,P+"a"+(++classId));}
    else names.put(n,P+"a"+(++classId));
  }}
  int[] count={0},fieldCount={0};
  for(var e:files.entrySet())if(e.getKey().endsWith(".class")){
    ClassReader reader=new ClassReader(e.getValue());String n=reader.getClassName();
    if(!eligible(n)||(reader.getAccess()&(Opcodes.ACC_ENUM|Opcodes.ACC_RECORD))!=0)continue;
    reader.accept(new ClassVisitor(Opcodes.ASM9){
      @Override public FieldVisitor visitField(int a,String name,String desc,String sig,Object value){
        if((a&Opcodes.ACC_PRIVATE)!=0&&!name.equals("serialVersionUID"))fields.put(n+"."+name+desc,"f"+(++fieldCount[0]));
        return null;
      }
      @Override public MethodVisitor visitMethod(int a,String name,String desc,String sig,String[] ex){
        if(privateMethod(a,name))methods.put(n+"."+name+desc,"m"+(++count[0]));return null;
      }
    },ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
  }
  Remapper remap=new Remapper(){
    @Override public String map(String n){return names.getOrDefault(n,n);}
    @Override public String mapFieldName(String owner,String name,String desc){return fields.getOrDefault(owner+"."+name+desc,name);}
    @Override public String mapMethodName(String owner,String name,String desc){return methods.getOrDefault(owner+"."+name+desc,name);}
  };
  if(names.size()<10)throw new IllegalStateException("Unexpectedly few protected classes");
  try(JarOutputStream jar=new JarOutputStream(Files.newOutputStream(out))){
   Set<String> seen=new HashSet<>();
   for(var e:files.entrySet()){
    String name=e.getKey();byte[] bytes=e.getValue();
    if(name.endsWith(".java"))continue;
    if(name.startsWith("META-INF/")&&(name.endsWith(".SF")||name.endsWith(".RSA")||name.endsWith(".DSA")))continue;
    if(name.endsWith(".class")){
     ClassReader reader=new ClassReader(bytes);
     if(reader.getClassName().startsWith(P)){
      ClassWriter writer=new ClassWriter(0);
      reader.accept(new ClassRemapper(writer,remap),ClassReader.SKIP_DEBUG);
      bytes=writer.toByteArray();name=remap.map(reader.getClassName())+".class";
      new ClassReader(bytes);
     }
    }
    if(!seen.add(name))throw new IllegalStateException("Duplicate protected entry: "+name);
    JarEntry entry=new JarEntry(name);entry.setTime(0);jar.putNextEntry(entry);jar.write(bytes);jar.closeEntry();
   }
  }
  System.out.println("Protected "+names.size()+" internal classes and "+methods.size()+" private methods and "+fields.size()+" private fields. Fabric/Mixin and serialized field names preserved.");
 }
}
