// PatchNewTransformer.java — fixes dex2jar 2.4 NewTransformer bug on R8-shortened constructors.
//
// R8 rewrites `new-instance X; invoke-direct {v}, X.<init>` to
// `new-instance X; invoke-direct {v}, O.<init>` when X's constructor is trivial.
// dex2jar's NewTransformer merges the two IR statements into an INVOKE_NEW that takes its
// owner from the <init> method (O) instead of the new-instance type (X), so the generated
// class file does `new O()` -> wrong type -> ART VerifyError on the rebuilt APK.
//
// This patcher rewrites the two Exprs.nInvokeNew call sites in NewTransformer so the owner
// comes from the NewExpr.type (the real new-instance class). It also makes
// NewTransformer$TObject.init public (old classfile version, no nest-mates) so the new
// bytecode can read it.
//
// Usage: java -cp asm-9.5.jar:asm-tree-9.5.jar:asm-commons-9.5.jar PatchNewTransformer \
//            <dex-ir-v2.4.jar> <out-classes-dir>
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class PatchNewTransformer {
  static AbstractInsnNode prevReal(AbstractInsnNode n){ do { n=n.getPrevious(); } while(n!=null && n.getOpcode()<0); return n; }

  static byte[] patchTransformer(byte[] b) {
    ClassNode cn=new ClassNode(); new ClassReader(b).accept(cn,0);
    int patched=0;
    for(MethodNode mn: cn.methods){
      boolean ast=mn.name.equals("replaceAST");
      boolean r0=mn.name.equals("replace0");
      if(!ast && !r0) continue;
      List<AbstractInsnNode[]> todo=new ArrayList<>();
      for(AbstractInsnNode n=mn.instructions.getFirst(); n!=null; n=n.getNext()){
        if(!(n instanceof MethodInsnNode)) continue;
        MethodInsnNode mi=(MethodInsnNode)n;
        if(!(mi.owner.equals("com/googlecode/dex2jar/ir/expr/Exprs") && mi.name.equals("nInvokeNew"))) continue;
        AbstractInsnNode m2=prevReal(n);
        AbstractInsnNode m1=prevReal(m2);
        if(m1.getOpcode()==Opcodes.ALOAD && ((MethodInsnNode)m2).name.equals("getOwner")) todo.add(new AbstractInsnNode[]{m1,m2});
        else throw new RuntimeException("unexpected NewTransformer pattern in "+mn.name);
      }
      for(AbstractInsnNode[] pair: todo){
        InsnList rep=new InsnList();
        if(ast){
          rep.add(new VarInsnNode(Opcodes.ALOAD, 6)); // NewExpr local
          rep.add(new FieldInsnNode(Opcodes.GETFIELD,"com/googlecode/dex2jar/ir/expr/NewExpr","type","Ljava/lang/String;"));
        } else {
          rep.add(new VarInsnNode(Opcodes.ALOAD, 7)); // TObject local
          rep.add(new FieldInsnNode(Opcodes.GETFIELD,"com/googlecode/dex2jar/ir/ts/NewTransformer$TObject","init","Lcom/googlecode/dex2jar/ir/stmt/AssignStmt;"));
          rep.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,"com/googlecode/dex2jar/ir/stmt/Stmt","getOp2","()Lcom/googlecode/dex2jar/ir/expr/Value;",false));
          rep.add(new TypeInsnNode(Opcodes.CHECKCAST,"com/googlecode/dex2jar/ir/expr/NewExpr"));
          rep.add(new FieldInsnNode(Opcodes.GETFIELD,"com/googlecode/dex2jar/ir/expr/NewExpr","type","Ljava/lang/String;"));
        }
        mn.instructions.insertBefore(pair[0], rep);
        mn.instructions.remove(pair[0]);
        mn.instructions.remove(pair[1]);
        patched++;
      }
    }
    if(patched!=2) throw new RuntimeException("expected 2 nInvokeNew sites, patched "+patched);
    ClassWriter cw=new ClassWriter(0); cn.accept(cw);
    return cw.toByteArray();
  }

  static byte[] patchTObject(byte[] b) {
    ClassNode cn=new ClassNode(); new ClassReader(b).accept(cn,0);
    for(FieldNode f: cn.fields) if(f.name.equals("init")) f.access=(f.access & ~(Opcodes.ACC_PRIVATE|Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
    ClassWriter cw=new ClassWriter(0); cn.accept(cw);
    return cw.toByteArray();
  }

  public static void main(String[] a) throws Exception {
    Path in=Paths.get(a[0]); Path outDir=Paths.get(a[1], "com/googlecode/dex2jar/ir/ts");
    Files.createDirectories(outDir);
    try (ZipFile z=new ZipFile(in.toFile())) {
      for(String n: new String[]{"NewTransformer.class","NewTransformer$TObject.class"}) {
        ZipEntry e=z.getEntry("com/googlecode/dex2jar/ir/ts/"+n);
        if(e==null) throw new RuntimeException("missing "+n);
        ByteArrayOutputStream bos=new ByteArrayOutputStream(); InputStream is=z.getInputStream(e); byte[] buf=new byte[8192]; int r;
        while((r=is.read(buf))>0) bos.write(buf,0,r);
        byte[] data=n.equals("NewTransformer.class")?patchTransformer(bos.toByteArray()):patchTObject(bos.toByteArray());
        Files.write(outDir.resolve(n), data);
      }
    }
    System.out.println("patched NewTransformer -> "+outDir);
  }
}
