import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.AccessFlags;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import java.io.File;
import java.util.*;
import java.util.jar.JarFile;

public class FullAudit {
    static Map<String, ClassDef> defs = new HashMap<>();
    static Set<String> libClasses = new HashSet<>();
    static Map<String, Set<String>> methodMap = new HashMap<>();
    static Map<String, Map<String, Method>> methodObjMap = new HashMap<>();
    static Map<String, Set<String>> fieldMap = new HashMap<>();
    static Map<String, String> superMap = new HashMap<>();
    static Map<String, List<String>> ifaceMap = new HashMap<>();
    static Map<String, List<String>> subClasses = new HashMap<>();

    static boolean isInterface(String cls) {
        ClassDef cd = defs.get(cls);
        return cd != null && (cd.getAccessFlags() & AccessFlags.INTERFACE.getValue()) != 0;
    }

    static boolean isAbstract(String cls) {
        ClassDef cd = defs.get(cls);
        return cd != null && (cd.getAccessFlags() & (AccessFlags.ABSTRACT.getValue() | AccessFlags.INTERFACE.getValue())) != 0;
    }

    static boolean hasMethod(String cls, String sig, Set<String> vis) {
        if (cls == null || !vis.add(cls)) return false;
        if (cls.startsWith("[")) cls = "Ljava/lang/Object;";
        if (libClasses.contains(cls)) return true;
        Set<String> ms = methodMap.get(cls);
        if (ms != null && ms.contains(sig)) return true;
        String sup = superMap.get(cls);
        if (sup != null && hasMethod(sup, sig, vis)) return true;
        List<String> ifs = ifaceMap.get(cls);
        if (ifs != null) {
            for (String i : ifs) if (hasMethod(i, sig, vis)) return true;
        }
        return false;
    }

    static boolean hasConcreteImpl(String cls, String sig, Set<String> vis) {
        if (cls == null || !vis.add(cls)) return false;
        if (libClasses.contains(cls)) return true;
        Map<String, Method> ms = methodObjMap.get(cls);
        if (ms != null) {
            Method m = ms.get(sig);
            if (m != null && (m.getAccessFlags() & AccessFlags.ABSTRACT.getValue()) == 0 && (m.getAccessFlags() & AccessFlags.STATIC.getValue()) == 0) {
                return true;
            }
        }
        String sup = superMap.get(cls);
        return sup != null && hasConcreteImpl(sup, sig, vis);
    }

    static void collectImplementors(String iface, Set<String> out, Set<String> vis) {
        if (!vis.add(iface)) return;
        List<String> subs = subClasses.get(iface);
        if (subs == null) return;
        for (String sub : subs) {
            if (!isInterface(sub)) out.add(sub);
            collectImplementors(sub, out, vis);
        }
    }

    static boolean hasField(String cls, String sig, Set<String> vis) {
        if (cls == null || !vis.add(cls)) return false;
        if (libClasses.contains(cls)) return true;
        Set<String> fs = fieldMap.get(cls);
        if (fs != null && fs.contains(sig)) return true;
        String sup = superMap.get(cls);
        if (sup != null && hasField(sup, sig, vis)) return true;
        List<String> ifs = ifaceMap.get(cls);
        if (ifs != null) {
            for (String i : ifs) if (hasField(i, sig, vis)) return true;
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        try (JarFile jf = new JarFile("/opt/android/sdk/platforms/android-36/android.jar")) {
            jf.stream().filter(e -> e.getName().endsWith(".class")).forEach(e -> {
                String n = "L" + e.getName().substring(0, e.getName().length() - 6) + ";";
                libClasses.add(n);
            });
        }
        List<DexFile> dexes = new ArrayList<>();
        for (String p : args) {
            DexFile d = DexFileFactory.loadDexFile(new File(p), Opcodes.forApi(35));
            dexes.add(d);
            for (ClassDef c : d.getClasses()) {
                String desc = c.getType();
                defs.put(desc, c);
                if (c.getSuperclass() != null) {
                    superMap.put(desc, c.getSuperclass());
                    subClasses.computeIfAbsent(c.getSuperclass(), k -> new ArrayList<>()).add(desc);
                }
                ifaceMap.put(desc, c.getInterfaces());
                for (String i : c.getInterfaces()) {
                    subClasses.computeIfAbsent(i, k -> new ArrayList<>()).add(desc);
                }
                Set<String> ms = new HashSet<>();
                Map<String, Method> mo = new HashMap<>();
                for (Method m : c.getMethods()) {
                    StringBuilder sb = new StringBuilder();
                    sb.append(m.getName()).append("(");
                    for (CharSequence pt : m.getParameterTypes()) sb.append(pt);
                    sb.append(")").append(m.getReturnType());
                    ms.add(sb.toString());
                    mo.put(sb.toString(), m);
                }
                methodMap.put(desc, ms);
                methodObjMap.put(desc, mo);
                Set<String> fs = new HashSet<>();
                for (Field f : c.getFields()) fs.add(f.getName() + ":" + f.getType());
                fieldMap.put(desc, fs);
            }
        }

        Map<String, Integer> missingMethods = new TreeMap<>();
        Map<String, String> missingMethodCallers = new TreeMap<>();
        Map<String, Integer> missingClasses = new TreeMap<>();
        Map<String, Integer> missingFields = new TreeMap<>();
        Map<String, Integer> zeroImplIfaceCalls = new TreeMap<>();

        for (DexFile d : dexes) {
            for (ClassDef c : d.getClasses()) {
                for (Method m : c.getMethods()) {
                    MethodImplementation impl = m.getImplementation();
                    if (impl == null) continue;
                    for (Instruction ins : impl.getInstructions()) {
                        if (ins instanceof ReferenceInstruction) {
                            Reference ref = ((ReferenceInstruction) ins).getReference();
                            if (ref instanceof TypeReference) {
                                String t = ((TypeReference) ref).getType();
                                if (!t.startsWith("[") && t.startsWith("L") && !libClasses.contains(t) && !defs.containsKey(t)) {
                                    missingClasses.merge(t, 1, Integer::sum);
                                }
                            } else if (ref instanceof MethodReference) {
                                MethodReference mr = (MethodReference) ref;
                                String dc = mr.getDefiningClass();
                                if (!dc.startsWith("[") && !libClasses.contains(dc)) {
                                    if (!defs.containsKey(dc)) {
                                        missingClasses.merge(dc, 1, Integer::sum);
                                    } else {
                                        StringBuilder sb = new StringBuilder();
                                        sb.append(mr.getName()).append("(");
                                        for (CharSequence pt : mr.getParameterTypes()) sb.append(pt);
                                        sb.append(")").append(mr.getReturnType());
                                        String sig = sb.toString();
                                        String fullKey = ins.getOpcode().name + " " + dc + "->" + sig;
                                        if (!hasMethod(dc, sig, new HashSet<>())) {
                                            missingMethods.merge(fullKey, 1, Integer::sum);
                                            missingMethodCallers.putIfAbsent(fullKey, c.getType() + "->" + m.getName());
                                        }
                                        if (ins.getOpcode() == Opcode.INVOKE_INTERFACE || ins.getOpcode() == Opcode.INVOKE_INTERFACE_RANGE) {
                                            if (isInterface(dc)) {
                                                Set<String> impls = new HashSet<>();
                                                collectImplementors(dc, impls, new HashSet<>());
                                                boolean anyConcrete = false;
                                                for (String im : impls) {
                                                    if (!isAbstract(im) && hasConcreteImpl(im, sig, new HashSet<>())) {
                                                        anyConcrete = true;
                                                        break;
                                                    }
                                                }
                                                // Also check default method on interface itself
                                                if (!anyConcrete) {
                                                    Method dm = methodObjMap.getOrDefault(dc, Collections.emptyMap()).get(sig);
                                                    if (dm != null && (dm.getAccessFlags() & AccessFlags.ABSTRACT.getValue()) == 0) {
                                                        anyConcrete = true;
                                                    }
                                                }
                                                if (!anyConcrete) {
                                                    zeroImplIfaceCalls.merge(dc + "->" + sig + " (impls=" + impls.size() + ")", 1, Integer::sum);
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (ref instanceof FieldReference) {
                                FieldReference fr = (FieldReference) ref;
                                String dc = fr.getDefiningClass();
                                if (!dc.startsWith("[") && !libClasses.contains(dc)) {
                                    if (!defs.containsKey(dc)) {
                                        missingClasses.merge(dc, 1, Integer::sum);
                                    } else {
                                        String fsig = fr.getName() + ":" + fr.getType();
                                        if (!hasField(dc, fsig, new HashSet<>())) {
                                            missingFields.merge(dc + "->" + fsig, 1, Integer::sum);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        System.out.println("Classes loaded: " + defs.size());
        System.out.println("Missing classes (non-lib): " + missingClasses.size());
        missingClasses.forEach((k, v) -> System.out.println("  MCLS [" + v + "]: " + k));
        System.out.println("Missing methods: " + missingMethods.size());
        missingMethods.forEach((k, v) -> System.out.println("  MMETH [" + v + "]: " + k + "  (e.g. from " + missingMethodCallers.get(k) + ")"));
        System.out.println("Missing fields: " + missingFields.size());
        missingFields.forEach((k, v) -> System.out.println("  MFLD [" + v + "]: " + k));
        System.out.println("Zero-impl invoke-interface: " + zeroImplIfaceCalls.size());
        zeroImplIfaceCalls.forEach((k, v) -> System.out.println("  ZIMPL [" + v + "]: " + k));
    }
}
